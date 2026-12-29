package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SplashExitTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fadesMascotBeforeRevealingTheScreenAndBlocksTapsUntilFinished() {
        var mascotAlpha = 1f
        var completions = 0
        var taps = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            var showSplash by remember { mutableStateOf(true) }
            Box {
                Box(Modifier.fillMaxSize().clickable { taps++ })
                if (showSplash) {
                    SplashExit(
                        onSplashAlphaChange = { mascotAlpha = it },
                        onFinished = {
                            showSplash = false
                            completions++
                        },
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(80)
        composeRule.runOnIdle { assertTrue(mascotAlpha > 0f && mascotAlpha < 1f) }
        composeRule.mainClock.advanceTimeBy(120)
        composeRule.onRoot().performTouchInput { click() }
        composeRule.runOnIdle {
            assertEquals(0f, mascotAlpha, 0.001f)
            assertEquals(0, completions)
            assertEquals(0, taps)
        }

        composeRule.mainClock.advanceTimeBy(350)
        composeRule.mainClock.autoAdvance = true
        composeRule.onRoot().performTouchInput { click() }
        composeRule.runOnIdle {
            assertEquals(1, completions)
            assertEquals(1, taps)
        }
    }
}
