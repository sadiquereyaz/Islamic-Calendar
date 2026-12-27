package com.reyaz.islamiccalendar.ui.screen.about

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reyaz.islamiccalendar.BuildConfig
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.data.remote.DeveloperPhotoLoader
import com.reyaz.islamiccalendar.ui.text.hijriMonthNames
import com.reyaz.islamiccalendar.utils.DEVELOPER_EMAIL
import com.reyaz.islamiccalendar.utils.DEVELOPER_LINKEDIN
import com.reyaz.islamiccalendar.utils.DEVELOPER_NAME
import com.reyaz.core.ui.emailDeveloper
import com.reyaz.islamiccalendar.utils.PRIVACY_POLICY_URL
import com.reyaz.core.ui.openLink
import org.koin.compose.koinInject

/** About screen: the developer first, then what the Islamic (Hijri) calendar is. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(com.reyaz.core.ui.R.string.about), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item { SectionTitle(stringResource(com.reyaz.core.ui.R.string.about_the_developer)) }
            item { DeveloperCard() }
            item { SectionTitle(stringResource(R.string.about_the_app), modifier = Modifier.padding(top = 12.dp)) }
            item {
                Text(
                    text = stringResource(R.string.app_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.contentWidth()
                )
            }
            items(HIJRI_TOPICS.size) { index -> TopicCard(HIJRI_TOPICS[index]) }
            item { MonthsCard() }
            item {
                ContactLink(
                    text = stringResource(com.reyaz.core.ui.R.string.privacy_policy),
                    modifier = Modifier.padding(top = 16.dp)
                ) { context.openLink(PRIVACY_POLICY_URL) }
            }
            item {
                Text(
                    text = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }
    }
}

/** Keeps long text readable on tablets and in landscape. */
private fun Modifier.contentWidth(): Modifier = widthIn(max = 600.dp).fillMaxWidth()

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .contentWidth()
            .semantics { heading() }
    )
}

@Composable
private fun DeveloperCard(photoLoader: DeveloperPhotoLoader = koinInject()) {
    val context = LocalContext.current
    // Null until a photo is loaded, and offline on a first visit: the bundled one shows instead.
    val photo by produceState<ImageBitmap?>(initialValue = null, photoLoader) {
        photoLoader.cached()?.let { value = it.asImageBitmap() }
        photoLoader.latest()?.let { value = it.asImageBitmap() }
    }
    Card(modifier = Modifier.contentWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Image(
                painter = photo?.let { BitmapPainter(it) }
                    ?: painterResource(com.reyaz.core.ui.R.drawable.developer_photo),
                contentDescription = stringResource(com.reyaz.core.ui.R.string.developer_photo_description, DEVELOPER_NAME),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DEVELOPER_NAME,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContactLink(stringResource(R.string.linkedin).lowercase()) { context.openLink(DEVELOPER_LINKEDIN) }
                    Spacer(Modifier.width(4.dp))
                    ContactLink(DEVELOPER_EMAIL, modifier = Modifier.weight(1f, fill = false)) { context.emailDeveloper(DEVELOPER_EMAIL, context.getString(R.string.app_name)) }
                }
            }
        }
    }
}

/** An underlined link, the way contact details read on a business card. */
@Composable
private fun ContactLink(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontStyle = FontStyle.Italic,
            textDecoration = TextDecoration.Underline
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    )
}

@Composable
private fun TopicCard(topic: Topic) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.contentWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(topic.title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(8.dp))
            topic.paragraphs.forEach { paragraph ->
                Text(
                    text = stringResource(paragraph),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            topic.points.forEach { point -> Bullet(stringResource(point)) }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(modifier = Modifier.padding(bottom = 4.dp)) {
        Text(text = "•", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MonthsCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.contentWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.twelve_months),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(8.dp))
            hijriMonthNames().forEachIndexed { index, name ->
                if (index > 0) HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(28.dp)
                    )
                    Column {
                        Text(text = name, style = MaterialTheme.typography.bodyLarge)
                        HIJRI_MONTH_NOTES[index]?.let {
                            Text(
                                text = stringResource(it),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
