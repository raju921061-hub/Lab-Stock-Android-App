package com.example.presentation.history

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.IssueReceipt
import com.example.domain.models.LogEventType
import com.example.presentation.dashboard.ActivityTimelineGlassRow
import com.example.presentation.issue.QrTicketDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicDebossed
import dev.chrisbanes.haze.HazeState
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

enum class HistoryTypeFilter(val labelHi: String, val labelEn: String) {
  ALL("सभी", "All"),
  ISSUES("दिया गया", "Issues"),
  RETURNS("वापस मिला", "Returns"),
  STOCK("स्टॉक अपडेट", "Stock Updates"),
}

enum class HistoryDateFilter(val labelHi: String, val labelEn: String) {
  ALL_TIME("पूरा समय", "All Time"),
  TODAY("आज", "Today"),
  THIS_MONTH("इस महीने", "This Month"),
}

@Composable
fun HistoryScreen(
  logs: List<ActivityLogItem>,
  hazeState: HazeState,
  onOpenExportCenter: () -> Unit,
  onStudentClick: (Long) -> Unit,
  onComponentClick: (Long) -> Unit,
  onDeleteReturnPhoto: (Long) -> Unit,
  onOpenIssueQr: ((Long) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val isHindi = strings.navHistory == "रिकॉर्ड"

  var searchQuery by remember { mutableStateOf("") }
  var typeFilter by remember { mutableStateOf(HistoryTypeFilter.ALL) }
  var dateFilter by remember { mutableStateOf(HistoryDateFilter.ALL_TIME) }
  var viewingPhotoLog by remember { mutableStateOf<ActivityLogItem?>(null) }
  var viewingQrLog by remember { mutableStateOf<ActivityLogItem?>(null) }

  val filteredLogs =
    remember(logs, searchQuery, typeFilter, dateFilter) {
      val zone = ZoneId.systemDefault()
      val today = LocalDate.now(zone)
      val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
      val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()

      logs.filter { log ->
        val matchesType =
          when (typeFilter) {
            HistoryTypeFilter.ALL -> true
            HistoryTypeFilter.ISSUES -> log.eventType == LogEventType.ISSUE
            HistoryTypeFilter.RETURNS -> log.eventType == LogEventType.RETURN
            HistoryTypeFilter.STOCK ->
              log.eventType == LogEventType.STOCK_ADDED ||
                log.eventType == LogEventType.STOCK_ADJUSTED
          }
        val matchesDate =
          when (dateFilter) {
            HistoryDateFilter.ALL_TIME -> true
            HistoryDateFilter.TODAY -> log.timestamp >= todayStart
            HistoryDateFilter.THIS_MONTH -> log.timestamp >= monthStart
          }
        val matchesQuery =
          searchQuery.isBlank() ||
            log.componentName.contains(searchQuery, ignoreCase = true) ||
            (log.studentName?.contains(searchQuery, ignoreCase = true) == true) ||
            (log.rollNumber?.contains(searchQuery, ignoreCase = true) == true) ||
            log.notes.contains(searchQuery, ignoreCase = true)

        matchesType && matchesDate && matchesQuery
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = strings.navHistory,
              style = MaterialTheme.typography.headlineMedium,
              color = colors.inkPrimary,
            )
            Text(
              text = "${filteredLogs.size} / ${logs.size}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
          GlassPrimaryButton(
            text = strings.reportsButtonLabel,
            icon = Icons.Filled.FileDownload,
            onClick = onOpenExportCenter,
            modifier = Modifier.testTag("history_export_button"),
          )
        }
      }

      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .neumorphicDebossed(cornerRadius = 22.dp, depth = 3.dp, blurRadius = 6.dp)
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Filled.Close, contentDescription = "Clear")
                }
              }
            },
            placeholder = { Text(strings.searchPlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary,
                focusedPlaceholderColor = colors.inkSecondary,
                unfocusedPlaceholderColor = colors.inkSecondary,
              ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HistoryTypeFilter.entries.forEach { filter ->
              FilterChip(
                selected = typeFilter == filter,
                onClick = { typeFilter = filter },
                label = { Text(if (isHindi) filter.labelHi else filter.labelEn) },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HistoryDateFilter.entries.forEach { df ->
              FilterChip(
                selected = dateFilter == df,
                onClick = { dateFilter = df },
                label = { Text(if (isHindi) df.labelHi else df.labelEn) },
              )
            }
          }
        }
      }

      if (filteredLogs.isEmpty()) {
        item {
          EmptyStateGlassCard(
            imageRes = R.drawable.img_empty_history,
            title = if (logs.isEmpty()) strings.emptyHistoryTitle else strings.noMatchingHistory,
            subtitle =
              if (logs.isEmpty()) strings.emptyHistorySubtitle
              else strings.noMatchingHistorySubtitle,
            hazeState = hazeState,
          )
        }
      } else {
        items(filteredLogs, key = { it.id }) { log ->
          ActivityTimelineGlassRow(
            log = log,
            hazeState = hazeState,
            onClick = {
              if (log.studentId != null) onStudentClick(log.studentId)
              else onComponentClick(log.componentId)
            },
            onViewPhoto =
              if (!log.returnPhotoPath.isNullOrBlank()) {
                { viewingPhotoLog = log }
              } else null,
            onViewQr =
              if (!log.issueCode.isNullOrBlank() && log.eventType == LogEventType.ISSUE) {
                {
                  if (onOpenIssueQr != null) onOpenIssueQr(log.id)
                  else viewingQrLog = log
                }
              } else null,
          )
        }
      }
    }
  }

  viewingPhotoLog?.let { log ->
    val path = log.returnPhotoPath
    val bmp =
      remember(path) {
        if (path != null && File(path).exists()) BitmapFactory.decodeFile(path) else null
      }
    AlertDialog(
      onDismissRequest = { viewingPhotoLog = null },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text("${log.componentName} — ${strings.capturedPhotoLabel}") },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          if (bmp != null) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = strings.capturedPhotoLabel,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth()
                  .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                  .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(modifier = Modifier.height(8.dp))
          } else {
            Text(strings.photoUnavailable, color = colors.inkSecondary)
          }
          Text(
            text = "${log.studentName ?: ""} • ${log.quantity} ${log.unit}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { viewingPhotoLog = null }) { Text(strings.done) }
      },
      dismissButton = {
        TextButton(
          onClick = {
            onDeleteReturnPhoto(log.id)
            viewingPhotoLog = null
          }
        ) {
          Text(strings.deletePhotoLabel, color = colors.lowStock)
        }
      },
    )
  }

  viewingQrLog?.let { log ->
    val code = log.issueCode
    if (!code.isNullOrBlank()) {
      QrTicketDialog(
        receipt =
          IssueReceipt(
            issueLogId = log.id,
            issueCode = code,
            studentName = log.studentName ?: "",
            rollNumber = log.rollNumber ?: "",
            componentName = log.componentName,
            quantity = log.quantity,
            unit = log.unit,
            issuedAt = log.timestamp,
            zoneId = log.zoneId,
            offsetSeconds = log.offsetSeconds,
          ),
        onDismiss = { viewingQrLog = null },
      )
    }
  }
}
