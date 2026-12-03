package com.example.presentation.inventory

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.entities.InventoryEntity
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.neumorphicTextFieldColors
import java.io.File

private val DefaultCategories =
  listOf(
    "General",
    "Microcontrollers",
    "Resistors",
    "Capacitors",
    "Optoelectronics",
    "Semiconductors",
    "Instruments",
    "Prototyping",
    "Sensors",
    "Cables & Wires",
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ComponentEditorSheet(
  editingComponent: InventoryEntity? = null,
  defaultThreshold: Int = 2,
  onSaveAdd: (String, String, Int, String, Int, String, String?, (Boolean, String) -> Unit) -> Unit,
  onSaveEdit: (Long, String, String, String, Int, String, String?, (Boolean, String) -> Unit) -> Unit,
  onClearReferencePhoto: ((Long) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val strings = LocalStrings.current
  val colors = LocalLabStockColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEdit = editingComponent != null

  var name by remember(editingComponent) { mutableStateOf(editingComponent?.componentName.orEmpty()) }
  var category by remember(editingComponent) {
    mutableStateOf(editingComponent?.category ?: "General")
  }
  var totalQtyText by remember(editingComponent) {
    mutableStateOf(editingComponent?.totalQuantity?.toString() ?: "10")
  }
  var unit by remember(editingComponent) { mutableStateOf(editingComponent?.unit ?: "pcs") }
  var thresholdText by remember(editingComponent) {
    mutableStateOf((editingComponent?.lowStockThreshold ?: defaultThreshold).toString())
  }
  var description by remember(editingComponent) {
    mutableStateOf(editingComponent?.description.orEmpty())
  }
  var referencePhotoPath by remember(editingComponent) {
    mutableStateOf(editingComponent?.referenceImagePath)
  }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val dir = File(context.filesDir, "ref_photos").apply { mkdirs() }
        val dest = File(dir, "ref_${System.currentTimeMillis()}.jpg")
        val copied =
          runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
              dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
          }
        copied.onSuccess { referencePhotoPath = it }
      }
    }

  val photoBitmap =
    remember(referencePhotoPath) {
      val path = referencePhotoPath ?: return@remember null
      val f = File(path)
      if (!f.exists()) null
      else BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 4 })
    }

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
        text = if (isEdit) strings.navInventory else strings.addComponent,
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
        label = { Text(strings.componentNameLabel) },
        placeholder = { Text("Arduino Uno, Resistor, Multimeter…") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("component_name_input"),
      )

      if (!isEdit) {
        OutlinedTextField(
          value = totalQtyText,
          onValueChange = {
            totalQtyText = it.filter { c -> c.isDigit() }
            errorMsg = null
          },
          label = { Text(strings.componentQtyLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth().testTag("component_qty_input"),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = unit,
          onValueChange = { unit = it },
          label = { Text(strings.unitLabel) },
          placeholder = { Text("pcs / box / set") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = thresholdText,
          onValueChange = { thresholdText = it.filter { c -> c.isDigit() } },
          label = { Text(strings.lowThresholdLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = fieldColors,
          modifier = Modifier.weight(1f),
        )
      }

      Text(
        text = strings.categoryOptionalLabel,
        style = MaterialTheme.typography.labelLarge,
        color = colors.inkSecondary,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DefaultCategories.forEach { cat ->
          FilterChip(
            selected = category.equals(cat, ignoreCase = true),
            onClick = { category = cat },
            label = { Text(cat) },
          )
        }
      }
      OutlinedTextField(
        value = category,
        onValueChange = { category = it },
        label = { Text(strings.categoryOptionalLabel) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth(),
      )

      // Optional Reference Photo for offline Photo-Assisted Return Matching
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.subCardFill,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (photoBitmap != null) {
            Image(
              bitmap = photoBitmap.asImageBitmap(),
              contentDescription = strings.capturedPhotoLabel,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.referencePhotoTitle,
              style = MaterialTheme.typography.labelLarge,
              color = colors.inkPrimary,
            )
            Text(
              text =
                if (photoBitmap != null) strings.referencePhotoAdded else strings.referencePhotoHint,
              style = MaterialTheme.typography.bodySmall,
              color = colors.inkSecondary,
            )
          }
          if (photoBitmap != null) {
            IconButton(
              onClick = {
                referencePhotoPath = null
                editingComponent?.id?.let { id -> onClearReferencePhoto?.invoke(id) }
              }
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Remove photo",
                tint = colors.lowStock,
              )
            }
          }
          IconButton(
            onClick = {
              photoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
          ) {
            Icon(
              imageVector = Icons.Filled.AddPhotoAlternate,
              contentDescription = "Pick reference photo",
              tint = colors.inkPrimary,
            )
          }
        }
      }

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.descriptionOptionalLabel) },
        shape = RoundedCornerShape(16.dp),
        minLines = 1,
        maxLines = 3,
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
          onClick = {
            val threshold = thresholdText.toIntOrNull() ?: defaultThreshold
            if (isEdit) {
              onSaveEdit(
                editingComponent!!.id,
                name,
                category,
                unit,
                threshold,
                description,
                referencePhotoPath,
              ) { ok, msg ->
                if (ok) onDismiss() else errorMsg = msg
              }
            } else {
              val qty = totalQtyText.toIntOrNull() ?: -1
              if (qty < 0) {
                errorMsg = strings.invalidQtyError
                return@GlassPrimaryButton
              }
              onSaveAdd(
                name,
                category,
                qty,
                unit,
                threshold,
                description,
                referencePhotoPath,
              ) { ok, msg ->
                if (ok) onDismiss() else errorMsg = msg
              }
            }
          },
          modifier = Modifier.weight(1.3f).testTag("save_component_button"),
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}
