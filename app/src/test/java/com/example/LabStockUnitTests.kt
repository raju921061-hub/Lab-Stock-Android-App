package com.example

import com.example.data.database.LabStockDatabase
import com.example.data.entities.InventoryEntity
import com.example.data.entities.LogEntity
import com.example.data.entities.StudentEntity
import com.example.data.repository.LabStockRepository
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.BackupInventoryDto
import com.example.domain.models.BackupLogDto
import com.example.domain.models.BackupPayload
import com.example.domain.models.BackupStudentDto
import com.example.domain.models.DashboardSummary
import com.example.domain.models.ExportFilter
import com.example.domain.models.IssueStatus
import com.example.domain.models.IssuedHolding
import com.example.domain.models.LogEventType
import com.example.ui.theme.AuroraIceBlue
import com.example.ui.theme.AuroraPearl
import com.example.ui.theme.EnglishStrings
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.HindiStrings
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.auroraHazeStyle
import com.example.utils.DateTimeUtils
import com.example.utils.LocalPhotoMatcher
import com.example.utils.OoxmlXlsxWriter
import com.example.utils.ReportSnapshot
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.zip.ZipInputStream
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabStockUnitTests {

  @Test
  fun `inventory entity calculates issued quantity and low stock status`() {
    val healthy =
      InventoryEntity(
        id = 1,
        componentName = "Arduino Uno",
        category = "Microcontrollers",
        totalQuantity = 10,
        availableQuantity = 6,
        lowStockThreshold = 2,
      )
    assertEquals(4, healthy.issuedQuantity)
    assertFalse(healthy.isLowStock)

    val low = healthy.copy(availableQuantity = 2)
    assertTrue(low.isLowStock)
  }

  @Test
  fun `initial dashboard summary starts completely empty at zero`() {
    val empty = DashboardSummary()
    assertEquals(0, empty.totalComponentTypes)
    assertEquals(0, empty.totalStockUnits)
    assertEquals(0, empty.availableStockUnits)
    assertEquals(0, empty.currentlyIssuedUnits)
    assertEquals(0, empty.lowStockCount)
    assertEquals(0, empty.studentCount)
  }

  @Test
  fun `dashboard summary separates component types from physical units`() {
    val summary =
      DashboardSummary(
        totalStockUnits = 10,
        availableStockUnits = 8,
        totalComponentTypes = 1,
        currentlyIssuedUnits = 2,
        lowStockCount = 0,
        studentCount = 1,
      )
    assertEquals(1, summary.totalComponentTypes)
    assertEquals(10, summary.totalStockUnits)
    assertEquals(8, summary.availableStockUnits)
    assertEquals(2, summary.currentlyIssuedUnits)
    assertEquals(1, summary.studentCount)
  }

  @Test
  fun `issued holding status transitions across issued partial and returned`() {
    val base =
      IssuedHolding(
        issueLogId = 1,
        issueCode = "LABSTOCK:AB12CD34EF",
        studentId = 10,
        studentName = "Rajat Mittal",
        rollNumber = "15",
        trade = "Electronics Mechanic",
        branch = "ITI",
        componentId = 5,
        componentName = "Arduino Uno",
        category = "Microcontrollers",
        unit = "pcs",
        issuedQuantity = 3,
        returnedQuantity = 0,
        outstandingQuantity = 3,
        issuedAt = 1_700_000_000_000L,
        zoneId = "Asia/Kolkata",
        offsetSeconds = 19_800,
        notes = "",
      )
    assertEquals(IssueStatus.ISSUED, base.status)
    assertEquals(
      IssueStatus.PARTIALLY_RETURNED,
      base.copy(returnedQuantity = 1, outstandingQuantity = 2).status,
    )
    assertEquals(
      IssueStatus.RETURNED,
      base.copy(returnedQuantity = 3, outstandingQuantity = 0).status,
    )
  }

  @Test
  fun `ooxml xlsx writer produces valid zip with 6 required worksheets and filtered rows`() {
    val now = 1_750_000_000_000L
    val students =
      listOf(
        StudentEntity(
          id = 1,
          studentName = "Rajat Mittal",
          rollNumber = "15",
          trade = "Electronics Mechanic",
          branch = "ITI",
          createdAt = now,
        )
      )
    val components =
      listOf(
        InventoryEntity(
          id = 1,
          componentName = "Arduino Uno",
          category = "Microcontrollers",
          totalQuantity = 10,
          availableQuantity = 8,
          unit = "pcs",
          lowStockThreshold = 2,
          createdAt = now,
          updatedAt = now,
        ),
        InventoryEntity(
          id = 2,
          componentName = "LED Red",
          category = "Optoelectronics",
          totalQuantity = 5,
          availableQuantity = 1,
          unit = "pcs",
          lowStockThreshold = 2,
          createdAt = now,
          updatedAt = now,
        ),
      )
    val holdings =
      listOf(
        IssuedHolding(
          issueLogId = 101,
          issueCode = "LABSTOCK:TEST101",
          studentId = 1,
          studentName = "Rajat Mittal",
          rollNumber = "15",
          trade = "Electronics Mechanic",
          branch = "ITI",
          componentId = 1,
          componentName = "Arduino Uno",
          category = "Microcontrollers",
          unit = "pcs",
          issuedQuantity = 2,
          returnedQuantity = 0,
          outstandingQuantity = 2,
          issuedAt = now,
          zoneId = "Asia/Kolkata",
          offsetSeconds = 19_800,
          notes = "Practical 4",
        )
      )
    val logs =
      listOf(
        ActivityLogItem(
          id = 101,
          eventType = LogEventType.ISSUE,
          studentId = 1,
          studentName = "Rajat Mittal",
          rollNumber = "15",
          componentId = 1,
          componentName = "Arduino Uno",
          category = "Microcontrollers",
          unit = "pcs",
          quantity = 2,
          timestamp = now,
          zoneId = "Asia/Kolkata",
          offsetSeconds = 19_800,
          relatedIssueLogId = null,
          issueCode = "LABSTOCK:TEST101",
          returnPhotoPath = null,
          notes = "Practical 4",
        ),
        ActivityLogItem(
          id = 102,
          eventType = LogEventType.RETURN,
          studentId = 1,
          studentName = "Rajat Mittal",
          rollNumber = "15",
          componentId = 2,
          componentName = "LED Red",
          category = "Optoelectronics",
          unit = "pcs",
          quantity = 1,
          timestamp = now,
          zoneId = "Asia/Kolkata",
          offsetSeconds = 19_800,
          relatedIssueLogId = 99,
          issueCode = null,
          returnPhotoPath = null,
          notes = "Returned",
        ),
      )

    val snapshot =
      ReportSnapshot(
        appName = "LABSTOCK",
        generatedAt = now,
        filter = ExportFilter("All Time", null, null),
        summary =
          DashboardSummary(
            totalStockUnits = 15,
            availableStockUnits = 9,
            totalComponentTypes = 2,
            currentlyIssuedUnits = 2,
            lowStockCount = 1,
            studentCount = 1,
          ),
        components = components,
        students = students,
        logs = logs,
        activeHoldings = holdings,
      )

    val out = ByteArrayOutputStream()
    OoxmlXlsxWriter.writeWorkbook(snapshot, out)
    val bytes = out.toByteArray()
    assertTrue(bytes.size > 500)

    val entries = mutableMapOf<String, String>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
        entry = zis.nextEntry
      }
    }

    assertTrue(entries.containsKey("[Content_Types].xml"))
    assertTrue(entries.containsKey("xl/styles.xml"))
    assertTrue(entries.containsKey("xl/sharedStrings.xml"))
    val workbookXml = entries["xl/workbook.xml"].orEmpty()
    listOf(
        "Inventory Summary",
        "Component Details",
        "Student Details",
        "Issue History",
        "Return History",
        "Currently Issued Components",
      )
      .forEach { sheet -> assertTrue("Missing sheet $sheet", workbookXml.contains(sheet)) }
    val sharedStrings = entries["xl/sharedStrings.xml"].orEmpty()
    assertTrue(sharedStrings.contains("Rajat Mittal"))
    assertTrue(sharedStrings.contains("Arduino Uno"))
    assertTrue(sharedStrings.contains("LED Red"))
  }

  @Test
  fun `backup payload v2 and v3 serialize and deserialize cleanly`() {
    val json = Json { ignoreUnknownKeys = true }
    val payload =
      BackupPayload(
        schemaVersion = 3,
        appName = "LABSTOCK",
        exportedAt = 12345L,
        students = emptyList(),
        inventory = emptyList(),
        logs =
          listOf(
            com.example.domain.models.BackupLogDto(
              id = 1,
              eventType = "ISSUE",
              studentId = 1,
              componentId = 1,
              quantity = 2,
              timestamp = 1_750_000_000_000L,
              zoneId = "Asia/Kolkata",
              offsetSeconds = 19_800,
            )
          ),
      )
    val encoded = json.encodeToString(payload)
    val decoded = json.decodeFromString<BackupPayload>(encoded)
    assertEquals(3, decoded.schemaVersion)
    assertEquals("LABSTOCK", decoded.appName)
    assertEquals("Asia/Kolkata", decoded.logs.first().zoneId)
    assertEquals(19_800, decoded.logs.first().offsetSeconds)

    // v2 payload without zoneId/offsetSeconds remains backward compatible
    val legacyV2Json =
      """{"schemaVersion":2,"appName":"LABSTOCK","exportedAt":999,"students":[],"inventory":[],"logs":[{"id":1,"eventType":"ISSUE","componentId":1,"quantity":1,"timestamp":1000}]}"""
    val decodedV2 = json.decodeFromString<BackupPayload>(legacyV2Json)
    assertEquals(2, decodedV2.schemaVersion)
    assertEquals("", decodedV2.logs.first().zoneId)
    assertEquals(0, decodedV2.logs.first().offsetSeconds)
  }

  @Test
  fun `zxing encodes valid qr bitmatrix and local cosine similarity scores matching vectors higher`() {
    val matrix = QRCodeWriter().encode("LABSTOCK:9988AABBCC", BarcodeFormat.QR_CODE, 64, 64)
    assertEquals(64, matrix.width)
    assertEquals(64, matrix.height)

    val identical = FloatArray(59) { 1f / 7.68f }
    val orthogonal = FloatArray(59) { idx -> if (idx % 2 == 0) 0f else 0.1f }
    assertTrue(
      LocalPhotoMatcher.cosineSimilarity(identical, identical) >
        LocalPhotoMatcher.cosineSimilarity(identical, orthogonal)
    )
  }

  @Test
  fun `hindi and english strings include complete core, reports, and settings labels`() {
    assertEquals("होम", HindiStrings.navHome)
    assertEquals("सामान", HindiStrings.navInventory)
    assertEquals("विद्यार्थी", HindiStrings.navStudents)
    assertEquals("रिकॉर्ड", HindiStrings.navHistory)
    assertEquals("कैमरे से वापस लें", HindiStrings.cameraReturn)
    assertEquals("अभी कोई सामान नहीं जोड़ा गया है।", HindiStrings.emptyInventoryMessage)
    assertEquals("+ नया सामान जोड़ें", HindiStrings.emptyInventoryCta)
    assertTrue(HindiStrings.reportsSectionTitle.isNotBlank())
    assertTrue(HindiStrings.exportXlsxButton.isNotBlank())
    assertTrue(HindiStrings.exportPdfButton.isNotBlank())
    assertTrue(HindiStrings.openQrScreen.isNotBlank())
    assertTrue(HindiStrings.qrScreenSubtitle.isNotBlank())
    assertTrue(HindiStrings.qrScanReturnAction.isNotBlank())
    assertTrue(HindiStrings.qrRecordNotFound.isNotBlank())
    assertTrue(HindiStrings.backupSaveDbButton.isNotBlank())
    assertTrue(HindiStrings.backupSaveJsonButton.isNotBlank())

    assertEquals("Home", EnglishStrings.navHome)
    assertEquals("Inventory", EnglishStrings.navInventory)
    assertEquals("Students", EnglishStrings.navStudents)
    assertEquals("History", EnglishStrings.navHistory)
    assertEquals("Reports", EnglishStrings.reportsSectionTitle)
    assertEquals("Export XLSX", EnglishStrings.exportXlsxButton)
    assertEquals("Export PDF", EnglishStrings.exportPdfButton)
    assertEquals("No components have been added yet.", EnglishStrings.emptyInventoryMessage)
    assertEquals("+ Add Component", EnglishStrings.emptyInventoryCta)
    assertEquals("Open Full QR Screen", EnglishStrings.openQrScreen)
    assertEquals("Save Room DB (.db)", EnglishStrings.backupSaveDbButton)
    assertEquals("Save JSON", EnglishStrings.backupSaveJsonButton)
    assertTrue(EnglishStrings.qrScreenSubtitle.isNotBlank())
    assertTrue(EnglishStrings.qrScanReturnAction.isNotBlank())
    assertTrue(EnglishStrings.qrRecordNotFound.isNotBlank())
  }

  @Test
  fun `validateBackupPayload accepts valid payload and rejects invalid schemas or broken references`() {
    val valid =
      BackupPayload(
        schemaVersion = 3,
        appName = "LABSTOCK",
        exportedAt = 1_750_000_000_000L,
        students =
          listOf(
            BackupStudentDto(
              id = 1,
              studentName = "Rajat Mittal",
              rollNumber = "15",
              trade = "Electronics",
              branch = "ITI",
              createdAt = 1000L,
            )
          ),
        inventory =
          listOf(
            BackupInventoryDto(
              id = 2,
              componentName = "Arduino Uno",
              category = "Microcontrollers",
              totalQuantity = 10,
              availableQuantity = 8,
              unit = "pcs",
              lowStockThreshold = 2,
              createdAt = 1000L,
              updatedAt = 1000L,
            )
          ),
        logs =
          listOf(
            BackupLogDto(
              id = 3,
              eventType = "ISSUE",
              studentId = 1,
              componentId = 2,
              quantity = 2,
              timestamp = 2000L,
              zoneId = "Asia/Kolkata",
              offsetSeconds = 19_800,
              issueCode = "LABSTOCK:AABB112233",
            )
          ),
      )

    assertEquals(null, LabStockRepository.validateBackupPayload(valid))

    assertTrue(
      LabStockRepository.validateBackupPayload(valid.copy(schemaVersion = 99)) != null
    )
    assertTrue(
      LabStockRepository.validateBackupPayload(
        valid.copy(students = listOf(valid.students.first().copy(studentName = " ")))
      ) != null
    )
    assertTrue(
      LabStockRepository.validateBackupPayload(
        valid.copy(
          students =
            listOf(
              valid.students.first(),
              valid.students.first().copy(id = 9, rollNumber = " 15 "),
            )
        )
      ) != null
    )
    assertTrue(
      LabStockRepository.validateBackupPayload(
        valid.copy(inventory = listOf(valid.inventory.first().copy(availableQuantity = 12)))
      ) != null
    )
    assertTrue(
      LabStockRepository.validateBackupPayload(
        valid.copy(logs = listOf(valid.logs.first().copy(componentId = 999)))
      ) != null
    )
    assertTrue(
      LabStockRepository.validateBackupPayload(
        valid.copy(logs = listOf(valid.logs.first().copy(studentId = 999)))
      ) != null
    )
  }

  @Test
  fun `historical transaction timestamp stays immutable when device timezone changes`() {
    val istZone = ZoneId.of("Asia/Kolkata")
    val nyZone = ZoneId.of("America/New_York")
    val issuedZoned = ZonedDateTime.of(2026, 11, 30, 11, 45, 0, 0, istZone)
    val epoch = issuedZoned.toInstant().toEpochMilli()

    // Even if device fallback timezone later changes to America/New_York or UTC,
    // formatting using captured zoneId + offsetSeconds preserves the exact transaction date/time.
    val formattedInIstDevice =
      DateTimeUtils.formatTransactionDateTime(
        timestamp = epoch,
        zoneId = istZone.id,
        offsetSeconds = issuedZoned.offset.totalSeconds,
        fallbackZone = istZone,
      )
    val formattedAfterNySwitch =
      DateTimeUtils.formatTransactionDateTime(
        timestamp = epoch,
        zoneId = istZone.id,
        offsetSeconds = issuedZoned.offset.totalSeconds,
        fallbackZone = nyZone,
      )
    val formattedAfterUtcSwitch =
      DateTimeUtils.formatTransactionDateTime(
        timestamp = epoch,
        zoneId = istZone.id,
        offsetSeconds = issuedZoned.offset.totalSeconds,
        fallbackZone = ZoneId.of("UTC"),
      )

    assertEquals("30 November 2026 — 11:45 AM", formattedInIstDevice)
    assertEquals(formattedInIstDevice, formattedAfterNySwitch)
    assertEquals(formattedInIstDevice, formattedAfterUtcSwitch)
  }

  @Test
  fun `month range and 12h time formatter behave as expected`() {
    val (start, end) = DateTimeUtils.monthRange(2026, 0, ZoneId.of("UTC")) // Jan 2026
    assertTrue(end > start)
    assertEquals("January 2026", DateTimeUtils.monthDisplayLabel(2026, 0))
    val formatted = DateTimeUtils.formatTime(1_750_000_000_000L, "Asia/Kolkata", 19_800)
    assertTrue(formatted.contains(":"))
  }

  @Test
  fun `design system light aurora palette and haze glass tokens stay consistent`() {
    assertEquals(LightAuroraPalette.AuroraPearl, AuroraPearl)
    assertEquals(LightAuroraPalette.AuroraIceBlue, AuroraIceBlue)
    assertTrue(GlassDesignTokens.BlurChrome > GlassDesignTokens.BlurCard)
    assertTrue(GlassDesignTokens.BlurCard > GlassDesignTokens.BlurSubtle)
    assertTrue(GlassDesignTokens.RadiusCapsule > GlassDesignTokens.RadiusCard)

    val hazeStyle = auroraHazeStyle(surfaceAlpha = 0.56f, blurRadius = GlassDesignTokens.BlurCard)
    assertEquals(GlassDesignTokens.BlurCard, hazeStyle.blurRadius)
    assertEquals("labstock.db", LabStockDatabase.DATABASE_NAME)
    val sampleLog =
      LogEntity(
        eventType = LogEventType.ISSUE.dbValue,
        studentId = 1L,
        componentId = 2L,
        quantity = 3,
      )
    assertEquals("ISSUE", sampleLog.eventType)
    assertEquals(1L, sampleLog.studentId)
    assertEquals(2L, sampleLog.componentId)
  }
}
