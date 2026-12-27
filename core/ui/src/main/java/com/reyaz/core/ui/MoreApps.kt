package com.reyaz.core.ui

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The developer's apps, with the id each has on the Play Store. */
enum class PromotedApp(
    val packageName: String,
    @get:StringRes val label: Int,
    @get:DrawableRes val icon: Int,
    @get:ColorRes val iconBackground: Int,
    /** Drawn over the colour, for an icon with more than that behind it. */
    @get:DrawableRes val iconBackdrop: Int? = null
) {
    HIJRI_CALENDAR(
        "com.reyaz.islamiccalendar", R.string.app_hijri_calendar, R.drawable.ic_app_hijri_calendar, R.color.icon_hijri_calendar
    ),
    NAMAZ_TIME(
        "com.reyaz.namaztime", R.string.app_namaz_time, R.drawable.ic_app_namaz_time, R.color.icon_namaz_time,
        R.drawable.ic_app_namaz_time_background
    ),
    QIBLA_DIRECTION(
        "com.reyaz.qibla", R.string.app_qibla_direction, R.drawable.ic_app_qibla_direction, R.color.icon_qibla_direction
    )
}

/** Shows the developer's other [apps], each opening its Play Store page. Leaves out the app it is in. */
@Composable
fun MoreApps(modifier: Modifier = Modifier, apps: List<PromotedApp> = PromotedApp.entries) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        Text(text = stringResource(R.string.more_apps), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        apps.filter { it.packageName != context.storePackageName }.forEach { app ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { context.openPlayStore(app.packageName) }
                    .padding(vertical = 10.dp)
            ) {
                AppIcon(app, size = 48.dp)
                Text(text = stringResource(app.label), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { context.openLink(Developer.PLAY_STORE_URL) }
        ) {
            Text(
                text = stringResource(R.string.more_apps_developer),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** An adaptive icon as a launcher shows it: the middle two thirds, with rounded corners. */
@Composable
private fun AppIcon(app: PromotedApp, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(colorResource(app.iconBackground))
    ) {
        app.iconBackdrop?.let { Image(painterResource(it), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f)) }
        Image(painterResource(app.icon), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f))
    }
}
