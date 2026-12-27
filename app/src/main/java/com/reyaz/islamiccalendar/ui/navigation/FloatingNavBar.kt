package com.reyaz.islamiccalendar.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val BAR_HEIGHT = 62.dp
private val BAR_MARGIN = 16.dp
private val BAR_SHAPE = RoundedCornerShape(31.dp)
private val ITEM_SHAPE = RoundedCornerShape(25.dp)

/** Room to leave at the end of scrolling content, so its last item can scroll clear of the bar. */
val FloatingNavBarSpace = BAR_HEIGHT + BAR_MARGIN * 2

class FloatingNavItem(val label: String, val icon: Painter)

/**
 * A pill-shaped bar that floats above the content with a soft shadow. Each tab shows its icon
 * over its name, and the selected one sits on a rounded, tinted background.
 *
 * Scrolling content fades out just above the bar, so it never shows around the bar or behind
 * the system navigation buttons.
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(colors.background.copy(alpha = 0f), colors.background),
                        startY = 0f,
                        endY = BAR_MARGIN.toPx()
                    )
                )
            }
    ) {
        Surface(
            shape = BAR_SHAPE,
            color = colors.surfaceContainerHighest,
            tonalElevation = 3.dp,
            // Keeps the edge visible on a dark background, where a shadow barely shows.
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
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
                            verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(5.dp)
                    .selectableGroup()
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val background by animateColorAsState(
                        if (selected) colors.secondaryContainer else colors.secondaryContainer.copy(alpha = 0f),
                        label = "tab background"
                    )
                    val content by animateColorAsState(
                        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                        label = "tab content"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(ITEM_SHAPE)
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
                    ) {
                        Icon(
                            painter = item.icon,
                            contentDescription = null,
                            tint = content,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = item.label,
                            color = content,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
