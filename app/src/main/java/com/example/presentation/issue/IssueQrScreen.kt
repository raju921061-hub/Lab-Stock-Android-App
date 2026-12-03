package com.example.presentation.issue

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.models.IssueStatus
import com.example.domain.models.IssuedHolding
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.utils.DateTimeUtils
import com.example.utils.QrCodeUtils
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun IssueQrScreen(
  issueLogId: Long,
  holding: IssuedHolding?,
  hazeState: HazeState,
  onEnsureIssueCode: (Long) -> Unit,
  onOpenCameraReturn: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val scope = rememberCoroutineScope()

  LaunchedEffect(issueLogId, holding?.issueCode) {
    if (holding != null && holding.issueCode.isNullOrBlank()) {
      onEnsureIssueCode(issueLogId)
    }
  }

  val issueCode = holding?.issueCode?.takeIf { it.isNotBlank() }
  val qrBitmap = remember(issueCode) {
    issueCode?.let { QrCodeUtils.generateQrBitmap(it, 640) }
  }

  val saveQrLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
      val bmp = qrBitmap ?: return@rememberLauncherForActivityResult
      if (uri != null) {
        scope.launch {
          val ok =
            withContext(Dispatchers.IO) {
              runCatching {
                  context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                  }
                }
                .isSuccess
            }
          Toast.makeText(
              context,
              if (ok) strings.saveQr else "Unable to save QR",
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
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
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.qrStickerTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = colors.inkPrimary,
            )
            Text(
              text = strings.qrScreenSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
        }
      }

      if (holding == null || issueCode == null || qrBitmap == null) {
        item {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 24.dp,
            surfaceAlpha = if (colors.isDark) 0.62f else 0.56f,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.qrRecordNotFound,
              style = MaterialTheme.typography.bodyLarge,
              color = colors.inkSecondary,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      } else {
        val (statusBg, statusFg, statusLabel) =
          when (holding.status) {
            IssueStatus.ISSUED ->
              Triple(colors.issuedSoft, colors.issued, strings.currentlyIssued)
            IssueStatus.PARTIALLY_RETURNED ->
              Triple(colors.issuedSoft, colors.issued, strings.partiallyReturned)
            IssueStatus.RETURNED ->
              Triple(colors.mintSoft, colors.mint, strings.returned)
          }

        item {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 28.dp,
            surfaceAlpha = if (colors.isDark) 0.66f else 0.60f,
            accentBorderColor = colors.cerulean,
            rainbowEdge = colors.isDark,
            modifier = Modifier.fillMaxWidth().testTag("qr_screen_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = colors.cerulean,
                  )
                  Text(
                    text = "#${holding.issueLogId}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.cerulean,
                  )
                }
                Surface(shape = RoundedCornerShape(12.dp), color = statusBg) {
                  Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
              }

              // High-contrast crisp white QR quiet zone for reliable camera & ML Kit scanning in all themes
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.padding(vertical = 4.dp),
              ) {
                Box(
                  modifier =
                    Modifier.padding(16.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(LightAuroraPalette.CeruleanSoft.copy(alpha = 0.25f))
                      .padding(12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = issueCode,
                    modifier =
                      Modifier.size(228.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("qr_screen_bitmap"),
                  )
                }
              }

              Text(
                text = issueCode,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("qr_screen_code"),
              )

              HorizontalDivider(color = colors.dividerColor)

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "${strings.componentLabel}: ${holding.componentName}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = colors.inkPrimary,
                )
                Text(
                  text =
                    "${strings.studentLabel}: ${holding.studentName} (Roll ${holding.rollNumber})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.inkSecondary,
                )
                Text(
                  text =
                    "${strings.issuedQtyLabel}: ${holding.issuedQuantity} ${holding.unit} • ${strings.alreadyReturnedLabel}: ${holding.returnedQuantity} • ${strings.pendingReturnLabel}: ${holding.outstandingQuantity}",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (holding.outstandingQuantity > 0) colors.issued else colors.mint,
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
                if (holding.notes.isNotBlank()) {
                  Text(
                    text = holding.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                  )
                }
              }

              Spacer(modifier = Modifier.height(2.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                GlassPrimaryButton(
                  text = strings.saveQr,
                  icon = Icons.Filled.Download,
                  onClick = {
                    val safe = issueCode.replace(":", "_")
                    saveQrLauncher.launch("$safe.png")
                  },
                  modifier = Modifier.weight(1f).testTag("save_qr_button"),
                )
                GlassSecondaryButton(
                  text = strings.shareQr,
                  icon = Icons.Filled.Share,
                  onClick = {
                    scope.launch {
                      val file =
                        withContext(Dispatchers.IO) {
                          QrCodeUtils.saveQrPng(context, issueCode)
                        }
                      val uri =
                        FileProvider.getUriForFile(
                          context,
                          "${context.packageName}.fileprovider",
                          file,
                        )
                      val intent =
                        Intent(Intent.ACTION_SEND).apply {
                          type = "image/png"
                          putExtra(Intent.EXTRA_STREAM, uri)
                          putExtra(
                            Intent.EXTRA_TEXT,
                            "${holding.componentName} (${holding.issuedQuantity} ${holding.unit}) — ${holding.studentName} [$issueCode]",
                          )
                          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                      context.startActivity(Intent.createChooser(intent, strings.shareQr))
                    }
                  },
                  modifier = Modifier.weight(1f).testTag("share_qr_button"),
                )
              }

              if (holding.outstandingQuantity > 0) {
                GlassSecondaryButton(
                  text = strings.qrScanReturnAction,
                  icon = Icons.Filled.QrCodeScanner,
                  contentColor = colors.mint,
                  onClick = onOpenCameraReturn,
                  modifier = Modifier.fillMaxWidth().testTag("qr_screen_scan_return_button"),
                )
              }
            }
          }
        }
      }
    }
  }
}
