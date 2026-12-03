package com.example.utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.models.IssueStatus
import com.example.domain.models.LogEventType
import com.example.ui.theme.AppLanguage
import java.io.OutputStream
import kotlin.math.ceil

object PdfReportGenerator {
  private const val PAGE_WIDTH = 595 // A4 points at 72 DPI
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

  private data class PdfCopy(
    val reportTitleSuffix: String,
    val generatedLabel: String,
    val periodLabel: String,
    val footerSubtitle: String,
    val pageLabel: String,
    val sec1Summary: String,
    val metricTypes: String,
    val metricTotalUnits: String,
    val metricIssued: String,
    val metricLowStock: String,
    val sec2LowStock: String,
    val noLowStockMsg: String,
    val sec3Components: String,
    val colComponent: String,
    val colCategory: String,
    val colTotal: String,
    val colAvail: String,
    val colIssued: String,
    val colStatus: String,
    val noComponentsMsg: String,
    val statusLow: String,
    val statusOk: String,
    val sec4Holdings: String,
    val colStudent: String,
    val colOutIss: String,
    val noHoldingsMsg: String,
    val sec5Returns: String,
    val noReturnsMsg: String,
    val leftWord: String,
    val thresholdWord: String,
    val returnedVerb: String,
  )

  private fun copyFor(language: AppLanguage): PdfCopy =
    if (language == AppLanguage.HINDI) {
      PdfCopy(
        reportTitleSuffix = "लैब इन्वेंटरी रिपोर्ट",
        generatedLabel = "निर्मित:",
        periodLabel = "अवधि:",
        footerSubtitle = "ऑफलाइन लैब इन्वेंटरी रिपोर्ट",
        pageLabel = "पृष्ठ",
        sec1Summary = "1. इन्वेंटरी सारांश",
        metricTypes = "कुल प्रकार",
        metricTotalUnits = "कुल स्टॉक",
        metricIssued = "दिया गया",
        metricLowStock = "कम स्टॉक",
        sec2LowStock = "2. कम स्टॉक चेतावनी",
        noLowStockMsg = "सभी सामान पर्याप्त मात्रा में उपलब्ध हैं।",
        sec3Components = "3. सामान स्टॉक विवरण",
        colComponent = "सामान",
        colCategory = "श्रेणी",
        colTotal = "कुल",
        colAvail = "उपलब्ध",
        colIssued = "दिया",
        colStatus = "स्थिति",
        noComponentsMsg = "अभी कोई सामान दर्ज नहीं है।",
        statusLow = "कम",
        statusOk = "ठीक",
        sec4Holdings = "4. बकाया व विद्यार्थियों को दिया गया सामान",
        colStudent = "विद्यार्थी (रोल नं.)",
        colOutIss = "बाकी / दिया",
        noHoldingsMsg = "अभी किसी विद्यार्थी के पास बकाया सामान नहीं है।",
        sec5Returns = "5. वापसी इतिहास",
        noReturnsMsg = "चुनी गई अवधि में कोई वापसी लेन-देन नहीं है।",
        leftWord = "शेष",
        thresholdWord = "न्यूनतम",
        returnedVerb = "वापस किए",
      )
    } else {
      PdfCopy(
        reportTitleSuffix = "Lab Inventory Report",
        generatedLabel = "Generated:",
        periodLabel = "Period:",
        footerSubtitle = "Offline Lab Inventory Report",
        pageLabel = "Page",
        sec1Summary = "1. Inventory Summary",
        metricTypes = "Component Types",
        metricTotalUnits = "Total Stock Units",
        metricIssued = "Currently Issued",
        metricLowStock = "Low Stock Alerts",
        sec2LowStock = "2. Low-Stock Alerts",
        noLowStockMsg = "All components are above their low-stock threshold.",
        sec3Components = "3. Component Stock Details",
        colComponent = "Component",
        colCategory = "Category",
        colTotal = "Total",
        colAvail = "Avail",
        colIssued = "Issued",
        colStatus = "Status",
        noComponentsMsg = "No components recorded.",
        statusLow = "LOW",
        statusOk = "OK",
        sec4Holdings = "4. Outstanding & Student-Wise Issued Components",
        colStudent = "Student (Roll No.)",
        colOutIss = "Out / Iss",
        noHoldingsMsg = "No components are currently outstanding.",
        sec5Returns = "5. Return History",
        noReturnsMsg = "No return transactions in selected period.",
        leftWord = "left",
        thresholdWord = "Threshold",
        returnedVerb = "returned",
      )
    }

