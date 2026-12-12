package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.res.stringResource
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.ui.language.LanguageDialog
import com.reyaz.islamiccalendar.utils.rateApp
import com.reyaz.islamiccalendar.utils.shareApp

/**
 * Three dot menu. [onShareMonth] is null while there is no month to share.
 * [onAboutClick] opens the About screen.
 */
@Composable
fun MoreOptionsMenu(onShareMonth: (() -> Unit)?, onAboutClick: () -> Unit) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showLanguages by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.share_month)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_image), contentDescription = null) },
                enabled = onShareMonth != null,
                onClick = {
                    expanded = false
                    onShareMonth?.invoke()
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.share_app)) },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.shareApp()
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.rate_app)) },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.rateApp()
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.language)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_language), contentDescription = null) },
                onClick = {
                    expanded = false
                    showLanguages = true
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.about)) },
                leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                onClick = {
                    expanded = false
                    onAboutClick()
                }
            )
        }
    }
    if (showLanguages) {
        LanguageDialog(onDismiss = { showLanguages = false })
    }
}
