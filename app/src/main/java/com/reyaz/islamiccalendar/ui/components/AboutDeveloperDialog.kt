package com.reyaz.islamiccalendar.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.BuildConfig
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.utils.DEVELOPER_EMAIL
import com.reyaz.islamiccalendar.utils.DEVELOPER_GITHUB
import com.reyaz.islamiccalendar.utils.DEVELOPER_LINKEDIN
import com.reyaz.islamiccalendar.utils.DEVELOPER_NAME
import com.reyaz.islamiccalendar.utils.emailDeveloper
import com.reyaz.islamiccalendar.utils.openLink

@Composable
fun AboutDeveloperDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Image(
                painter = painterResource(R.drawable.developer_photo),
                contentDescription = "Photo of $DEVELOPER_NAME",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
            )
        },
        title = { Text(text = DEVELOPER_NAME) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                ContactRow("Email", DEVELOPER_EMAIL) { context.emailDeveloper() }
                ContactRow("LinkedIn", DEVELOPER_LINKEDIN.shortUrl()) {
                    context.openLink(DEVELOPER_LINKEDIN)
                }
                ContactRow("GitHub", DEVELOPER_GITHUB.shortUrl()) {
                    context.openLink(DEVELOPER_GITHUB)
                }
                Text(
                    text = "App version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = "Close") }
        }
    )
}

@Composable
private fun ContactRow(label: String, value: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, color = MaterialTheme.colorScheme.primary)
    }
}

private fun String.shortUrl(): String =
    removePrefix("https://").removePrefix("www.").trimEnd('/')
