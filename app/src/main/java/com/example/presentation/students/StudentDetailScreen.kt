package com.example.presentation.students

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entities.StudentEntity
import com.example.domain.models.IssueReceipt
import com.example.domain.models.IssueStatus
import com.example.domain.models.IssuedHolding
import com.example.presentation.issue.QrTicketDialog
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.utils.DateTimeUtils
import dev.chrisbanes.haze.HazeState

@Composable
fun StudentDetailScreen(
  student: StudentEntity?,
  issueRecords: List<IssuedHolding>,
  hazeState: HazeState,
  onBack: () -> Unit,
  onEdit: (StudentEntity) -> Unit,
  onDelete: (StudentEntity) -> Unit,
  onIssueToStudent: (Long) -> Unit,
  onReturnHolding: (IssuedHolding) -> Unit,
  onComponentClick: (Long) -> Unit,
  onOpenIssueQr: ((Long) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var qrHoldingDialog by remember { mutableStateOf<IssuedHolding?>(null) }

  val activeIssues = remember(issueRecords) { issueRecords.filter { it.outstandingQuantity > 0 } }
  val returnedIssues = remember(issueRecords) { issueRecords.filter { it.outstandingQuantity == 0 } }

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
              text = strings.studentLabel,
              style = MaterialTheme.typography.headlineSmall,
              color = colors.inkPrimary,
            )
          }
          if (student != null) {
            Row {
              IconButton(onClick = { onEdit(student) }) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = colors.indigo)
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

      if (student == null) {
        item {
          LiquidGlassSurface(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = strings.recordNotFoundStudent,
              style = MaterialTheme.typography.bodyLarge,
              color = colors.inkPrimary,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      } else {
        item {
          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 26.dp,
            surfaceAlpha = if (colors.isDark) 0.62f else 0.54f,
            accentBorderColor = colors.indigo,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                val initials =
                  student.studentName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "S" }
                Box(
                  modifier = Modifier.size(58.dp).clip(CircleShape).background(colors.indigoSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.indigo,
                  )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = student.studentName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text = "Roll No. ${student.rollNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.indigo,
                  )
                  Text(
                    text =
                      listOf(student.trade, student.branch, student.batch)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                  )
                }
              }
              Spacer(modifier = Modifier.height(16.dp))
              GlassPrimaryButton(
                text = strings.issueComponent,
                icon = Icons.Filled.Outbox,
                onClick = { onIssueToStudent(student.id) },
                modifier = Modifier.fillMaxWidth().testTag("issue_to_student_button"),
              )
            }
          }
        }

        item {
          SectionHeaderRow(title = "${strings.currentlyIssued} (${activeIssues.size})")
        }

        if (activeIssues.isEmpty()) {
          item {
            LiquidGlassSurface(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = strings.noActiveIssuesMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(activeIssues, key = { it.issueLogId }) { holding ->
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 22.dp,
              surfaceAlpha = if (colors.isDark) 0.58f else 0.52f,
              accentBorderColor = colors.issued,
              onClick = { onComponentClick(holding.componentId) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = holding.componentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text =
                      if (holding.status == IssueStatus.PARTIALLY_RETURNED)
                        "${strings.pendingReturnLabel}: ${holding.outstandingQuantity} / ${holding.issuedQuantity} ${holding.unit}"
                      else "${strings.componentQtyLabel}: ${holding.outstandingQuantity} ${holding.unit}",
                    style = MaterialTheme.typography.bodyMedium,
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
                if (!holding.issueCode.isNullOrBlank()) {
                  IconButton(
                    onClick = {
                      if (onOpenIssueQr != null) onOpenIssueQr(holding.issueLogId)
                      else qrHoldingDialog = holding
                    }
                  ) {
                    Icon(
                      imageVector = Icons.Filled.QrCode2,
                      contentDescription = strings.qrStickerTitle,
                      tint = colors.cerulean,
                    )
                  }
                }
                GlassPrimaryButton(
                  text = strings.returnComponent,
                  icon = Icons.Filled.AssignmentReturn,
                  containerColor = colors.mint,
                  onClick = { onReturnHolding(holding) },
                  modifier = Modifier.testTag("return_holding_${holding.issueLogId}"),
                )
              }
            }
          }
        }

        if (returnedIssues.isNotEmpty()) {
          item {
            SectionHeaderRow(title = "${strings.returned} (${returnedIssues.size})")
          }
          items(returnedIssues, key = { "ret_${it.issueLogId}" }) { record ->
            LiquidGlassSurface(
              hazeState = hazeState,
              cornerRadius = 20.dp,
              surfaceAlpha = if (colors.isDark) 0.54f else 0.48f,
              onClick = { onComponentClick(record.componentId) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = record.componentName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                  )
                  Text(
                    text =
                      "${record.issuedQuantity} ${record.unit} • ${DateTimeUtils.formatTransactionDateTime(record.issuedAt, record.zoneId, record.offsetSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                  )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = colors.mintSoft) {
                  Text(
                    text = strings.returned,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.mint,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  qrHoldingDialog?.let { holding ->
    val code = holding.issueCode
    if (!code.isNullOrBlank()) {
      QrTicketDialog(
        receipt =
          IssueReceipt(
            issueLogId = holding.issueLogId,
            issueCode = code,
            studentName = holding.studentName,
            rollNumber = holding.rollNumber,
            componentName = holding.componentName,
            quantity = holding.issuedQuantity,
            unit = holding.unit,
            issuedAt = holding.issuedAt,
            zoneId = holding.zoneId,
            offsetSeconds = holding.offsetSeconds,
          ),
        onDismiss = { qrHoldingDialog = null },
      )
    }
  }

  if (student != null && showDeleteConfirm) {
    val activeUnits = activeIssues.sumOf { it.outstandingQuantity }
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = colors.dialogContainer,
      titleContentColor = colors.inkPrimary,
      textContentColor = colors.inkSecondary,
      title = { Text("${strings.deleteLabel}: ${student.studentName}?") },
      text = {
        Text(
          if (activeUnits > 0)
            String.format(strings.deleteBlockedStudentMsg, student.studentName, activeUnits)
          else strings.deleteConfirmStudentMsg
        )
      },
      confirmButton = {
        TextButton(
          enabled = activeUnits == 0,
          onClick = {
            showDeleteConfirm = false
            onDelete(student)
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
}
