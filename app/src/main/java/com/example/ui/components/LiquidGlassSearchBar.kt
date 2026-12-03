package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.models.UniversalSearchResults
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.GlassSectionDivider
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.NeumorphicLightPalette
import com.example.ui.theme.neumorphicDebossed
import com.example.ui.theme.neumorphicExtruded
import dev.chrisbanes.haze.HazeState

/**
 * Tactile recessed/carved debossed universal search bar (#DFDDD8 in Light / #17191C in Dark)
 * with extruded dropdown result sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalLiquidGlassSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  searchResults: UniversalSearchResults,
  recentSearches: List<String>,
  onClearHistory: () -> Unit,
  onStudentClick: (Long) -> Unit,
  onComponentClick: (Long) -> Unit,
  hazeState: HazeState,
  modifier: Modifier = Modifier,
) {
  val config = LocalGlassDesignConfig.current
  val colors = LocalLabStockColors.current
  val strings = LocalStrings.current
  val focusManager = LocalFocusManager.current
  val focusRequester = remember { FocusRequester() }
  var isFocused by remember { mutableStateOf(false) }

  val horizontalInset by
    animateDpAsState(
      targetValue = if (isFocused) 0.dp else 2.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "search_expand_inset",
    )

  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = horizontalInset)
  ) {
    // Carved / Debossed matte search channel
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .neumorphicDebossed(
            cornerRadius = GlassDesignTokens.RadiusSearch,
            depth = 3.dp,
            blurRadius = 6.dp,
            focused = isFocused,
          )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .neumorphicExtruded(
                cornerRadius = 18.dp,
                surfaceColor =
                  if (isFocused) colors.ceruleanSoft
                  else colors.glassFill,
                shadowScale = 0.65f,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = strings.searchPlaceholder,
            tint =
              if (isFocused) colors.cerulean
              else if (colors.isDark) colors.inkSecondary
              else NeumorphicLightPalette.IconSlate,
            modifier = Modifier.size(19.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text(
              text = strings.searchPlaceholder,
              style = MaterialTheme.typography.bodyLarge,
              color = colors.inkSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.inkPrimary),
            cursorBrush = SolidColor(colors.cerulean),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
              KeyboardActions(
                onSearch = {
                  onSubmitSearch(query)
                  focusManager.clearFocus()
                }
              ),
            modifier =
              Modifier.fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag("universal_search_input"),
          )
        }

        AnimatedVisibility(
          visible = query.isNotEmpty() || isFocused,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          IconButton(
            onClick = {
              if (query.isNotEmpty()) {
                onQueryChange("")
              } else {
                isFocused = false
                focusManager.clearFocus()
              }
            },
            modifier = Modifier.testTag("clear_search_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = if (query.isNotEmpty()) "Clear" else "Close",
              tint = colors.inkSecondary,
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = (isFocused && recentSearches.isNotEmpty()) || query.isNotBlank(),
      enter =
        if (config.reduceMotion) fadeIn()
        else fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
      exit = if (config.reduceMotion) fadeOut() else fadeOut() + shrinkVertically(),
    ) {
      LiquidGlassSurface(
        hazeState = hazeState,
        cornerRadius = 24.dp,
        elevation = 14.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      ) {
        if (query.isBlank()) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.recentSearchesLabel,
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkSecondary,
              )
              TextButton(onClick = onClearHistory) {
                Text(strings.clearLabel, color = colors.cerulean)
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              recentSearches.forEach { term ->
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = colors.subCardFill,
                  modifier =
                    Modifier.clip(RoundedCornerShape(20.dp)).clickable { onQueryChange(term) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.History,
                      contentDescription = null,
                      tint = colors.cerulean,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = term,
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.inkPrimary,
                    )
                  }
                }
              }
            }
          }
        } else if (searchResults.isEmpty) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = String.format(strings.noSearchResultsFmt, query.trim()),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
            )
          }
        } else {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (searchResults.students.isNotEmpty()) {
              Text(
                text = "${strings.navStudents} (${searchResults.students.size})",
                style = MaterialTheme.typography.labelMedium,
                color = colors.indigo,
              )
              searchResults.students.forEach { hit ->
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = colors.subCardFill,
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(18.dp))
                      .clickable {
                        onSubmitSearch(query)
                        focusManager.clearFocus()
                        onStudentClick(hit.studentId)
                      },
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier =
                          Modifier.size(34.dp)
                            .clip(CircleShape)
                            .background(colors.glassFill),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Person,
                          contentDescription = null,
                          tint = colors.indigo,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = hit.studentName,
                          style = MaterialTheme.typography.titleMedium,
                          color = colors.inkPrimary,
                        )
                        Text(
                          text = "Roll No. ${hit.rollNumber} • ${hit.trade}",
                          style = MaterialTheme.typography.bodySmall,
                          color = colors.inkSecondary,
                        )
                      }
                    }
                    if (hit.activeHoldings.isNotEmpty()) {
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = "${strings.currentlyIssued}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.issued,
                      )
                      hit.activeHoldings.forEach { holding ->
                        Text(
                          text =
                            "• ${holding.componentName} (${holding.outstandingQuantity} ${holding.unit})",
                          style = MaterialTheme.typography.bodySmall,
                          color = colors.inkPrimary,
                        )
                      }
                    }
                  }
                }
              }
            }

            if (searchResults.students.isNotEmpty() && searchResults.components.isNotEmpty()) {
              GlassSectionDivider()
            }

            if (searchResults.components.isNotEmpty()) {
              Text(
                text = "${strings.navInventory} (${searchResults.components.size})",
                style = MaterialTheme.typography.labelMedium,
                color = colors.cerulean,
              )
              searchResults.components.forEach { hit ->
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = colors.subCardFill,
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(18.dp))
                      .clickable {
                        onSubmitSearch(query)
                        focusManager.clearFocus()
                        onComponentClick(hit.componentId)
                      },
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier =
                          Modifier.size(34.dp)
                            .clip(CircleShape)
                            .background(colors.glassFill),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Memory,
                          contentDescription = null,
                          tint = colors.cerulean,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = hit.componentName,
                          style = MaterialTheme.typography.titleMedium,
                          color = colors.inkPrimary,
                        )
                        if (hit.category.isNotBlank()) {
                          Text(
                            text = hit.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                          )
                        }
                      }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      StockMetricPill(
                        label = "${strings.totalComponents}: ${hit.totalQuantity}",
                        bg = colors.glassFill,
                        fg = colors.inkPrimary,
                      )
                      StockMetricPill(
                        label = "${strings.available}: ${hit.availableQuantity}",
                        bg =
                          if (hit.availableQuantity <= hit.lowStockThreshold)
                            colors.lowStockSoft
                          else colors.mintSoft,
                        fg =
                          if (hit.availableQuantity <= hit.lowStockThreshold)
                            colors.lowStock
                          else colors.mint,
                      )
                      StockMetricPill(
                        label = "${strings.currentlyIssued}: ${hit.issuedQuantity}",
                        bg = colors.issuedSoft,
                        fg = colors.issued,
                      )
                    }
                    if (hit.currentHolders.isNotEmpty()) {
                      Spacer(modifier = Modifier.height(6.dp))
                      hit.currentHolders.forEach { holder ->
                        Text(
                          text =
                            "• ${holder.studentName} (Roll ${holder.rollNumber}) — ${holder.outstandingQuantity} ${holder.unit}",
                          style = MaterialTheme.typography.bodySmall,
                          color = colors.inkPrimary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StockMetricPill(label: String, bg: Color, fg: Color) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(10.dp))
        .background(bg)
        .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
    )
  }
}
