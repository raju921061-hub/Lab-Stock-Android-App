package com.example.presentation.students

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.entities.StudentEntity
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicTextFieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentEditorSheet(
  editingStudent: StudentEntity? = null,
  onSaveAdd: (String, String, String, String, String, (Boolean, Long?, String) -> Unit) -> Unit,
  onSaveEdit: (Long, String, String, String, String, String, (Boolean, String) -> Unit) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEdit = editingStudent != null

  var name by remember(editingStudent) { mutableStateOf(editingStudent?.studentName.orEmpty()) }
  var rollNo by remember(editingStudent) { mutableStateOf(editingStudent?.rollNumber.orEmpty()) }
  var trade by remember(editingStudent) {
    mutableStateOf(editingStudent?.trade ?: "Electronics Mechanic")
  }
  var branch by remember(editingStudent) {
    mutableStateOf(editingStudent?.branch ?: "ITI Electronics")
  }
  var batch by remember(editingStudent) { mutableStateOf(editingStudent?.batch.orEmpty()) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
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
          .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (isEdit) strings.navStudents else strings.addStudent,
        style = MaterialTheme.typography.headlineSmall,
        color = colors.inkPrimary,
      )

      val fieldColors = neumorphicTextFieldColors()
      OutlinedTextField(
        value = name,
        onValueChange = {
          name = it
          errorMsg = null
        },
        label = { Text(strings.studentNameFieldLabel) },
        placeholder = { Text("Rajat Mittal") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
      )

      OutlinedTextField(
        value = rollNo,
        onValueChange = {
          rollNo = it
          errorMsg = null
        },
        label = { Text(strings.rollNumberFieldLabel) },
        placeholder = { Text("15") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("student_roll_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = trade,
          onValueChange = { trade = it },
          label = { Text(strings.tradeFieldLabel) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = branch,
          onValueChange = { branch = it },
          label = { Text(strings.branchFieldLabel) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors,
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = batch,
        onValueChange = { batch = it },
        label = { Text(strings.batchFieldLabel) },
        placeholder = { Text("2025–2027") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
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
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassSecondaryButton(
          text = strings.cancel,
          onClick = onDismiss,
          modifier = Modifier.weight(1f),
        )
        GlassPrimaryButton(
          text = strings.save,
          containerColor = colors.indigo,
          onClick = {
            if (isEdit) {
              onSaveEdit(editingStudent!!.id, name, rollNo, trade, branch, batch) { ok, msg ->
                if (ok) onDismiss() else errorMsg = msg
              }
            } else {
              onSaveAdd(name, rollNo, trade, branch, batch) { ok, _, msg ->
                if (ok) onDismiss() else errorMsg = msg
              }
            }
          },
          modifier = Modifier.weight(1.3f).testTag("save_student_button"),
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}
