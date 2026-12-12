package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.utils.rateApp
import com.reyaz.islamiccalendar.utils.shareApp

/** Three dot menu. [onShareMonth] is null while there is no month to share. */
@Composable
fun MoreOptionsMenu(onShareMonth: (() -> Unit)?) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = "Share month") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_image), contentDescription = null) },
                enabled = onShareMonth != null,
                onClick = {
                    expanded = false
                    onShareMonth?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text(text = "Share app") },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.shareApp()
                }
            )
            DropdownMenuItem(
                text = { Text(text = "Rate this app") },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.rateApp()
                }
            )
            DropdownMenuItem(
                text = { Text(text = "About the developer") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                onClick = {
                    expanded = false
                    showAbout = true
                }
            )
        }
    }

    if (showAbout) AboutDeveloperDialog(onDismiss = { showAbout = false })
}
