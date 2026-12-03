package com.example.presentation.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.data.preferences.GlassQualityTier
import com.example.data.preferences.ThemeMode
import com.example.domain.models.ExportFilter
import com.example.presentation.reports.ReportsExportSectionCard
import com.example.security.SecurityIntegrityReport
import com.example.security.SecurityWarningType
import com.example.utils.ExportStorageHelper
import com.example.ui.components.AuroraBackground
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.GlassSectionDivider
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.NeumorphicDarkPalette
import com.example.ui.theme.NeumorphicLightPalette
import com.example.ui.theme.ObsidianPrismPalette
import com.example.ui.theme.neumorphicDebossed
import com.example.ui.theme.neumorphicExtruded
import com.example.ui.theme.neumorphicTextFieldColors
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  settings: AppSettings,
  hazeState: HazeState,
  onBack: () -> Unit,
  onOpenReports: () -> Unit,
  onUpdateAppName: (String) -> Unit,
  onUpdateLanguage: (AppLanguage) -> Unit,
  onUpdateThemeMode: (ThemeMode) -> Unit = {},
  onUpdateSpotlightIntensity: (Float) -> Unit = {},
  onUpdateGlassQualityTier: (GlassQualityTier) -> Unit = {},
  onUpdateDefaultThreshold: (Int) -> Unit,
  onUpdateHighContrast: (Boolean) -> Unit,
  onUpdateReduceMotion: (Boolean) -> Unit,
  onToggleTeacherLock: (Boolean) -> Unit = {},
  onRequireAuthForAction: (() -> Unit) -> Unit = { it() },
  integrityReport: SecurityIntegrityReport = SecurityIntegrityReport(),
  onExportXlsxUri: (Uri, ExportFilter) -> Unit,
  onExportPdfUri: (Uri, ExportFilter) -> Unit,
  onCreateTempExportFile: suspend (ExportFilter, Boolean) -> Result<File>,
  onExportDbBackupUri: (Uri) -> Unit,
  onExportBackupUri: (Uri) -> Unit,
  onRestoreBackupUri: (Uri) -> Unit,
  onSaveGeneralSettings: ((String, Int, String) -> Unit)? = null,
  onSaveReportToDownloads: (suspend (ExportFilter, Boolean) -> Result<ExportStorageHelper.SavedExportResult>)? = null,
  onFeedbackSuccess: (String) -> Unit = {},
  onFeedbackError: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current

  var appNameInput by remember(settings.appName) { mutableStateOf(settings.appName) }
  var thresholdInput by remember(settings.defaultLowStockThreshold) {
    mutableStateOf(settings.defaultLowStockThreshold.toString())
  }
  var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

  val createDbBackupLauncher =
    rememberLauncherForActivityResult(
      ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
      if (uri != null) onExportDbBackupUri(uri)
    }

  val createBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
      uri ->
      if (uri != null) onExportBackupUri(uri)
    }

  val openBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        pendingRestoreUri = uri
      }
    }

  BackHandler(onBack = onBack)

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    AuroraBackground(modifier = Modifier.fillMaxSize())
    LazyColumn(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .testTag("settings_lazy_column"),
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
              text = strings.settingsTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = colors.inkPrimary,
            )
            Text(
              text = strings.settingsSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
        }
      }

      // Teacher Security Lock & Integrity Status
      item {
        SectionHeaderRow(title = strings.securitySectionTitle)
      }
      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 24.dp,
          surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
          accentBorderColor = if (integrityReport.hasWarnings) colors.lowStock else colors.mint,
          modifier = Modifier.fillMaxWidth().testTag("security_settings_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (integrityReport.hasWarnings) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.lowStockSoft)
                    .padding(12.dp)
                    .testTag("security_warning_banner"),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.WarningAmber,
                  contentDescription = null,
                  tint = colors.lowStock,
                  modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = strings.securityWarningBannerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.lowStock,
                  )
                  integrityReport.warnings.forEach { warning ->
                    val detail =
                      when (warning) {
                        SecurityWarningType.DEBUGGER_ATTACHED -> strings.securityWarningDebugger
                        SecurityWarningType.DEBUGGABLE_RELEASE_MANIFEST,
                        SecurityWarningType.SIGNATURE_TAMPERED -> strings.securityWarningTamper
                      }
                    Text(
                      text = "• $detail",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.inkPrimary,
                    )
                  }
                }
              }
            } else {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.mintSoft)
                    .padding(12.dp)
                    .testTag("security_integrity_ok_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.VerifiedUser,
                  contentDescription = null,
                  tint = colors.mint,
                  modifier = Modifier.size(22.dp),
                )
                Column {
                  Text(
                    text = strings.securityIntegrityOkTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = strings.securityIntegrityOkSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                  )
                }
              }
            }

            GlassSectionDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.ceruleanSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.cerulean,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Column {
                  Text(
                    text = strings.teacherLockTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = strings.teacherLockSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                  )
                }
              }
              Switch(
                checked = settings.teacherLockEnabled,
                onCheckedChange = onToggleTeacherLock,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.cerulean,
                    uncheckedThumbColor = if (colors.isDark) colors.inkSecondary else Color.White,
                    uncheckedTrackColor = colors.subCardFill,
                    uncheckedBorderColor = colors.inkMuted,
                  ),
                modifier = Modifier.testTag("switch_teacher_lock"),
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.securityFlagSecureActive,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted,
              )
            }
          }
        }
      }

      // Theme & Liquid Glass Engine Controls
      item {
        SectionHeaderRow(title = strings.appearanceSectionTitle)
      }
      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 24.dp,
          surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
          modifier = Modifier.fillMaxWidth().testTag("appearance_settings_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = strings.themeModeLabel,
              style = MaterialTheme.typography.titleSmall,
              color = colors.inkPrimary,
            )
            Row(
              modifier = Modifier.fillMaxWidth().selectableGroup(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ThemePreviewCard(
                title = strings.themeModeLight,
                selected = settings.themeMode == ThemeMode.LIGHT,
                previewBrush =
                  Brush.linearGradient(
                    listOf(
                      NeumorphicLightPalette.CanvasTop,
                      NeumorphicLightPalette.SurfaceExtruded,
                      NeumorphicLightPalette.SurfaceRecessed,
                    )
                  ),
                icon = Icons.Filled.LightMode,
                iconTint = NeumorphicLightPalette.MineralAmber,
                onClick = { onUpdateThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f).testTag("theme_mode_light"),
              )
              ThemePreviewCard(
                title = strings.themeModeDark,
                selected = settings.themeMode == ThemeMode.DARK,
                previewBrush =
                  Brush.verticalGradient(
                    listOf(
                      NeumorphicDarkPalette.SurfaceExtruded,
                      NeumorphicDarkPalette.CanvasBase,
                    )
                  ),
                icon = Icons.Filled.DarkMode,
                iconTint = NeumorphicDarkPalette.PrimaryCobalt,
                onClick = { onUpdateThemeMode(ThemeMode.DARK) },
                modifier = Modifier.weight(1f).testTag("theme_mode_dark"),
              )
              ThemePreviewCard(
                title = strings.themeModeSystem,
                selected = settings.themeMode == ThemeMode.SYSTEM,
                previewBrush =
                  Brush.horizontalGradient(
                    listOf(
                      NeumorphicLightPalette.SurfaceExtruded,
                      NeumorphicDarkPalette.SurfaceExtruded,
                    )
                  ),
                icon = Icons.Filled.BrightnessAuto,
                iconTint = colors.cerulean,
                onClick = { onUpdateThemeMode(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f).testTag("theme_mode_system"),
              )
            }

            GlassSectionDivider()

            // Overhead Spotlight Intensity Slider (0.5x to 1.5x)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.WbTwilight,
                    contentDescription = null,
                    tint = colors.cerulean,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.spotlightIntensityLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                  )
                }
                val pct = (settings.spotlightIntensity * 100f).roundToInt()
                Text(
                  text = "${pct}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = colors.cerulean,
                )
              }
              Text(
                text = strings.spotlightIntensityHelper,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
              )
              Slider(
                value = settings.spotlightIntensity,
                onValueChange = onUpdateSpotlightIntensity,
                valueRange = 0.5f..1.5f,
                colors =
                  SliderDefaults.colors(
                    thumbColor = colors.cerulean,
                    activeTrackColor = colors.cerulean,
                    inactiveTrackColor = colors.subCardFill,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("spotlight_intensity_slider"),
              )
            }

            GlassSectionDivider()

            // Glass Render Quality Tier Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = colors.indigo,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = strings.glassQualityLabel,
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.inkPrimary,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                GlassQualityTier.entries.forEach { tier ->
                  val label =
                    when (tier) {
                      GlassQualityTier.AUTO -> strings.glassQualityAuto
                      GlassQualityTier.HIGH_AGSL -> strings.glassQualityHigh
                      GlassQualityTier.BALANCED_BLUR -> strings.glassQualityBalanced
                      GlassQualityTier.COMPAT_FROST -> strings.glassQualityCompat
                    }
                  val isSelectedTier = settings.glassQualityTier == tier
                  FilterChip(
                    selected = isSelectedTier,
                    onClick = { onUpdateGlassQualityTier(tier) },
                    label = {
                      Text(
                        text = label,
                        fontWeight = if (isSelectedTier) FontWeight.SemiBold else FontWeight.Medium,
                      )
                    },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        containerColor = colors.subCardFill,
                        labelColor = colors.inkPrimary,
                        selectedContainerColor = colors.ceruleanSoft,
                        selectedLabelColor = colors.inkPrimary,
                      ),
                    border =
                      FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelectedTier,
                        borderColor = colors.dividerColor,
                        selectedBorderColor = colors.cerulean,
                        borderWidth = 1.dp,
                        selectedBorderWidth = 1.5.dp,
                      ),
                    modifier = Modifier.testTag("glass_tier_${tier.code}"),
                  )
                }
              }
            }
          }
        }
      }

      // Bilingual Language Toggle Section (English <-> Hindi)
      item {
        SectionHeaderRow(title = strings.languageLabel)
      }
      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 24.dp,
          surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
          accentBorderColor = colors.cerulean,
          modifier = Modifier.fillMaxWidth().testTag("language_toggle_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = null,
                tint = colors.cerulean,
              )
              Text(
                text = strings.languageHelper,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AppLanguage.entries.forEach { lang ->
                val isSelected = settings.language == lang
                FilterChip(
                  selected = isSelected,
                  onClick = { onUpdateLanguage(lang) },
                  leadingIcon =
                    if (isSelected) {
                      {
                        Icon(
                          Icons.Filled.Check,
                          contentDescription = null,
                          tint = colors.cerulean,
                        )
                      }
                    } else null,
                  label = {
                    Text(
                      text = lang.displayName,
                      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                  },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      containerColor = colors.subCardFill,
                      labelColor = colors.inkPrimary,
                      selectedContainerColor = colors.ceruleanSoft,
                      selectedLabelColor = colors.inkPrimary,
                    ),
                  border =
                    FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = isSelected,
                      borderColor = colors.dividerColor,
                      selectedBorderColor = colors.cerulean,
                      borderWidth = 1.dp,
                      selectedBorderWidth = 1.5.dp,
                    ),
                  modifier = Modifier.weight(1f).testTag("lang_${lang.code}"),
                )
              }
            }
          }
        }
      }

      // Dedicated Reports Section (embedded + link to full Reports view)
      item {
        SectionHeaderRow(
          title = strings.reportsSectionTitle,
          actionLabel = strings.reportsButtonLabel,
          onActionClick = onOpenReports,
        )
      }
      item {
        ReportsExportSectionCard(
          appName = settings.appName,
          hazeState = hazeState,
          onExportXlsxUri = onExportXlsxUri,
          onExportPdfUri = onExportPdfUri,
          onCreateTempExportFile = onCreateTempExportFile,
          onSaveReportToDownloads = onSaveReportToDownloads,
          onExportSuccess = onFeedbackSuccess,
          onExportError = onFeedbackError,
        )
      }

      // Backup & Restore Section
      item {
        SectionHeaderRow(title = strings.backupSectionTitle)
      }
      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 24.dp,
          surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = strings.backupDescription,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              GlassPrimaryButton(
                text = strings.backupSaveDbButton,
                icon = Icons.Filled.Backup,
                containerColor = LightAuroraPalette.IndigoAccent,
                onClick = {
                  onRequireAuthForAction {
                    createDbBackupLauncher.launch(
                      "labstock_database_${DateTimeUtils.formatFileStamp()}.db"
                    )
                  }
                },
                modifier = Modifier.weight(1f).testTag("export_db_backup_button"),
              )
              GlassSecondaryButton(
                text = strings.backupSaveJsonButton,
                icon = Icons.Filled.Backup,
                onClick = {
                  onRequireAuthForAction {
                    createBackupLauncher.launch(
                      "labstock_backup_${DateTimeUtils.formatFileStamp()}.json"
                    )
                  }
                },
                modifier = Modifier.weight(1f).testTag("export_backup_button"),
              )
            }
            GlassSecondaryButton(
              text = strings.backupRestoreButton,
              icon = Icons.Filled.Restore,
              onClick = {
                onRequireAuthForAction {
                  openBackupLauncher.launch(
                    arrayOf("application/octet-stream", "application/json", "*/*")
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("restore_backup_button"),
            )
          }
        }
      }

      // App Customization & Accessibility
      item {
        SectionHeaderRow(title = strings.appSettingsSectionTitle)
      }
      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 24.dp,
          surfaceAlpha = if (colors.isDark) 0.62f else 0.58f,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = appNameInput,
                onValueChange = { appNameInput = it },
                label = { Text(strings.appTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = neumorphicTextFieldColors(),
                modifier = Modifier.weight(1.4f),
              )
              OutlinedTextField(
                value = thresholdInput,
                onValueChange = { thresholdInput = it.filter { c -> c.isDigit() } },
                label = { Text(strings.lowThresholdLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = neumorphicTextFieldColors(),
                modifier = Modifier.weight(1f),
              )
            }
            GlassSecondaryButton(
              text = strings.save,
              onClick = {
                val parsed = thresholdInput.toIntOrNull() ?: 2
                val saveCombined = onSaveGeneralSettings
                if (saveCombined != null) {
                  saveCombined(appNameInput, parsed, strings.settingsSavedMessage)
                } else {
                  onUpdateAppName(appNameInput)
                  onUpdateDefaultThreshold(parsed)
                  onFeedbackSuccess(strings.settingsSavedMessage)
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("save_general_settings_button"),
            )

            GlassSectionDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.highContrastTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.inkPrimary,
                )
                Text(
                  text = strings.highContrastSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.inkSecondary,
                )
              }
              Switch(
                checked = settings.highContrastMode,
                onCheckedChange = onUpdateHighContrast,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.cerulean,
                    uncheckedThumbColor = if (colors.isDark) colors.inkSecondary else Color.White,
                    uncheckedTrackColor = colors.subCardFill,
                    uncheckedBorderColor = colors.inkMuted,
                  ),
                modifier = Modifier.testTag("switch_high_contrast"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.reduceMotionTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.inkPrimary,
                )
                Text(
                  text = strings.reduceMotionSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.inkSecondary,
                )
              }
              Switch(
                checked = settings.reduceMotion,
                onCheckedChange = onUpdateReduceMotion,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.cerulean,
                    uncheckedThumbColor = if (colors.isDark) colors.inkSecondary else Color.White,
                    uncheckedTrackColor = colors.subCardFill,
                    uncheckedBorderColor = colors.inkMuted,
                  ),
                modifier = Modifier.testTag("switch_reduce_motion"),
              )
            }
          }
        }
      }
    }
  }

  pendingRestoreUri?.let { uri ->
    AlertDialog(
      onDismissRequest = { pendingRestoreUri = null },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text(strings.backupRestoreConfirmTitle) },
      text = { Text(strings.backupRestoreConfirmBody) },
      confirmButton = {
        TextButton(
          onClick = {
            onRestoreBackupUri(uri)
            pendingRestoreUri = null
          }
        ) {
          Text(strings.backupRestoreConfirmAction, color = colors.lowStock)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingRestoreUri = null }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun ThemePreviewCard(
  title: String,
  selected: Boolean,
  previewBrush: Brush,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  iconTint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLabStockColors.current
  val shape = RoundedCornerShape(18.dp)
  val cardScale by
    animateFloatAsState(
      targetValue = if (selected) 0.985f else 1f,
      animationSpec = tween(durationMillis = 220),
      label = "theme_card_scale",
    )
  val labelColor by
    animateColorAsState(
      targetValue = if (selected) colors.cerulean else colors.inkPrimary,
      animationSpec = tween(durationMillis = 240),
      label = "theme_card_label",
    )

  Column(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = cardScale
          scaleY = cardScale
        }
        .then(
          if (selected) {
            Modifier.neumorphicDebossed(
              cornerRadius = 18.dp,
              surfaceColor = colors.subCardFill,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              focused = true,
            )
          } else {
            Modifier.neumorphicExtruded(
              cornerRadius = 18.dp,
              surfaceColor = colors.glassFill,
              shadowScale = 0.7f,
            )
          }
        )
        .clip(shape)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .padding(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(previewBrush)
          .border(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.cerulean else colors.dividerColor,
            shape = RoundedCornerShape(12.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.size(26.dp)
            .clip(CircleShape)
            .background(colors.glassFill.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(16.dp),
        )
      }
    }
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = labelColor,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = labelColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
