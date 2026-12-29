package com.ghostbug.heavyliftsapp.presentation.screens

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ExercisePickerSheet
import com.ghostbug.heavyliftsapp.presentation.screens.settings.AppearanceScreen
import com.ghostbug.heavyliftsapp.presentation.screens.settings.SettingsScreen
import com.ghostbug.heavyliftsapp.presentation.screens.settings.ThemePicker
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppAppearance
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont
import com.ghostbug.heavyliftsapp.presentation.ui.theme.DarkPalette
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsType
import com.ghostbug.heavyliftsapp.presentation.ui.theme.LightPalette
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightPreferences
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit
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
    fun lightBlueCanBeSelectedAndSwitchedBackOnADarkDevice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val appearance = mutableStateOf(AppAppearance.LIGHT)
        var appBackground = Color.Unspecified
        var materialSurface = Color.Unspecified
        composeRule.setContent {
            Demo103Theme(palette = appearance.value.palette(systemDark = true)) {
                val palette = HeavyLiftsColors
                val scheme = MaterialTheme.colorScheme
                SideEffect {
                    appBackground = palette.Bg
                    materialSurface = scheme.surface
                }
                AppearanceScreen(
                    appearance = appearance.value,
                    onAppearanceChange = { appearance.value = it },
                    onBack = {},
                )
            }
        }

        fun choose(label: Int, expected: AppAppearance, background: Color) {
            composeRule.onNodeWithText(context.getString(R.string.settings_app_theme)).performClick()
            composeRule.onNodeWithText(context.getString(label)).performClick()
            composeRule.runOnIdle {
                assertEquals(expected, appearance.value)
                assertEquals(background, appBackground)
                assertEquals(background, materialSurface)
            }
        }

        choose(R.string.settings_theme_light_blue, AppAppearance.LIGHT_BLUE, Color(0xFFB9E5F9))
        choose(R.string.settings_theme_light, AppAppearance.LIGHT, LightPalette.Bg)
        choose(R.string.settings_theme_system, AppAppearance.SYSTEM, DarkPalette.Bg)
    }

    @Test
    fun fontSelectionUpdatesMaterialAndCustomTextAndCanBeReverted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val font = mutableStateOf(AppFont.DEFAULT)
        lateinit var display: FontFamily
        lateinit var body: FontFamily
        lateinit var typography: Typography
        composeRule.setContent {
            Demo103Theme(palette = LightPalette, font = font.value) {
                val displayFamily = HeavyLiftsType.Display
                val bodyFamily = HeavyLiftsType.Body
                val materialType = MaterialTheme.typography
                SideEffect {
                    display = displayFamily
                    body = bodyFamily
                    typography = materialType
                }
                AppearanceScreen(
                    appearance = AppAppearance.LIGHT,
                    onAppearanceChange = {},
                    onFontChange = { font.value = it },
                    onBack = {},
                )
            }
        }

        fun choose(label: Int, expected: AppFont) {
            composeRule.onNodeWithText(context.getString(R.string.settings_app_font))
                .performScrollTo().performClick()
            composeRule.onNodeWithText(context.getString(label)).performClick()
            composeRule.runOnIdle {
                assertEquals(expected, font.value)
                assertEquals(expected.Display, display)
                assertEquals(expected.Body, body)
                assertEquals(expected.Display, typography.displayLarge.fontFamily)
                assertEquals(expected.Body, typography.bodyLarge.fontFamily)
            }
        }

        choose(R.string.settings_font_flex, AppFont.FLEX)
        choose(R.string.settings_font_default, AppFont.DEFAULT)
    }

    @Test
    fun exerciseWeightSelectionUpdatesSettingsAndSurvivesReopening() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = context.getSharedPreferences("test_exercise_units", Context.MODE_PRIVATE)
        storage.edit().clear().apply()
        val preferences = ExerciseWeightPreferences(storage)
        val title = context.getString(R.string.settings_exercise_weight_unit)
        val kilograms = context.getString(R.string.settings_unit_kilograms)
        val pounds = context.getString(R.string.settings_unit_pounds)
        composeRule.setContent {
            Demo103Theme {
                CompositionLocalProvider(LocalExerciseWeightUnit provides preferences.unit) {
                    SettingsScreen(
                        onOpenProfile = {},
                        onOpenAppearance = {},
                        onOpenAbout = {},
                        onExerciseWeightUnitChange = preferences::select,
                        bottomBarPadding = 0.dp,
                    )
                }
            }
        }

        composeRule.onNodeWithText(kilograms).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(pounds).performClick()
        composeRule.onNodeWithText(pounds).assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(ExerciseWeightUnit.LBS, ExerciseWeightPreferences(storage).unit) }

        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(kilograms).assertIsDisplayed()
        pressBack()
        composeRule.onNodeWithText(kilograms).assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(ExerciseWeightUnit.LBS, preferences.unit) }

        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithText(kilograms).performClick()
        composeRule.onNodeWithText(kilograms).assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(ExerciseWeightUnit.KG, ExerciseWeightPreferences(storage).unit) }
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
