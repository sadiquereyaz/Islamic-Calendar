package com.reyaz.islamiccalendar.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyaz.core.location.leftToRight
import com.reyaz.islamiccalendar.R
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val MAX_ADJUSTMENT = 4

/**
 * Top bar button to shift Hijri dates by -2 to +2 days to match local moon sighting.
 * A badge shows the active adjustment; tapping opens a sheet with a stepper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriAdjustmentMenu(
    currentAdjustment: Int,
    onAdjustmentChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.hijri_adjustment_description, adjustmentLabel(currentAdjustment))

    val isAdjusted = currentAdjustment != 0
    // A small pill: the shift when there is one, otherwise what the button does.
    Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(50),
            color = if (isAdjusted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            border = if (isAdjusted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .padding(horizontal = 4.dp)
                .semantics { contentDescription = description }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Icon(painter = painterResource(R.drawable.ic_adjust_date), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isAdjusted) leftToRight(signedDays(currentAdjustment)) else stringResource(R.string.adjust),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isAdjusted) FontWeight.Bold else FontWeight.Medium
                )
            }
    }

    if (open) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(onDismissRequest = { open = false }, sheetState = sheetState) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.hijri_adjustment_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hijri_adjustment_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                HijriAdjustmentStepper(currentAdjustment, onAdjustmentChange)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { open = false } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.done))
                }
            }
        }
    }
}

/** Changes the adjustment a day at a time, from -[MAX_ADJUSTMENT] to +[MAX_ADJUSTMENT]. */
@Composable
fun HijriAdjustmentStepper(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onChange(value - 1) },
                enabled = value > -MAX_ADJUSTMENT,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(MinusIcon, contentDescription = stringResource(R.string.adjust_earlier))
            }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                        (slideOutVertically { if (up) -it else it } + fadeOut())
                },
                label = "adjustment",
                modifier = Modifier.weight(1f)
            ) { days ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = leftToRight(if (days == 0) "0" else signedDays(days)),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (days == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                    )
                    if (days == 0) {
                        Text(
                            text = adjustmentLabel(days),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            FilledTonalIconButton(
                onClick = { onChange(value + 1) },
                enabled = value < MAX_ADJUSTMENT,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.adjust_later))
            }
        }
    }
}

/** A minus sign; the core icon set has none. */
private val MinusIcon: ImageVector by lazy {
    ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black)) {
            moveTo(5f, 11f)
            lineTo(19f, 11f)
            lineTo(19f, 13f)
            lineTo(5f, 13f)
            close()
        }
    }.build()
}

@Composable
private fun adjustmentLabel(days: Int): String =
    if (days == 0) {
        stringResource(R.string.no_adjustment)
    } else {
        pluralStringResource(R.plurals.adjustment_days, abs(days), signedDays(days))
    }

/** "+2" or "-1". Built here, not by the formatter, so digits stay as they are on the calendar. */
internal fun signedDays(days: Int): String = if (days > 0) "+$days" else "$days"
