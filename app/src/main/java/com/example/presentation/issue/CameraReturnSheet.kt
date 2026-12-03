package com.example.presentation.issue

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.models.IssuedHolding
import com.example.domain.models.PhotoMatchCandidate
import com.example.domain.models.QrLookupResult
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.SuccessFeedbackBanner
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicTextFieldColors
import com.example.utils.DateTimeUtils
import com.example.utils.QrCodeUtils
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface CameraReturnStage {
  data object Scanning : CameraReturnStage

  data class InvalidQr(val scannedCode: String, val alreadyReturned: IssuedHolding? = null) :
    CameraReturnStage

  data class PhotoCandidates(
    val photoPath: String,
    val candidates: List<PhotoMatchCandidate>,
  ) : CameraReturnStage

  data class ConfirmHolding(val holding: IssuedHolding, val photoPath: String?) : CameraReturnStage
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraReturnSheet(
  onLookupQr: suspend (String) -> QrLookupResult,
  onFindPhotoCandidates: suspend (String) -> List<PhotoMatchCandidate>,
  onConfirmReturn: (issueLogId: Long, quantity: Int, notes: String, returnPhotoPath: String?, (Boolean, String) -> Unit) -> Unit,
  onChooseManually: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var stage by remember { mutableStateOf<CameraReturnStage>(CameraReturnStage.Scanning) }
  var isProcessing by remember { mutableStateOf(false) }
  var successMsg by remember { mutableStateOf<String?>(null) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  fun deletePhotoQuietly(path: String?) {
    if (!path.isNullOrBlank()) {
      runCatching { File(path).delete() }
    }
  }

  fun handleQrValue(rawQr: String) {
    if (isProcessing) return
    val sanitizedQr = QrCodeUtils.sanitizeAndValidateIssueQr(rawQr)
    if (sanitizedQr == null) {
      stage = CameraReturnStage.InvalidQr(QrCodeUtils.sanitizeForDisplay(rawQr), alreadyReturned = null)
      return
    }
    isProcessing = true
    errorMsg = null
    scope.launch {
      when (val result = onLookupQr(sanitizedQr)) {
        is QrLookupResult.FoundActive -> {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          stage = CameraReturnStage.ConfirmHolding(result.holding, photoPath = null)
        }
        is QrLookupResult.AlreadyReturned -> {
          stage = CameraReturnStage.InvalidQr(sanitizedQr, alreadyReturned = result.holding)
        }
        is QrLookupResult.InvalidOrUnknown -> {
          stage = CameraReturnStage.InvalidQr(result.scannedCode, alreadyReturned = null)
        }
      }
      isProcessing = false
    }
  }

  LaunchedEffect(successMsg) {
    if (successMsg != null) {
      delay(1100)
      onDismiss()
    }
  }

  ModalBottomSheet(
    onDismissRequest = {
      val s = stage
      if (s is CameraReturnStage.PhotoCandidates) deletePhotoQuietly(s.photoPath)
      if (s is CameraReturnStage.ConfirmHolding) deletePhotoQuietly(s.photoPath)
      onDismiss()
    },
    sheetState = sheetState,
    containerColor = colors.sheetContainer,
    contentColor = colors.inkPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.mintSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.QrCodeScanner,
            contentDescription = null,
            tint = colors.mint,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = strings.cameraReturn,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.inkPrimary,
          )
          Text(
            text = strings.cameraGuideHeader,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
          )
        }
      }

      AnimatedVisibilitySuccess(successMsg = successMsg)

      if (successMsg == null) {
        if (!hasPermission) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.subCardFill,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null,
                tint = colors.cerulean,
                modifier = Modifier.size(42.dp),
              )
              Text(
                text = strings.cameraPermissionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
              )
              Text(
                text = strings.cameraPermissionRationale,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
              )
              GlassPrimaryButton(
                text = strings.grantCameraPermission,
                icon = Icons.Filled.CameraAlt,
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth().testTag("grant_camera_permission_button"),
              )
              GlassSecondaryButton(
                text = strings.chooseManually,
                onClick = {
                  onDismiss()
                  onChooseManually()
                },
                modifier = Modifier.fillMaxWidth().testTag("camera_choose_manually_button"),
              )
            }
          }
        } else {
          when (val current = stage) {
            CameraReturnStage.Scanning -> {
              CameraScanViewport(
                context = context,
                isProcessing = isProcessing,
                onQrDetected = ::handleQrValue,
                onPhotoCaptured = { file ->
                  isProcessing = true
                  scope.launch {
                    val embeddedQr =
                      withContext(Dispatchers.IO) {
                        val bmp = BitmapFactory.decodeFile(file.absolutePath)
                        val decoded = bmp?.let { QrCodeUtils.decodeQrFromBitmap(it) }
                        bmp?.recycle()
                        decoded
                      }
                    if (!embeddedQr.isNullOrBlank()) {
                      deletePhotoQuietly(file.absolutePath)
                      isProcessing = false
                      handleQrValue(embeddedQr)
                    } else {
                      val candidates = onFindPhotoCandidates(file.absolutePath)
                      isProcessing = false
                      stage = CameraReturnStage.PhotoCandidates(file.absolutePath, candidates)
                    }
                  }
                },
                onCaptureError = { msg -> errorMsg = msg },
              )

              if (errorMsg != null) {
                Text(
                  text = errorMsg!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.lowStock,
                )
              }

              GlassSecondaryButton(
                text = strings.chooseManually,
                onClick = {
                  onDismiss()
                  onChooseManually()
                },
                modifier = Modifier.fillMaxWidth().testTag("camera_manual_fallback"),
              )
            }

            is CameraReturnStage.InvalidQr -> {
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.lowStockSoft,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = colors.lowStock,
                    modifier = Modifier.size(40.dp),
                  )
                  Text(
                    text = strings.invalidQrTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.lowStock,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text =
                      if (current.alreadyReturned != null)
                        "${strings.alreadyReturnedMessage}\n(${current.alreadyReturned.componentName} — ${current.alreadyReturned.studentName})"
                      else strings.invalidQrMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text = "Code: ${QrCodeUtils.sanitizeForDisplay(current.scannedCode)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                GlassSecondaryButton(
                  text = strings.chooseManually,
                  onClick = {
                    onDismiss()
                    onChooseManually()
                  },
                  modifier = Modifier.weight(1f),
                )
                GlassPrimaryButton(
                  text = strings.scanAgain,
                  onClick = {
                    errorMsg = null
                    stage = CameraReturnStage.Scanning
                  },
                  modifier = Modifier.weight(1f).testTag("scan_again_button"),
                )
              }
            }

            is CameraReturnStage.PhotoCandidates -> {
              val previewBmp = remember(current.photoPath) { decodeThumbnail(current.photoPath) }
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.subCardFill,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (previewBmp != null) {
                    Image(
                      bitmap = previewBmp.asImageBitmap(),
                      contentDescription = strings.capturedPhotoLabel,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = strings.capturedPhotoLabel,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = colors.inkPrimary,
                    )
                    Text(
                      text = strings.cameraChooseHoldingPrompt,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.inkSecondary,
                    )
                  }
                }
              }

              val allActiveHoldings =
                remember(current.candidates) {
                  current.candidates.flatMap { candidate ->
                    candidate.activeHoldings.map { holding -> candidate.similarityScore to holding }
                  }
                }

              if (allActiveHoldings.isEmpty()) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = colors.issuedSoft,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = strings.cameraPhotoNoMatch,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkPrimary,
                    modifier = Modifier.padding(16.dp),
                  )
                }
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(allActiveHoldings, key = { it.second.issueLogId }) { (score, holding) ->
                    Surface(
                      shape = RoundedCornerShape(18.dp),
                      color = colors.subCardFill,
                      modifier =
                        Modifier.fillMaxWidth()
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(18.dp))
                          .clickable {
                            stage = CameraReturnStage.ConfirmHolding(holding, current.photoPath)
                          },
                    ) {
                      Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = holding.componentName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                          )
                          Text(
                            text = "${holding.studentName} (Roll ${holding.rollNumber})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                          )
                          if (score > 0.55f) {
                            Text(
                              text =
                                "Match ${(score * 100).toInt()}% • ${DateTimeUtils.formatDate(holding.issuedAt, holding.zoneId, holding.offsetSeconds)}",
                              style = MaterialTheme.typography.labelSmall,
                              color = colors.mint,
                            )
                          }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = colors.issuedSoft) {
                          Text(
                            text = "${holding.outstandingQuantity} ${holding.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.issued,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                GlassSecondaryButton(
                  text = strings.scanAgain,
                  onClick = {
                    deletePhotoQuietly(current.photoPath)
                    stage = CameraReturnStage.Scanning
                  },
                  modifier = Modifier.weight(1f),
                )
                GlassPrimaryButton(
                  text = strings.chooseManually,
                  onClick = {
                    deletePhotoQuietly(current.photoPath)
                    onDismiss()
                    onChooseManually()
                  },
                  modifier = Modifier.weight(1f),
                )
              }
            }

            is CameraReturnStage.ConfirmHolding -> {
              val holding = current.holding
              val maxReturn = holding.outstandingQuantity
              var qtyText by remember(holding.issueLogId) { mutableStateOf(maxReturn.toString()) }
              var notes by remember(holding.issueLogId) { mutableStateOf("") }
              var attachPhoto by remember(current.photoPath) {
                mutableStateOf(current.photoPath != null)
              }
              var isSubmitting by remember { mutableStateOf(false) }
              val parsedQty = qtyText.toIntOrNull() ?: 0
              val previewBmp = remember(current.photoPath) {
                current.photoPath?.let { decodeThumbnail(it) }
              }

              Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.mintSoft.copy(alpha = if (colors.isDark) 0.90f else 0.72f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = colors.mint,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = strings.componentFoundTitle,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = colors.mint,
                    )
                  }
                  Text(
                    text = "${strings.studentLabel}: ${holding.studentName} (Roll ${holding.rollNumber})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = "${strings.componentLabel}: ${holding.componentName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text =
                      "${strings.issuedQtyLabel}: ${holding.issuedQuantity} • ${strings.alreadyReturnedLabel}: ${holding.returnedQuantity} • ${strings.pendingReturnLabel}: $maxReturn ${holding.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.issued,
                  )
                }
              }

              if (previewBmp != null) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = colors.subCardFill,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Image(
                      bitmap = previewBmp.asImageBitmap(),
                      contentDescription = strings.capturedPhotoLabel,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = strings.attachPhotoLabel,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.inkPrimary,
                      modifier = Modifier.weight(1f),
                    )
                    Switch(checked = attachPhoto, onCheckedChange = { attachPhoto = it })
                  }
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = parsedQty == maxReturn,
                  onClick = {
                    qtyText = maxReturn.toString()
                    errorMsg = null
                  },
                  label = { Text("${strings.returned} ($maxReturn)") },
                )
                if (maxReturn > 1) {
                  FilterChip(
                    selected = parsedQty == 1,
                    onClick = {
                      qtyText = "1"
                      errorMsg = null
                    },
                    label = { Text("1 ${holding.unit}") },
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                IconButton(
                  onClick = {
                    qtyText = (parsedQty - 1).coerceAtLeast(1).toString()
                    errorMsg = null
                  },
                  enabled = parsedQty > 1,
                  modifier =
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(colors.mintSoft),
                ) {
                  Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = colors.mint)
                }

                OutlinedTextField(
                  value = qtyText,
                  onValueChange = { raw ->
                    qtyText = raw.filter { it.isDigit() }
                    errorMsg = null
                  },
                  label = { Text(strings.componentQtyLabel) },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = RoundedCornerShape(16.dp),
                  colors = neumorphicTextFieldColors(),
                  modifier = Modifier.weight(1f).testTag("camera_return_qty_input"),
                )

                IconButton(
                  onClick = {
                    qtyText = (parsedQty + 1).coerceAtMost(maxReturn).toString()
                    errorMsg = null
                  },
                  enabled = parsedQty < maxReturn,
                  modifier =
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(colors.mintSoft),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = "Increase", tint = colors.mint)
                }
              }

              OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.returnConditionNotesLabel) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = neumorphicTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
              )

              if (errorMsg != null) {
                Text(
                  text = errorMsg!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.lowStock,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                GlassSecondaryButton(
                  text = strings.scanAgain,
                  onClick = {
                    deletePhotoQuietly(current.photoPath)
                    errorMsg = null
                    stage = CameraReturnStage.Scanning
                  },
                  modifier = Modifier.weight(0.9f),
                )
                GlassPrimaryButton(
                  text = strings.confirmReturn,
                  containerColor = colors.mint,
                  enabled = !isSubmitting && parsedQty in 1..maxReturn,
                  onClick = {
                    if (parsedQty !in 1..maxReturn) {
                      errorMsg = String.format(strings.rangeErrorFmt, maxReturn)
                      return@GlassPrimaryButton
                    }
                    isSubmitting = true
                    val savedPath =
                      if (attachPhoto) current.photoPath
                      else {
                        deletePhotoQuietly(current.photoPath)
                        null
                      }
                    onConfirmReturn(holding.issueLogId, parsedQty, notes, savedPath) { ok, msg ->
                      isSubmitting = false
                      if (ok) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        successMsg = msg
                      } else {
                        errorMsg = msg
                      }
                    }
                  },
                  modifier = Modifier.weight(1.4f).testTag("camera_confirm_return_button"),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@Composable
private fun AnimatedVisibilitySuccess(successMsg: String?) {
  androidx.compose.animation.AnimatedVisibility(visible = successMsg != null) {
    SuccessFeedbackBanner(
      visible = successMsg != null,
      message = successMsg.orEmpty(),
      modifier = Modifier.padding(bottom = 12.dp),
    )
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraScanViewport(
  context: Context,
  isProcessing: Boolean,
  onQrDetected: (String) -> Unit,
  onPhotoCaptured: (File) -> Unit,
  onCaptureError: (String) -> Unit,
) {
  val strings = LocalStrings.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val executor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember {
    val opts = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    BarcodeScanning.getClient(opts)
  }
  val imageCapture = remember {
    ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
  }
  val previewView = remember {
    PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
  }
  var lastScanTime by remember { mutableStateOf(0L) }

  DisposableEffect(lifecycleOwner) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    val mainExecutor = ContextCompat.getMainExecutor(context)
    providerFuture.addListener(
      {
        val cameraProvider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
        val preview =
          Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
        val analysis =
          ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { imageAnalysis ->
              imageAnalysis.setAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                val now = System.currentTimeMillis()
                if (mediaImage != null && now - lastScanTime > 900L && !isProcessing) {
                  val inputImage =
                    InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                  scanner
                    .process(inputImage)
                    .addOnSuccessListener { barcodes ->
                      val value = barcodes.firstOrNull()?.rawValue
                      if (!value.isNullOrBlank()) {
                        lastScanTime = System.currentTimeMillis()
                        onQrDetected(value)
                      }
                    }
                    .addOnCompleteListener { imageProxy.close() }
                } else {
                  imageProxy.close()
                }
              }
            }

        runCatching {
          cameraProvider.unbindAll()
          cameraProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageCapture,
            analysis,
          )
        }
      },
      mainExecutor,
    )

    onDispose {
      runCatching {
        ProcessCameraProvider.getInstance(context).get().unbindAll()
      }
      scanner.close()
      executor.shutdown()
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(280.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(Color.Black),
      contentAlignment = Alignment.Center,
    ) {
      AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
      if (isProcessing) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = Color.White)
        }
      }
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.56f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
      ) {
        Text(
          text = strings.cameraScanHint,
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    GlassPrimaryButton(
      text = strings.cameraCaptureButton,
      icon = Icons.Filled.CameraAlt,
      enabled = !isProcessing,
      onClick = {
        val dir = File(context.filesDir, "return_photos").apply { mkdirs() }
        val photoFile = File(dir, "ret_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.takePicture(
          outputOptions,
          ContextCompat.getMainExecutor(context),
          object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
              onPhotoCaptured(photoFile)
            }

            override fun onError(exception: ImageCaptureException) {
              onCaptureError(exception.localizedMessage ?: "Capture error")
            }
          },
        )
      },
      modifier = Modifier.fillMaxWidth().testTag("capture_component_photo_button"),
    )
  }
}

private fun decodeThumbnail(path: String): Bitmap? {
  val file = File(path)
  if (!file.exists()) return null
  val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
  return BitmapFactory.decodeFile(file.absolutePath, opts)
}
