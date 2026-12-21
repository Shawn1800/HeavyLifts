package com.ghostbug.heavyliftsapp.presentation.screens.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutCalendarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = HomeState().selectedDate
    private val selections = mutableListOf<LocalDate>()

    private fun openCalendar(date: LocalDate) {
        val state = mutableStateOf(HomeState(selectedDate = date, setCounts = mapOf(date to 4)))
        composeRule.setContent {
            Demo103Theme {
                HomeContent(
                    state = state.value,
                    paddingValues = PaddingValues(0.dp),
                    onDateSelected = {
                        selections.add(it)
                        state.value = state.value.copy(selectedDate = it)
                    },
                    onEvent = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Select Date").performClick()
    }

    private fun day(date: LocalDate) = composeRule.onNodeWithTag("calendar-day-$date")

    @Test
    fun markedDayRetainsSelectionWhileBrowsingAndChoosingTodayClosesDialog() {
        val lastMonth = today.minus(1, DateTimeUnit.MONTH)
        openCalendar(lastMonth)
        val marked = day(lastMonth).assertIsDisplayed().assertIsSelected()
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        assertEquals(
            resources.getQuantityString(R.plurals.home_sets_logged, 4, 4).trim(),
            marked.fetchSemanticsNode().config[SemanticsProperties.StateDescription].trim(),
        )

        val next = composeRule.onNodeWithContentDescription("Next month")
        val previous = composeRule.onNodeWithContentDescription("Previous month")
        next.performClick()
        next.assertIsNotEnabled()
        day(today).assertIsEnabled()
        previous.performClick()
        marked.assertIsSelected()
        next.performClick()
        day(today).performClick()

        previous.assertDoesNotExist()
        next.assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf(today), selections) }
    }

    @Test
    fun earliestSelectableWeekPreventsBrowsingBeforeItsMonth() {
        val firstMonday = today.minus(today.dayOfWeek.ordinal + 499 * 7, DateTimeUnit.DAY)
        openCalendar(firstMonday)
        day(firstMonday).assertIsSelected().assertIsEnabled()
        composeRule.onNodeWithContentDescription("Previous month").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Next month").assertIsEnabled()
    }
}
