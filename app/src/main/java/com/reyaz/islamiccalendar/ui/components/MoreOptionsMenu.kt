package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Email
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
import com.reyaz.core.ui.openLink
import com.reyaz.core.ui.rateApp
import com.reyaz.core.ui.shareApp
import com.reyaz.islamiccalendar.utils.appDetails

private const val FEEDBACK_FORM_URL = "https://forms.gle/44xgWYQG4TnDi5ko7"

/** Three dot menu. [onShareMonth] is null while there is no month to share. Language and About are in Settings. */
@Composable
fun MoreOptionsMenu(onShareMonth: (() -> Unit)?) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(com.reyaz.core.ui.R.string.more_options))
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
                text = { Text(text = stringResource(com.reyaz.core.ui.R.string.share_app)) },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.shareApp(context.appDetails())
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(com.reyaz.core.ui.R.string.rate_app)) },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.rateApp()
                }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(com.reyaz.core.ui.R.string.feedback)) },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                onClick = {
                    expanded = false
                    context.openLink(FEEDBACK_FORM_URL)
                }
            )
        }
    }
}
