package com.example.presentation.dashboard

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
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.entities.InventoryEntity
import com.example.data.preferences.AppSettings
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.DashboardSummary
import com.example.domain.models.LogEventType
import com.example.domain.models.UniversalSearchResults
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LabStockAnimatedLogo
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.UniversalLiquidGlassSearchBar
import com.example.ui.glass.LiquidGlassOrb
import com.example.ui.theme.neumorphicTextFieldColors
import com.example.ui.glass.LiquidGlassThemeSplitToggle
import com.example.ui.glass.OrbJewelPalette
import com.example.ui.glass.OrbJewelTone
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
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
  onToggleDarkMode: (Boolean) -> Unit = {},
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
  val colors = LocalLabStockColors.current
  var editingThresholdItem by remember { mutableStateOf<InventoryEntity?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .testTag("dashboard_lazy_column"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Section 1: Minimal App Logo & Name + Theme Toggle + Settings Icon (No Date/Time/Greeting/Export)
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
            LabStockAnimatedLogo(
              contentDescription = settings.appName,
              reduceMotion = settings.reduceMotion,
              modifier = Modifier.size(42.dp).testTag("dashboard_app_logo"),
            )
            Text(
              text = settings.appName,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = colors.cerulean,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("dashboard_app_title"),
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LiquidGlassThemeSplitToggle(
              isDark = colors.isDark,
              onToggle = onToggleDarkMode,
            )

            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 18.dp,
              surfaceAlpha = if (colors.isDark) 0.58f else 0.50f,
              onClick = onOpenSettings,
              modifier = Modifier.size(48.dp).testTag("settings_button"),
            ) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Settings,
                  contentDescription = strings.settingsTitle,
                  tint = colors.inkPrimary,
                  modifier = Modifier.size(22.dp),
                )
              }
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

      // Section 3: Tactile Matte Summary Cards with Muted Mineral Indicator Dots
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 24.dp,
            onClick = onViewInventory,
            modifier = Modifier.fillMaxWidth().testTag("card_total_components"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(8.dp).clip(CircleShape).background(colors.cerulean)
                  )
                  Text(
                    text = strings.totalComponents,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                  AnimatedCounterText(
                    count = summary.totalStockUnits,
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.inkPrimary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      "${summary.totalComponentTypes} ${strings.typesLabel} • ${summary.availableStockUnits} ${strings.available} • ${summary.studentCount} ${strings.navStudents}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              LiquidGlassOrb(
                icon = Icons.Filled.Inventory2,
                contentDescription = null,
                tone = OrbJewelPalette.clearFrost(colors.isDark),
                size = 48.dp,
                iconSize = 22.dp,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              onClick = onReturnClick,
              modifier = Modifier.weight(1f).testTag("card_currently_issued"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.issued)
                  )
                  Text(
                    text = strings.currentlyIssued,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  AnimatedCounterText(
                    count = summary.currentlyIssuedUnits,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.inkPrimary,
                  )
                  LiquidGlassOrb(
                    icon = Icons.Filled.Outbox,
                    contentDescription = null,
                    tone = OrbJewelPalette.AmberGold,
                    size = 38.dp,
                    iconSize = 18.dp,
                  )
                }
              }
            }

            val hasLowStock = summary.lowStockCount > 0
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              onClick = onViewInventory,
              modifier = Modifier.weight(1f).testTag("card_low_stock"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(8.dp)
                        .clip(CircleShape)
                        .background(if (hasLowStock) colors.lowStock else colors.mint)
                  )
                  Text(
                    text = strings.lowStock,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  AnimatedCounterText(
                    count = summary.lowStockCount,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (hasLowStock) colors.lowStock else colors.inkPrimary,
                  )
                  LiquidGlassOrb(
                    icon =
                      if (hasLowStock) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tone =
                      if (hasLowStock) OrbJewelPalette.CoralRed else OrbJewelPalette.EmeraldMint,
                    size = 38.dp,
                    iconSize = 18.dp,
                  )
                }
              }
            }
          }

          if (summary.totalComponentTypes == 0) {
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              modifier = Modifier.fillMaxWidth().testTag("dashboard_empty_inventory_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = strings.emptyInventoryMessage,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.inkPrimary,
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

      // Section 4: Tactile Secondary Action Pills (Matte Stone/Obsidian Capsules with Press-Inset)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          SectionHeaderRow(title = strings.quickActions)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            QuickActionGlassTile(
              title = strings.issueComponent,
              icon = Icons.Filled.Outbox,
              orbTone = OrbJewelPalette.clearFrost(colors.isDark),
              hazeState = hazeState,
              onClick = onIssueClick,
              modifier = Modifier.weight(1f).testTag("quick_issue_button"),
            )
            QuickActionGlassTile(
              title = strings.returnComponent,
              icon = Icons.Filled.AssignmentReturn,
              orbTone = OrbJewelPalette.clearFrost(colors.isDark),
              hazeState = hazeState,
              onClick = onReturnClick,
              modifier = Modifier.weight(1f).testTag("quick_return_button"),
            )
          }

          // Camera Return Card preserved intact with clean matte tactile aesthetic (no rainbow border)
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 22.dp,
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
              LiquidGlassOrb(
                icon = Icons.Filled.QrCodeScanner,
                contentDescription = strings.cameraReturn,
                tone = OrbJewelPalette.clearFrost(colors.isDark),
                size = 44.dp,
                iconSize = 21.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.cameraReturn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = colors.inkPrimary,
                )
                Text(
                  text = strings.cameraReturnSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.inkSecondary,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            QuickActionGlassTile(
              title = strings.addComponent,
              icon = Icons.Filled.AddBox,
              orbTone = OrbJewelPalette.clearFrost(colors.isDark),
              hazeState = hazeState,
              onClick = onAddComponentClick,
              modifier = Modifier.weight(1f).testTag("quick_add_component_button"),
            )
            QuickActionGlassTile(
              title = strings.addStudent,
              icon = Icons.Filled.PersonAdd,
              orbTone = OrbJewelPalette.clearFrost(colors.isDark),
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
                  surfaceAlpha = if (colors.isDark) 0.60f else 0.56f,
                  accentBorderColor = colors.lowStock,
                  onClick = { onComponentClick(item.id) },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    LiquidGlassOrb(
                      icon = Icons.Filled.WarningAmber,
                      contentDescription = null,
                      tone = OrbJewelPalette.CoralRed,
                      size = 38.dp,
                      iconSize = 18.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = item.componentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                      )
                      Text(
                        text =
                          "${item.availableQuantity} ${item.unit} ${strings.available} • ≤ ${item.lowStockThreshold}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.lowStock,
                      )
                    }
                    IconButton(
                      onClick = { editingThresholdItem = item },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = strings.lowThresholdLabel,
                        tint = colors.inkSecondary,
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
            surfaceAlpha = if (colors.isDark) 0.56f else 0.52f,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.dashboardEmptyLogs,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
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
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text(strings.lowThresholdLabel) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${item.componentName} (${item.unit})",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
          OutlinedTextField(
            value = thresholdInput,
            onValueChange = { thresholdInput = it.filter { c -> c.isDigit() } },
            label = { Text(strings.lowThresholdLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = neumorphicTextFieldColors(),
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
  orbTone: OrbJewelTone,
  hazeState: HazeState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 24.dp,
    surfaceAlpha = if (colors.isDark) 0.58f else 0.54f,
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LiquidGlassOrb(
        icon = icon,
        contentDescription = null,
        tone = orbTone,
        size = 42.dp,
        iconSize = 20.dp,
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.inkPrimary,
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
  val colors = LocalLabStockColors.current
  val (badgeColor, badgeBg, badgeLabel) =
    when (log.eventType) {
      LogEventType.ISSUE -> Triple(colors.issued, colors.issuedSoft, strings.currentlyIssued)
      LogEventType.RETURN -> Triple(colors.mint, colors.mintSoft, strings.returned)
      LogEventType.STOCK_ADDED ->
        Triple(colors.cerulean, colors.ceruleanSoft, strings.stockAddedBadge)
      LogEventType.STOCK_ADJUSTED ->
        Triple(colors.indigo, colors.indigoSoft, strings.stockAdjustedBadge)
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
    surfaceAlpha = if (colors.isDark) 0.56f else 0.52f,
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
            color = colors.inkPrimary,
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
            color = colors.inkMuted,
          )
          if (log.notes.isNotBlank()) {
            Text(
              text = log.notes,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
        }
        if (!log.returnPhotoPath.isNullOrBlank() && onViewPhoto != null) {
          IconButton(onClick = onViewPhoto, modifier = Modifier.size(36.dp)) {
            Icon(
              imageVector = Icons.Filled.PhotoLibrary,
              contentDescription = strings.capturedPhotoLabel,
              tint = colors.cerulean,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        if (!log.issueCode.isNullOrBlank() && log.eventType == LogEventType.ISSUE && onViewQr != null) {
          IconButton(onClick = onViewQr, modifier = Modifier.size(36.dp)) {
            Icon(
              imageVector = Icons.Filled.QrCode2,
              contentDescription = strings.qrStickerTitle,
              tint = colors.cerulean,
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
