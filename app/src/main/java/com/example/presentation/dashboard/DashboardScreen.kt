package com.example.presentation.dashboard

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entities.InventoryEntity
import com.example.data.preferences.AppSettings
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.DashboardSummary
import com.example.domain.models.LogEventType
import com.example.domain.models.UniversalSearchResults
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.UniversalLiquidGlassSearchBar
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.CeruleanSoft
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IssuedOrange
import com.example.ui.theme.IssuedOrangeSoft
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.LowStockCoral
import com.example.ui.theme.LowStockCoralSoft
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessSoft
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState

@Composable
fun DashboardScreen(
  settings: AppSettings,
  summary: DashboardSummary,
  lowStockComponents: List<InventoryEntity>,
  recentLogs: List<ActivityLogItem>,
  searchQuery: String,
  searchResults: UniversalSearchResults,
  hazeState: HazeState,
  onSearchQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onClearSearchHistory: () -> Unit,
  onOpenSettings: () -> Unit,
  onIssueClick: () -> Unit,
  onReturnClick: () -> Unit,
  onCameraReturnClick: () -> Unit,
  onAddComponentClick: () -> Unit,
  onAddStudentClick: () -> Unit,
  onStudentClick: (Long) -> Unit,
  onComponentClick: (Long) -> Unit,
  onUpdateThreshold: (Long, Int) -> Unit,
  onViewAllHistory: () -> Unit,
  onViewInventory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  var editingThresholdItem by remember { mutableStateOf<InventoryEntity?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Section 1: Minimal App Logo & Name + Settings Icon (No Date, Time, Greeting, or Export)
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.labstock_icon_art),
              contentDescription = settings.appName,
              modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
            )
            Text(
              text = settings.appName,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = CeruleanDeep,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("dashboard_app_title"),
            )
          }

          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 18.dp,
            surfaceAlpha = 0.56f,
            onClick = onOpenSettings,
            modifier = Modifier.size(48.dp).testTag("settings_button"),
          ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = strings.settingsTitle,
                tint = InkPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }

      // Section 2: Floating Translucent Liquid Glass Search Bar
      item {
        UniversalLiquidGlassSearchBar(
          query = searchQuery,
          onQueryChange = onSearchQueryChange,
          onSubmitSearch = onSubmitSearch,
          searchResults = searchResults,
          recentSearches = settings.recentSearches,
          onClearHistory = onClearSearchHistory,
          onStudentClick = onStudentClick,
          onComponentClick = onComponentClick,
          hazeState = hazeState,
        )
      }

      // Section 3: Summary Cards (Total Components, Currently Issued, Low Stock)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 24.dp,
            surfaceAlpha = 0.58f,
            accentBorderColor = CeruleanDeep,
            onClick = onViewInventory,
            modifier = Modifier.fillMaxWidth().testTag("card_total_components"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = strings.totalComponents,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = CeruleanDeep,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                  AnimatedCounterText(
                    count = summary.totalStockUnits,
                    style = MaterialTheme.typography.displaySmall,
                    color = InkPrimary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      "${summary.totalComponentTypes} ${strings.typesLabel} • ${summary.availableStockUnits} ${strings.available} • ${summary.studentCount} ${strings.navStudents}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                  )
                }
              }
              Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(CeruleanSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Inventory2,
                  contentDescription = null,
                  tint = CeruleanDeep,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              surfaceAlpha = 0.58f,
              accentBorderColor = IssuedOrange,
              onClick = onReturnClick,
              modifier = Modifier.weight(1f).testTag("card_currently_issued"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = strings.currentlyIssued,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = IssuedOrange,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  AnimatedCounterText(
                    count = summary.currentlyIssuedUnits,
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                  )
                  Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(IssuedOrangeSoft),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Outbox,
                      contentDescription = null,
                      tint = IssuedOrange,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              surfaceAlpha = 0.58f,
              accentBorderColor = LowStockCoral,
              onClick = onViewInventory,
              modifier = Modifier.weight(1f).testTag("card_low_stock"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = strings.lowStock,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = LowStockCoral,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  AnimatedCounterText(
                    count = summary.lowStockCount,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (summary.lowStockCount > 0) LowStockCoral else InkPrimary,
                  )
                  Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(LowStockCoralSoft),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.WarningAmber,
                      contentDescription = null,
                      tint = LowStockCoral,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          if (summary.totalComponentTypes == 0) {
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              surfaceAlpha = 0.62f,
              accentBorderColor = CeruleanDeep,
              modifier = Modifier.fillMaxWidth().testTag("dashboard_empty_inventory_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = strings.emptyInventoryMessage,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = InkPrimary,
                )
                GlassPrimaryButton(
                  text = strings.emptyInventoryCta,
                  icon = Icons.Filled.Add,
                  onClick = onAddComponentClick,
                  modifier = Modifier.fillMaxWidth().testTag("dashboard_empty_add_button"),
                )
              }
            }
          }
        }
      }

      // Section 4: Primary Quick Actions (Issue, Return, Camera Return, Add Component, Add Student)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionHeaderRow(title = strings.quickActions)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionGlassTile(
              title = strings.issueComponent,
              icon = Icons.Filled.Outbox,
              accentColor = CeruleanDeep,
              softBg = CeruleanSoft,
              hazeState = hazeState,
              onClick = onIssueClick,
              modifier = Modifier.weight(1f).testTag("quick_issue_button"),
            )
            QuickActionGlassTile(
              title = strings.returnComponent,
              icon = Icons.Filled.AssignmentReturn,
              accentColor = MintSuccess,
              softBg = MintSuccessSoft,
              hazeState = hazeState,
              onClick = onReturnClick,
              modifier = Modifier.weight(1f).testTag("quick_return_button"),
            )
          }

          // Prominent Camera Return Card
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 22.dp,
            surfaceAlpha = 0.62f,
            accentBorderColor = MintSuccess,
            onClick = onCameraReturnClick,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("quick_camera_return_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MintSuccessSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.QrCodeScanner,
                  contentDescription = strings.cameraReturn,
                  tint = MintSuccess,
                  modifier = Modifier.size(24.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.cameraReturn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = InkPrimary,
                )
                Text(
                  text = strings.cameraReturnSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSecondary,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionGlassTile(
              title = strings.addComponent,
              icon = Icons.Filled.AddBox,
              accentColor = IssuedOrange,
              softBg = IssuedOrangeSoft,
              hazeState = hazeState,
              onClick = onAddComponentClick,
              modifier = Modifier.weight(1f).testTag("quick_add_component_button"),
            )
            QuickActionGlassTile(
              title = strings.addStudent,
              icon = Icons.Filled.PersonAdd,
              accentColor = IndigoAccent,
              softBg = IndigoSoft,
              hazeState = hazeState,
              onClick = onAddStudentClick,
              modifier = Modifier.weight(1f).testTag("quick_add_student_button"),
            )
          }
        }
      }

      // Section 5: Low Stock Alerts
      if (lowStockComponents.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeaderRow(
              title = strings.lowStockAlerts,
              actionLabel = strings.navInventory,
              onActionClick = onViewInventory,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              lowStockComponents.take(5).forEach { item ->
                LiquidGlassSurface(
                  hazeState = hazeState,
                  cornerRadius = 20.dp,
                  surfaceAlpha = 0.60f,
                  accentBorderColor = LowStockCoral,
                  onClick = { onComponentClick(item.id) },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier =
                        Modifier.size(38.dp).clip(CircleShape).background(LowStockCoralSoft),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = LowStockCoral,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = item.componentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                      )
                      Text(
                        text =
                          "${item.availableQuantity} ${item.unit} ${strings.available} • ≤ ${item.lowStockThreshold}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LowStockCoral,
                      )
                    }
                    IconButton(
                      onClick = { editingThresholdItem = item },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = strings.lowThresholdLabel,
                        tint = InkSecondary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Section 6: Recent Records Timeline
      item {
        SectionHeaderRow(
          title = strings.recentRecords,
          actionLabel = strings.viewAllRecords,
          onActionClick = onViewAllHistory,
        )
      }

      if (recentLogs.isEmpty()) {
        item {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 22.dp,
            surfaceAlpha = 0.56f,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.dashboardEmptyLogs,
              style = MaterialTheme.typography.bodyMedium,
              color = InkSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(recentLogs.take(5), key = { it.id }) { log ->
          ActivityTimelineGlassRow(
            log = log,
            hazeState = hazeState,
            onClick = {
              if (log.studentId != null) onStudentClick(log.studentId)
              else onComponentClick(log.componentId)
            },
          )
        }
      }
    }
  }

  editingThresholdItem?.let { item ->
    var thresholdInput by remember(item.id) { mutableStateOf(item.lowStockThreshold.toString()) }
    AlertDialog(
      onDismissRequest = { editingThresholdItem = null },
      title = { Text(strings.lowThresholdLabel) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${item.componentName} (${item.unit})",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = thresholdInput,
            onValueChange = { thresholdInput = it.filter { c -> c.isDigit() } },
            label = { Text(strings.lowThresholdLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val value = thresholdInput.toIntOrNull() ?: item.lowStockThreshold
            onUpdateThreshold(item.id, value)
            editingThresholdItem = null
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingThresholdItem = null }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun QuickActionGlassTile(
  title: String,
  icon: ImageVector,
  accentColor: Color,
  softBg: Color,
  hazeState: HazeState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 22.dp,
    surfaceAlpha = 0.58f,
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(softBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = InkPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ActivityTimelineGlassRow(
  log: ActivityLogItem,
  hazeState: HazeState,
  onClick: () -> Unit,
  onViewPhoto: (() -> Unit)? = null,
  onViewQr: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val (badgeColor, badgeBg, badgeLabel) =
    when (log.eventType) {
      LogEventType.ISSUE -> Triple(IssuedOrange, IssuedOrangeSoft, strings.currentlyIssued)
      LogEventType.RETURN -> Triple(MintSuccess, MintSuccessSoft, strings.returned)
      LogEventType.STOCK_ADDED -> Triple(CeruleanDeep, CeruleanSoft, strings.stockAddedBadge)
      LogEventType.STOCK_ADJUSTED -> Triple(IndigoAccent, IndigoSoft, strings.stockAdjustedBadge)
    }

  val description =
    when (log.eventType) {
      LogEventType.ISSUE ->
        "${log.studentName ?: strings.studentLabel} → ${log.componentName} (${log.quantity} ${log.unit})"
      LogEventType.RETURN ->
        "${log.studentName ?: strings.studentLabel} ← ${log.componentName} (${log.quantity} ${log.unit})"
      LogEventType.STOCK_ADDED -> "+${log.quantity} ${log.unit} ${log.componentName}"
      LogEventType.STOCK_ADJUSTED -> "${log.componentName} (${log.quantity} ${log.unit})"
    }

  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 20.dp,
    surfaceAlpha = 0.56f,
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = InkPrimary,
          )
          Text(
            text =
              DateTimeUtils.formatTransactionDateTime(
                timestamp = log.timestamp,
                zoneId = log.zoneId,
                offsetSeconds = log.offsetSeconds,
              ),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = InkMuted,
          )
          if (log.notes.isNotBlank()) {
            Text(
              text = log.notes,
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
            )
          }
        }
        if (!log.returnPhotoPath.isNullOrBlank() && onViewPhoto != null) {
          IconButton(onClick = onViewPhoto, modifier = Modifier.size(36.dp)) {
            Icon(
              imageVector = Icons.Filled.PhotoLibrary,
              contentDescription = strings.capturedPhotoLabel,
              tint = CeruleanDeep,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        if (!log.issueCode.isNullOrBlank() && log.eventType == LogEventType.ISSUE && onViewQr != null) {
          IconButton(onClick = onViewQr, modifier = Modifier.size(36.dp)) {
            Icon(
              imageVector = Icons.Filled.QrCode2,
              contentDescription = strings.qrStickerTitle,
              tint = CeruleanDeep,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}
