package com.reyaz.namaztime.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reyaz.namaztime.R
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState
import kotlinx.coroutines.launch

/**
 * The times worked out for where the phone is, then the user's masjids, then a way to add one. Holding a masjid,
 * or tapping the open one again, edits it.
 */
@Composable
fun MasjidTabs(
    state: MasjidState,
    /** The masjids whose times may have changed. */
    inQuestion: Set<String>,
    onSelect: (String?) -> Unit,
    onEdit: (Masjid) -> Unit,
    onStillRight: (Masjid) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .selectableGroup()
    ) {
        Pill(stringResource(R.string.tab_automatic), isSelected = state.selected == null, icon = R.drawable.ic_clock) { onSelect(null) }
        state.masjids.forEach { masjid ->
            val isSelected = masjid.id == state.selectedId
            Pill(
                text = masjid.name,
                isSelected = isSelected,
                holdLabel = stringResource(R.string.masjid_edit, masjid.name),
                onHold = { onEdit(masjid) }
            ) { if (isSelected) onEdit(masjid) else onSelect(masjid.id) }
            if (masjid.id in inQuestion) TimesQuestion(onUpdate = { onEdit(masjid) }, onStillRight = { onStillRight(masjid) })
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAdd)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp)
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = Sun, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.masjid_add), style = MaterialTheme.typography.labelLarge, color = Sun)
        }
    }
}

/** A word in a thin outline, filled with a little light when it is open. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Pill(
    text: String,
    isSelected: Boolean,
    @DrawableRes icon: Int? = null,
    /** What [onHold] does, for screen readers. */
    holdLabel: String? = null,
    onHold: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val fill by animateColorAsState(Color.White.copy(alpha = if (isSelected) 0.18f else 0f), label = "fill")
    val line by animateColorAsState(Color.White.copy(alpha = if (isSelected) 0f else 0.35f), label = "line")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .semantics { selected = isSelected }
            .combinedClickable(role = Role.Tab, onLongClickLabel = holdLabel, onLongClick = onHold, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .widthIn(max = 200.dp)
                .background(fill, CircleShape)
                .border(1.dp, line, CircleShape)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A small sign that asks, when tapped, about times that are a month old or that the azaan has overtaken. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimesQuestion(onUpdate: () -> Unit, onStillRight: () -> Unit) {
    val tooltip = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberRichTooltipPositionProvider(),
        state = tooltip,
        tooltip = {
            RichTooltip(
                colors = TooltipDefaults.richTooltipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                action = {
                    Row {
                        for ((label, action) in listOf(R.string.masjid_still_right to onStillRight, R.string.masjid_update to onUpdate)) {
                            TextButton(
                                onClick = {
                                    tooltip.dismiss()
                                    action()
                                }
                            ) { Text(stringResource(label)) }
                        }
                    }
                }
            ) { Text(stringResource(R.string.masjid_changed), style = MaterialTheme.typography.bodyMedium) }
        }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 40.dp, height = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { scope.launch { tooltip.show() } }
        ) {
            Icon(
                painterResource(R.drawable.ic_question),
                contentDescription = stringResource(R.string.masjid_changed),
                tint = Sun,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
