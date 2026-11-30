package com.example.utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.models.LogEventType
import java.io.OutputStream

object PdfReportGenerator {
  private const val PAGE_WIDTH = 595 // A4 points at 72 DPI
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

  fun writePdfReport(snapshot: ReportSnapshot, outputStream: OutputStream) {
    val filteredLogs =
      snapshot.logs.filter { log ->
        val afterStart = snapshot.filter.startTimestamp?.let { log.timestamp >= it } ?: true
        val beforeEnd = snapshot.filter.endTimestamp?.let { log.timestamp <= it } ?: true
        afterStart && beforeEnd
      }
    val returnLogs = filteredLogs.filter { it.eventType == LogEventType.RETURN }
    val lowStockItems = snapshot.components.filter { it.isLowStock }

    val document = PdfDocument()
    var pageNumber = 1
    var currentPage: PdfDocument.Page? = null
    var canvas: Canvas? = null
    var y = 0f

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val subtitlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#475569")
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val sectionPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1D4ED8")
        textSize = 12.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val headerBgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EFF6FF")
        style = Paint.Style.FILL
      }
    val cardBorderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
      }
    val tableHeaderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val bodyPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val mutedPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val alertPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DC2626")
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

    fun finishCurrentPage() {
      val page = currentPage ?: return
      val c = canvas ?: return
      // Footer line & page number
      c.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, cardBorderPaint)
      c.drawText(
        "${snapshot.appName} • Offline Lab Inventory Report",
        MARGIN,
        PAGE_HEIGHT - 20f,
        mutedPaint,
      )
      val pageText = "Page $pageNumber"
      val textWidth = mutedPaint.measureText(pageText)
      c.drawText(pageText, PAGE_WIDTH - MARGIN - textWidth, PAGE_HEIGHT - 20f, mutedPaint)
      document.finishPage(page)
      pageNumber++
    }

    fun startNewPage() {
      finishCurrentPage()
      val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
      currentPage = document.startPage(pageInfo)
      canvas = currentPage!!.canvas
      y = MARGIN + 12f
    }

    fun ensureSpace(neededHeight: Float) {
      if (canvas == null || y + neededHeight > PAGE_HEIGHT - 48f) {
        startNewPage()
      }
    }

    fun drawSectionTitle(title: String) {
      ensureSpace(32f)
      y += 8f
      canvas!!.drawText(title, MARGIN, y, sectionPaint)
      y += 6f
      canvas!!.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, cardBorderPaint)
      y += 14f
    }

    fun truncate(text: String, maxChars: Int): String =
      if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"

    // Page 1 Header Banner
    startNewPage()
    val bannerRect = RectF(MARGIN, y - 6f, PAGE_WIDTH - MARGIN, y + 54f)
    canvas!!.drawRoundRect(bannerRect, 12f, 12f, headerBgPaint)
    canvas!!.drawRoundRect(bannerRect, 12f, 12f, cardBorderPaint)
    canvas!!.drawText("${snapshot.appName} — Lab Inventory Report", MARGIN + 14f, y + 20f, titlePaint)
    canvas!!.drawText(
      "Generated: ${DateTimeUtils.formatDateTime(snapshot.generatedAt)}   •   Period: ${snapshot.filter.label}",
      MARGIN + 14f,
      y + 40f,
      subtitlePaint,
    )
    y += 72f

    // Section 1: Summary Metrics Row
    drawSectionTitle("1. Inventory Summary")
    ensureSpace(56f)
    val boxWidth = (CONTENT_WIDTH - 24f) / 4f
    val metrics =
      listOf(
        "Component Types" to snapshot.summary.totalComponentTypes.toString(),
        "Total Stock Units" to snapshot.summary.totalStockUnits.toString(),
        "Currently Issued" to snapshot.summary.currentlyIssuedUnits.toString(),
        "Low Stock Alerts" to snapshot.summary.lowStockCount.toString(),
      )
    metrics.forEachIndexed { idx, (label, value) ->
      val left = MARGIN + idx * (boxWidth + 8f)
      val rect = RectF(left, y, left + boxWidth, y + 46f)
      canvas!!.drawRoundRect(rect, 8f, 8f, headerBgPaint)
      canvas!!.drawRoundRect(rect, 8f, 8f, cardBorderPaint)
      canvas!!.drawText(value, left + 10f, y + 22f, titlePaint)
      canvas!!.drawText(label, left + 10f, y + 37f, mutedPaint)
    }
    y += 62f

    // Section 2: Low-Stock Alerts
    drawSectionTitle("2. Low-Stock Alerts (${lowStockItems.size})")
    if (lowStockItems.isEmpty()) {
      ensureSpace(20f)
      canvas!!.drawText("All components are above their low-stock threshold.", MARGIN, y, bodyPaint)
      y += 20f
    } else {
      lowStockItems.forEach { item ->
        ensureSpace(18f)
        canvas!!.drawText(
          "• ${truncate(item.componentName, 36)} (${item.category}) — ${item.availableQuantity} ${item.unit} left (Threshold: ${item.lowStockThreshold})",
          MARGIN + 4f,
          y,
          alertPaint,
        )
        y += 16f
      }
      y += 4f
    }

    // Section 3: Component Stock Details
    drawSectionTitle("3. Component Stock Details (${snapshot.components.size})")
    ensureSpace(24f)
    canvas!!.drawText("Component", MARGIN, y, tableHeaderPaint)
    canvas!!.drawText("Category", MARGIN + 185f, y, tableHeaderPaint)
    canvas!!.drawText("Total", MARGIN + 310f, y, tableHeaderPaint)
    canvas!!.drawText("Avail", MARGIN + 360f, y, tableHeaderPaint)
    canvas!!.drawText("Issued", MARGIN + 410f, y, tableHeaderPaint)
    canvas!!.drawText("Status", MARGIN + 465f, y, tableHeaderPaint)
    y += 14f
    if (snapshot.components.isEmpty()) {
      canvas!!.drawText("No components recorded.", MARGIN, y, bodyPaint)
      y += 18f
    } else {
      snapshot.components.forEach { c ->
        ensureSpace(18f)
        canvas!!.drawText(truncate(c.componentName, 28), MARGIN, y, bodyPaint)
        canvas!!.drawText(truncate(c.category, 18), MARGIN + 185f, y, bodyPaint)
        canvas!!.drawText("${c.totalQuantity}", MARGIN + 310f, y, bodyPaint)
        canvas!!.drawText("${c.availableQuantity}", MARGIN + 360f, y, bodyPaint)
        canvas!!.drawText("${c.issuedQuantity}", MARGIN + 410f, y, bodyPaint)
        canvas!!.drawText(
          if (c.isLowStock) "LOW" else "OK",
          MARGIN + 465f,
          y,
          if (c.isLowStock) alertPaint else bodyPaint,
        )
        y += 15f
      }
    }

    // Section 4: Outstanding / Student-Wise Issue Details
    drawSectionTitle("4. Outstanding & Student-Wise Issued Components (${snapshot.activeHoldings.size})")
    ensureSpace(24f)
    canvas!!.drawText("Student (Roll No.)", MARGIN, y, tableHeaderPaint)
    canvas!!.drawText("Component", MARGIN + 185f, y, tableHeaderPaint)
    canvas!!.drawText("Out / Iss", MARGIN + 345f, y, tableHeaderPaint)
    canvas!!.drawText("Status", MARGIN + 415f, y, tableHeaderPaint)
    y += 14f
    if (snapshot.activeHoldings.isEmpty()) {
      canvas!!.drawText("No components are currently outstanding.", MARGIN, y, bodyPaint)
      y += 18f
    } else {
      snapshot.activeHoldings.forEach { h ->
        ensureSpace(18f)
        canvas!!.drawText(truncate("${h.studentName} (${h.rollNumber})", 30), MARGIN, y, bodyPaint)
        canvas!!.drawText(truncate(h.componentName, 25), MARGIN + 185f, y, bodyPaint)
        canvas!!.drawText("${h.outstandingQuantity} / ${h.issuedQuantity}", MARGIN + 345f, y, bodyPaint)
        canvas!!.drawText(h.status.label, MARGIN + 415f, y, bodyPaint)
        y += 15f
      }
    }

    // Section 5: Return History
    drawSectionTitle("5. Return History (${returnLogs.size})")
    if (returnLogs.isEmpty()) {
      ensureSpace(20f)
      canvas!!.drawText("No return transactions in selected period.", MARGIN, y, bodyPaint)
      y += 18f
    } else {
      returnLogs.take(150).forEach { log ->
        ensureSpace(18f)
        val studentLabel = log.studentName?.let { "$it (${log.rollNumber ?: "-"})" } ?: "Lab"
        canvas!!.drawText(
          "${DateTimeUtils.formatTransactionDateTime(log.timestamp, log.zoneId, log.offsetSeconds)} — ${truncate(studentLabel, 24)} returned ${log.quantity} ${log.unit} of ${truncate(log.componentName, 22)}",
          MARGIN,
          y,
          bodyPaint,
        )
        y += 15f
      }
    }

    finishCurrentPage()
    document.writeTo(outputStream)
    document.close()
  }
}
