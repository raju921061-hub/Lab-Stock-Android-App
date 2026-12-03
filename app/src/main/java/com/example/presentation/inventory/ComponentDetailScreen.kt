package com.example.presentation.inventory

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.entities.InventoryEntity
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.IssuedHolding
import com.example.presentation.dashboard.ActivityTimelineGlassRow
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicTextFieldColors
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState
import java.io.File

@Composable
fun ComponentDetailScreen(
  component: InventoryEntity?,
  holders: List<IssuedHolding>,
  logs: List<ActivityLogItem>,
  hazeState: HazeState,
  onBack: () -> Unit,
  onEdit: (InventoryEntity) -> Unit,
  onDelete: (InventoryEntity) -> Unit,
  onAdjustStock: (Long, Int, String) -> Unit,
  onUpdateThreshold: (Long, Int) -> Unit,
  onIssueComponent: (Long) -> Unit,
  onReturnHolding: (IssuedHolding) -> Unit,
  onStudentClick: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showAdjustDialog by remember { mutableStateOf(false) }
  var showThresholdDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = colors.inkPrimary,
              )
            }
            Text(
              text = strings.componentLabel,
              style = MaterialTheme.typography.headlineSmall,
              color = colors.inkPrimary,
            )
          }
          if (component != null) {
            Row {
              IconButton(onClick = { onEdit(component) }) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = colors.cerulean)
              }
              IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(
                  Icons.Filled.DeleteOutline,
                  contentDescription = "Delete",
                  tint = colors.lowStock,
                )
              }
            }
          }
        }
      }

      if (component == null) {
        item {
          LiquidGlassSurface(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = strings.recordNotFoundComponent,
              style = MaterialTheme.typography.bodyLarge,
              color = colors.inkPrimary,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      } else {
        item {
          val refBmp =
            remember(component.referenceImagePath) {
              component.referenceImagePath?.let { p ->
                val f = File(p)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 4 })
                else null
              }
            }

          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 26.dp,
            surfaceAlpha = if (colors.isDark) 0.62f else 0.54f,
            accentBorderColor = if (component.isLowStock) colors.lowStock else colors.cerulean,
            rainbowEdge = component.isLowStock && colors.isDark,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Surface(shape = RoundedCornerShape(10.dp), color = colors.ceruleanSoft) {
                    Text(
                      text = component.category,
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.cerulean,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = component.componentName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = DateTimeUtils.formatDate(component.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                  )
                }
                if (refBmp != null) {
                  Spacer(modifier = Modifier.width(12.dp))
                  Image(
                    bitmap = refBmp.asImageBitmap(),
                    contentDescription = component.componentName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                  )
                }
              }

              if (component.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = component.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.inkSecondary,
                )
              }

              Spacer(modifier = Modifier.height(16.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                DetailMetricTile(
                  label = strings.totalComponents,
                  count = component.totalQuantity,
                  bg = colors.ceruleanSoft,
                  fg = colors.cerulean,
                  modifier = Modifier.weight(1f),
                )
                DetailMetricTile(
                  label = strings.available,
                  count = component.availableQuantity,
                  bg = if (component.isLowStock) colors.lowStockSoft else colors.mintSoft,
                  fg = if (component.isLowStock) colors.lowStock else colors.mint,
                  modifier = Modifier.weight(1f),
                )
                DetailMetricTile(
                  label = strings.currentlyIssued,
                  count = component.issuedQuantity,
                  bg = colors.issuedSoft,
                  fg = colors.issued,
                  modifier = Modifier.weight(1f),
                )
              }

              Spacer(modifier = Modifier.height(14.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                GlassPrimaryButton(
                  text = strings.issueComponent,
                  icon = Icons.Filled.Outbox,
                  enabled = component.availableQuantity > 0,
                  onClick = { onIssueComponent(component.id) },
                  modifier = Modifier.weight(1f),
                )
                GlassSecondaryButton(
                  text = strings.adjustStockButton,
                  icon = Icons.Filled.Add,
                  onClick = { showAdjustDialog = true },
                  modifier = Modifier.weight(1f),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              TextButton(onClick = { showThresholdDialog = true }) {
                Icon(Icons.Filled.Tune, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("${strings.lowThresholdLabel} ${component.lowStockThreshold} ${component.unit}")
              }
            }
          }
        }

        item {
          SectionHeaderRow(title = "${strings.currentlyIssued} (${holders.size})")
        }

        if (holders.isEmpty()) {
          item {
            LiquidGlassSurface(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = strings.noHoldersMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(holders, key = { it.issueLogId }) { holding ->
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 20.dp,
              surfaceAlpha = if (colors.isDark) 0.58f else 0.52f,
              onClick = { onStudentClick(holding.studentId) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = holding.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = "Roll No. ${holding.rollNumber} • ${holding.outstandingQuantity} ${holding.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.issued,
                  )
                  Text(
                    text =
                      DateTimeUtils.formatTransactionDateTime(
                        holding.issuedAt,
                        holding.zoneId,
                        holding.offsetSeconds,
                      ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                  )
                }
                GlassSecondaryButton(
                  text = strings.returnComponent,
                  contentColor = colors.mint,
                  onClick = { onReturnHolding(holding) },
                )
              }
            }
          }
        }

        item {
          SectionHeaderRow(title = "${strings.navHistory} (${logs.size})")
        }

        if (logs.isEmpty()) {
          item {
            LiquidGlassSurface(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = strings.noLogsAvailable,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(logs, key = { it.id }) { log ->
            ActivityTimelineGlassRow(log = log, hazeState = hazeState, onClick = {})
          }
        }
      }
    }
  }

  if (component != null && showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text("${strings.deleteLabel}: ${component.componentName}?") },
      text = {
        Text(
          if (component.issuedQuantity > 0)
            String.format(strings.deleteBlockedComponentMsg, component.issuedQuantity)
          else strings.deleteConfirmComponentMsg
        )
      },
      confirmButton = {
        TextButton(
          enabled = component.issuedQuantity == 0,
          onClick = {
            showDeleteConfirm = false
            onDelete(component)
          },
        ) {
          Text(strings.deleteLabel, color = colors.lowStock)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
      },
    )
  }

  if (component != null && showAdjustDialog) {
    var deltaText by remember { mutableStateOf("5") }
    var isAdd by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAdjustDialog = false },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text("${component.componentName} — ${strings.adjustStockButton}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassSecondaryButton(
              text = strings.adjustStockAdd,
              icon = Icons.Filled.Add,
              contentColor = if (isAdd) colors.mint else colors.inkMuted,
              onClick = { isAdd = true },
              modifier = Modifier.weight(1f),
            )
            GlassSecondaryButton(
              text = strings.adjustStockRemove,
              icon = Icons.Filled.Remove,
              contentColor = if (!isAdd) colors.lowStock else colors.inkMuted,
              onClick = { isAdd = false },
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedTextField(
            value = deltaText,
            onValueChange = { deltaText = it.filter { c -> c.isDigit() } },
            label = { Text("${strings.componentQtyLabel} (${component.unit})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = neumorphicTextFieldColors(),
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(strings.optionalNotesLabel) },
            singleLine = true,
            colors = neumorphicTextFieldColors(),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val mag = deltaText.toIntOrNull() ?: 0
            if (mag > 0) {
              onAdjustStock(component.id, if (isAdd) mag else -mag, notes)
              showAdjustDialog = false
            }
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAdjustDialog = false }) { Text(strings.cancel) }
      },
    )
  }

  if (component != null && showThresholdDialog) {
    var thresholdText by remember { mutableStateOf(component.lowStockThreshold.toString()) }
    AlertDialog(
      onDismissRequest = { showThresholdDialog = false },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text(strings.lowThresholdLabel) },
      text = {
        OutlinedTextField(
          value = thresholdText,
          onValueChange = { thresholdText = it.filter { c -> c.isDigit() } },
          label = { Text("${strings.lowThresholdLabel} (${component.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          colors = neumorphicTextFieldColors(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateThreshold(component.id, thresholdText.toIntOrNull() ?: component.lowStockThreshold)
            showThresholdDialog = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showThresholdDialog = false }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun DetailMetricTile(
  label: String,
  count: Int,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(bg)
        .padding(vertical = 12.dp, horizontal = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AnimatedCounterText(count = count, style = MaterialTheme.typography.headlineSmall, color = fg)
    Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
  }
}