  fun writePdfReport(snapshot: ReportSnapshot, outputStream: OutputStream) {
    val copy = copyFor(snapshot.language)
    val filteredLogs =
      snapshot.logs.filter { log ->
        val afterStart = snapshot.filter.startTimestamp?.let { log.timestamp >= it } ?: true
        val beforeEnd = snapshot.filter.endTimestamp?.let { log.timestamp <= it } ?: true
        afterStart && beforeEnd
      }
    val returnLogs = filteredLogs.filter { it.eventType == LogEventType.RETURN }
    val filteredHoldings =
      snapshot.activeHoldings.filter { holding ->
        val afterStart = snapshot.filter.startTimestamp?.let { holding.issuedAt >= it } ?: true
        val beforeEnd = snapshot.filter.endTimestamp?.let { holding.issuedAt <= it } ?: true
        afterStart && beforeEnd
      }
    val lowStockItems = snapshot.components.filter { it.isLowStock }

    val document = PdfDocument()
    try {
      var pageNumber = 1
      var currentPage: PdfDocument.Page? = null
      var canvas: Canvas? = null
      var y = 0f

      val titlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F172A")
          textSize = 18f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
      val subtitlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#475569")
          textSize = 9.5f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
      val sectionPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#1D4ED8")
          textSize = 12f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
      val headerBgPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#EFF6FF")
          style = Paint.Style.FILL
        }
      val zebraBgPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#F8FAFC")
          style = Paint.Style.FILL
        }
      val cardBorderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#CBD5E1")
          style = Paint.Style.STROKE
          strokeWidth = 0.8f
        }
      val tableHeaderPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#1E293B")
          textSize = 9f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
      val bodyPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#1E293B")
          textSize = 9f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
      val mutedPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#64748B")
          textSize = 8.2f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
      val alertPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#DC2626")
          textSize = 9f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

      fun buildLayout(text: String, paint: TextPaint, widthPx: Float): StaticLayout {
        val safeText = text.ifEmpty { " " }
        val safeWidth = ceil(widthPx.toDouble()).toInt().coerceAtLeast(12)
        return StaticLayout.Builder.obtain(safeText, 0, safeText.length, paint, safeWidth)
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .setLineSpacing(0f, 1.08f)
          .setIncludePad(false)
          .build()
      }

      fun drawLayout(layout: StaticLayout, x: Float, topY: Float) {
        val c = canvas ?: return
        c.save()
        c.translate(x, topY)
        layout.draw(c)
        c.restore()
      }

      fun finishCurrentPage() {
        val page = currentPage ?: return
        val c = canvas ?: return
        c.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, cardBorderPaint)
        val footerLeft = buildLayout("${snapshot.appName} • ${copy.footerSubtitle}", mutedPaint, CONTENT_WIDTH - 90f)
        drawLayout(footerLeft, MARGIN, PAGE_HEIGHT - 27f)
        val pageText = "${copy.pageLabel} $pageNumber"
        val pageWidth = mutedPaint.measureText(pageText)
        c.drawText(pageText, PAGE_WIDTH - MARGIN - pageWidth, PAGE_HEIGHT - 17f, mutedPaint)
        document.finishPage(page)
        currentPage = null
        canvas = null
        pageNumber++
      }

      fun startNewPage() {
        finishCurrentPage()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        currentPage = document.startPage(pageInfo)
        canvas = currentPage!!.canvas
        y = MARGIN + 8f
      }

      fun ensureSpace(neededHeight: Float) {
        if (canvas == null || y + neededHeight > PAGE_HEIGHT - 46f) {
          startNewPage()
        }
      }

      fun drawSectionTitle(title: String) {
        val layout = buildLayout(title, sectionPaint, CONTENT_WIDTH)
        ensureSpace(layout.height + 22f)
        y += 8f
        drawLayout(layout, MARGIN, y)
        y += layout.height + 5f
        canvas!!.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, cardBorderPaint)
        y += 10f
      }

      // Page 1 Header Banner
      startNewPage()
      val headerTitleLayout = buildLayout("${snapshot.appName} — ${copy.reportTitleSuffix}", titlePaint, CONTENT_WIDTH - 28f)
      val metaLine = "${copy.generatedLabel} ${DateTimeUtils.formatDateTime(snapshot.generatedAt)}   •   ${copy.periodLabel} ${snapshot.filter.label}"
      val headerMetaLayout = buildLayout(metaLine, subtitlePaint, CONTENT_WIDTH - 28f)
      val bannerHeight = (headerTitleLayout.height + headerMetaLayout.height + 26f).coerceAtLeast(56f)

      val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bannerHeight)
      canvas!!.drawRoundRect(bannerRect, 12f, 12f, headerBgPaint)
      canvas!!.drawRoundRect(bannerRect, 12f, 12f, cardBorderPaint)
      drawLayout(headerTitleLayout, MARGIN + 14f, y + 10f)
      drawLayout(headerMetaLayout, MARGIN + 14f, y + 14f + headerTitleLayout.height)
      y += bannerHeight + 12f

      // Section 1: Summary Metrics Row
      drawSectionTitle(copy.sec1Summary)
      ensureSpace(58f)
      val boxWidth = (CONTENT_WIDTH - 24f) / 4f
      val metrics =
        listOf(
          copy.metricTypes to snapshot.summary.totalComponentTypes.toString(),
          copy.metricTotalUnits to snapshot.summary.totalStockUnits.toString(),
          copy.metricIssued to snapshot.summary.currentlyIssuedUnits.toString(),
          copy.metricLowStock to snapshot.summary.lowStockCount.toString(),
        )
      metrics.forEachIndexed { idx, (label, value) ->
        val left = MARGIN + idx * (boxWidth + 8f)
        val rect = RectF(left, y, left + boxWidth, y + 48f)
        canvas!!.drawRoundRect(rect, 8f, 8f, headerBgPaint)
        canvas!!.drawRoundRect(rect, 8f, 8f, cardBorderPaint)
        canvas!!.drawText(value, left + 10f, y + 23f, titlePaint)
        val lblLayout = buildLayout(label, mutedPaint, boxWidth - 16f)
        drawLayout(lblLayout, left + 10f, y + 30f)
      }
      y += 60f

      // Section 2: Low-Stock Alerts
      drawSectionTitle("${copy.sec2LowStock} (${lowStockItems.size})")
      if (lowStockItems.isEmpty()) {
        val emptyLayout = buildLayout(copy.noLowStockMsg, bodyPaint, CONTENT_WIDTH)
        ensureSpace(emptyLayout.height + 10f)
        drawLayout(emptyLayout, MARGIN, y)
        y += emptyLayout.height + 10f
      } else {
        lowStockItems.forEach { item ->
          val alertLine =
            "• ${item.componentName} (${item.category}) — ${item.availableQuantity} ${item.unit} ${copy.leftWord} (${copy.thresholdWord}: ${item.lowStockThreshold})"
          val layout = buildLayout(alertLine, alertPaint, CONTENT_WIDTH - 8f)
          ensureSpace(layout.height + 8f)
          drawLayout(layout, MARGIN + 4f, y)
          y += layout.height + 6f
        }
        y += 4f
      }

      // Section 3: Component Stock Details
      drawSectionTitle("${copy.sec3Components} (${snapshot.components.size})")
      fun drawComponentHeader() {
        ensureSpace(22f)
        canvas!!.drawText(copy.colComponent, MARGIN + 4f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colCategory, MARGIN + 185f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colTotal, MARGIN + 305f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colAvail, MARGIN + 355f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colIssued, MARGIN + 410f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colStatus, MARGIN + 465f, y + 10f, tableHeaderPaint)
        y += 18f
      }
      drawComponentHeader()
      if (snapshot.components.isEmpty()) {
        val emptyLayout = buildLayout(copy.noComponentsMsg, bodyPaint, CONTENT_WIDTH)
        ensureSpace(emptyLayout.height + 10f)
        drawLayout(emptyLayout, MARGIN, y)
        y += emptyLayout.height + 10f
      } else {
        snapshot.components.forEachIndexed { index, c ->
          val nameLayout = buildLayout(c.componentName, bodyPaint, 174f)
          val catLayout = buildLayout(c.category, bodyPaint, 112f)
          val rowH = maxOf(nameLayout.height, catLayout.height, 14) + 8f
          if (y + rowH > PAGE_HEIGHT - 46f) {
            startNewPage()
            drawComponentHeader()
          }
          if (index % 2 == 1) {
            canvas!!.drawRect(MARGIN, y - 2f, PAGE_WIDTH - MARGIN, y + rowH - 2f, zebraBgPaint)
          }
          drawLayout(nameLayout, MARGIN + 4f, y + 2f)
          drawLayout(catLayout, MARGIN + 185f, y + 2f)
          canvas!!.drawText("${c.totalQuantity}", MARGIN + 305f, y + 11f, bodyPaint)
          canvas!!.drawText("${c.availableQuantity}", MARGIN + 355f, y + 11f, bodyPaint)
          canvas!!.drawText("${c.issuedQuantity}", MARGIN + 410f, y + 11f, bodyPaint)
          canvas!!.drawText(
            if (c.isLowStock) copy.statusLow else copy.statusOk,
            MARGIN + 465f,
            y + 11f,
            if (c.isLowStock) alertPaint else bodyPaint,
          )
          y += rowH
        }
      }

      // Section 4: Outstanding / Student-Wise Issue Details
      drawSectionTitle("${copy.sec4Holdings} (${filteredHoldings.size})")
      fun drawHoldingHeader() {
        ensureSpace(22f)
        canvas!!.drawText(copy.colStudent, MARGIN + 4f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colComponent, MARGIN + 185f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colOutIss, MARGIN + 350f, y + 10f, tableHeaderPaint)
        canvas!!.drawText(copy.colStatus, MARGIN + 420f, y + 10f, tableHeaderPaint)
        y += 18f
      }
      drawHoldingHeader()
      if (filteredHoldings.isEmpty()) {
        val emptyLayout = buildLayout(copy.noHoldingsMsg, bodyPaint, CONTENT_WIDTH)
        ensureSpace(emptyLayout.height + 10f)
        drawLayout(emptyLayout, MARGIN, y)
        y += emptyLayout.height + 10f
      } else {
        filteredHoldings.forEachIndexed { index, h ->
          val studLayout = buildLayout("${h.studentName} (${h.rollNumber})", bodyPaint, 174f)
          val compLayout = buildLayout(h.componentName, bodyPaint, 156f)
          val statusText =
            if (snapshot.language == AppLanguage.HINDI) {
              when (h.status) {
                IssueStatus.ISSUED -> "दिया गया"
                IssueStatus.PARTIALLY_RETURNED -> "आंशिक वापस"
                IssueStatus.RETURNED -> "वापस मिला"
              }
            } else {
              h.status.label
            }
          val statusLayout = buildLayout(statusText, bodyPaint, CONTENT_WIDTH - 420f)
          val rowH = maxOf(studLayout.height, compLayout.height, statusLayout.height, 14) + 8f
          if (y + rowH > PAGE_HEIGHT - 46f) {
            startNewPage()
            drawHoldingHeader()
          }
          if (index % 2 == 1) {
            canvas!!.drawRect(MARGIN, y - 2f, PAGE_WIDTH - MARGIN, y + rowH - 2f, zebraBgPaint)
          }
          drawLayout(studLayout, MARGIN + 4f, y + 2f)
          drawLayout(compLayout, MARGIN + 185f, y + 2f)
          canvas!!.drawText("${h.outstandingQuantity} / ${h.issuedQuantity}", MARGIN + 350f, y + 11f, bodyPaint)
          drawLayout(statusLayout, MARGIN + 420f, y + 2f)
          y += rowH
        }
      }

      // Section 5: Return History
      drawSectionTitle("${copy.sec5Returns} (${returnLogs.size})")
      if (returnLogs.isEmpty()) {
        val emptyLayout = buildLayout(copy.noReturnsMsg, bodyPaint, CONTENT_WIDTH)
        ensureSpace(emptyLayout.height + 10f)
        drawLayout(emptyLayout, MARGIN, y)
        y += emptyLayout.height + 10f
      } else {
        returnLogs.take(200).forEach { log ->
          val studentLabel = log.studentName?.let { "$it (${log.rollNumber ?: "-"})" } ?: "Lab"
          val dateStr = DateTimeUtils.formatTransactionDateTime(log.timestamp, log.zoneId, log.offsetSeconds)
          val line =
            "• $dateStr — $studentLabel ${copy.returnedVerb} ${log.quantity} ${log.unit} (${log.componentName})"
          val layout = buildLayout(line, bodyPaint, CONTENT_WIDTH - 4f)
          ensureSpace(layout.height + 7f)
          drawLayout(layout, MARGIN + 2f, y)
          y += layout.height + 6f
        }
      }

      finishCurrentPage()
      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      runCatching { document.close() }
    }
  }
}
