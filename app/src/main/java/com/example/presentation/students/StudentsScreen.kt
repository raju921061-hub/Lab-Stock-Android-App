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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entities.StudentEntity
import com.example.domain.models.IssuedHolding
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicDebossed
import dev.chrisbanes.haze.HazeState

@Composable
fun StudentsScreen(
  students: List<StudentEntity>,
  activeHoldings: List<IssuedHolding>,
  hazeState: HazeState,
  onAddStudent: () -> Unit,
  onStudentClick: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  var searchQuery by remember { mutableStateOf("") }
  val holdingsByStudent = remember(activeHoldings) { activeHoldings.groupBy { it.studentId } }

  val filteredStudents =
    remember(students, searchQuery) {
      if (searchQuery.isBlank()) students
      else
        students.filter { s ->
          s.studentName.contains(searchQuery, ignoreCase = true) ||
            s.rollNumber.contains(searchQuery, ignoreCase = true) ||
            s.trade.contains(searchQuery, ignoreCase = true) ||
            s.branch.contains(searchQuery, ignoreCase = true)
        }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().statusBarsPadding(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = strings.navStudents,
              style = MaterialTheme.typography.headlineMedium,
              color = colors.inkPrimary,
            )
            Text(
              text = "${students.size} ${strings.navStudents} • ${holdingsByStudent.size} ${strings.currentlyIssued}",
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
          GlassPrimaryButton(
            text = strings.addStudent,
            icon = Icons.Filled.PersonAdd,
            containerColor = LightAuroraPalette.IndigoAccent,
            onClick = onAddStudent,
            modifier = Modifier.testTag("students_add_button"),
          )
        }
      }

      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .neumorphicDebossed(cornerRadius = 22.dp, depth = 3.dp, blurRadius = 6.dp)
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Filled.Close, contentDescription = "Clear")
                }
              }
            },
            placeholder = { Text(strings.searchStudents) },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary,
                focusedPlaceholderColor = colors.inkSecondary,
                unfocusedPlaceholderColor = colors.inkSecondary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("students_search_input"),
          )
        }
      }

      if (filteredStudents.isEmpty()) {
        item {
          EmptyStateGlassCard(
            imageRes = R.drawable.img_empty_students,
            title = if (students.isEmpty()) strings.emptyStudentsTitle else strings.noMatchingStudents,
            subtitle =
              if (students.isEmpty()) strings.emptyStudentsSubtitle
              else strings.noMatchingStudentsSubtitle,
            hazeState = hazeState,
            primaryActionLabel = if (students.isEmpty()) strings.addStudent else null,
            onPrimaryAction = if (students.isEmpty()) onAddStudent else null,
          )
        }
      } else {
        items(filteredStudents, key = { it.id }) { student ->
          val held = holdingsByStudent[student.id].orEmpty()
          val heldUnits = held.sumOf { it.outstandingQuantity }
          val initials =
            student.studentName
              .split(" ")
              .filter { it.isNotBlank() }
              .take(2)
              .joinToString("") { it.first().uppercase() }
              .ifBlank { "S" }

          LiquidGlassSurface(
            hazeState = hazeState,
            cornerRadius = 22.dp,
            surfaceAlpha = if (colors.isDark) 0.58f else 0.54f,
            accentBorderColor = if (heldUnits > 0) colors.issued else null,
            onClick = { onStudentClick(student.id) },
            modifier = Modifier.fillMaxWidth().testTag("student_card_${student.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(colors.indigoSoft),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = initials,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = colors.indigo,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = student.studentName,
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.inkPrimary,
                )
                Text(
                  text = "Roll No. ${student.rollNumber} • ${student.trade}",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.inkSecondary,
                )
                if (student.batch.isNotBlank()) {
                  Text(
                    text = student.batch,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (heldUnits > 0) colors.issuedSoft else colors.mintSoft,
              ) {
                Text(
                  text = if (heldUnits > 0) "$heldUnits ${strings.currentlyIssued}" else strings.returned,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (heldUnits > 0) colors.issued else colors.mint,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
