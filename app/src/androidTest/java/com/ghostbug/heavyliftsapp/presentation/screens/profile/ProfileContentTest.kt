package com.ghostbug.heavyliftsapp.presentation.screens.profile

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.HeightUnit
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.WeightUnit
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val profile = ProfileState(
        userName = "alex_lifts",
        email = "alex.lifts.with.a.long.address@example.com",
        height = 167.6f,
        heightInputText = "%.1f".format(167.6f),
    )
    private val state = mutableStateOf(profile)
    private val events = mutableListOf<ProfileEvent>()

    private fun showProfile() {
        composeRule.setContent {
            Demo103Theme {
                ProfileContent(
                    state = state.value,
                    onBackClick = { error("Unexpected back navigation") },
                    onEvent = { event ->
                        events.add(event)
                        val current = state.value
                        state.value = when (event) {
                            ProfileEvent.StartEditing -> current.copy(isEditing = true)
                            ProfileEvent.CancelEditing -> profile
                            is ProfileEvent.OnHeightUnitChanged -> current.copy(heightUnit = event.value)
                            is ProfileEvent.OnWeightUnitChanged -> current.copy(weightUnit = event.value)
                            else -> current
                        }
                    },
                )
            }
        }
    }

    @Test
    fun displaysPlainUsernameAndOneEmailAndRequestsConfirmationForAccountActions() {
        showProfile()
        composeRule.onNodeWithText(profile.userName).assertIsDisplayed()
        composeRule.onNodeWithText("@${profile.userName}", substring = true).assertDoesNotExist()
        composeRule.onAllNodesWithText(profile.email, substring = true).assertCountEquals(1)
        composeRule.onNodeWithText("${profile.heightInputText} cm").assertIsDisplayed()

        composeRule.onNodeWithText("Sign out").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete account").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(ProfileEvent.ShowLogoutDialog, ProfileEvent.ShowDeleteDialog), events)
        }
    }

    @Test
    fun editModeCanBeCancelledOrSavedWithSelectedUnits() {
        showProfile()
        val edit = composeRule.onNodeWithText("Edit profile")
        edit.performClick()
        composeRule.onNodeWithContentDescription("Cancel editing").performClick()
        composeRule.onNodeWithText("Save").assertDoesNotExist()
        edit.performClick()

        val cm = composeRule.onNodeWithText("cm")
        val kg = composeRule.onNodeWithText("kg")
        val ft = composeRule.onNodeWithText("ft")
        val lbs = composeRule.onNodeWithText("lbs")
        cm.performScrollTo().assertIsSelected()
        ft.assertIsNotSelected().performClick()
        ft.assertIsSelected()
        cm.assertIsNotSelected()
        kg.performScrollTo().assertIsSelected()
        lbs.assertIsNotSelected().performClick()
        lbs.assertIsSelected()
        kg.assertIsNotSelected()
        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    ProfileEvent.StartEditing,
                    ProfileEvent.CancelEditing,
                    ProfileEvent.StartEditing,
                    ProfileEvent.OnHeightUnitChanged(HeightUnit.FEET),
                    ProfileEvent.OnWeightUnitChanged(WeightUnit.LBS),
                    ProfileEvent.SaveProfile,
                ),
                events,
            )
        }
    }
}
