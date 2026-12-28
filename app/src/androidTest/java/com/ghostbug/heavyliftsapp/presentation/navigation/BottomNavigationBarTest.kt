package com.ghostbug.heavyliftsapp.presentation.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BottomNavigationBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectingTabDispatchesItsKeyAndExpandsOnlyItsLabel() {
        val selected = mutableStateOf<NavKey>(Route.HomeScreen)
        val selections = mutableListOf<NavKey>()
        composeRule.setContent {
            Demo103Theme {
                BottomNavigationBar(
                    selectedKey = selected.value,
                    onSelectKey = { key ->
                        selections.add(key)
                        selected.value = key
                    },
                )
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val train = composeRule.onNodeWithContentDescription(context.getString(R.string.home))
        val progress = composeRule.onNodeWithContentDescription(context.getString(R.string.nav_progress))
        val settings = composeRule.onNodeWithContentDescription(context.getString(R.string.nav_settings))

        train.assertIsDisplayed().assertIsSelected()
        progress.assertIsDisplayed().assertIsNotSelected()
        settings.assertIsDisplayed().assertIsNotSelected()
        val expandedTrainWidth = train.fetchSemanticsNode().boundsInRoot.width
        val collapsedProgressWidth = progress.fetchSemanticsNode().boundsInRoot.width

        progress.performClick()
        train.assertIsNotSelected()
        progress.assertIsSelected()
        settings.assertIsNotSelected()
        assertTrue(train.fetchSemanticsNode().boundsInRoot.width < expandedTrainWidth)
        assertTrue(progress.fetchSemanticsNode().boundsInRoot.width > collapsedProgressWidth)

        settings.performClick()
        settings.assertIsSelected()
        train.performClick()
        train.assertIsSelected()
        composeRule.runOnIdle {
            assertEquals(listOf(Route.ProgressScreen, Route.SettingsScreen, Route.HomeScreen), selections)
        }
    }

    @Test
    fun addExerciseAppearsOnlyOnTrainWhenAvailable() {
        val selected = mutableStateOf<NavKey>(Route.HomeScreen)
        val canAddExercise = mutableStateOf(true)
        var addClicks = 0
        val onAddExercise: () -> Unit = { addClicks++ }
        composeRule.setContent {
            Demo103Theme {
                BottomNavigationBar(
                    selectedKey = selected.value,
                    onSelectKey = { selected.value = it },
                    onAddExercise = onAddExercise.takeIf { canAddExercise.value },
                )
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val add = composeRule.onNodeWithContentDescription(context.getString(R.string.add_exercise))

        add.assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, addClicks) }

        composeRule.onNodeWithContentDescription(context.getString(R.string.nav_progress)).performClick()
        add.assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performClick()
        add.assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.home)).performClick()
        add.assertIsDisplayed()

        composeRule.runOnIdle { canAddExercise.value = false }
        add.assertDoesNotExist()
    }

    @Test
    fun exercisePickerAppearsOnlyOnProgressWhenAvailable() {
        val selected = mutableStateOf<NavKey>(Route.HomeScreen)
        val canPickExercise = mutableStateOf(true)
        val actions = mutableListOf<String>()
        val onPickExercise: () -> Unit = { actions.add("pick") }
        composeRule.setContent {
            Demo103Theme {
                BottomNavigationBar(
                    selectedKey = selected.value,
                    onSelectKey = { selected.value = it },
                    onAddExercise = { actions.add("add") },
                    onPickExercise = onPickExercise.takeIf { canPickExercise.value },
                )
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val add = composeRule.onNodeWithContentDescription(context.getString(R.string.add_exercise))
        val pick = composeRule.onNodeWithContentDescription(context.getString(R.string.progress_select_exercise))

        add.assertIsDisplayed()
        pick.assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.nav_progress)).performClick()
        add.assertDoesNotExist()
        pick.assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("pick"), actions)
            canPickExercise.value = false
        }
        pick.assertDoesNotExist()
        add.assertDoesNotExist()

        composeRule.runOnIdle { canPickExercise.value = true }
        pick.assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performClick()
        pick.assertDoesNotExist()
        add.assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.home)).performClick()
        pick.assertDoesNotExist()
        add.assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(listOf("pick", "add"), actions) }
    }
}
