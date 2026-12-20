package com.ghostbug.heavyliftsapp.presentation.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ExercisePickerSheet
import com.ghostbug.heavyliftsapp.presentation.screens.settings.ThemePicker
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppAppearance
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SheetMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val darkLabel
        get() = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.settings_theme_dark)

    // As in the screen, remove the picker on either outcome. Null records dismissal.
    private fun showThemePicker(): List<AppAppearance?> {
        val visible = mutableStateOf(true)
        val results = mutableListOf<AppAppearance?>()
        val finish: (AppAppearance?) -> Unit = {
            results.add(it)
            visible.value = false
        }
        composeRule.setContent {
            Demo103Theme {
                if (visible.value) {
                    ThemePicker(AppAppearance.SYSTEM, onSelect = finish, onDismiss = { finish(null) })
                }
            }
        }
        return results
    }

    private fun selectDuringPausedClock(label: String, results: List<*>, taps: Int = 1) {
        val option = composeRule.onNodeWithText(label).assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false
        try {
            repeat(taps) { option.performClick() }
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.runOnIdle { assertTrue("Selection fired before the sheet hid", results.isEmpty()) }
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        option.assertDoesNotExist()
    }

    @Test
    fun rapidThemeTapsDeliverOneSelectionAfterHide() {
        val results = showThemePicker()
        selectDuringPausedClock(darkLabel, results, taps = 2)
        composeRule.runOnIdle { assertEquals(listOf(AppAppearance.DARK), results) }
    }

    @Test
    fun exerciseSelectionIsDeliveredOnceAfterHide() {
        val visible = mutableStateOf(true)
        val results = mutableListOf<Long?>()
        val finish: (Long?) -> Unit = {
            results.add(it)
            visible.value = false
        }
        val exercise = ExerciseEntity(id = 7L, exerciseName = "Squat", category = "Legs")
        composeRule.setContent {
            Demo103Theme {
                if (visible.value) {
                    ExercisePickerSheet(
                        exercises = listOf(exercise),
                        selectedExerciseId = null,
                        onDismiss = { finish(null) },
                        onSelect = finish,
                    )
                }
            }
        }
        selectDuringPausedClock(exercise.exerciseName, results)
        composeRule.runOnIdle { assertEquals(listOf(exercise.id), results) }
    }

    @Test
    fun backDismissesWithoutSelectingATheme() {
        val results = showThemePicker()
        val option = composeRule.onNodeWithText(darkLabel).assertIsDisplayed()
        pressBack()
        option.assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf(null), results) }
    }
}
