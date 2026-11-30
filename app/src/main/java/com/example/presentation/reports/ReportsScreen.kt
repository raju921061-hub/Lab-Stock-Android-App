package com.example.presentation.reports

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.preferences.AppSettings
import com.example.domain.models.ExportFilter
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MintSuccess
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState
import java.io.File
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportsScreen(
  settings: AppSettings,
  hazeState: HazeState,
  onBack: () -> Unit,
  onExportXlsxUri: (Uri, ExportFilter) -> Unit,
  onExportPdfUri: (Uri, ExportFilter) -> Unit,
  onCreateTempExportFile: suspend (ExportFilter, Boolean) -> Result<File>,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
          }
          Column {
            Text(
              text = strings.reportsSectionTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = InkPrimary,
            )
            Text(
              text = strings.reportsSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
            )
          }
        }
      }

      item {
        ReportsExportSectionCard(
          appName = settings.appName,
          hazeState = hazeState,
          onExportXlsxUri = onExportXlsxUri,
          onExportPdfUri = onExportPdfUri,
          onCreateTempExportFile = onCreateTempExportFile,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsExportSectionCard(
  appName: String,
  hazeState: HazeState,
  onExportXlsxUri: (Uri, ExportFilter) -> Unit,
  onExportPdfUri: (Uri, ExportFilter) -> Unit,
  onCreateTempExportFile: suspend (ExportFilter, Boolean) -> Result<File>,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalStrings.current
  val scope = rememberCoroutineScope()

  val nowMonth = remember { YearMonth.now() }
  val thisMonthRange = remember(nowMonth) {
    DateTimeUtils.monthRange(nowMonth.year, nowMonth.monthValue - 1)
  }
  val prevMonth = remember(nowMonth) { nowMonth.minusMonths(1) }
  val lastMonthRange = remember(prevMonth) {
    DateTimeUtils.monthRange(prevMonth.year, prevMonth.monthValue - 1)
  }

  var activeFilter by remember { mutableStateOf(ExportFilter("All Time", null, null)) }
  var showDateRangeDialog by remember { mutableStateOf(false) }
  var previewPages by remember { mutableStateOf<List<Bitmap>?>(null) }
  var previewPdfFile by remember { mutableStateOf<File?>(null) }

  val createXlsxLauncher =
    rememberLauncherForActivityResult(
      ActivityResultContracts.CreateDocument(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
      )
    ) { uri ->
      if (uri != null) onExportXlsxUri(uri, activeFilter)
    }

  val createPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
      uri ->
      if (uri != null) onExportPdfUri(uri, activeFilter)
    }

  fun shareGeneratedFile(file: File, mimeType: String, title: String) {
    val contentUri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, title))
  }

  fun openPdfPreview() {
    scope.launch {
      val result = onCreateTempExportFile(activeFilter, true)
      result.onSuccess { pdfFile ->
        val bitmaps = withContext(Dispatchers.IO) { renderPdfPages(pdfFile) }
        previewPdfFile = pdfFile
        previewPages = bitmaps
      }
    }
  }

  val activePeriodDisplay =
    if (activeFilter.label == "All Time") strings.periodAllTime else activeFilter.label

  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 24.dp,
    surfaceAlpha = 0.62f,
    accentBorderColor = CeruleanDeep,
    modifier = modifier.fillMaxWidth().testTag("reports_section"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = strings.reportsSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = InkSecondary,
      )
      Text(
        text = "${strings.periodLabel} $activePeriodDisplay",
        style = MaterialTheme.typography.titleSmall,
        color = CeruleanDeep,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = activeFilter.label == "All Time",
          onClick = { activeFilter = ExportFilter("All Time", null, null) },
          label = { Text(strings.periodAllTime) },
        )
        FilterChip(
          selected = activeFilter.startTimestamp == thisMonthRange.first,
          onClick = {
            activeFilter =
              ExportFilter(
                DateTimeUtils.monthDisplayLabel(nowMonth.year, nowMonth.monthValue - 1),
                thisMonthRange.first,
                thisMonthRange.second,
              )
          },
          label = { Text(strings.periodThisMonth) },
        )
        FilterChip(
          selected = activeFilter.startTimestamp == lastMonthRange.first,
          onClick = {
            activeFilter =
              ExportFilter(
                DateTimeUtils.monthDisplayLabel(prevMonth.year, prevMonth.monthValue - 1),
                lastMonthRange.first,
                lastMonthRange.second,
              )
          },
          label = { Text(strings.periodLastMonth) },
        )
        FilterChip(
          selected = activeFilter.label.contains("–"),
          onClick = { showDateRangeDialog = true },
          leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
          label = { Text(strings.periodCustomDate) },
        )
      }

      HorizontalDivider()

      Text(
        text = strings.excelReportTitle,
        style = MaterialTheme.typography.titleSmall,
        color = InkPrimary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GlassPrimaryButton(
          text = strings.exportXlsxButton,
          icon = Icons.Filled.TableView,
          containerColor = MintSuccess,
          onClick = {
            val name =
              "${appName.lowercase().replace(" ", "_")}_report_${DateTimeUtils.formatFileStamp()}.xlsx"
            createXlsxLauncher.launch(name)
          },
          modifier = Modifier.weight(1f).testTag("export_xlsx_button"),
        )
        GlassSecondaryButton(
          text = strings.shareXlsxButton,
          icon = Icons.Filled.Share,
          onClick = {
            scope.launch {
              onCreateTempExportFile(activeFilter, false).onSuccess { file ->
                shareGeneratedFile(
                  file,
                  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                  strings.shareXlsxButton,
                )
              }
            }
          },
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider()

      Text(
        text = strings.pdfReportTitle,
        style = MaterialTheme.typography.titleSmall,
        color = InkPrimary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GlassPrimaryButton(
          text = strings.exportPdfButton,
          icon = Icons.Filled.PictureAsPdf,
          onClick = {
            val name =
              "${appName.lowercase().replace(" ", "_")}_report_${DateTimeUtils.formatFileStamp()}.pdf"
            createPdfLauncher.launch(name)
          },
          modifier = Modifier.weight(1f).testTag("export_pdf_button"),
        )
        GlassSecondaryButton(
          text = strings.previewPdfButton,
          icon = Icons.Filled.Preview,
          onClick = { openPdfPreview() },
          modifier = Modifier.weight(1f).testTag("preview_pdf_button"),
        )
      }
    }
  }

  if (showDateRangeDialog) {
    val pickerState = rememberDateRangePickerState()
    DatePickerDialog(
      onDismissRequest = { showDateRangeDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            val start = pickerState.selectedStartDateMillis
            val end = pickerState.selectedEndDateMillis
            if (start != null && end != null) {
              activeFilter =
                ExportFilter(
                  label = "${DateTimeUtils.formatDate(start)} – ${DateTimeUtils.formatDate(end)}",
                  startTimestamp = start,
                  endTimestamp = end + 86_399_999L,
                )
            }
            showDateRangeDialog = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDateRangeDialog = false }) { Text(strings.cancel) }
      },
    ) {
      DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
    }
  }

  val pages = previewPages
  val pdfFile = previewPdfFile
  if (pages != null && pdfFile != null) {
    AlertDialog(
      onDismissRequest = {
        previewPages = null
        previewPdfFile = null
      },
      title = { Text("PDF (${pages.size})") },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          pages.forEachIndexed { idx, bmp ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              shadowElevation = 4.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(6.dp)) {
                Image(
                  bitmap = bmp.asImageBitmap(),
                  contentDescription = "PDF Page ${idx + 1}",
                  modifier =
                    Modifier.fillMaxWidth()
                      .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                      .clip(RoundedCornerShape(8.dp)),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${idx + 1} / ${pages.size}",
                  style = MaterialTheme.typography.labelSmall,
                  color = InkMuted,
                  modifier = Modifier.align(Alignment.CenterHorizontally),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { shareGeneratedFile(pdfFile, "application/pdf", "Share PDF") }) {
          Text(strings.shareXlsxButton.replace("XLSX", "PDF"))
        }
      },
      dismissButton = {
        Row {
          TextButton(
            onClick = {
              val name =
                "${appName.lowercase().replace(" ", "_")}_report_${DateTimeUtils.formatFileStamp()}.pdf"
              createPdfLauncher.launch(name)
            }
          ) {
            Text(strings.save)
          }
          TextButton(
            onClick = {
              previewPages = null
              previewPdfFile = null
            }
          ) {
            Text(strings.done)
          }
        }
      },
    )
  }
}

private fun renderPdfPages(file: File): List<Bitmap> {
  val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
  return descriptor.use { pfd ->
    PdfRenderer(pfd).use { renderer ->
      (0 until renderer.pageCount).map { pageIndex ->
        renderer.openPage(pageIndex).use { page ->
          val scale = 2
          val bitmap =
            Bitmap.createBitmap(
              page.width * scale,
              page.height * scale,
              Bitmap.Config.ARGB_8888,
            )
          bitmap.eraseColor(AndroidColor.WHITE)
          page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          bitmap
        }
      }
    }
  }
}
