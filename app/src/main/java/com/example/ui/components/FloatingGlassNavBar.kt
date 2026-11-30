package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CeruleanDeep
import com.example.ui.theme.CeruleanSoft
import com.example.ui.theme.GlassDesignTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.LightAuroraPalette
import com.example.ui.theme.LocalGlassDesignConfig
import com.example.ui.theme.LocalStrings
import dev.chrisbanes.haze.HazeState

enum class TopDestination(
  val testTag: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  HOME("nav_home", Icons.Filled.Home, Icons.Outlined.Home),
  INVENTORY("nav_inventory", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
  STUDENTS("nav_students", Icons.Filled.Group, Icons.Outlined.Group),
  HISTORY("nav_history", Icons.Filled.History, Icons.Outlined.History),
}

@Composable
fun FloatingGlassNavBar(
  currentDestination: TopDestination,
  onNavigate: (TopDestination) -> Unit,
  hazeState: HazeState,
  modifier: Modifier = Modifier,
) {
  val config = LocalGlassDesignConfig.current
  val strings = LocalStrings.current
  val items = TopDestination.entries
  val selectedIndex = items.indexOf(currentDestination).coerceAtLeast(0)

  fun labelFor(dest: TopDestination): String =
    when (dest) {
      TopDestination.HOME -> strings.navHome
      TopDestination.INVENTORY -> strings.navInventory
      TopDestination.STUDENTS -> strings.navStudents
      TopDestination.HISTORY -> strings.navHistory
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    LiquidGlassSurface(
      hazeState = hazeState,
      cornerRadius = GlassDesignTokens.RadiusCapsule,
      surfaceAlpha = 0.42f,
      blurRadius = GlassDesignTokens.BlurChrome,
      elevation = GlassDesignTokens.ElevationChrome,
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().height(68.dp),
    ) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val segmentWidth = maxWidth / items.size
        val pillOffset by
          animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec =
              spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
              ),
            label = "nav_pill_offset",
          )

        // Luminous glass capsule active pill
        Box(
          modifier =
            Modifier.offset(x = pillOffset)
              .width(segmentWidth)
              .fillMaxHeight()
              .clip(RoundedCornerShape(28.dp))
              .background(
                if (config.highContrast) {
                  Brush.linearGradient(listOf(CeruleanSoft, CeruleanSoft))
                } else {
                  LightAuroraPalette.ActiveCapsuleBrush
                }
              )
              .border(
                border =
                  BorderStroke(
                    width = 1.dp,
                    color =
                      if (config.highContrast) CeruleanDeep
                      else Color.White.copy(alpha = 0.95f),
                  ),
                shape = RoundedCornerShape(28.dp),
              )
        )

        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items.forEach { destination ->
            val isSelected = destination == currentDestination
            val label = labelFor(destination)
            val tint by
              animateColorAsState(
                targetValue = if (isSelected) CeruleanDeep else InkMuted,
                label = "nav_item_tint",
              )
            val iconScale by
              animateFloatAsState(
                targetValue = if (isSelected && !config.reduceMotion) 1.08f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "nav_icon_scale",
              )

            Column(
              modifier =
                Modifier.weight(1f)
                  .fillMaxHeight()
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(28.dp))
                  .testTag(destination.testTag)
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = { onNavigate(destination) },
                  ),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector =
                  if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = label,
                tint = tint,
                modifier =
                  Modifier.size(22.dp).graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                  },
              )
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
