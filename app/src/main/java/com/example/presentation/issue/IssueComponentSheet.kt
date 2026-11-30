package com.example.presentation.issue

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.entities.InventoryEntity
import com.example.data.entities.StudentEntity
import com.example.domain.models.IssueReceipt
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.SuccessFeedbackBanner
import com.example.ui.theme.AuroraPearl
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.CeruleanSoft
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.LowStockCoral
import com.example.ui.theme.LowStockCoralSoft
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueComponentSheet(
  students: List<StudentEntity>,
  components: List<InventoryEntity>,
  preselectedStudentId: Long? = null,
  preselectedComponentId: Long? = null,
  onAddInlineStudent: (String, String, String, String, String, (Boolean, Long?, String) -> Unit) -> Unit,
  onIssue: (studentId: Long, componentId: Long, quantity: Int, notes: String, onDone: (Boolean, IssueReceipt?, String) -> Unit) -> Unit,
  onOpenQrScreen: ((Long) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current
  val strings = LocalStrings.current

  var selectedStudentId by remember(preselectedStudentId) { mutableStateOf(preselectedStudentId) }
  var selectedComponentId by remember(preselectedComponentId) { mutableStateOf(preselectedComponentId) }
  var stage by remember {
    mutableIntStateOf(
      when {
        preselectedStudentId != null && preselectedComponentId != null -> 3
        preselectedStudentId != null -> 2
        else -> 1
      }
    )
  }

  var studentSearch by remember { mutableStateOf("") }
  var showQuickAddStudent by remember { mutableStateOf(false) }
  var newStudentName by remember { mutableStateOf("") }
  var newStudentRoll by remember { mutableStateOf("") }
  var newStudentTrade by remember { mutableStateOf("Electronics Mechanic") }
  var inlineStudentError by remember { mutableStateOf<String?>(null) }

  var componentSearch by remember { mutableStateOf("") }
  var quantityText by remember { mutableStateOf("1") }
  var notes by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var issuedReceipt by remember { mutableStateOf<IssueReceipt?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }

  val selectedStudent = students.firstOrNull { it.id == selectedStudentId }
  val selectedComponent = components.firstOrNull { it.id == selectedComponentId }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = AuroraPearl,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (stage > 1 && issuedReceipt == null) {
            IconButton(onClick = { stage -= 1 }) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
              )
            }
          }
          Column {
            Text(
              text = strings.issueComponent,
              style = MaterialTheme.typography.headlineSmall,
              color = InkPrimary,
            )
            if (issuedReceipt == null) {
              Text(
                text =
                  when (stage) {
                    1 -> "1/3 • ${strings.studentLabel}"
                    2 -> "2/3 • ${strings.componentLabel}"
                    else -> "3/3 • ${strings.componentQtyLabel}"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
              )
            }
          }
        }
        if (issuedReceipt == null) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..3).forEach { step ->
              Box(
                modifier =
                  Modifier.height(6.dp)
                    .width(if (step == stage) 26.dp else 12.dp)
                    .clip(CircleShape)
                    .background(if (step <= stage) CeruleanDeep else Color(0xFFCBD5E1))
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      val receipt = issuedReceipt
      if (receipt != null) {
        SuccessFeedbackBanner(
          visible = true,
          message = strings.issueSuccessMessage,
          modifier = Modifier.padding(bottom = 12.dp),
        )
        QrTicketCard(receipt = receipt)
        if (onOpenQrScreen != null) {
          Spacer(modifier = Modifier.height(10.dp))
          GlassSecondaryButton(
            text = strings.openQrScreen,
            onClick = {
              onDismiss()
              onOpenQrScreen(receipt.issueLogId)
            },
            modifier = Modifier.fillMaxWidth().testTag("open_qr_screen_button"),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        GlassPrimaryButton(
          text = strings.done,
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("issue_done_button"),
        )
      } else {
        AnimatedContent(targetState = stage, label = "issue_stage") { currentStage ->
          when (currentStage) {
            1 -> {
              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = studentSearch,
                    onValueChange = { studentSearch = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchStudents) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).testTag("issue_student_search"),
                  )
                  IconButton(
                    onClick = { showQuickAddStudent = !showQuickAddStudent },
                    modifier =
                      Modifier.size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(IndigoSoft)
                        .testTag("issue_quick_add_student_toggle"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PersonAdd,
                      contentDescription = strings.addStudent,
                      tint = IndigoAccent,
                    )
                  }
                }

                AnimatedVisibility(visible = showQuickAddStudent) {
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoSoft.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                  ) {
                    Column(
                      modifier = Modifier.padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = strings.addStudent,
                        style = MaterialTheme.typography.titleSmall,
                        color = IndigoAccent,
                      )
                      OutlinedTextField(
                        value = newStudentName,
                        onValueChange = { newStudentName = it },
                        label = { Text(strings.studentNameFieldLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                          value = newStudentRoll,
                          onValueChange = { newStudentRoll = it },
                          label = { Text(strings.rollNumberFieldLabel) },
                          singleLine = true,
                          modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                          value = newStudentTrade,
                          onValueChange = { newStudentTrade = it },
                          label = { Text(strings.tradeFieldLabel) },
                          singleLine = true,
                          modifier = Modifier.weight(1.3f),
                        )
                      }
                      if (inlineStudentError != null) {
                        Text(
                          text = inlineStudentError!!,
                          style = MaterialTheme.typography.bodySmall,
                          color = LowStockCoral,
                        )
                      }
                      Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        TextButton(onClick = { showQuickAddStudent = false }) {
                          Text(strings.cancel)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        GlassPrimaryButton(
                          text = strings.save,
                          onClick = {
                            inlineStudentError = null
                            onAddInlineStudent(
                              newStudentName,
                              newStudentRoll,
                              newStudentTrade,
                              newStudentTrade,
                              "",
                            ) { ok, newId, msg ->
                              if (ok && newId != null) {
                                selectedStudentId = newId
                                showQuickAddStudent = false
                                newStudentName = ""
                                newStudentRoll = ""
                                stage = 2
                              } else {
                                inlineStudentError = msg
                              }
                            }
                          },
                        )
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredStudents =
                  remember(students, studentSearch) {
                    if (studentSearch.isBlank()) students
                    else
                      students.filter {
                        it.studentName.contains(studentSearch, ignoreCase = true) ||
                          it.rollNumber.contains(studentSearch, ignoreCase = true) ||
                          it.trade.contains(studentSearch, ignoreCase = true)
                      }
                  }

                if (filteredStudents.isEmpty()) {
                  Text(
                    text = strings.noStudentsFoundIssueHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    modifier = Modifier.padding(vertical = 24.dp),
                  )
                } else {
                  LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(filteredStudents, key = { it.id }) { student ->
                      val isPicked = student.id == selectedStudentId
                      Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isPicked) CeruleanSoft else Color.White,
                        modifier =
                          Modifier.fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                              selectedStudentId = student.id
                              stage = 2
                            },
                      ) {
                        Row(
                          modifier = Modifier.padding(14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = student.studentName,
                              style = MaterialTheme.typography.titleMedium,
                              color = InkPrimary,
                            )
                            Text(
                              text = "Roll No. ${student.rollNumber} • ${student.trade}",
                              style = MaterialTheme.typography.bodySmall,
                              color = InkSecondary,
                            )
                          }
                          if (isPicked) {
                            Icon(
                              imageVector = Icons.Filled.Check,
                              contentDescription = null,
                              tint = CeruleanDeep,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            2 -> {
              Column(modifier = Modifier.fillMaxWidth()) {
                if (selectedStudent != null) {
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IndigoSoft,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                  ) {
                    Text(
                      text =
                        "${strings.studentLabel}: ${selectedStudent.studentName} (Roll ${selectedStudent.rollNumber})",
                      style = MaterialTheme.typography.labelLarge,
                      color = IndigoAccent,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                }

                OutlinedTextField(
                  value = componentSearch,
                  onValueChange = { componentSearch = it },
                  leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                  placeholder = { Text(strings.searchComponents) },
                  singleLine = true,
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier.fillMaxWidth().testTag("issue_component_search"),
                )
                Spacer(modifier = Modifier.height(10.dp))

                val filteredComponents =
                  remember(components, componentSearch) {
                    if (componentSearch.isBlank()) components
                    else
                      components.filter {
                        it.componentName.contains(componentSearch, ignoreCase = true) ||
                          it.category.contains(componentSearch, ignoreCase = true)
                      }
                  }

                if (filteredComponents.isEmpty()) {
                  Text(
                    text = strings.noComponentsFoundIssueHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    modifier = Modifier.padding(vertical = 24.dp),
                  )
                } else {
                  LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    items(filteredComponents, key = { it.id }) { item ->
                      val hasStock = item.availableQuantity > 0
                      Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (hasStock) Color.White else Color(0xFFF1F5F9),
                        modifier =
                          Modifier.fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = hasStock) {
                              selectedComponentId = item.id
                              quantityText = "1"
                              errorMsg = null
                              stage = 3
                            },
                      ) {
                        Row(
                          modifier = Modifier.padding(14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = if (hasStock) CeruleanDeep else InkMuted,
                            modifier = Modifier.size(22.dp),
                          )
                          Spacer(modifier = Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = item.componentName,
                              style = MaterialTheme.typography.titleMedium,
                              color = if (hasStock) InkPrimary else InkMuted,
                            )
                            Text(
                              text = item.category,
                              style = MaterialTheme.typography.bodySmall,
                              color = InkSecondary,
                            )
                          }
                          Box(
                            modifier =
                              Modifier.clip(RoundedCornerShape(12.dp))
                                .background(
                                  when {
                                    !hasStock -> LowStockCoralSoft
                                    item.isLowStock -> LowStockCoralSoft
                                    else -> MintSuccessSoft
                                  }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                          ) {
                            Text(
                              text = "${strings.available}: ${item.availableQuantity}",
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.SemiBold,
                              color =
                                if (!hasStock || item.isLowStock) LowStockCoral else MintSuccess,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            else -> {
              val comp = selectedComponent
              val stud = selectedStudent
              val maxAvail = comp?.availableQuantity ?: 0
              val parsedQty = quantityText.toIntOrNull() ?: 0

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = Color.White,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "${strings.studentLabel}: ${stud?.studentName ?: "-"} (Roll ${stud?.rollNumber ?: "-"})",
                      style = MaterialTheme.typography.titleSmall,
                      color = IndigoAccent,
                    )
                    Text(
                      text = "${strings.componentLabel}: ${comp?.componentName ?: "-"}",
                      style = MaterialTheme.typography.titleMedium,
                      color = InkPrimary,
                    )
                    Text(
                      text = "${strings.available}: $maxAvail ${comp?.unit ?: "pcs"}",
                      style = MaterialTheme.typography.bodySmall,
                      color = if (maxAvail <= 0) LowStockCoral else MintSuccess,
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
                      val next = (parsedQty - 1).coerceAtLeast(1)
                      quantityText = next.toString()
                      errorMsg = null
                    },
                    enabled = parsedQty > 1,
                    modifier =
                      Modifier.size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CeruleanSoft)
                        .testTag("issue_qty_minus"),
                  ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = CeruleanDeep)
                  }

                  OutlinedTextField(
                    value = quantityText,
                    onValueChange = { raw ->
                      quantityText = raw.filter { it.isDigit() }
                      errorMsg = null
                    },
                    label = { Text(strings.componentQtyLabel) },
                    singleLine = true,
                    textStyle =
                      MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("issue_qty_input"),
                  )

                  IconButton(
                    onClick = {
                      val next = (parsedQty + 1).coerceAtMost(maxAvail.coerceAtLeast(1))
                      quantityText = next.toString()
                      errorMsg = null
                    },
                    enabled = parsedQty < maxAvail,
                    modifier =
                      Modifier.size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CeruleanSoft)
                        .testTag("issue_qty_plus"),
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase", tint = CeruleanDeep)
                  }
                }

                OutlinedTextField(
                  value = notes,
                  onValueChange = { notes = it },
                  label = { Text(strings.practicalNotesLabel) },
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                )

                if (errorMsg != null) {
                  Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = LowStockCoral,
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
                    text = strings.issueComponent,
                    enabled = !isSubmitting && stud != null && comp != null && parsedQty in 1..maxAvail,
                    onClick = {
                      if (stud == null || comp == null) return@GlassPrimaryButton
                      if (parsedQty <= 0 || parsedQty > maxAvail) {
                        errorMsg = String.format(strings.rangeErrorFmt, maxAvail)
                        return@GlassPrimaryButton
                      }
                      isSubmitting = true
                      onIssue(stud.id, comp.id, parsedQty, notes) { ok, receiptData, msg ->
                        isSubmitting = false
                        if (ok && receiptData != null) {
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          issuedReceipt = receiptData
                        } else {
                          errorMsg = msg
                        }
                      }
                    },
                    modifier = Modifier.weight(1.4f).testTag("confirm_issue_button"),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
