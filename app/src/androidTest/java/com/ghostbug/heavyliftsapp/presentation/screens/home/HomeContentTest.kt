package com.ghostbug.heavyliftsapp.presentation.screens.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableStateOf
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
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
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
                HomeContent(
                    state = state.value,
                    paddingValues = PaddingValues(0.dp),
                    onDateSelected = { state.value = state.value.copy(selectedDate = it) },
                    onEvent = { events.add(it) },
                )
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
        val summary = composeRule.onNodeWithText(
            resources.getString(
                R.string.home_session_counts,
                resources.getQuantityString(R.plurals.home_exercise_count, 1, 1),
                resources.getQuantityString(R.plurals.home_rep_count, 5, 5),
            ),
        )
        summary.assertIsDisplayed()
        composeRule.onNodeWithText("Squat").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { state.value = state.value.copy(workouts = emptyList()) }
        summary.assertDoesNotExist()
        composeRule.onNodeWithText("Squat").assertDoesNotExist()
        empty.assertIsDisplayed()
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
