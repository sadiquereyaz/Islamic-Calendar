package com.reyaz.islamiccalendar.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val BAR_HEIGHT = 64.dp
private val BAR_MARGIN = 16.dp
private val BAR_SHAPE = RoundedCornerShape(32.dp)

/** Room to leave at the end of scrolling content, so its last item can scroll clear of the bar. */
val FloatingNavBarSpace = BAR_HEIGHT + BAR_MARGIN * 2

class FloatingNavItem(val label: String, val icon: Painter)

/**
 * A pill-shaped bar that floats above the content with a soft shadow. The selected tab grows
 * into a tinted capsule with its label; the others show just their icon.
 */
@Composable
fun FloatingNavBar(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = BAR_SHAPE,
        color = colors.surfaceContainerHighest,
        tonalElevation = 3.dp,
        // Keeps the edge visible on a dark background, where a shadow barely shows.
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = BAR_MARGIN)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .shadow(
                elevation = 16.dp,
                shape = BAR_SHAPE,
                ambientColor = colors.primary.copy(alpha = 0.25f),
                spotColor = colors.primary.copy(alpha = 0.35f)
            )
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp)
                .selectableGroup()
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val background by animateColorAsState(
                    if (selected) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f),
                    label = "tab background"
                )
                val content by animateColorAsState(
                    if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    label = "tab content"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(background)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                        )
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        painter = item.icon,
                        contentDescription = if (selected) null else item.label,
                        tint = content,
                        modifier = Modifier.size(22.dp)
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn() + expandHorizontally(spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut() + shrinkHorizontally(spring(stiffness = Spring.StiffnessMediumLow))
                    ) {
                        Text(
                            text = item.label,
                            color = content,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
