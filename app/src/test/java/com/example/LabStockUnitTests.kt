package com.example

import com.example.data.database.LabStockDatabase
import com.example.data.entities.InventoryEntity
import com.example.data.entities.LogEntity
import com.example.data.entities.StudentEntity
import com.example.data.preferences.GlassQualityTier
import com.example.data.repository.LabStockRepository
import com.example.domain.StockMath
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
import com.example.ui.glass.ObsidianPrismSpotlightSpec
import com.example.ui.glass.ResolvedGlassTier
import com.example.ui.glass.resolveGlassRenderTier
import com.example.ui.glass.supportsLiveScrollingBlur
import com.example.ui.theme.AuroraIceBlue
import com.example.ui.theme.AuroraPearl
import com.example.ui.theme.DarkLabStockColors
import com.example.ui.theme.EnglishStrings
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.HindiStrings
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LightLabStockColors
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

  @Test
  fun `stock math issue and partial return maintain exact quantity invariants`() {
    var total = 20
    var available = 20

    // Sequential issues to two students: 7 + 8 = 15 issued, 5 available
    val issue1 = StockMath.applyIssue("Arduino Uno", "pcs", total, available, 7)
    assertTrue(issue1 is StockMath.StockCalcResult.Valid)
    available = (issue1 as StockMath.StockCalcResult.Valid).value.availableQuantity
    assertEquals(13, available)
    assertEquals(7, issue1.value.issuedQuantity)

    val issue2 = StockMath.applyIssue("Arduino Uno", "pcs", total, available, 8)
    assertTrue(issue2 is StockMath.StockCalcResult.Valid)
    available = (issue2 as StockMath.StockCalcResult.Valid).value.availableQuantity
    assertEquals(5, available)
    assertEquals(15, issue2.value.issuedQuantity)
    assertEquals(total, available + issue2.value.issuedQuantity)

    // Partial return on issue1 (4 of 7 returned -> 3 still outstanding)
    val ret1 = StockMath.applyReturn(total, available, 7, 0, 4)
    assertTrue(ret1 is StockMath.StockCalcResult.Valid)
    available = (ret1 as StockMath.StockCalcResult.Valid).value.newAvailableQuantity
    assertEquals(9, available)
    assertEquals(3, ret1.value.remainingOutstanding)

    // Second partial return completes issue1 (3 remaining returned -> 0 outstanding)
    val ret2 = StockMath.applyReturn(total, available, 7, 4, 3)
    assertTrue(ret2 is StockMath.StockCalcResult.Valid)
    available = (ret2 as StockMath.StockCalcResult.Valid).value.newAvailableQuantity
    assertEquals(12, available)
    assertEquals(0, ret2.value.remainingOutstanding)

    // Full return on issue2 (8 returned) restores 20/20
    val ret3 = StockMath.applyReturn(total, available, 8, 0, 8)
    assertTrue(ret3 is StockMath.StockCalcResult.Valid)
    available = (ret3 as StockMath.StockCalcResult.Valid).value.newAvailableQuantity
    assertEquals(total, available)
  }

  @Test
  fun `stock math rejects over-issue, zero quantities, over-return, and double-return`() {
    assertTrue(
      StockMath.applyIssue("Sensor", "pcs", 10, 4, 5) is StockMath.StockCalcResult.Invalid
    )
    assertTrue(
      StockMath.applyIssue("Sensor", "pcs", 10, 4, 0) is StockMath.StockCalcResult.Invalid
    )
    assertTrue(
      StockMath.applyIssue("Sensor", "pcs", 10, 4, -2) is StockMath.StockCalcResult.Invalid
    )

    // Over-return: issued 5, already returned 3 -> only 2 left
    assertTrue(
      StockMath.applyReturn(10, 8, 5, 3, 3) is StockMath.StockCalcResult.Invalid
    )
    // Double-return: issued 5, already returned 5 -> 0 outstanding
    assertTrue(
      StockMath.applyReturn(10, 10, 5, 5, 1) is StockMath.StockCalcResult.Invalid
    )
    // Non-positive return
    assertTrue(
      StockMath.applyReturn(10, 5, 5, 0, 0) is StockMath.StockCalcResult.Invalid
    )
  }

  @Test
  fun `stock adjustment enforces negative stock and issued-floor guards`() {
    // Total 10, available 4 => 6 currently issued.
    // Can reduce by at most 4.
    val validReduce = StockMath.applyStockAdjustment(10, 4, -4)
    assertTrue(validReduce is StockMath.StockCalcResult.Valid)
    val snap = (validReduce as StockMath.StockCalcResult.Valid).value
    assertEquals(6, snap.totalQuantity)
    assertEquals(0, snap.availableQuantity)
    assertEquals(6, snap.issuedQuantity)

    // Reducing by 5 violates issued floor (available would become -1)
    assertTrue(
      StockMath.applyStockAdjustment(10, 4, -5) is StockMath.StockCalcResult.Invalid
    )
    // Zero delta is rejected
    assertTrue(
      StockMath.applyStockAdjustment(10, 4, 0) is StockMath.StockCalcResult.Invalid
    )

    // Adding 6 increases both total and available symmetrically
    val validAdd = StockMath.applyStockAdjustment(10, 4, 6)
    assertTrue(validAdd is StockMath.StockCalcResult.Valid)
    assertEquals(16, (validAdd as StockMath.StockCalcResult.Valid).value.totalQuantity)
    assertEquals(10, validAdd.value.availableQuantity)
    assertEquals(6, validAdd.value.issuedQuantity)
  }

  @Test
  fun `low stock threshold boundary and dashboard summary math stay consistent`() {
    assertTrue(StockMath.isLowStock(availableQuantity = 2, lowStockThreshold = 2))
    assertTrue(StockMath.isLowStock(availableQuantity = 0, lowStockThreshold = 0))
    assertFalse(StockMath.isLowStock(availableQuantity = 3, lowStockThreshold = 2))

    val c1 =
      InventoryEntity(
        id = 1,
        componentName = "Arduino Uno",
        category = "Microcontrollers",
        totalQuantity = 10,
        availableQuantity = 6,
        lowStockThreshold = 2,
      )
    val c2 =
      InventoryEntity(
        id = 2,
        componentName = "DHT11",
        category = "Sensors",
        totalQuantity = 5,
        availableQuantity = 2,
        lowStockThreshold = 2,
      )
    val holdings =
      listOf(
        IssuedHolding(1, "C1", 1, "A", "1", "E", "I", 1, "Arduino Uno", "M", "pcs", 4, 0, 4, 1L, "", 0, ""),
        IssuedHolding(2, "C2", 2, "B", "2", "E", "I", 2, "DHT11", "S", "pcs", 3, 0, 3, 1L, "", 0, ""),
      )

    val summary = StockMath.computeDashboardSummary(listOf(c1, c2), holdings, studentCount = 2)
    assertEquals(2, summary.totalComponentTypes)
    assertEquals(15, summary.totalStockUnits)
    assertEquals(8, summary.availableStockUnits)
    assertEquals(7, summary.currentlyIssuedUnits)
    assertEquals(summary.totalStockUnits, summary.availableStockUnits + summary.currentlyIssuedUnits)
    assertEquals(1, summary.lowStockCount)
    assertEquals(2, summary.studentCount)
  }

  @Test
  fun `glass render tier and dual theme tokens resolve safely across Android API levels`() {
    assertEquals(
      ResolvedGlassTier.HIGH_AGSL,
      resolveGlassRenderTier(GlassQualityTier.AUTO, highContrast = false, isPowerSaveMode = false, sdkInt = 33),
    )
    assertEquals(
      ResolvedGlassTier.BALANCED_BLUR,
      resolveGlassRenderTier(GlassQualityTier.AUTO, highContrast = false, isPowerSaveMode = false, sdkInt = 32),
    )
    assertEquals(
      ResolvedGlassTier.COMPAT_FROST,
      resolveGlassRenderTier(GlassQualityTier.AUTO, highContrast = false, isPowerSaveMode = false, sdkInt = 29),
    )
    assertEquals(
      ResolvedGlassTier.COMPAT_FROST,
      resolveGlassRenderTier(GlassQualityTier.HIGH_AGSL, highContrast = false, isPowerSaveMode = true, sdkInt = 35),
    )
    assertEquals(
      ResolvedGlassTier.COMPAT_FROST,
      resolveGlassRenderTier(GlassQualityTier.HIGH_AGSL, highContrast = true, isPowerSaveMode = false, sdkInt = 35),
    )

    assertFalse(supportsLiveScrollingBlur(sdkInt = 31))
    assertTrue(supportsLiveScrollingBlur(sdkInt = 32))
    assertFalse(LightLabStockColors.isDark)
    assertTrue(DarkLabStockColors.isDark)

    assertEquals(
      0f,
      ObsidianPrismSpotlightSpec.effectiveIntensity(isDark = false, highContrast = false, spotlightIntensity = 1.0f),
      0.0001f,
    )
    assertEquals(
      0f,
      ObsidianPrismSpotlightSpec.effectiveIntensity(isDark = true, highContrast = true, spotlightIntensity = 1.2f),
      0.0001f,
    )
    assertEquals(
      1.5f,
      ObsidianPrismSpotlightSpec.effectiveIntensity(isDark = true, highContrast = false, spotlightIntensity = 2.0f),
      0.0001f,
    )
    val origin = ObsidianPrismSpotlightSpec.topCenterOrigin(width = 1080f, height = 2400f)
    assertEquals(540f, origin.x, 0.01f)
    assertTrue(origin.y < 0f)
  }

  @Test
  fun `theme mode enum codes and app settings defaults cover light dark and system modes`() {
    assertEquals(
      listOf("light", "dark", "system"),
      com.example.data.preferences.ThemeMode.entries.map { it.code },
    )
    val defaults = com.example.data.preferences.AppSettings()
    assertEquals(com.example.data.preferences.ThemeMode.LIGHT, defaults.themeMode)
    assertEquals(1.0f, defaults.spotlightIntensity, 0.0001f)
  }

  @Test
  fun `tactile soft-matte neumorphic light and dark palettes define required hardware colors`() {
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFFEAE9E5),
      com.example.ui.theme.NeumorphicLightPalette.CanvasTop,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFFECEBE7),
      com.example.ui.theme.NeumorphicLightPalette.SurfaceExtruded,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFFDFDDD8),
      com.example.ui.theme.NeumorphicLightPalette.SurfaceRecessed,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFF1E62D0),
      com.example.ui.theme.NeumorphicLightPalette.PrimaryCobalt,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFF1C1E22),
      com.example.ui.theme.NeumorphicDarkPalette.CanvasBase,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFF23262B),
      com.example.ui.theme.NeumorphicDarkPalette.SurfaceExtruded,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFF17191C),
      com.example.ui.theme.NeumorphicDarkPalette.SurfaceRecessed,
    )
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFF3B82F6),
      com.example.ui.theme.NeumorphicDarkPalette.PrimaryCobalt,
    )
  }

  @Test
  fun `strict qr regex validates issue passes and rejects injection or malformed payloads`() {
    assertEquals(
      "LABSTOCK:9988AABBCC",
      com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("  LABSTOCK:9988AABBCC\n "),
    )
    assertEquals(
      "LABSTOCK:12345678",
      com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("LABSTOCK:12345678"),
    )
    assertEquals(null, com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("LABSTOCK:short"))
    assertEquals(null, com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("LABSTOCK:lowercase1"))
    assertEquals(null, com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("https://evil.example/LABSTOCK:12345678"))
    assertEquals(null, com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("LABSTOCK:12345678; DROP TABLE logs;"))
    assertEquals(null, com.example.utils.QrCodeUtils.sanitizeAndValidateIssueQr("LABSTOCK:" + "A".repeat(40)))
    assertEquals(
      "LABSTOCK:ABC",
      com.example.utils.QrCodeUtils.sanitizeForDisplay("  LABSTOCK:\u0000ABC\n "),
    )
  }

  @Test
  fun `strict json backup validation enforces positive ids control chars return invariants and limits`() {
    val base =
      BackupPayload(
        schemaVersion = 3,
        appName = "LABSTOCK",
        exportedAt = 1_750_000_000_000L,
        students =
          listOf(
            BackupStudentDto(
              id = 1L,
              studentName = "Aarav",
              rollNumber = "101",
              trade = "Electronics",
              branch = "ITI",
              createdAt = 1000L,
            )
          ),
        inventory =
          listOf(
            BackupInventoryDto(
              id = 10L,
              componentName = "Multimeter",
              category = "Instruments",
              totalQuantity = 10,
              availableQuantity = 7,
              unit = "pcs",
              lowStockThreshold = 2,
              createdAt = 1000L,
              updatedAt = 1000L,
            )
          ),
        logs =
          listOf(
            BackupLogDto(
              id = 100L,
              eventType = "ISSUE",
              studentId = 1L,
              componentId = 10L,
              quantity = 5,
              timestamp = 2000L,
              issueCode = "LABSTOCK:AB12CD34EF",
            ),
            BackupLogDto(
              id = 101L,
              eventType = "RETURN",
              studentId = 1L,
              componentId = 10L,
              quantity = 2,
              timestamp = 3000L,
              relatedIssueLogId = 100L,
            ),
          ),
      )

    assertEquals(null, LabStockRepository.validateBackupPayload(base))

    // Reject control character / null byte
    assertTrue(
      LabStockRepository.validateBackupPayload(
        base.copy(students = listOf(base.students.first().copy(studentName = "Bad\u0000Name")))
      ) != null
    )

    // Reject invalid QR code on issue log
    assertTrue(
      LabStockRepository.validateBackupPayload(
        base.copy(
          logs = listOf(base.logs.first().copy(issueCode = "INVALID_QR_FORMAT"))
        )
      ) != null
    )

    // Reject cumulative returns exceeding original issue quantity (3 + 3 = 6 > 5)
    assertTrue(
      LabStockRepository.validateBackupPayload(
        base.copy(
          logs =
            listOf(
              base.logs[0],
              base.logs[1].copy(id = 101L, quantity = 3),
              base.logs[1].copy(id = 102L, quantity = 3),
            )
        )
      ) != null
    )

    // Reject return pointing to missing issue log
    assertTrue(
      LabStockRepository.validateBackupPayload(
        base.copy(
          logs = listOf(base.logs[0], base.logs[1].copy(relatedIssueLogId = 9999L))
        )
      ) != null
    )

    // Reject non-positive IDs
    assertTrue(
      LabStockRepository.validateBackupPayload(
        base.copy(inventory = listOf(base.inventory.first().copy(id = 0L)))
      ) != null
    )
  }

  @Test
  fun `media path sanitizer blocks path traversal and integrity report tracks warnings`() {
    assertEquals(
      null,
      com.example.security.SecurityUtils.sanitizeInternalMediaPath(null, "../../etc/passwd"),
    )
    assertEquals(
      null,
      com.example.security.SecurityUtils.sanitizeInternalMediaPath(null, "/sdcard/Download/evil.jpg"),
    )
    assertEquals(
      "/data/user/0/app/files/return_photos/ret_123.jpg",
      com.example.security.SecurityUtils.sanitizeInternalMediaPath(
        null,
        "/data/user/0/app/files/return_photos/ret_123.jpg",
      ),
    )

    val cleanReport = com.example.security.SecurityIntegrityReport()
    assertFalse(cleanReport.hasWarnings)
    val warned =
      com.example.security.SecurityIntegrityReport(
        isDebuggerAttached = true,
        isSignatureTampered = true,
      )
    assertTrue(warned.hasWarnings)
    assertEquals(2, warned.warnings.size)
    assertTrue(HindiStrings.teacherLockTitle.isNotBlank())
    assertTrue(EnglishStrings.teacherLockTitle.isNotBlank())
    assertFalse(com.example.data.preferences.AppSettings().teacherLockEnabled)
  }
}
