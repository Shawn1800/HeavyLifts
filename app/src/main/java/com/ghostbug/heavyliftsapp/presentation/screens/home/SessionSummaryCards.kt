package com.ghostbug.heavyliftsapp.presentation.screens.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.presentation.ui.components.SetBadgeShape
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val RecordInterval = 4.seconds

private data class SessionRecord(val exercise: String, val gain: Float)

@Composable
internal fun SessionSummaryCards(workouts: List<GroupedWorkout>, modifier: Modifier = Modifier) {
    val sets = workouts.sumOf { workout -> workout.sets.size }
    val reps = workouts.sumOf { workout -> workout.sets.sumOf { it.reps } }
    val records = remember(workouts) {
        workouts.mapNotNull { workout ->
            workout.changePercent?.takeIf { it.isFinite() && it > 0f }?.let { gain ->
                SessionRecord(workout.exercise.exerciseName, gain)
            }
        }
    }
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(30.dp, 14.dp, 14.dp, 30.dp),
            color = HeavyLiftsColors.BgElevated,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)) {
                SummaryHeader(stringResource(R.string.home_session_summary), isRecord = false)
                SummaryValue(pluralStringResource(R.plurals.home_sets_logged, sets, sets))
                Text(
                    pluralStringResource(R.plurals.home_exercise_count, workouts.size, workouts.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HeavyLiftsColors.Fg2,
                )
                Text(
                    pluralStringResource(R.plurals.home_rep_count, reps, reps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HeavyLiftsColors.Fg2,
                )
            }
        }
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(14.dp, 30.dp, 30.dp, 14.dp),
            color = HeavyLiftsColors.RecordCard,
            contentColor = HeavyLiftsColors.OnRecordCard,
        ) {
            if (records.isEmpty()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).background(HeavyLiftsColors.TrophyBadge, SetBadgeShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = HeavyLiftsColors.TrophyIcon,
                        )
                    }
                    Text(
                        stringResource(R.string.home_no_prs),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                key(records) { RecordSlideshow(records) }
            }
        }
    }
}

@Composable
private fun SummaryHeader(
    label: String,
    isRecord: Boolean,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Give the label the full width at large accessibility font sizes.
        if (LocalDensity.current.fontScale <= 1.3f) {
            Box(
                modifier = Modifier.padding(end = 6.dp).size(32.dp).background(
                    color = if (isRecord) HeavyLiftsColors.TrophyBadge else HeavyLiftsColors.Accent,
                    shape = if (isRecord) SetBadgeShape else CircleShape,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isRecord) Icons.Rounded.EmojiEvents else Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).rotate(if (isRecord) 0f else -45f),
                    tint = if (isRecord) HeavyLiftsColors.TrophyIcon else HeavyLiftsColors.OnAccent,
                )
            }
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
            maxLines = if (isRecord) 2 else 1,
        )
        action()
    }
}

@Composable
private fun SummaryValue(value: String, color: Color = HeavyLiftsColors.Fg1) {
    Text(
        text = value,
        color = color,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp, lineHeight = 40.sp),
        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 34.sp),
        maxLines = 1,
    )
}

@Composable
private fun RecordSlideshow(records: List<SessionRecord>) {
    val multiple = records.size > 1
    var page by rememberSaveable { mutableIntStateOf(0) }
    var paused by rememberSaveable { mutableStateOf(false) }
    val next = { page = (page + 1) % records.size }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (multiple && !paused && lifecycle == Lifecycle.State.RESUMED) {
        LaunchedEffect(page) {
            delay(RecordInterval)
            next()
        }
    }

    val motion = MaterialTheme.motionScheme
    val advance = if (multiple) {
        Modifier.clickable(
            onClickLabel = stringResource(R.string.home_next_record),
            role = Role.Button,
            onClick = next,
        )
    } else Modifier
    Column(advance.padding(top = 8.dp, bottom = 12.dp)) {
        val title = if (multiple) {
            stringResource(R.string.home_record_position, page + 1, records.size)
        } else {
            stringResource(R.string.home_record)
        }
        Box(Modifier.padding(start = 16.dp)) {
            SummaryHeader(title, isRecord = true) {
                if (multiple) {
                    IconButton(onClick = { paused = !paused }) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = stringResource(
                                if (paused) R.string.home_play_records else R.string.home_pause_records,
                            ),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        AnimatedContent(
            targetState = records[page],
            transitionSpec = {
                val enter = slideIntoContainer(SlideDirection.Start, motion.defaultSpatialSpec()) +
                    fadeIn(motion.fastEffectsSpec())
                val exit = slideOutOfContainer(SlideDirection.Start, motion.defaultSpatialSpec()) +
                    fadeOut(motion.fastEffectsSpec())
                enter togetherWith exit
            },
            label = "Personal record",
        ) { record ->
            Column(Modifier.padding(horizontal = 16.dp)) {
                val roundedGain = record.gain.roundToInt()
                SummaryValue(
                    if (roundedGain == 0) stringResource(R.string.home_small_pr_gain)
                    else stringResource(R.string.home_pr_gain, roundedGain),
                    color = HeavyLiftsColors.RecordGain,
                )
                Text(
                    text = record.exercise,
                    color = HeavyLiftsColors.RecordExerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(widthDp = 360)
@Preview(widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 320, fontScale = 1.3f)
@Composable
private fun SessionSummaryPreview() {
    val workouts = listOf("Incline bench press", "Squat", "Deadlift").mapIndexed { index, name ->
        val id = index.toLong()
        GroupedWorkout(
            exercise = ExerciseEntity(id = id, exerciseName = name, category = ""),
            sets = List(4) {
                WorkoutEntryEntity(exerciseId = id, weight = 80f, reps = 8, sets = 1, date = 0, userId = "")
            },
            changePercent = 8.5f,
        )
    }
    Demo103Theme(darkMode = isSystemInDarkTheme()) {
        Column(
            modifier = Modifier.background(HeavyLiftsColors.Bg).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SessionSummaryCards(workouts)
            SessionSummaryCards(workouts.take(1))
            SessionSummaryCards(listOf(workouts.first().copy(changePercent = null)))
        }
    }
}
