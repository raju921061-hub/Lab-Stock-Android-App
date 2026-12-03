package com.example.utils

import com.example.data.entities.InventoryEntity
import com.example.data.entities.StudentEntity
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.DashboardSummary
import com.example.domain.models.ExportFilter
import com.example.domain.models.IssuedHolding
import com.example.domain.models.LogEventType
import com.example.ui.theme.AppLanguage
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportSnapshot(
  val appName: String,
  val generatedAt: Long,
  val filter: ExportFilter,
  val summary: DashboardSummary,
  val components: List<InventoryEntity>,
  val students: List<StudentEntity>,
  val logs: List<ActivityLogItem>,
  val activeHoldings: List<IssuedHolding>,
  val language: AppLanguage = AppLanguage.ENGLISH,
)

object OoxmlXlsxWriter {
  private sealed interface CellValue {
    data class Text(val value: String, val styleIndex: Int = 3) : CellValue

    data class Number(val value: Double, val styleIndex: Int = 3) : CellValue
  }

  private data class WorksheetSpec(
    val name: String,
    val rows: List<List<CellValue>>,
  )

  fun writeWorkbook(snapshot: ReportSnapshot, outputStream: OutputStream) {
    val filteredLogs =
      snapshot.logs.filter { log ->
        val afterStart = snapshot.filter.startTimestamp?.let { log.timestamp >= it } ?: true
        val beforeEnd = snapshot.filter.endTimestamp?.let { log.timestamp <= it } ?: true
        afterStart && beforeEnd
      }
    val issueLogs = filteredLogs.filter { it.eventType == LogEventType.ISSUE }
    val returnLogs = filteredLogs.filter { it.eventType == LogEventType.RETURN }
    val filteredHoldings =
      snapshot.activeHoldings.filter { holding ->
        val afterStart = snapshot.filter.startTimestamp?.let { holding.issuedAt >= it } ?: true
        val beforeEnd = snapshot.filter.endTimestamp?.let { holding.issuedAt <= it } ?: true
        afterStart && beforeEnd
      }

    val sheets =
      listOf(
        buildInventorySummarySheet(snapshot, issueLogs.size, returnLogs.size),
        buildComponentDetailsSheet(snapshot.components),
        buildStudentDetailsSheet(snapshot.students, snapshot.activeHoldings),
        buildIssueHistorySheet(issueLogs),
        buildReturnHistorySheet(returnLogs),
        buildCurrentlyIssuedSheet(filteredHoldings),
      )

    val sharedStrings = mutableListOf<String>()
    val sharedStringIndex = HashMap<String, Int>()

    fun intern(text: String): Int {
      val sanitized = sanitizeXmlText(text)
      return sharedStringIndex.getOrPut(sanitized) {
        val idx = sharedStrings.size
        sharedStrings.add(sanitized)
        idx
      }
    }

    // Pre-intern all text cells so sharedStrings.xml is complete before writing
    val sheetXmlPayloads =
      sheets.map { sheet ->
        buildWorksheetXml(sheet, ::intern)
      }

    ZipOutputStream(
      object : java.io.FilterOutputStream(outputStream) {
        override fun write(b: ByteArray, off: Int, len: Int) {
          out.write(b, off, len)
        }

        override fun close() {
          flush()
        }
      }
    ).use { zip ->
      writeEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
      writeEntry(zip, "_rels/.rels", ROOT_RELS_XML)
      writeEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
      writeEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
      writeEntry(zip, "xl/styles.xml", STYLES_XML)
      writeEntry(zip, "xl/sharedStrings.xml", buildSharedStringsXml(sharedStrings))
      sheetXmlPayloads.forEachIndexed { index, xml ->
        writeEntry(zip, "xl/worksheets/sheet${index + 1}.xml", xml)
      }
    }
    outputStream.flush()
  }

