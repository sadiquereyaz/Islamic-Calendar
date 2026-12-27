package com.reyaz.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** The developer's photo and name, and how to reach them. An email is about [appName]. */
@Composable
fun DeveloperDetails(appName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.developer_photo),
            contentDescription = stringResource(R.string.developer_photo_description, Developer.NAME),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(112.dp).clip(CircleShape)
        )
        Text(
            text = Developer.NAME,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )
        Contact("LinkedIn") { context.openLink(Developer.LINKEDIN_URL) }
        Contact(Developer.EMAIL) { context.emailDeveloper(Developer.EMAIL, appName) }
    }
}

@Composable
private fun Contact(text: String, onClick: () -> Unit) = Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp)
        .padding(horizontal = 24.dp)
) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
}
