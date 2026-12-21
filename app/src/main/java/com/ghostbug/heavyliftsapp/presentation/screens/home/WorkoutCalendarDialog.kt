package com.ghostbug.heavyliftsapp.presentation.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate

@Composable
internal fun WorkoutCalendarDialog(
    month: LocalDate,
    firstDate: LocalDate,
    today: LocalDate,
    state: HomeState,
    onMonthChange: (LocalDate) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        WorkoutMonth(month, firstDate, today, state, onMonthChange, onDateSelected, onRetry)
    }
}

@Composable
private fun WorkoutMonth(
    month: LocalDate,
    firstDate: LocalDate,
    today: LocalDate,
    state: HomeState,
    onMonthChange: (LocalDate) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthFormat = remember(locale) { DateTimeFormatter.ofPattern("LLLL uuuu", locale) }
    val dayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val palette = HeavyLiftsColors
    val motion = MaterialTheme.motionScheme
    Surface(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            .widthIn(max = 440.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (palette.Bg.luminance() < 0.5f) lerp(palette.Bg, Color.Black, 0.32f) else palette.Bg,
        contentColor = palette.Fg1,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            val next = month.plus(1, DateTimeUnit.MONTH)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onMonthChange(month.minus(1, DateTimeUnit.MONTH)) },
                    enabled = month > firstDate,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        stringResource(R.string.calendar_previous_month),
                    )
                }
                Text(
                    text = monthFormat.format(month.toJavaLocalDate()),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { onMonthChange(next) }, enabled = next <= today) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        stringResource(R.string.calendar_next_month),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                if (state.isCalendarLoading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(0.4f).height(2.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                DayOfWeek.entries.forEach { weekday ->
                    Text(
                        text = weekday.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                        modifier = Modifier.weight(1f),
                        color = palette.Fg2,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    val enter = slideInHorizontally(motion.fastSpatialSpec()) { direction * it / 6 } +
                        fadeIn(motion.fastEffectsSpec())
                    val exit = slideOutHorizontally(motion.fastSpatialSpec()) { -direction * it / 6 } +
                        fadeOut(motion.fastEffectsSpec())
                    enter togetherWith exit
                },
                label = "Workout month",
            ) { start ->
                val offset = start.dayOfWeek.ordinal
                val days = start.daysUntil(start.plus(1, DateTimeUnit.MONTH))
                Column {
                    repeat((offset + days + 6) / 7) { week ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { column ->
                                val index = week * 7 + column - offset
                                if (index !in 0 until days) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val date = start.plus(index, DateTimeUnit.DAY)
                                    CalendarDay(
                                        date = date,
                                        description = dayFormat.format(date.toJavaLocalDate()),
                                        isToday = date == today,
                                        selected = date == state.selectedDate,
                                        enabled = date in firstDate..today,
                                        count = state.setCounts[date] ?: 0,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onDateSelected(date) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.calendarLoadFailed) {
                TextButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.calendar_retry), color = palette.NavyStrong)
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    description: String,
    isToday: Boolean,
    selected: Boolean,
    enabled: Boolean,
    count: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = HeavyLiftsColors
    val logged = enabled && count > 0
    val shape = if (selected) CircleShape else RoundedCornerShape(30)
    val dark = colors.Bg.luminance() < 0.5f
    val fill = when {
        !enabled -> colors.BgChip.copy(alpha = 0.16f)
        logged -> {
            val low = if (dark) lerp(colors.AccentSoft, colors.Accent, 0.3f) else colors.AccentMuted
            lerp(low, colors.NavyStrong, (count / 12f).coerceAtMost(1f))
        }
        selected -> colors.AccentMuted
        else -> colors.BgChip.copy(alpha = 0.5f)
    }
    val ink = when {
        !enabled -> colors.Fg2.copy(alpha = 0.45f)
        logged || selected -> if (fill.luminance() > 0.19f) Color(0xFF0D2233) else Color.White
        else -> colors.Fg1
    }
    val dayLabel = if (isToday) stringResource(R.string.calendar_today, description) else description
    val sets = if (logged) pluralStringResource(R.plurals.home_sets_logged, count, count).trim() else null

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("calendar-day-$date")
            .semantics {
                contentDescription = dayLabel
                if (sets != null) stateDescription = sets
            }
            .selectable(selected = selected, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(2.5.dp)
            .clip(shape)
            .background(fill)
            .then(
                when {
                    selected && logged -> Modifier.border(1.5.dp, colors.Fg1, shape)
                    isToday && !selected -> Modifier.border(1.dp, colors.NavyStrong, shape)
                    else -> Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.day.toString(),
            color = ink,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        if (logged) {
            Spacer(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    .size(4.dp).background(ink, CircleShape)
            )
        }
    }
}

@Preview(widthDp = 412, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun WorkoutCalendarPreview() {
    val today = LocalDate(2026, 12, 20)
    val sets = listOf(1, 5, 2, 2, 8, 5, 9, 8, 6, 12, 12, 5, 5, 12, 9, 7, 12, 7)
    Demo103Theme(darkMode = true) {
        WorkoutMonth(
            month = LocalDate(2026, 12, 1),
            firstDate = LocalDate(2026, 1, 1),
            today = today,
            state = HomeState(
                selectedDate = today,
                setCounts = sets.indices.associate { LocalDate(2026, 12, it + 1) to sets[it] },
            ),
            onMonthChange = {},
            onDateSelected = {},
            onRetry = {},
        )
    }
}
