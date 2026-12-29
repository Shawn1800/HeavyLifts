package com.ghostbug.heavyliftsapp.presentation.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsType
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

@Composable
internal fun DateHeaderSection(
    selectedDate: LocalDate,
    onCalendarClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, top = 24.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            Crossfade(
                targetState = selectedDate.dayOfWeek.name,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "Weekday"
            ) { weekday ->
                Text(
                    text = weekday,
                    color = HeavyLiftsColors.NavyStrong,
                    fontFamily = HeavyLiftsType.Body,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            val style = TextStyle(
                color = HeavyLiftsColors.Fg1,
                fontFamily = HeavyLiftsType.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 56.sp,
                letterSpacing = (-2).sp,
                lineHeight = 60.sp,
                fontFeatureSettings = "tnum"
            )
            // Reserve two digits so the month stays still when moving from the 9th to the 10th.
            val dayWidth = rememberTextMeasurer().measure("00", style).size.width
            // The animated day and month can have different line heights in the same font.
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DatePart(
                    selectedDate,
                    style,
                    modifier = Modifier.width(with(LocalDensity.current) { dayWidth.toDp() })
                ) { it.day.toString() }
                Spacer(Modifier.width(12.dp))
                DatePart(selectedDate, style) { date ->
                    date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                }
            }
        }
        CalendarButton(onCalendarClick)
    }
}

@Composable
private fun DatePart(
    date: LocalDate,
    style: TextStyle,
    modifier: Modifier = Modifier,
    text: (LocalDate) -> String,
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = date,
        contentKey = text,
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            val enter = slideInVertically(motion.defaultSpatialSpec()) { (direction * it) / 3 } +
                fadeIn(motion.fastEffectsSpec())
            val exit = slideOutVertically(motion.defaultSpatialSpec()) { (-direction * it) / 3 } +
                fadeOut(motion.fastEffectsSpec())
            enter togetherWith exit
        },
        label = "Selected date"
    ) { value ->
        Text(text = text(value), style = style, maxLines = 1)
    }
}

@Composable
private fun CalendarButton(onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "Calendar press"
    )
    IconButton(
        onClick = onClick,
        interactionSource = interactions,
        shape = RoundedCornerShape(18.dp + 8.dp * progress),
        colors = IconButtonDefaults.iconButtonColors(containerColor = HeavyLiftsColors.BgElevated),
        modifier = Modifier.padding(bottom = 17.dp).size(52.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = "Select Date",
            tint = HeavyLiftsColors.NavyStrong,
            modifier = Modifier.size(22.dp).graphicsLayer {
                scaleX = 1f - 0.1f * progress
                scaleY = scaleX
            }
        )
    }
}

private const val DaysPerWeek = 7
private const val SelectedWeight = 1.45f

@Composable
internal fun WeeklyCalendar(
    pagerState: PagerState,
    firstMonday: LocalDate,
    selectedDate: LocalDate,
    setCounts: Map<LocalDate, Int>,
    onDateSelected: (LocalDate) -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) { page ->
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val start = firstMonday.plus(page * DaysPerWeek, DateTimeUnit.DAY)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(HeavyLiftsColors.BgOverlay, CircleShape)
                .padding(4.dp)
                .weekIndicator(start.daysUntil(selectedDate))
        ) {
            repeat(DaysPerWeek) { index ->
                val date = start.plus(index, DateTimeUnit.DAY)
                HeavyDateItem(
                    date = date,
                    isSelected = date == selectedDate,
                    isFuture = date > today,
                    setCount = setCounts[date] ?: 0,
                    onDateSelected = onDateSelected,
                )
            }
        }
    }
}

@Composable
private fun Modifier.weekIndicator(index: Int): Modifier {
    // Offscreen weeks have no selection. Enter a new week at the selected day, not at its edge.
    if (index !in 0 until DaysPerWeek) return this

    val motion = MaterialTheme.motionScheme
    val position by animateFloatAsState(index.toFloat(), motion.fastSpatialSpec(), label = "Day pill")
    val follower by animateFloatAsState(index.toFloat(), motion.defaultSpatialSpec(), label = "Day stretch")
    val color = HeavyLiftsColors.AccentStrong
    return drawBehind {
        // Match the row's six regular cells and one wider selected cell. The slower spring
        // stretches the pill only while moving, including when a second tap reverses direction.
        val unit = size.width / (DaysPerWeek - 1 + SelectedWeight)
        val stretch = abs(position - follower).coerceAtMost(1f) * 0.25f
        val width = (SelectedWeight + stretch) * unit
        val start = ((position - stretch / 2f) * unit).coerceIn(0f, size.width - width)
        val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width - start else start
        drawRoundRect(
            color = color,
            topLeft = Offset(left, 0f),
            size = Size(width, size.height),
            cornerRadius = CornerRadius(minOf(width, size.height) / 2f)
        )
    }
}

@Composable
private fun RowScope.HeavyDateItem(
    date: LocalDate,
    isSelected: Boolean,
    isFuture: Boolean,
    setCount: Int,
    onDateSelected: (LocalDate) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val weight by animateFloatAsState(
        if (isSelected) SelectedWeight else 1f,
        motion.fastSpatialSpec(),
        label = "Day width"
    )
    val colors = HeavyLiftsColors
    val letterColor by animateColorAsState(
        if (isSelected) colors.OnAccent else colors.Fg3,
        motion.fastEffectsSpec(),
        label = "Weekday color"
    )
    val numberColor by animateColorAsState(
        when {
            isSelected -> colors.OnAccent
            isFuture -> colors.Fg3
            else -> colors.Fg1
        },
        motion.fastEffectsSpec(),
        label = "Day color"
    )
    val setDescription = if (!isFuture && setCount > 0) {
        pluralStringResource(R.plurals.home_sets_logged, setCount, setCount).trim()
    } else null
    val dotColor by animateColorAsState(
        when {
            setDescription == null -> Color.Transparent
            isSelected -> colors.OnAccent
            else -> colors.NavyStrong
        },
        motion.fastEffectsSpec(),
        label = "Workout dot",
    )
    Box(
        modifier = Modifier
            .weight(weight)
            .heightIn(min = 60.dp)
            .clip(CircleShape)
            .semantics { if (setDescription != null) stateDescription = setDescription }
            .selectable(selected = isSelected, enabled = !isFuture, role = Role.Button) {
                onDateSelected(date)
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = date.dayOfWeek.name.take(1),
                color = letterColor,
                fontFamily = HeavyLiftsType.Body,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = date.day.toString(),
                color = numberColor,
                fontFamily = HeavyLiftsType.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            // Reserve the same space on every day to keep numbers aligned as counts change.
            Spacer(Modifier.size(5.dp).background(dotColor, CircleShape))
        }
    }
}
