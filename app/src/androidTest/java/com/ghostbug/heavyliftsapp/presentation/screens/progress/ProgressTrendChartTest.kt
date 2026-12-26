package com.ghostbug.heavyliftsapp.presentation.screens.progress

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostbug.heavyliftsapp.domain.model.ProgressChartPoint
import com.ghostbug.heavyliftsapp.domain.model.ProgressHistory
import com.ghostbug.heavyliftsapp.domain.model.ProgressMetric
import com.ghostbug.heavyliftsapp.domain.model.ProgressRange
import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.LightPalette
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressTrendChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun history(): ProgressHistory {
        val today = LocalDate.now()
        fun entry(date: LocalDate, weight: Float, reps: Int) = WorkoutEntryEntity(
            exerciseId = 1L,
            weight = weight,
            reps = reps,
            sets = 1,
            date = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            userId = "test",
        )
        return ProgressHistory(listOf(entry(today.minusDays(1), 50f, 5), entry(today, 100f, 3)))
    }

    private fun pounds(value: Double) = "${NumberFormat.getNumberInstance().format(value)} lbs"

    @Test
    fun changingUnitUpdatesGraphDescriptionAndLatestRecordWithoutResettingMetric() {
        val unit = mutableStateOf(ExerciseWeightUnit.KG)
        val progress = history().chartState(ProgressMetric.TopWeight, ProgressRange.Month)
        composeRule.setContent {
            Demo103Theme {
                CompositionLocalProvider(LocalExerciseWeightUnit provides unit.value) {
                    ExerciseProgressSection(progress = progress, onRetry = {})
                }
            }
        }

        composeRule.onNodeWithContentDescription("Latest 100 kg.", substring = true).assertExists()
        composeRule.onNodeWithText("+50 kg PR").assertExists()
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.LBS }
        composeRule.onNodeWithContentDescription(
            "Lowest ${pounds(110.23)}. Highest ${pounds(220.46)}. Latest ${pounds(220.46)}.",
            substring = true,
        ).assertExists()
        composeRule.onNodeWithText("${pounds(220.46)} × 3 reps").assertExists()
        composeRule.onNodeWithText("+${pounds(110.23)} PR").assertExists()

        composeRule.onNodeWithText("1RM").performClick()
        composeRule.onNodeWithContentDescription("Latest ${pounds(242.51)}.", substring = true).assertExists()
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.KG }
        composeRule.onNodeWithContentDescription("Latest 110 kg.", substring = true).assertExists()
    }

    @Test
    fun recordsConvertTheHeaviestWeightVolumeAndMaxRepsDetail() {
        val unit = mutableStateOf(ExerciseWeightUnit.KG)
        val history = history()
        composeRule.setContent {
            Demo103Theme {
                CompositionLocalProvider(LocalExerciseWeightUnit provides unit.value) {
                    ProgressPersonalRecords(history)
                }
            }
        }

        composeRule.onNodeWithText("100 kg").assertExists()
        composeRule.onNodeWithText("300 kg").assertExists()
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.LBS }
        composeRule.onNodeWithText(pounds(220.46)).assertExists()
        composeRule.onNodeWithText(pounds(661.39)).assertExists()
        composeRule.onNodeWithText("${pounds(110.23)} × 5 reps", substring = true).assertExists()
        composeRule.onNodeWithText("5 reps").assertExists()
    }

    @Test
    fun singleSessionDrawsMarkerWithinChart() {
        composeRule.setContent {
            Demo103Theme {
                Box(Modifier.width(240.dp).testTag("chart")) {
                    ProgressTrendChart(
                        points = listOf(ProgressChartPoint(LocalDate.of(2026, 11, 24), 100f)),
                        metricLabel = "weight",
                    )
                }
            }
        }

        val pixels = composeRule.onNodeWithTag("chart").captureToImage().toPixelMap()
        val hasMarker = (0 until pixels.height).any { y ->
            (0 until pixels.width).any { x -> pixels[x, y] == LightPalette.NavyStrong }
        }
        assertTrue("The latest workout marker should be visible", hasMarker)
    }
}
