package com.ghostbug.heavyliftsapp.presentation.screens.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont
import com.ghostbug.heavyliftsapp.presentation.ui.theme.DarkPalette
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state = mutableStateOf(HomeState())
    private val weightUnit = mutableStateOf(ExerciseWeightUnit.KG)
    private val events = mutableListOf<HomeEvent>()
    private val workout = GroupedWorkout(
        exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs"),
        sets = listOf(
            WorkoutEntryEntity(exerciseId = 1L, weight = 80f, reps = 5, sets = 1, date = 0L, userId = ""),
        ),
    )

    private fun showHome() {
        composeRule.setContent {
            Demo103Theme {
                CompositionLocalProvider(LocalExerciseWeightUnit provides weightUnit.value) {
                    HomeContent(
                        state = state.value,
                        paddingValues = PaddingValues(0.dp),
                        onDateSelected = { state.value = state.value.copy(selectedDate = it) },
                        onEvent = { events.add(it) },
                    )
                }
            }
        }
    }

    @Test
    fun firstWorkoutReplacesEmptyStateAndLastRemovalRestoresIt() {
        showHome()
        val empty = composeRule.onNodeWithText("No sets logged yet")
        empty.assertIsDisplayed()

        composeRule.runOnIdle { state.value = state.value.copy(workouts = listOf(workout)) }
        empty.assertDoesNotExist()
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        val summary = listOf(
            resources.getQuantityString(R.plurals.home_sets_logged, 1, 1).trim(),
            resources.getQuantityString(R.plurals.home_exercise_count, 1, 1),
            resources.getQuantityString(R.plurals.home_rep_count, 5, 5),
            resources.getString(R.string.home_no_prs),
        ).map { composeRule.onNodeWithText(it) }
        summary.forEach { it.assertIsDisplayed() }
        composeRule.onNodeWithText("Squat").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { state.value = state.value.copy(workouts = emptyList()) }
        summary.forEach { it.assertDoesNotExist() }
        composeRule.onNodeWithText("Squat").assertDoesNotExist()
        empty.assertIsDisplayed()
    }

    private fun showSummary(vararg workouts: GroupedWorkout) {
        composeRule.setContent {
            Demo103Theme { SessionSummaryCards(workouts.toList()) }
        }
    }

    private fun lift(id: Long, name: String, change: Float) = workout.copy(
        exercise = workout.exercise.copy(id = id, exerciseName = name),
        sets = listOf(workout.sets.single().copy(exerciseId = id)),
        changePercent = change,
    )

    @Test
    fun singleRecordStaysVisibleAndIgnoresInvalidOrNonPositiveChanges() {
        showSummary(
            lift(1, "Squat", 8.5f),
            lift(2, "Bench press", 0f),
            lift(3, "Row", -5f),
            lift(4, "Deadlift", Float.POSITIVE_INFINITY),
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText("Squat").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_pr_gain, 9)).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(4_800)
        composeRule.onNodeWithText("Squat").assertIsDisplayed()
    }

    @Test
    fun multipleRecordsAdvanceAutomaticallyAndLoop() {
        showSummary(lift(1, "Squat", 2f), lift(2, "Bench press", 6f))
        composeRule.onNodeWithText("Squat").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.mainClock.advanceTimeBy(4_800)
            composeRule.onNodeWithText("Bench press").assertIsDisplayed()
            composeRule.mainClock.advanceTimeBy(4_800)
            composeRule.onNodeWithText("Squat").assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun pausedSlideshowAllowsManualAdvanceAndResumes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        showSummary(lift(1, "Squat", 2f), lift(2, "Bench press", 6f))
        composeRule.onNodeWithContentDescription(context.getString(R.string.home_pause_records)).performClick()
        composeRule.mainClock.advanceTimeBy(4_800)
        composeRule.onNodeWithText("Squat").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Bench press").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.home_play_records)).performClick()
        composeRule.mainClock.advanceTimeBy(4_800)
        composeRule.onNodeWithText("Squat").assertIsDisplayed()
    }

    @Test
    fun workoutRowShowsHeaviestSetAndChangeWithoutCategory() {
        val topSet = workout.sets.single().copy(weight = 92.5f, reps = 3)
        val squat = workout.copy(sets = workout.sets + topSet, changePercent = -5f)
        state.value = state.value.copy(workouts = listOf(squat))
        showHome()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val kg = "%.1f kg".format(context.resources.configuration.locales[0], topSet.weight)
        val label = context.getString(R.string.home_top_set, kg, topSet.reps)
        composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(squat.exercise.category, substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("%d%%".format(-5)).assertIsDisplayed()
    }

    @Test
    fun switchingUnitsUpdatesTheTopSetAndExpandedRowsInPlace() {
        state.value = state.value.copy(workouts = listOf(workout))
        showHome()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locale = context.resources.configuration.locales[0]
        composeRule.onNodeWithContentDescription(context.getString(R.string.home_view_sets))
            .performScrollTo().performClick()

        fun assertWeight(value: String, unit: String) {
            val topSet = context.getString(R.string.home_top_set, "$value $unit", 5)
            composeRule.onNodeWithText(topSet).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(value).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(unit).assertIsDisplayed()
        }

        val kg = "%.1f".format(locale, 80f)
        assertWeight(kg, "kg")
        composeRule.runOnIdle { weightUnit.value = ExerciseWeightUnit.LBS }
        assertWeight("%.2f".format(locale, 176.37), "lbs")
        composeRule.runOnIdle { weightUnit.value = ExerciseWeightUnit.KG }
        assertWeight(kg, "kg")
    }

    @Test
    fun todayChevronExpandsAndCollapsesWhileCardStillEdits() {
        state.value = state.value.copy(workouts = listOf(workout))
        showHome()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val set = composeRule.onNodeWithText("SET 1")
        set.assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.home_view_sets))
            .performScrollTo().performClick()
        set.performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.home_hide_sets))
            .performScrollTo().performClick()
        set.assertDoesNotExist()
        composeRule.onNodeWithText("Squat").performClick()
        composeRule.runOnIdle { assertEquals(listOf(HomeEvent.EditWorkout(1L)), events) }
    }

    @Test
    fun dateHeaderKeepsDayAndMonthOnTheSameBaseline() {
        val font = mutableStateOf(AppFont.DEFAULT)
        val date = mutableStateOf(LocalDate(2026, 12, 29))
        composeRule.setContent {
            Demo103Theme(palette = DarkPalette, font = font.value) {
                DateHeaderSection(date.value, onCalendarClick = {})
            }
        }

        fun baseline(label: String): Float {
            val node = composeRule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            return node.positionInRoot.y + node.getAlignmentLinePosition(FirstBaseline)
        }

        for (option in AppFont.entries) {
            composeRule.runOnIdle { font.value = option }
            for (day in listOf(29, 9, 10, 9)) {
                composeRule.runOnIdle { date.value = LocalDate(2026, 12, day) }
                assertEquals("$option on $day Dec", baseline("Dec"), baseline(day.toString()), 1f)
            }
        }
    }

    @Test
    fun rapidDateChangesSelectLastDayAndKeepPastWorkoutReadOnly() {
        val today = state.value.selectedDate
        val monday = today.minus(today.dayOfWeek.ordinal + 7, DateTimeUnit.DAY)
        val wednesday = monday.plus(2, DateTimeUnit.DAY)
        val friday = monday.plus(4, DateTimeUnit.DAY)
        state.value = HomeState(selectedDate = monday, workouts = listOf(workout))
        showHome()

        fun day(date: LocalDate) = composeRule.onNode(hasClickAction() and hasText(date.day.toString()))
        day(monday).assertIsSelected()
        composeRule.mainClock.autoAdvance = false
        try {
            day(wednesday).performClick()
            composeRule.mainClock.advanceTimeBy(48)
            day(friday).performClick()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        day(wednesday).assertIsNotSelected()
        day(friday).assertIsSelected()
        composeRule.onNodeWithText("Squat").performScrollTo().performClick()
        composeRule.onNodeWithText("SET 1").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(friday, state.value.selectedDate)
            assertEquals(emptyList<HomeEvent>(), events)
        }
    }
}
