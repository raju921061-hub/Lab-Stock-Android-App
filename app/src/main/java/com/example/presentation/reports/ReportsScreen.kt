package com.example.presentation.reports

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.domain.models.ExportFilter
import com.example.ui.components.AuroraBackground
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.GlassSectionDivider
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.utils.DateTimeUtils
import com.example.utils.ExportStorageHelper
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
  onSaveReportToDownloads: (suspend (ExportFilter, Boolean) -> Result<ExportStorageHelper.SavedExportResult>)? = null,
  onExportSuccess: (String) -> Unit = {},
  onExportError: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current

  BackHandler(onBack = onBack)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    AuroraBackground(modifier = Modifier.fillMaxSize())
    LazyColumn(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .testTag("reports_lazy_column"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(
              Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = strings.backLabel,
              tint = colors.inkPrimary,
            )
          }
          Column {
            Text(
              text = strings.reportsSectionTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = colors.inkPrimary,
            )
            Text(
              text = strings.reportsSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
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
          onSaveReportToDownloads = onSaveReportToDownloads,
          onExportSuccess = onExportSuccess,
          onExportError = onExportError,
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
  onSaveReportToDownloads: (suspend (ExportFilter, Boolean) -> Result<ExportStorageHelper.SavedExportResult>)? = null,
  onExportSuccess: (String) -> Unit = {},
  onExportError: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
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
  var isBusy by remember { mutableStateOf(false) }
  var lastSavedExport by remember { mutableStateOf<ExportStorageHelper.SavedExportResult?>(null) }

  val safePrefix =
    remember(appName) {
      appName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "labstock" }
    }

  val createXlsxLauncher =
    rememberLauncherForActivityResult(
      ActivityResultContracts.CreateDocument(ExportStorageHelper.MIME_XLSX)
    ) { uri ->
      if (uri != null) onExportXlsxUri(uri, activeFilter)
    }

  val createPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportStorageHelper.MIME_PDF)) {
      uri ->
      if (uri != null) onExportPdfUri(uri, activeFilter)
    }

  fun shareGeneratedFile(file: File, mimeType: String, title: String) {
    ExportStorageHelper.shareExportedFile(context, file, mimeType, title).onFailure { err ->
      onExportError("${strings.reportExportFailedPrefix} ${err.localizedMessage ?: "Share unavailable"}")
    }
  }

  fun openGeneratedFile(file: File?, uri: Uri?, mimeType: String) {
    ExportStorageHelper.openExportedFile(
      context = context,
      file = file,
      uri = uri,
      mimeType = mimeType,
      noViewerMessage = strings.noViewerInstalledError,
    ).onFailure { err ->
      onExportError(err.localizedMessage ?: strings.noViewerInstalledError)
    }
  }

  fun saveToDownloads(isPdf: Boolean) {
    val handler = onSaveReportToDownloads
    if (handler == null) {
      val ext = if (isPdf) "pdf" else "xlsx"
      val name = "${safePrefix}_report_${DateTimeUtils.formatFileStamp()}.$ext"
      if (isPdf) createPdfLauncher.launch(name) else createXlsxLauncher.launch(name)
      return
    }
    if (isBusy) return
    scope.launch {
      isBusy = true
      try {
        val res = handler(activeFilter, isPdf)
        res.fold(
          onSuccess = { saved ->
            lastSavedExport = saved
            onExportSuccess(String.format(strings.exportSavedDownloadsFmt, saved.displayLocation))
          },
          onFailure = { err ->
            onExportError("${strings.reportExportFailedPrefix} ${err.localizedMessage ?: "Write error"}")
          },
        )
      } finally {
        isBusy = false
      }
    }
  }

  fun openPdfPreview() {
    if (isBusy) return
    scope.launch {
      isBusy = true
      try {
        val result = onCreateTempExportFile(activeFilter, true)
        result.fold(
          onSuccess = { pdfFile ->
            val renderResult = withContext(Dispatchers.IO) { runCatching { renderPdfPages(pdfFile) } }
            renderResult.fold(
              onSuccess = { bitmaps ->
                if (bitmaps.isEmpty()) {
                  onExportError("${strings.reportExportFailedPrefix} PDF rendered 0 pages.")
                } else {
                  previewPdfFile = pdfFile
                  previewPages = bitmaps
                }
              },
              onFailure = { err ->
                onExportError("${strings.reportExportFailedPrefix} ${err.localizedMessage ?: "Preview error"}")
              },
            )
          },
          onFailure = { err ->
            onExportError("${strings.reportExportFailedPrefix} ${err.localizedMessage ?: "Unable to generate PDF"}")
          },
        )
      } finally {
        isBusy = false
      }
    }
  }

  val activePeriodDisplay =
    if (activeFilter.label == "All Time") strings.periodAllTime else activeFilter.label

  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 24.dp,
    surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
    accentBorderColor = colors.cerulean,
    modifier = modifier.fillMaxWidth().testTag("reports_section"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.reportsSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.inkSecondary,
          modifier = Modifier.weight(1f),
        )
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = colors.cerulean,
          )
        }
      }
      Text(
        text = "${strings.periodLabel} $activePeriodDisplay",
        style = MaterialTheme.typography.titleSmall,
        color = colors.cerulean,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val chipColors =
          FilterChipDefaults.filterChipColors(
            containerColor = colors.subCardFill,
            labelColor = colors.inkPrimary,
            selectedContainerColor = colors.ceruleanSoft,
            selectedLabelColor = colors.inkPrimary,
          )
        FilterChip(
          selected = activeFilter.label == "All Time",
          onClick = { activeFilter = ExportFilter("All Time", null, null) },
          label = { Text(strings.periodAllTime) },
          colors = chipColors,
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = activeFilter.label == "All Time",
              borderColor = colors.dividerColor,
              selectedBorderColor = colors.cerulean,
            ),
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
          colors = chipColors,
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = activeFilter.startTimestamp == thisMonthRange.first,
              borderColor = colors.dividerColor,
              selectedBorderColor = colors.cerulean,
            ),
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
          colors = chipColors,
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = activeFilter.startTimestamp == lastMonthRange.first,
              borderColor = colors.dividerColor,
              selectedBorderColor = colors.cerulean,
            ),
        )
        FilterChip(
          selected = activeFilter.label.contains("–"),
          onClick = { showDateRangeDialog = true },
          leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
          label = { Text(strings.periodCustomDate) },
          colors = chipColors,
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = activeFilter.label.contains("–"),
              borderColor = colors.dividerColor,
              selectedBorderColor = colors.cerulean,
            ),
        )
      }

      GlassSectionDivider()

      Text(
        text = strings.excelReportTitle,
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkPrimary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GlassPrimaryButton(
          text = strings.exportXlsxButton,
          icon = Icons.Filled.TableView,
          containerColor = LightAuroraPalette.MintSuccess,
          onClick = { saveToDownloads(isPdf = false) },
          modifier = Modifier.weight(1f).testTag("export_xlsx_button"),
        )
        GlassSecondaryButton(
          text = strings.shareXlsxButton,
          icon = Icons.Filled.Share,
          onClick = {
            if (isBusy) return@GlassSecondaryButton
            scope.launch {
              isBusy = true
              try {
                onCreateTempExportFile(activeFilter, false).fold(
                  onSuccess = { file ->
                    shareGeneratedFile(file, ExportStorageHelper.MIME_XLSX, strings.shareXlsxButton)
                  },
                  onFailure = { err ->
                    onExportError("${strings.reportExportFailedPrefix} ${err.localizedMessage ?: "XLSX error"}")
                  },
                )
              } finally {
                isBusy = false
              }
            }
          },
          modifier = Modifier.weight(1f).testTag("share_xlsx_button"),
        )
      }

      GlassSectionDivider()

      Text(
        text = strings.pdfReportTitle,
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkPrimary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GlassPrimaryButton(
          text = strings.exportPdfButton,
          icon = Icons.Filled.PictureAsPdf,
          onClick = { saveToDownloads(isPdf = true) },
          modifier = Modifier.weight(1f).testTag("export_pdf_button"),
        )
        GlassSecondaryButton(
          text = strings.previewPdfButton,
          icon = Icons.Filled.Preview,
          onClick = { openPdfPreview() },
          modifier = Modifier.weight(1f).testTag("preview_pdf_button"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TextButton(
          onClick = {
            val name = "${safePrefix}_report_${DateTimeUtils.formatFileStamp()}.pdf"
            createPdfLauncher.launch(name)
          },
          modifier = Modifier.weight(1f).testTag("save_as_pdf_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = null,
            modifier = Modifier.size(16.dp).padding(end = 4.dp),
          )
          Text(
            text = "PDF • ${strings.saveAsButton}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TextButton(
          onClick = {
            val name = "${safePrefix}_report_${DateTimeUtils.formatFileStamp()}.xlsx"
            createXlsxLauncher.launch(name)
          },
          modifier = Modifier.weight(1f).testTag("save_as_xlsx_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = null,
            modifier = Modifier.size(16.dp).padding(end = 4.dp),
          )
          Text(
            text = "XLSX • ${strings.saveAsButton}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      lastSavedExport?.let { saved ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(colors.mintSoft)
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .testTag("last_saved_export_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = colors.mint,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = String.format(strings.exportSavedDownloadsFmt, saved.displayLocation),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = colors.inkPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = { openGeneratedFile(saved.shareFile, saved.uri, saved.mimeType) },
            modifier = Modifier.testTag("open_saved_export_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(15.dp).padding(end = 3.dp),
            )
            Text(strings.openFileAction)
          }
          IconButton(
            onClick = { shareGeneratedFile(saved.shareFile, saved.mimeType, strings.openFileAction) },
            modifier = Modifier.size(36.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = strings.sharePdfButton,
              tint = colors.cerulean,
              modifier = Modifier.size(18.dp),
            )
          }
        }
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
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      title = { Text("PDF (${pages.size})") },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          pages.forEachIndexed { idx, bmp ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = colors.subCardFill,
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
                  color = colors.inkMuted,
                  modifier = Modifier.align(Alignment.CenterHorizontally),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = { openGeneratedFile(pdfFile, null, ExportStorageHelper.MIME_PDF) }
          ) {
            Text(strings.openFileAction)
          }
          TextButton(
            onClick = { shareGeneratedFile(pdfFile, ExportStorageHelper.MIME_PDF, strings.sharePdfButton) }
          ) {
            Text(strings.sharePdfButton)
          }
        }
      },
      dismissButton = {
        Row {
          TextButton(onClick = { saveToDownloads(isPdf = true) }) { Text(strings.save) }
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
