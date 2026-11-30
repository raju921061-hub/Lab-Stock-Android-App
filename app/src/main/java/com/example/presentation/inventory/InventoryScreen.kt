package com.example.presentation.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.entities.InventoryEntity
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.CeruleanSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IssuedOrange
import com.example.ui.theme.IssuedOrangeSoft
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.LowStockCoral
import com.example.ui.theme.LowStockCoralSoft
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessSoft
import dev.chrisbanes.haze.HazeState

enum class InventorySort {
  ALPHABETICAL,
  AVAILABLE_ASC,
  AVAILABLE_DESC,
}

@Composable
fun InventoryScreen(
  components: List<InventoryEntity>,
  hazeState: HazeState,
  onAddComponent: () -> Unit,
  onComponentClick: (Long) -> Unit,
  onQuickIncreaseStock: (InventoryEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("All") }
  var onlyLowStock by remember { mutableStateOf(false) }
  var sortMode by remember { mutableStateOf(InventorySort.ALPHABETICAL) }

  val categories =
    remember(components) {
      listOf("All") + components.map { it.category }.distinct().sorted()
    }

  val filteredComponents =
    remember(components, searchQuery, selectedCategory, onlyLowStock, sortMode) {
      components
        .filter { item ->
          val matchesSearch =
            searchQuery.isBlank() ||
              item.componentName.contains(searchQuery, ignoreCase = true) ||
              item.category.contains(searchQuery, ignoreCase = true) ||
              item.description.contains(searchQuery, ignoreCase = true)
          val matchesCategory =
            selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
          val matchesLowStock = !onlyLowStock || item.isLowStock
          matchesSearch && matchesCategory && matchesLowStock
        }
        .let { list ->
          when (sortMode) {
            InventorySort.ALPHABETICAL -> list.sortedBy { it.componentName.lowercase() }
            InventorySort.AVAILABLE_ASC -> list.sortedBy { it.availableQuantity }
            InventorySort.AVAILABLE_DESC -> list.sortedByDescending { it.availableQuantity }
          }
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
              text = strings.navInventory,
              style = MaterialTheme.typography.headlineMedium,
              color = InkPrimary,
            )
            Text(
              text =
                "${components.size} ${strings.typesLabel} • ${components.sumOf { it.totalQuantity }} ${strings.unitsLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
            )
          }
          GlassPrimaryButton(
            text = strings.addComponent,
            icon = Icons.Filled.Add,
            onClick = onAddComponent,
            modifier = Modifier.testTag("inventory_add_button"),
          )
        }
      }

      item {
        LiquidGlassSurface(
          hazeState = hazeState,
          cornerRadius = 22.dp,
          surfaceAlpha = 0.56f,
          modifier = Modifier.fillMaxWidth(),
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
            placeholder = { Text(strings.searchComponents) },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().testTag("inventory_search_input"),
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = false,
            onClick = {
              val nextIdx = (InventorySort.entries.indexOf(sortMode) + 1) % InventorySort.entries.size
              sortMode = InventorySort.entries[nextIdx]
            },
            leadingIcon = {
              Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = {
              Text(
                when (sortMode) {
                  InventorySort.ALPHABETICAL -> strings.sortAlphabetical
                  InventorySort.AVAILABLE_ASC -> strings.sortLowStock
                  InventorySort.AVAILABLE_DESC -> strings.sortHighStock
                }
              )
            },
          )
          FilterChip(
            selected = onlyLowStock,
            onClick = { onlyLowStock = !onlyLowStock },
            leadingIcon = {
              Icon(
                Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (onlyLowStock) LowStockCoral else InkSecondary,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(strings.lowStock) },
          )
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat) },
            )
          }
        }
      }

      if (filteredComponents.isEmpty()) {
        item {
          EmptyStateGlassCard(
            imageRes = R.drawable.img_empty_inventory,
            title =
              if (components.isEmpty()) strings.emptyInventoryMessage
              else strings.noMatchingComponents,
            subtitle =
              if (components.isEmpty()) strings.emptyInventorySubtitle
              else strings.noMatchingComponentsSubtitle,
            hazeState = hazeState,
            primaryActionLabel = if (components.isEmpty()) strings.emptyInventoryCta else null,
            onPrimaryAction = if (components.isEmpty()) onAddComponent else null,
          )
        }
      } else {
        items(filteredComponents, key = { it.id }) { component ->
          InventoryGlassCard(
            component = component,
            hazeState = hazeState,
            onClick = { onComponentClick(component.id) },
            onQuickAddStock = { onQuickIncreaseStock(component) },
          )
        }
      }
    }
  }
}

@Composable
private fun InventoryGlassCard(
  component: InventoryEntity,
  hazeState: HazeState,
  onClick: () -> Unit,
  onQuickAddStock: () -> Unit,
) {
  val strings = LocalStrings.current
  LiquidGlassSurface(
    hazeState = hazeState,
    cornerRadius = 22.dp,
    surfaceAlpha = 0.58f,
    accentBorderColor = if (component.isLowStock) LowStockCoral else null,
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("component_card_${component.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (component.isLowStock) LowStockCoralSoft else CeruleanSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Memory,
            contentDescription = null,
            tint = if (component.isLowStock) LowStockCoral else CeruleanDeep,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = component.componentName,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
          )
          Text(
            text = component.category,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
          )
        }
        IconButton(onClick = onQuickAddStock) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "+1",
            tint = CeruleanDeep,
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        InventoryStatBadge(
          label = "${strings.totalComponents}: ${component.totalQuantity}",
          bg = Color.White.copy(alpha = 0.8f),
          fg = InkPrimary,
        )
        InventoryStatBadge(
          label = "${strings.available}: ${component.availableQuantity}",
          bg = if (component.isLowStock) LowStockCoralSoft else MintSuccessSoft,
          fg = if (component.isLowStock) LowStockCoral else MintSuccess,
        )
        InventoryStatBadge(
          label = "${strings.currentlyIssued}: ${component.issuedQuantity}",
          bg = IssuedOrangeSoft,
          fg = IssuedOrange,
        )
        if (component.isLowStock) {
          InventoryStatBadge(
            label = "LOW",
            bg = LowStockCoral,
            fg = Color.White,
          )
        }
      }
      if (component.description.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = component.description,
          style = MaterialTheme.typography.bodySmall,
          color = InkMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun InventoryStatBadge(label: String, bg: Color, fg: Color) {
  Surface(shape = RoundedCornerShape(10.dp), color = bg) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
    )
  }
}
