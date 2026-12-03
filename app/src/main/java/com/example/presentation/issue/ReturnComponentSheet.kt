package com.example.presentation.issue

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.models.IssuedHolding
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.SuccessFeedbackBanner
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicTextFieldColors
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReturnComponentSheet(
  activeHoldings: List<IssuedHolding>,
  initialHolding: IssuedHolding? = null,
  onReturn: (issueLogId: Long, quantity: Int, notes: String, returnPhotoPath: String?, onDone: (Boolean, String) -> Unit) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current

  var selectedHolding by remember(initialHolding) { mutableStateOf(initialHolding) }
  var searchText by remember { mutableStateOf("") }
  var returnQtyText by remember(initialHolding) {
    mutableStateOf((initialHolding?.outstandingQuantity ?: 1).toString())
  }
  var notes by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var successMsg by remember { mutableStateOf<String?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }

  LaunchedEffect(successMsg) {
    if (successMsg != null) {
      delay(1100)
      onDismiss()
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.sheetContainer,
    contentColor = colors.inkPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (selectedHolding != null && initialHolding == null && successMsg == null) {
          IconButton(onClick = { selectedHolding = null }) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = colors.inkPrimary,
            )
          }
        }
        Column {
          Text(
            text = strings.returnComponent,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.inkPrimary,
          )
          Text(
            text =
              if (selectedHolding == null) strings.chooseManually
              else strings.confirmReturn,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      AnimatedVisibility(visible = successMsg != null) {
        SuccessFeedbackBanner(
          visible = successMsg != null,
          message = successMsg.orEmpty(),
          modifier = Modifier.padding(bottom = 16.dp),
        )
      }

      if (successMsg == null) {
        val current = selectedHolding
        if (current == null) {
          OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(strings.searchPlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = neumorphicTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(10.dp))

          val filtered =
            remember(activeHoldings, searchText) {
              if (searchText.isBlank()) activeHoldings
              else
                activeHoldings.filter {
                  it.studentName.contains(searchText, ignoreCase = true) ||
                    it.rollNumber.contains(searchText, ignoreCase = true) ||
                    it.componentName.contains(searchText, ignoreCase = true)
                }
            }

          if (filtered.isEmpty()) {
            Text(
              text =
                if (activeHoldings.isEmpty()) strings.noOutstandingItems
                else strings.noMatchingReturnRecords,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkMuted,
              modifier = Modifier.padding(vertical = 24.dp),
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(filtered, key = { it.issueLogId }) { holding ->
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = colors.subCardFill,
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(18.dp))
                      .clickable {
                        selectedHolding = holding
                        returnQtyText = holding.outstandingQuantity.toString()
                        errorMsg = null
                      },
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.AssignmentReturn,
                      contentDescription = null,
                      tint = colors.issued,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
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
                      Text(
                        text =
                          "${strings.currentlyIssued}: ${DateTimeUtils.formatTransactionDateTime(holding.issuedAt, holding.zoneId, holding.offsetSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                      )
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
        } else {
          val maxReturn = current.outstandingQuantity
          val parsedQty = returnQtyText.toIntOrNull() ?: 0

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = colors.subCardFill,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = current.componentName,
                  style = MaterialTheme.typography.titleLarge,
                  color = colors.inkPrimary,
                )
                Text(
                  text = "${strings.studentLabel}: ${current.studentName} (Roll ${current.rollNumber})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.inkSecondary,
                )
                Text(
                  text =
                    "${strings.issuedQtyLabel}: ${current.issuedQuantity} • ${strings.alreadyReturnedLabel}: ${current.returnedQuantity} • ${strings.pendingReturnLabel}: $maxReturn ${current.unit}",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.issued,
                )
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = parsedQty == maxReturn,
                onClick = {
                  returnQtyText = maxReturn.toString()
                  errorMsg = null
                },
                label = { Text("${strings.returned} ($maxReturn)") },
              )
              if (maxReturn > 1) {
                FilterChip(
                  selected = parsedQty == 1,
                  onClick = {
                    returnQtyText = "1"
                    errorMsg = null
                  },
                  label = { Text("1 ${current.unit}") },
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
                  returnQtyText = (parsedQty - 1).coerceAtLeast(1).toString()
                  errorMsg = null
                },
                enabled = parsedQty > 1,
                modifier =
                  Modifier.size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.mintSoft)
                    .testTag("return_qty_minus"),
              ) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = colors.mint)
              }

              OutlinedTextField(
                value = returnQtyText,
                onValueChange = { raw ->
                  returnQtyText = raw.filter { it.isDigit() }
                  errorMsg = null
                },
                label = { Text(strings.componentQtyLabel) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = neumorphicTextFieldColors(),
                modifier = Modifier.weight(1f).testTag("return_qty_input"),
              )

              IconButton(
                onClick = {
                  returnQtyText = (parsedQty + 1).coerceAtMost(maxReturn).toString()
                  errorMsg = null
                },
                enabled = parsedQty < maxReturn,
                modifier =
                  Modifier.size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.mintSoft)
                    .testTag("return_qty_plus"),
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
              modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              GlassSecondaryButton(
                text = strings.cancel,
                onClick = onDismiss,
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
                  onReturn(current.issueLogId, parsedQty, notes, null) { ok, msg ->
                    isSubmitting = false
                    if (ok) {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      successMsg = msg
                    } else {
                      errorMsg = msg
                    }
                  }
                },
                modifier = Modifier.weight(1.4f).testTag("confirm_return_button"),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
