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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.domain.models.IssueReceipt
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.utils.DateTimeUtils
import com.example.utils.QrCodeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QrTicketCard(
  receipt: IssueReceipt,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val scope = rememberCoroutineScope()
  val qrBitmap = remember(receipt.issueCode) { QrCodeUtils.generateQrBitmap(receipt.issueCode, 560) }

  val saveQrLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
      if (uri != null) {
        scope.launch {
          val ok =
            withContext(Dispatchers.IO) {
              runCatching {
                  context.contentResolver.openOutputStream(uri)?.use { out ->
                    qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                  }
                }
                .isSuccess
            }
          Toast.makeText(
              context,
              if (ok) "QR saved" else "Unable to save QR",
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = colors.subCardFill,
    shadowElevation = 4.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.QrCode2,
          contentDescription = null,
          tint = colors.cerulean,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.qrStickerTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = colors.cerulean,
        )
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
      ) {
        Box(
          modifier =
            Modifier.size(188.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(LightAuroraPalette.CeruleanSoft.copy(alpha = 0.28f))
              .padding(10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = qrBitmap.asImageBitmap(),
            contentDescription = receipt.issueCode,
            modifier = Modifier.size(168.dp).clip(RoundedCornerShape(10.dp)),
          )
        }
      }

      Text(
        text = receipt.issueCode,
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
        fontWeight = FontWeight.Bold,
        color = colors.inkPrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "${receipt.componentName} • ${receipt.quantity} ${receipt.unit}",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = colors.inkPrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "${receipt.studentName} (Roll ${receipt.rollNumber})",
        style = MaterialTheme.typography.bodySmall,
        color = colors.inkSecondary,
        textAlign = TextAlign.Center,
      )
      Text(
        text =
          DateTimeUtils.formatTransactionDateTime(
            receipt.issuedAt,
            receipt.zoneId,
            receipt.offsetSeconds,
          ),
        style = MaterialTheme.typography.labelSmall,
        color = colors.inkMuted,
      )

      Spacer(modifier = Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GlassSecondaryButton(
          text = strings.saveQr,
          icon = Icons.Filled.Download,
          onClick = {
            val safe = receipt.issueCode.replace(":", "_")
            saveQrLauncher.launch("$safe.png")
          },
          modifier = Modifier.weight(1f).testTag("save_qr_button"),
        )
        GlassSecondaryButton(
          text = strings.shareQr,
          icon = Icons.Filled.Share,
          onClick = {
            scope.launch {
              val file = withContext(Dispatchers.IO) { QrCodeUtils.saveQrPng(context, receipt.issueCode) }
              val uri =
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "image/png"
                  putExtra(Intent.EXTRA_STREAM, uri)
                  putExtra(
                    Intent.EXTRA_TEXT,
                    "${receipt.componentName} (${receipt.quantity} ${receipt.unit}) — ${receipt.studentName} [${receipt.issueCode}]",
                  )
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
              context.startActivity(Intent.createChooser(intent, strings.shareQr))
            }
          },
          modifier = Modifier.weight(1f).testTag("share_qr_button"),
        )
      }
    }
  }
}

@Composable
fun QrTicketDialog(
  receipt: IssueReceipt,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.dialogContainer,
    title = null,
    text = { QrTicketCard(receipt = receipt) },
    confirmButton = {
      GlassPrimaryButton(
        text = strings.done,
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
      )
    },
  )
}
