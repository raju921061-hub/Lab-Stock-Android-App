package com.example.presentation.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.domain.models.ExportFilter
import com.example.presentation.reports.ReportsExportSectionCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.LowStockCoral
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState
import java.io.File

@Composable
fun SettingsScreen(
  settings: AppSettings,
  hazeState: HazeState,
  onBack: () -> Unit,
  onOpenReports: () -> Unit,
  onUpdateAppName: (String) -> Unit,
  onUpdateLanguage: (AppLanguage) -> Unit,
  onUpdateDefaultThreshold: (Int) -> Unit,
  onUpdateHighContrast: (Boolean) -> Unit,
  onUpdateReduceMotion: (Boolean) -> Unit,
  onExportXlsxUri: (Uri, ExportFilter) -> Unit,
  onExportPdfUri: (Uri, ExportFilter) -> Unit,
  onCreateTempExportFile: suspend (ExportFilter, Boolean) -> Result<File>,
  onExportDbBackupUri: (Uri) -> Unit,
  onExportBackupUri: (Uri) -> Unit,
  onRestoreBackupUri: (Uri) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current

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
              text = strings.settingsTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = InkPrimary,
            )
            Text(
              text = strings.settingsSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
            )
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
          surfaceAlpha = 0.62f,
          accentBorderColor = CeruleanDeep,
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
                tint = CeruleanDeep,
              )
              Text(
                text = strings.languageHelper,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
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
                      { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else null,
                  label = { Text(lang.displayName) },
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
          surfaceAlpha = 0.62f,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = strings.backupDescription,
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              GlassPrimaryButton(
                text = strings.backupSaveDbButton,
                icon = Icons.Filled.Backup,
                containerColor = IndigoAccent,
                onClick = {
                  createDbBackupLauncher.launch(
                    "labstock_database_${DateTimeUtils.formatFileStamp()}.db"
                  )
                },
                modifier = Modifier.weight(1f).testTag("export_db_backup_button"),
              )
              GlassSecondaryButton(
                text = strings.backupSaveJsonButton,
                icon = Icons.Filled.Backup,
                onClick = {
                  createBackupLauncher.launch(
                    "labstock_backup_${DateTimeUtils.formatFileStamp()}.json"
                  )
                },
                modifier = Modifier.weight(1f).testTag("export_backup_button"),
              )
            }
            GlassSecondaryButton(
              text = strings.backupRestoreButton,
              icon = Icons.Filled.Restore,
              onClick = {
                openBackupLauncher.launch(
                  arrayOf("application/octet-stream", "application/json", "*/*")
                )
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
          surfaceAlpha = 0.62f,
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
                modifier = Modifier.weight(1.4f),
              )
              OutlinedTextField(
                value = thresholdInput,
                onValueChange = { thresholdInput = it.filter { c -> c.isDigit() } },
                label = { Text(strings.lowThresholdLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
              )
            }
            GlassSecondaryButton(
              text = strings.save,
              onClick = {
                onUpdateAppName(appNameInput)
                onUpdateDefaultThreshold(thresholdInput.toIntOrNull() ?: 2)
              },
              modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.highContrastTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = InkPrimary,
                )
                Text(
                  text = strings.highContrastSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSecondary,
                )
              }
              Switch(
                checked = settings.highContrastMode,
                onCheckedChange = onUpdateHighContrast,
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
                  color = InkPrimary,
                )
                Text(
                  text = strings.reduceMotionSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSecondary,
                )
              }
              Switch(
                checked = settings.reduceMotion,
                onCheckedChange = onUpdateReduceMotion,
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
      title = { Text(strings.backupRestoreConfirmTitle) },
      text = { Text(strings.backupRestoreConfirmBody) },
      confirmButton = {
        TextButton(
          onClick = {
            onRestoreBackupUri(uri)
            pendingRestoreUri = null
          }
        ) {
          Text(strings.backupRestoreConfirmAction, color = LowStockCoral)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingRestoreUri = null }) { Text(strings.cancel) }
      },
    )
  }
}
