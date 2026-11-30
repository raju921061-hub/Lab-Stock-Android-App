package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.LabStockDatabase
import com.example.data.preferences.LabStockPreferences
import com.example.data.repository.LabStockRepository
import com.example.data.repository.OperationResult
import com.example.domain.models.DashboardSummary
import com.example.domain.models.ExportFilter
import com.example.domain.models.IssueStatus
import com.example.domain.models.QrLookupResult
import com.example.presentation.LabStockViewModel
import com.example.utils.DateTimeUtils
import com.example.utils.OoxmlXlsxWriter
import com.example.utils.PdfReportGenerator
import android.database.sqlite.SQLiteDatabase
import com.example.utils.ReportSnapshot
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.zip.ZipInputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LabStockCoreTests {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: LabStockDatabase
  private lateinit var repository: LabStockRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, LabStockDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = LabStockRepository(db)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `fresh database is completely empty`() = runTest {
    val summary = repository.dashboardSummary.first()
    assertEquals(0, summary.totalComponentTypes)
    assertEquals(0, summary.totalStockUnits)
    assertEquals(0, summary.availableStockUnits)
    assertEquals(0, summary.currentlyIssuedUnits)
    assertEquals(0, summary.lowStockCount)
    assertEquals(0, summary.studentCount)
    assertTrue(repository.allStudents.first().isEmpty())
    assertTrue(repository.allLogs.first().isEmpty())
  }

  @Test
  fun `inventory CRUD stock adjustment and undo`() = runTest {
    val addRes =
      repository.addComponent("Arduino Uno", "Microcontrollers", 10, "pcs", 2, "ATmega328P")
    assertTrue(addRes is OperationResult.Success)
    val id = (addRes as OperationResult.Success).data

    val editRes =
      repository.updateComponent(id, "Arduino Uno R3", "Microcontrollers", "pcs", 3, "Updated")
    assertTrue(editRes is OperationResult.Success)

    val adjRes = repository.adjustStock(id, 5, "Restocked")
    assertTrue(adjRes is OperationResult.Success)
    val undoToken = (adjRes as OperationResult.Success).data
    assertEquals(15, repository.allComponents.first().first().totalQuantity)

    val undoRes = repository.undoStockAdjustment(undoToken)
    assertTrue(undoRes is OperationResult.Success)
    assertEquals(10, repository.allComponents.first().first().totalQuantity)

    val component = repository.allComponents.first().first()
    val delRes = repository.deleteComponent(component)
    assertTrue(delRes is OperationResult.Success)
    assertTrue(repository.allComponents.first().isEmpty())
  }

  @Test
  fun `student duplicate roll number prevented`() = runTest {
    val s1 = repository.addStudent("Rajat Mittal", "15", "Electronics", "ITI")
    assertTrue(s1 is OperationResult.Success)

    val dup = repository.addStudent("Another Student", " 15 ", "Electronics", "ITI")
    assertTrue(dup is OperationResult.Error)
  }

  @Test
  fun `issue qr lookup partial return full return and excess return guard`() = runTest {
    val sId =
      (repository.addStudent("Rajat Mittal", "15", "Electronics", "ITI")
          as OperationResult.Success)
        .data
    val cId =
      (repository.addComponent("Arduino Uno", "Microcontrollers", 5, "pcs", 2)
          as OperationResult.Success)
        .data

    val overIssue = repository.issueComponent(sId, cId, 6, "")
    assertTrue(overIssue is OperationResult.Error)

    val issueRes = repository.issueComponent(sId, cId, 3, "Lab 1")
    assertTrue(issueRes is OperationResult.Success)
    val receipt = (issueRes as OperationResult.Success).data
    val issueLogId = receipt.issueLogId

    val qrFound = repository.findIssueByQrCode(receipt.issueCode)
    assertTrue(qrFound is QrLookupResult.FoundActive)

    val qrUnknown = repository.findIssueByQrCode("LABSTOCK:UNKNOWN99")
    assertTrue(qrUnknown is QrLookupResult.InvalidOrUnknown)

    assertEquals(2, repository.allComponents.first().first().availableQuantity)
    assertEquals(3, repository.activeHoldings.first().first().outstandingQuantity)
    assertEquals(IssueStatus.ISSUED, repository.activeHoldings.first().first().status)

    val partRet = repository.returnComponent(issueLogId, 1, "Good")
    assertTrue(partRet is OperationResult.Success)
    assertEquals(3, repository.allComponents.first().first().availableQuantity)
    val holdingAfterPartial = repository.activeHoldings.first().first()
    assertEquals(2, holdingAfterPartial.outstandingQuantity)
    assertEquals(IssueStatus.PARTIALLY_RETURNED, holdingAfterPartial.status)

    val excessRet = repository.returnComponent(issueLogId, 3, "")
    assertTrue(excessRet is OperationResult.Error)

    val fullRet = repository.returnComponent(issueLogId, 2, "Complete")
    assertTrue(fullRet is OperationResult.Success)
    assertEquals(5, repository.allComponents.first().first().availableQuantity)
    assertTrue(repository.activeHoldings.first().isEmpty())

    val qrAfterReturn = repository.findIssueByQrCode(receipt.issueCode)
    assertTrue(qrAfterReturn is QrLookupResult.AlreadyReturned)

    val dupRet = repository.returnComponent(issueLogId, 1, "")
    assertTrue(dupRet is OperationResult.Error)
  }

  @Test
  fun `universal search finds partial student and component with holders`() = runTest {
    val sId =
      (repository.addStudent("Rajat Mittal", "15", "Electronics", "ITI")
          as OperationResult.Success)
        .data
    val cId =
      (repository.addComponent("Arduino Uno", "Microcontrollers", 10, "pcs", 2)
          as OperationResult.Success)
        .data
    repository.issueComponent(sId, cId, 2, "")

    val queryFlow = MutableStateFlow("Raj")
    val studentHits = repository.observeUniversalSearch(queryFlow).first()
    assertEquals(1, studentHits.students.size)
    assertEquals("Rajat Mittal", studentHits.students.first().studentName)
    assertEquals(1, studentHits.students.first().activeHoldings.size)

    queryFlow.value = "Ard"
    val compHits = repository.observeUniversalSearch(queryFlow).first()
    assertEquals(1, compHits.components.size)
    val uno = compHits.components.first()
    assertEquals(10, uno.totalQuantity)
    assertEquals(8, uno.availableQuantity)
    assertEquals(2, uno.issuedQuantity)
    assertEquals("Rajat Mittal", uno.currentHolders.first().studentName)
  }

  @Test
  fun `xlsx and pdf exports produce valid files with all worksheets`() = runTest {
    val sId =
      (repository.addStudent("Aman Verma", "22", "Electrician", "ITI")
          as OperationResult.Success)
        .data
    val cId =
      (repository.addComponent("Multimeter", "Instruments", 6, "pcs", 2)
          as OperationResult.Success)
        .data
    val receipt =
      (repository.issueComponent(sId, cId, 2, "Lab test") as OperationResult.Success).data
    repository.returnComponent(receipt.issueLogId, 1, "One returned")

    val snapshot =
      ReportSnapshot(
        appName = "LABSTOCK",
        generatedAt = System.currentTimeMillis(),
        filter = ExportFilter("All Time", null, null),
        summary =
          DashboardSummary(
            totalStockUnits = 6,
            availableStockUnits = 5,
            totalComponentTypes = 1,
            currentlyIssuedUnits = 1,
            lowStockCount = 0,
          ),
        components = repository.allComponents.first(),
        students = repository.allStudents.first(),
        logs = repository.allLogs.first(),
        activeHoldings = repository.activeHoldings.first(),
      )

    val xlsxOut = ByteArrayOutputStream()
    OoxmlXlsxWriter.writeWorkbook(snapshot, xlsxOut)
    val xlsxBytes = xlsxOut.toByteArray()
    assertTrue(xlsxBytes.isNotEmpty())

    val zipEntries = mutableMapOf<String, String>()
    ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        zipEntries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
        entry = zis.nextEntry
      }
    }
    val workbookXml = zipEntries["xl/workbook.xml"].orEmpty()
    listOf(
        "Inventory Summary",
        "Component Details",
        "Student Details",
        "Issue History",
        "Return History",
        "Currently Issued Components",
      )
      .forEach { sheetName ->
        assertTrue("Missing worksheet $sheetName", workbookXml.contains(sheetName))
      }
    assertTrue(zipEntries.containsKey("xl/worksheets/sheet6.xml"))

    val pdfOut = ByteArrayOutputStream()
    PdfReportGenerator.writePdfReport(snapshot, pdfOut)
    val pdfBytes = pdfOut.toByteArray()
    assertTrue(pdfBytes.isNotEmpty())
    val header = String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII)
    assertEquals("%PDF-", header)
  }

  @Test
  fun `backup export and validated restore roundtrip`() = runTest {
    val sId =
      (repository.addStudent("Neha Sharma", "10", "Electronics", "ITI")
          as OperationResult.Success)
        .data
    val cId =
      (repository.addComponent("LED Pack", "Optoelectronics", 25, "pcs", 5)
          as OperationResult.Success)
        .data
    repository.issueComponent(sId, cId, 3, "")

    val backupJson = repository.exportBackupJson("LABSTOCK")

    val invalidRes = repository.restoreBackupJson("{not valid json")
    assertTrue(invalidRes is OperationResult.Error)

    val restoreRes = repository.restoreBackupJson(backupJson)
    assertTrue(restoreRes is OperationResult.Success)
    assertEquals(1, repository.allStudents.first().size)
    assertEquals(22, repository.allComponents.first().first().availableQuantity)
  }

  @Test
  fun `room sqlite db export and validated restoreBackupFile roundtrip and corruption rejection`() =
    runTest {
      val dbFile = context.getDatabasePath("test_backup_source.db")
      dbFile.delete()
      val fileDb =
        Room.databaseBuilder(context, LabStockDatabase::class.java, dbFile.name)
          .allowMainThreadQueries()
          .build()
      val fileRepo = LabStockRepository(fileDb)
      val sId =
        (fileRepo.addStudent("Kiran Patel", "41", "Fitter", "ITI") as OperationResult.Success).data
      val cId =
        (fileRepo.addComponent("Oscilloscope Probe", "Test", 8, "pcs", 2)
            as OperationResult.Success)
          .data
      fileRepo.issueComponent(sId, cId, 2, "Bench 3")

      val exportedDb = File(context.cacheDir, "exported_room_backup.db")
      exportedDb.delete()
      exportedDb.outputStream().use { out ->
        val exportRes = fileRepo.exportRoomDatabaseToStream(context, out)
        assertTrue(exportRes is OperationResult.Success)
      }
      assertTrue(exportedDb.exists() && exportedDb.length() > 0L)

      val garbageFile = File(context.cacheDir, "corrupt.db")
      garbageFile.writeText("not-a-sqlite-file")
      assertTrue(repository.restoreBackupFile(garbageFile) is OperationResult.Error)

      val wrongSchemaDb = File(context.cacheDir, "wrong_schema.db")
      wrongSchemaDb.delete()
      SQLiteDatabase.openOrCreateDatabase(wrongSchemaDb, null).use { badDb ->
        badDb.execSQL("CREATE TABLE unrelated (id INTEGER PRIMARY KEY, name TEXT)")
      }
      assertTrue(repository.restoreBackupFile(wrongSchemaDb) is OperationResult.Error)

      val restoreDbRes = repository.restoreBackupFile(exportedDb)
      assertTrue(restoreDbRes is OperationResult.Success)
      assertEquals(1, repository.allStudents.first().size)
      assertEquals(6, repository.allComponents.first().first().availableQuantity)
      assertEquals(1, repository.activeHoldings.first().size)

      fileDb.close()
      dbFile.delete()
      exportedDb.delete()
      garbageFile.delete()
      wrongSchemaDb.delete()
    }

  @Test
  fun `file backed sqlite persistence survives database reopen`() = runTest {
    val dbFile = context.getDatabasePath("test_persist_labstock.db")
    dbFile.delete()

    val db1 =
      Room.databaseBuilder(context, LabStockDatabase::class.java, dbFile.name)
        .allowMainThreadQueries()
        .build()
    val repo1 = LabStockRepository(db1)
    repo1.addComponent("Breadboard", "Prototyping", 14, "pcs", 2)
    db1.close()

    val db2 =
      Room.databaseBuilder(context, LabStockDatabase::class.java, dbFile.name)
        .allowMainThreadQueries()
        .build()
    val repo2 = LabStockRepository(db2)
    val items = repo2.allComponents.first()
    assertEquals(1, items.size)
    assertEquals("Breadboard", items.first().componentName)
    db2.close()
    dbFile.delete()
  }

  @Test
  fun `partial returns create independent timestamps and changing clock leaves issue log immutable`() =
    runTest {
      val istZone = ZoneId.of("Asia/Kolkata")
      val nyZone = ZoneId.of("America/New_York")
      var currentClock =
        Clock.fixed(ZonedDateTime.of(2026, 11, 30, 11, 45, 0, 0, istZone).toInstant(), istZone)
      val timedRepo = LabStockRepository(db, clockProvider = { currentClock })

      val sId =
        (timedRepo.addStudent("Rajat Mittal", "15", "Electronics", "ITI")
            as OperationResult.Success)
          .data
      val cId =
        (timedRepo.addComponent("Arduino Uno", "Microcontrollers", 10, "pcs", 2)
            as OperationResult.Success)
          .data

      val receipt =
        (timedRepo.issueComponent(sId, cId, 4, "Lab") as OperationResult.Success).data
      assertEquals(istZone.id, receipt.zoneId)
      assertEquals(
        "30 November 2026 — 11:45 AM",
        DateTimeUtils.formatTransactionDateTime(receipt.issuedAt, receipt.zoneId, receipt.offsetSeconds),
      )

      // Advance clock and switch timezone for partial returns
      currentClock =
        Clock.fixed(ZonedDateTime.of(2026, 12, 1, 14, 15, 0, 0, nyZone).toInstant(), nyZone)
      timedRepo.returnComponent(receipt.issueLogId, 1, "First return")

      currentClock =
        Clock.fixed(ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, istZone).toInstant(), istZone)
      timedRepo.returnComponent(receipt.issueLogId, 2, "Second return")

      val logs = timedRepo.allLogs.first()
      val issueLog = logs.first { it.id == receipt.issueLogId }
      val returns = logs.filter { it.relatedIssueLogId == receipt.issueLogId }.sortedBy { it.timestamp }
      assertEquals(2, returns.size)
      assertEquals(
        "30 November 2026 — 11:45 AM",
        DateTimeUtils.formatTransactionDateTime(
          issueLog.timestamp,
          issueLog.zoneId,
          issueLog.offsetSeconds,
          fallbackZone = nyZone,
        ),
      )
      assertEquals(
        "01 December 2026 — 2:15 PM",
        DateTimeUtils.formatTransactionDateTime(
          returns[0].timestamp,
          returns[0].zoneId,
          returns[0].offsetSeconds,
          fallbackZone = istZone,
        ),
      )
      assertEquals(
        "02 December 2026 — 9:05 AM",
        DateTimeUtils.formatTransactionDateTime(
          returns[1].timestamp,
          returns[1].zoneId,
          returns[1].offsetSeconds,
          fallbackZone = nyZone,
        ),
      )
    }

  @Test
  fun `dashboard and bottom navigation render in Hindi and switch tabs`() {
    val prefs = LabStockPreferences(context)
    val vm = LabStockViewModel(repository, prefs)

    composeRule.setContent { LabStockAppRoot(viewModel = vm) }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("dashboard_app_title").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("universal_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("live_clock_text").assertDoesNotExist()
    composeRule.onNodeWithTag("live_date_text").assertDoesNotExist()
    composeRule.onNodeWithTag("nav_inventory").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("सामान").assertIsDisplayed()

    composeRule.onNodeWithTag("nav_students").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("विद्यार्थी").assertIsDisplayed()

    composeRule.onNodeWithTag("nav_history").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("रिकॉर्ड").assertIsDisplayed()

    composeRule.onNodeWithTag("history_export_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reports_section").assertIsDisplayed()
    composeRule.onNodeWithTag("export_xlsx_button").assertIsDisplayed()
    composeRule.onNodeWithTag("export_pdf_button").assertIsDisplayed()

    composeRule.onNodeWithTag("back_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_home").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("export_db_backup_button").assertIsDisplayed()
    composeRule.onNodeWithTag("lang_en").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Reports").assertIsDisplayed()
    composeRule.onNodeWithTag("lang_hi").performClick()
    composeRule.waitForIdle()
  }
}