  private fun buildInventorySummarySheet(
    snapshot: ReportSnapshot,
    issueCount: Int,
    returnCount: Int,
  ): WorksheetSpec {
    val rows = mutableListOf<List<CellValue>>()
    rows.add(listOf(CellValue.Text("${snapshot.appName} — Inventory Summary Report", styleIndex = 1)))
    rows.add(
      listOf(
        CellValue.Text("Generated On", styleIndex = 4),
        CellValue.Text(DateTimeUtils.formatDateTime(snapshot.generatedAt), styleIndex = 3),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Report Period", styleIndex = 4),
        CellValue.Text(snapshot.filter.label, styleIndex = 3),
      )
    )
    rows.add(emptyList())
    rows.add(
      listOf(
        CellValue.Text("Metric", styleIndex = 2),
        CellValue.Text("Value", styleIndex = 2),
        CellValue.Text("Notes", styleIndex = 2),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Total Component Types", styleIndex = 3),
        CellValue.Number(snapshot.summary.totalComponentTypes.toDouble()),
        CellValue.Text("Distinct electronic items in catalog"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Total Stock Units", styleIndex = 3),
        CellValue.Number(snapshot.summary.totalStockUnits.toDouble()),
        CellValue.Text("Combined units owned by lab"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Available Stock Units", styleIndex = 3),
        CellValue.Number(snapshot.components.sumOf { it.availableQuantity }.toDouble()),
        CellValue.Text("Ready for immediate student issue"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Currently Issued Units", styleIndex = 3),
        CellValue.Number(snapshot.summary.currentlyIssuedUnits.toDouble()),
        CellValue.Text("Held by ${snapshot.activeHoldings.map { it.studentId }.distinct().size} student(s)"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Low Stock Component Types", styleIndex = 3),
        CellValue.Number(snapshot.summary.lowStockCount.toDouble()),
        CellValue.Text("At or below per-component threshold"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Registered Students", styleIndex = 3),
        CellValue.Number(snapshot.students.size.toDouble()),
        CellValue.Text("Active student profiles"),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Issue Transactions (Period)", styleIndex = 3),
        CellValue.Number(issueCount.toDouble()),
        CellValue.Text(snapshot.filter.label),
      )
    )
    rows.add(
      listOf(
        CellValue.Text("Return Transactions (Period)", styleIndex = 3),
        CellValue.Number(returnCount.toDouble()),
        CellValue.Text(snapshot.filter.label),
      )
    )

    val lowStockItems = snapshot.components.filter { it.isLowStock }
    if (lowStockItems.isNotEmpty()) {
      rows.add(emptyList())
      rows.add(listOf(CellValue.Text("Low-Stock Alerts", styleIndex = 1)))
      rows.add(
        listOf(
          CellValue.Text("Component", styleIndex = 2),
          CellValue.Text("Available", styleIndex = 2),
          CellValue.Text("Threshold", styleIndex = 2),
        )
      )
      lowStockItems.forEach { item ->
        rows.add(
          listOf(
            CellValue.Text(item.componentName),
            CellValue.Number(item.availableQuantity.toDouble()),
            CellValue.Number(item.lowStockThreshold.toDouble()),
          )
        )
      }
    }
    return WorksheetSpec("Inventory Summary", rows)
  }

  private fun buildComponentDetailsSheet(components: List<InventoryEntity>): WorksheetSpec {
    val rows = mutableListOf<List<CellValue>>()
    rows.add(
      listOf(
        CellValue.Text("ID", styleIndex = 2),
        CellValue.Text("Component Name", styleIndex = 2),
        CellValue.Text("Category", styleIndex = 2),
        CellValue.Text("Total Qty", styleIndex = 2),
        CellValue.Text("Available Qty", styleIndex = 2),
        CellValue.Text("Issued Qty", styleIndex = 2),
        CellValue.Text("Unit", styleIndex = 2),
        CellValue.Text("Low-Stock Threshold", styleIndex = 2),
        CellValue.Text("Status", styleIndex = 2),
        CellValue.Text("Date Added", styleIndex = 2),
        CellValue.Text("Description", styleIndex = 2),
      )
    )
    components.forEach { c ->
      rows.add(
        listOf(
          CellValue.Number(c.id.toDouble()),
          CellValue.Text(c.componentName),
          CellValue.Text(c.category),
          CellValue.Number(c.totalQuantity.toDouble()),
          CellValue.Number(c.availableQuantity.toDouble()),
          CellValue.Number(c.issuedQuantity.toDouble()),
          CellValue.Text(c.unit),
          CellValue.Number(c.lowStockThreshold.toDouble()),
          CellValue.Text(if (c.isLowStock) "LOW STOCK" else "Healthy"),
          CellValue.Text(DateTimeUtils.formatDate(c.createdAt)),
          CellValue.Text(c.description),
        )
      )
    }
    return WorksheetSpec("Component Details", rows)
  }

  private fun buildStudentDetailsSheet(
    students: List<StudentEntity>,
    activeHoldings: List<IssuedHolding>,
  ): WorksheetSpec {
    val holdingsByStudent = activeHoldings.groupBy { it.studentId }
    val rows = mutableListOf<List<CellValue>>()
    rows.add(
      listOf(
        CellValue.Text("ID", styleIndex = 2),
        CellValue.Text("Student Name", styleIndex = 2),
        CellValue.Text("Roll Number", styleIndex = 2),
        CellValue.Text("Trade", styleIndex = 2),
        CellValue.Text("Branch", styleIndex = 2),
        CellValue.Text("Batch", styleIndex = 2),
        CellValue.Text("Currently Held Units", styleIndex = 2),
        CellValue.Text("Currently Held Items", styleIndex = 2),
        CellValue.Text("Registered On", styleIndex = 2),
      )
    )
    students.forEach { s ->
      val holdings = holdingsByStudent[s.id].orEmpty()
      val summary =
        if (holdings.isEmpty()) "None"
        else holdings.joinToString("; ") { "${it.componentName} (${it.outstandingQuantity})" }
      rows.add(
        listOf(
          CellValue.Number(s.id.toDouble()),
          CellValue.Text(s.studentName),
          CellValue.Text(s.rollNumber),
          CellValue.Text(s.trade),
          CellValue.Text(s.branch),
          CellValue.Text(s.batch.ifBlank { "-" }),
          CellValue.Number(holdings.sumOf { it.outstandingQuantity }.toDouble()),
          CellValue.Text(summary),
          CellValue.Text(DateTimeUtils.formatDate(s.createdAt)),
        )
      )
    }
    return WorksheetSpec("Student Details", rows)
  }

  private fun buildIssueHistorySheet(issueLogs: List<ActivityLogItem>): WorksheetSpec {
    val rows = mutableListOf<List<CellValue>>()
    rows.add(
      listOf(
        CellValue.Text("Log ID", styleIndex = 2),
        CellValue.Text("Date & Time", styleIndex = 2),
        CellValue.Text("Student Name", styleIndex = 2),
        CellValue.Text("Roll No.", styleIndex = 2),
        CellValue.Text("Component", styleIndex = 2),
        CellValue.Text("Category", styleIndex = 2),
        CellValue.Text("Quantity Issued", styleIndex = 2),
        CellValue.Text("Unit", styleIndex = 2),
        CellValue.Text("Notes", styleIndex = 2),
      )
    )
    issueLogs.forEach { log ->
      rows.add(
        listOf(
          CellValue.Number(log.id.toDouble()),
          CellValue.Text(
            DateTimeUtils.formatTransactionDateTime(log.timestamp, log.zoneId, log.offsetSeconds)
          ),
          CellValue.Text(log.studentName ?: "-"),
          CellValue.Text(log.rollNumber ?: "-"),
          CellValue.Text(log.componentName),
          CellValue.Text(log.category),
          CellValue.Number(log.quantity.toDouble()),
          CellValue.Text(log.unit),
          CellValue.Text(log.notes),
        )
      )
    }
    return WorksheetSpec("Issue History", rows)
  }

  private fun buildReturnHistorySheet(returnLogs: List<ActivityLogItem>): WorksheetSpec {
    val rows = mutableListOf<List<CellValue>>()
    rows.add(
      listOf(
        CellValue.Text("Log ID", styleIndex = 2),
        CellValue.Text("Date & Time", styleIndex = 2),
        CellValue.Text("Student Name", styleIndex = 2),
        CellValue.Text("Roll No.", styleIndex = 2),
        CellValue.Text("Component", styleIndex = 2),
        CellValue.Text("Quantity Returned", styleIndex = 2),
        CellValue.Text("Unit", styleIndex = 2),
        CellValue.Text("Original Issue ID", styleIndex = 2),
        CellValue.Text("Notes", styleIndex = 2),
      )
    )
    returnLogs.forEach { log ->
      rows.add(
        listOf(
          CellValue.Number(log.id.toDouble()),
          CellValue.Text(
            DateTimeUtils.formatTransactionDateTime(log.timestamp, log.zoneId, log.offsetSeconds)
          ),
          CellValue.Text(log.studentName ?: "-"),
          CellValue.Text(log.rollNumber ?: "-"),
          CellValue.Text(log.componentName),
          CellValue.Number(log.quantity.toDouble()),
          CellValue.Text(log.unit),
          CellValue.Text(log.relatedIssueLogId?.toString() ?: "-"),
          CellValue.Text(log.notes),
        )
      )
    }
    return WorksheetSpec("Return History", rows)
  }

  private fun buildCurrentlyIssuedSheet(holdings: List<IssuedHolding>): WorksheetSpec {
    val rows = mutableListOf<List<CellValue>>()
    rows.add(
      listOf(
        CellValue.Text("Issue ID", styleIndex = 2),
        CellValue.Text("Student Name", styleIndex = 2),
        CellValue.Text("Roll No.", styleIndex = 2),
        CellValue.Text("Trade", styleIndex = 2),
        CellValue.Text("Component", styleIndex = 2),
        CellValue.Text("Issued Qty", styleIndex = 2),
        CellValue.Text("Returned Qty", styleIndex = 2),
        CellValue.Text("Outstanding Qty", styleIndex = 2),
        CellValue.Text("Status", styleIndex = 2),
        CellValue.Text("Issued On", styleIndex = 2),
      )
    )
    holdings.forEach { h ->
      rows.add(
        listOf(
          CellValue.Number(h.issueLogId.toDouble()),
          CellValue.Text(h.studentName),
          CellValue.Text(h.rollNumber),
          CellValue.Text(h.trade),
          CellValue.Text(h.componentName),
          CellValue.Number(h.issuedQuantity.toDouble()),
          CellValue.Number(h.returnedQuantity.toDouble()),
          CellValue.Number(h.outstandingQuantity.toDouble()),
          CellValue.Text(h.status.label),
          CellValue.Text(
            DateTimeUtils.formatTransactionDateTime(h.issuedAt, h.zoneId, h.offsetSeconds)
          ),
        )
      )
    }
    return WorksheetSpec("Currently Issued Components", rows)
  }

  private fun buildWorksheetXml(sheet: WorksheetSpec, intern: (String) -> Int): String {
    val maxCols = sheet.rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val colWidths = IntArray(maxCols) { 12 }
    sheet.rows.forEach { row ->
      row.forEachIndexed { colIndex, cell ->
        val len =
          when (cell) {
            is CellValue.Text -> cell.value.length + 3
            is CellValue.Number -> formatNumber(cell.value).length + 3
          }
        colWidths[colIndex] = maxOf(colWidths[colIndex], len.coerceAtMost(44))
      }
    }

    val sb = StringBuilder(4096)
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append(
      """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">"""
    )
    sb.append("<cols>")
    for (i in 0 until maxCols) {
      sb.append("""<col min="${i + 1}" max="${i + 1}" width="${colWidths[i]}" customWidth="1"/>""")
    }
    sb.append("</cols>")
    sb.append("<sheetData>")

    sheet.rows.forEachIndexed { rowIdx, row ->
      val rowNum = rowIdx + 1
      if (row.isEmpty()) {
        sb.append("""<row r="$rowNum"/>""")
      } else {
        sb.append("""<row r="$rowNum">""")
        row.forEachIndexed { colIdx, cell ->
          val ref = "${columnLetter(colIdx)}$rowNum"
          when (cell) {
            is CellValue.Text -> {
              val strIdx = intern(cell.value)
              sb.append("""<c r="$ref" t="s" s="${cell.styleIndex}"><v>$strIdx</v></c>""")
            }
            is CellValue.Number -> {
              sb.append(
                """<c r="$ref" t="n" s="${cell.styleIndex}"><v>${formatNumber(cell.value)}</v></c>"""
              )
            }
          }
        }
        sb.append("</row>")
      }
    }

    sb.append("</sheetData></worksheet>")
    return sb.toString()
  }

  private fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
  }

  private fun columnLetter(indexZeroBased: Int): String {
    var index = indexZeroBased
    val sb = StringBuilder()
    while (index >= 0) {
      sb.append(('A' + (index % 26)))
      index = (index / 26) - 1
    }
    return sb.reverse().toString()
  }

  private fun buildContentTypesXml(sheetCount: Int): String {
    val overrides =
      (1..sheetCount).joinToString("") { idx ->
        """<Override PartName="/xl/worksheets/sheet$idx.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
      }
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
  $overrides
</Types>"""
  }

  private fun buildWorkbookXml(sheets: List<WorksheetSpec>): String {
    val sheetsXml =
      sheets
        .mapIndexed { idx, spec ->
          val safeName = escapeXml(spec.name.take(31))
          """<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }
        .joinToString("")
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>$sheetsXml</sheets>
</workbook>"""
  }

  private fun buildWorkbookRelsXml(sheetCount: Int): String {
    val sheetRels =
      (1..sheetCount).joinToString("") { idx ->
        """<Relationship Id="rId$idx" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$idx.xml"/>"""
      }
    val stylesId = sheetCount + 1
    val stringsId = sheetCount + 2
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $sheetRels
  <Relationship Id="rId$stylesId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId$stringsId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>"""
  }

  private fun buildSharedStringsXml(strings: List<String>): String {
    val sb = StringBuilder(strings.size * 32 + 256)
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append(
      """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${strings.size}" uniqueCount="${strings.size}">"""
    )
    strings.forEach { s -> sb.append("<si><t xml:space=\"preserve\">${escapeXml(s)}</t></si>") }
    sb.append("</sst>")
    return sb.toString()
  }

  private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
    zip.putNextEntry(ZipEntry(name))
    zip.write(content.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
  }

  private fun sanitizeXmlText(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      val code = ch.code
      if (code == 0x9 || code == 0xA || code == 0xD || code in 0x20..0xD7FF || code in 0xE000..0xFFFD) {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun escapeXml(input: String): String =
    input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&apos;")

  private const val ROOT_RELS_XML =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private const val STYLES_XML =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEFF6FF"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
