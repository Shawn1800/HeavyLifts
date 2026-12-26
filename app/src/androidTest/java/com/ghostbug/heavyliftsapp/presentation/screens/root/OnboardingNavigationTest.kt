package com.ghostbug.heavyliftsapp.presentation.screens.root

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostbug.heavyliftsapp.presentation.navigation.MainNavigation
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sessions = MutableStateFlow<SessionStatus>(SessionStatus.NotAuthenticated())
    private var signOuts = 0

    private fun showOnboarding() {
        composeRule.setContent {
            val root = viewModel<RootViewModel> {
                RootViewModel(sessions, FakeProfileRepository(Result.success(false))) {
                    signOuts++
                    sessions.value = SessionStatus.NotAuthenticated(isSignOut = true)
                }
            }
            Demo103Theme { MainNavigation(rootViewModel = root) }
        }
        composeRule.onNodeWithText("Continue with Google").assertExists()
        composeRule.runOnIdle { sessions.value = authenticatedSession(SessionSource.External) }
        composeRule.onNodeWithText("Use another account").assertIsDisplayed()
    }

    private fun awaitScreen(text: String) {
        // Android can finish a predictive Back transition after Espresso returns.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onNodeWithText(text).isDisplayed()
        }
    }

    private fun assertSignedOut() {
        awaitScreen("Welcome back. Ready to lift?")
        composeRule.onNodeWithText("Continue with Google").assertExists()
        composeRule.onNodeWithText("Use another account").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, signOuts) }
    }

    @Test
    fun systemBackFromFirstStepReturnsToSignIn() {
        showOnboarding()
        pressBack()
        assertSignedOut()
    }

    @Test
    fun switchingAccountsDiscardsThePreviousDraft() {
        showOnboarding()
        composeRule.onNode(hasSetTextAction()).performTextInput("OldHandle")
        closeSoftKeyboard()
        composeRule.onNodeWithText("Use another account").performClick()
        assertSignedOut()
        composeRule.runOnIdle { sessions.value = authenticatedSession(SessionSource.External, "new-user") }
        composeRule.onNodeWithText("Use another account").assertIsDisplayed()
        composeRule.onNodeWithText("OldHandle").assertDoesNotExist()
    }

    @Test
    fun laterStepsGoBackOnePageBeforeTheToolbarCanExitSetup() {
        showOnboarding()
        composeRule.onNode(hasSetTextAction()).performTextInput("NewHandle")
        closeSoftKeyboard()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Body stats.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
        pressBack()
        awaitScreen("Body stats.")
        pressBack()
        awaitScreen("NewHandle")
        composeRule.runOnIdle { assertEquals(0, signOuts) }
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertSignedOut()
    }
}
