package com.reyaz.namaztime.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reyaz.namaztime.R
import com.reyaz.namaztime.masjid.Masjid
import com.reyaz.namaztime.masjid.MasjidState

/** The times worked out for where the phone is, under the city's name when [placeName] is known, then the user's masjids, then a way to add one. The open masjid can be edited. */
@Composable
fun MasjidTabs(
    state: MasjidState,
    placeName: String?,
    onSelect: (String?) -> Unit,
    onEdit: (Masjid) -> Unit,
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
        Pill(placeName ?: stringResource(R.string.tab_automatic), isSelected = state.selected == null, icon = R.drawable.ic_pin) { onSelect(null) }
        state.masjids.forEach { masjid ->
            val isSelected = masjid.id == state.selectedId
            Pill(masjid.name, isSelected) { onSelect(masjid.id) }
            if (isSelected) SmallButton(R.drawable.ic_edit, stringResource(R.string.masjid_edit, masjid.name)) { onEdit(masjid) }
        }
        if (state.masjids.isEmpty()) {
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
        } else {
            SmallButton(R.drawable.ic_add, stringResource(R.string.masjid_add), onAdd)
        }
    }
}

@Composable
private fun SmallButton(icon: Int, label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = Sun, modifier = Modifier.size(18.dp))
    }
}

/** A word in a thin outline, filled with a little light when it is open. */
@Composable
internal fun Pill(text: String, isSelected: Boolean, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val fill by animateColorAsState(Color.White.copy(alpha = if (isSelected) 0.18f else 0f), label = "fill")
    val line by animateColorAsState(Color.White.copy(alpha = if (isSelected) 0f else 0.35f), label = "line")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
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

/** Asks about times that are a month old, or that the azaan has overtaken. */
@Composable
fun MasjidChangedHint(onUpdate: () -> Unit, onStillRight: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 28.dp)) {
        Text(stringResource(R.string.masjid_changed), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            for ((label, action) in listOf(R.string.masjid_update to onUpdate, R.string.masjid_still_right to onStillRight)) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = action)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = Sun)
                }
            }
        }
    }
}
