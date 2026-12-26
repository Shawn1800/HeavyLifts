package com.ghostbug.heavyliftsapp.presentation.screens.log_workout

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.domain.model.OneRepMaxEntity
import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.domain.model.WorkoutWithExercise
import com.ghostbug.heavyliftsapp.domain.repository.ExerciseRepository
import com.ghostbug.heavyliftsapp.domain.repository.OneRepMaxRepository
import com.ghostbug.heavyliftsapp.domain.repository.WorkoutRepository
import com.ghostbug.heavyliftsapp.domain.usecase.OneRepMaxUseCase
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ProgressLoadState
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class LogWorkoutScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun steppersStopAtTheInclusiveWeightAndRepLimits() {
        val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
        val viewModel = createViewModel(exercise, InMemoryWorkoutRepository())
        val date = System.currentTimeMillis()
        composeRule.setContent {
            Demo103Theme {
                LogWorkoutScreen(exercise.id, date, viewModel, onBack = {})
            }
        }

        fun addAtLimit(weight: String, reps: String, direction: String) {
            composeRule.onNodeWithContentDescription("Weight in kilograms").performTextReplacement(weight)
            val repsField = composeRule.onNodeWithContentDescription("Reps")
            repsField.performTextReplacement(reps)
            repsField.performImeAction()
            composeRule.onNodeWithContentDescription("$direction kg").performScrollTo().performClick()
            composeRule.onNodeWithContentDescription("$direction reps").performScrollTo().performClick()
            composeRule.onNodeWithText("Add set").performScrollTo().performClick()
        }

        addAtLimit("0.5", "1", "Decrease")
        addAtLimit("1000", "1000", "Increase")
        composeRule.runOnIdle {
            assertEquals(
                listOf(0.5f to 1, 1000f to 1000),
                viewModel.state.value.sets.map { it.weight to it.reps },
            )
        }
    }

    @Test
    fun switchingUnitsPreservesTheOriginalLoadAndConvertsNewSetsToKilograms() {
        val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
        val date = System.currentTimeMillis()
        val repository = InMemoryWorkoutRepository().apply {
            rejectInsert = false
            savedSets += WorkoutEntryEntity(
                id = 1L, exerciseId = exercise.id, weight = 100f, reps = 5,
                sets = 1, date = date, userId = "",
            )
        }
        val viewModel = createViewModel(exercise, repository)
        val unit = mutableStateOf(ExerciseWeightUnit.KG)
        val finished = AtomicBoolean(false)
        composeRule.setContent {
            Demo103Theme {
                CompositionLocalProvider(LocalExerciseWeightUnit provides unit.value) {
                    LogWorkoutScreen(exercise.id, date, viewModel) { finished.set(true) }
                }
            }
        }
        val kg = composeRule.onNodeWithContentDescription("Weight in kilograms")
        val lbs = composeRule.onNodeWithContentDescription("Weight in pounds")
        kg.assertTextEquals("100.0")
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.LBS }
        lbs.assertTextEquals("220.46")
        composeRule.onNodeWithContentDescription("Increase lbs").performScrollTo().performClick()
        lbs.assertTextEquals("221.46")
        composeRule.onNodeWithContentDescription("Decrease lbs").performScrollTo().performClick()
        lbs.assertTextEquals("220.46")
        composeRule.onNodeWithContentDescription("Increase reps").performScrollTo().performClick()
        composeRule.onNodeWithText("Add set").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(100f, viewModel.state.value.sets.last().weight, 0f)
            assertEquals(6, viewModel.state.value.sets.last().reps)
        }

        lbs.performTextReplacement("224")
        composeRule.onNodeWithContentDescription("Increase lbs").performScrollTo().performClick()
        lbs.assertTextEquals("225")
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.KG }
        kg.assertTextEquals("102.06")
        composeRule.runOnIdle { unit.value = ExerciseWeightUnit.LBS }
        lbs.assertTextEquals("225")
        composeRule.onNodeWithText("Finish lift").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { finished.get() }
        composeRule.runOnIdle {
            assertEquals(3, repository.savedSets.size)
            assertEquals(100f, repository.savedSets[1].weight, 0f)
            assertEquals(102.05828f, repository.savedSets.last().weight, 0.00001f)
        }
    }

    @Test
    fun poundsAreValidatedForAddingAndFinishingWithoutChangingStoredUnits() = runBlocking {
        withContext(Dispatchers.Main) {
            val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
            val repository = InMemoryWorkoutRepository().apply { rejectInsert = false }
            val viewModel = createViewModel(exercise, repository)
            val lbs = ExerciseWeightUnit.LBS
            val events = Channel<LogWorkoutUiEvent>(Channel.UNLIMITED)
            val collector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.uiEvent.collect { events.send(it) }
            }
            try {
                viewModel.onEvent(LogWorkoutEvent.SetExerciseById(exercise.id, System.currentTimeMillis()))
                viewModel.onEvent(LogWorkoutEvent.OnAddingSets(exercise.id, "1.09", "5", lbs))
                viewModel.onEvent(LogWorkoutEvent.SaveWorkout("2204.63", "5", lbs))
                repeat(2) {
                    val error = withTimeout(5.seconds) { events.receive() } as LogWorkoutUiEvent.SendSnackbar
                    assertTrue(error.message.contains("lbs"))
                }
                assertTrue(viewModel.state.value.sets.isEmpty())
                assertTrue(repository.savedSets.isEmpty())
                viewModel.onEvent(LogWorkoutEvent.OnAddingSets(exercise.id, "135,5", "10", lbs))
                viewModel.onEvent(LogWorkoutEvent.SaveWorkout("2204.62", "1", lbs))
                assertEquals(LogWorkoutUiEvent.NavBackToHome, withTimeout(5.seconds) { events.receive() })
                assertEquals(61.461765f, repository.savedSets.first().weight, 0.00001f)
                assertEquals(1000f, repository.savedSets.last().weight, 0f)
            } finally {
                collector.cancel()
            }
        }
    }

    @Test
    fun finishingAfterDeletingTheLastSetKeepsTheWorkoutEmpty() {
        val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
        val date = System.currentTimeMillis()
        val workoutRepository = InMemoryWorkoutRepository().apply {
            rejectInsert = false
            savedSets += WorkoutEntryEntity(
                id = 1L,
                exerciseId = exercise.id,
                weight = 80f,
                reps = 5,
                sets = 1,
                date = date,
                userId = "",
            )
        }
        val viewModel = createViewModel(exercise, workoutRepository)
        val finished = AtomicBoolean(false)
        composeRule.setContent {
            Demo103Theme {
                LogWorkoutScreen(
                    exerciseId = exercise.id,
                    dateMillis = date,
                    logWorkoutViewModel = viewModel,
                    onBack = { finished.set(true) },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Delete set").performScrollTo().performClick()
        composeRule.onNodeWithText("Finish lift").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { finished.get() }
        composeRule.runOnIdle { assertTrue(workoutRepository.savedSets.isEmpty()) }
    }

    @Test
    fun retriesMultipleSetsAndAppendsToTheReopenedLift() = runBlocking {
        withContext(Dispatchers.Main) {
            val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
            val workoutRepository = InMemoryWorkoutRepository()
            val viewModel = createViewModel(exercise, workoutRepository)
            val openLift = LogWorkoutEvent.SetExerciseById(exercise.id, System.currentTimeMillis())
            val addSet = LogWorkoutEvent.OnAddingSets(exercise.id, "80", "5")
            val events = mutableListOf<LogWorkoutUiEvent>()
            val collector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.uiEvent.collect { events.add(it) }
            }

            try {
                viewModel.onEvent(openLift)
                viewModel.onEvent(addSet)
                viewModel.onEvent(addSet)
                assertEquals(listOf(1, 2), viewModel.state.value.sets.map { it.sets })
                val unsavedProgress = awaitProgress(viewModel)
                assertTrue(unsavedProgress.chartPoints.isEmpty())

                viewModel.onEvent(LogWorkoutEvent.SaveWorkout())
                yield()
                assertEquals(LogWorkoutUiEvent.SendSnackbar("Error saving: Insert failed"), events.single())
                assertEquals(2, viewModel.state.value.sets.size)
                assertTrue(workoutRepository.savedSets.isEmpty())

                workoutRepository.rejectInsert = false
                viewModel.onEvent(LogWorkoutEvent.SaveWorkout())
                yield()
                assertEquals(LogWorkoutUiEvent.NavBackToHome, events.last())
                assertEquals(listOf(1, 2), workoutRepository.savedSets.map { it.sets })

                viewModel.onEvent(openLift)
                assertTrue(viewModel.state.value.sets.all { it.id > 0L })
                val savedProgress = awaitProgress(viewModel)
                assertEquals(80f, savedProgress.chartPoints.single().weight, 0f)
                viewModel.onEvent(addSet)
                viewModel.onEvent(LogWorkoutEvent.SaveWorkout())
                yield()
                assertEquals(listOf(1, 2, 3), workoutRepository.savedSets.map { it.sets })
            } finally {
                collector.cancel()
            }
        }
    }

    @Test
    fun savesDecimalWeightsAndKeepsStagedSetsWhenInputIsInvalid() = runBlocking {
        withContext(Dispatchers.Main) {
            val exercise = ExerciseEntity(id = 1L, exerciseName = "Squat", category = "Legs")
            val workoutRepository = InMemoryWorkoutRepository().apply { rejectInsert = false }
            val viewModel = createViewModel(exercise, workoutRepository)
            val events = Channel<LogWorkoutUiEvent>(Channel.UNLIMITED)
            val collector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.uiEvent.collect { events.send(it) }
            }

            try {
                viewModel.onEvent(LogWorkoutEvent.SetExerciseById(exercise.id, System.currentTimeMillis()))
                viewModel.onEvent(LogWorkoutEvent.OnAddingSets(exercise.id, "80,5", "6"))
                val stagedSets = viewModel.state.value.sets
                assertEquals(80.5f, stagedSets.single().weight, 0f)
                assertEquals(6, stagedSets.single().reps)

                val invalidInputs = listOf(
                    "" to "",
                    "82.25" to "",
                    "-82.25" to "5",
                    "0.49" to "5",
                    "1000.01" to "5",
                    "1000.00001" to "5",
                    "82.25" to "0",
                    "82.25" to "1001",
                    "Infinity" to "5",
                    "82.25" to "5.5"
                )
                for ((weight, reps) in invalidInputs) {
                    viewModel.onEvent(LogWorkoutEvent.OnAddingSets(exercise.id, weight, reps))
                    assertTrue(withTimeout(5.seconds) { events.receive() } is LogWorkoutUiEvent.SendSnackbar)
                    assertEquals(stagedSets, viewModel.state.value.sets)

                    viewModel.onEvent(LogWorkoutEvent.SaveWorkout(weight, reps))
                    assertTrue(withTimeout(5.seconds) { events.receive() } is LogWorkoutUiEvent.SendSnackbar)
                    assertEquals(stagedSets, viewModel.state.value.sets)
                    assertTrue(workoutRepository.savedSets.isEmpty())
                }

                viewModel.onEvent(LogWorkoutEvent.SaveWorkout("82.25", "5"))
                assertEquals(LogWorkoutUiEvent.NavBackToHome, withTimeout(5.seconds) { events.receive() })
                assertEquals(listOf(80.5f, 82.25f), workoutRepository.savedSets.map { it.weight })
                assertEquals(listOf(6, 5), workoutRepository.savedSets.map { it.reps })
            } finally {
                collector.cancel()
            }
        }
    }

    private suspend fun awaitProgress(viewModel: LogWorkoutViewModel): ProgressLoadState.Ready =
        withTimeout(5.seconds) {
            viewModel.state.map { it.progress }.filterIsInstance<ProgressLoadState.Ready>().first()
        }

    private fun createViewModel(
        exercise: ExerciseEntity,
        workoutRepository: WorkoutRepository,
    ): LogWorkoutViewModel {
        val oneRepMaxRepository = StubOneRepMaxRepository()
        return LogWorkoutViewModel(
            workoutRepository = workoutRepository,
            oneRepMaxRepository = oneRepMaxRepository,
            oneRepMaxUseCase = OneRepMaxUseCase(oneRepMaxRepository, workoutRepository),
            exerciseRepository = StubExerciseRepository(exercise)
        )
    }

    private class InMemoryWorkoutRepository : WorkoutRepository {
        val savedSets = mutableListOf<WorkoutEntryEntity>()
        var rejectInsert = true

        override suspend fun insertWorkoutEntry(entries: List<WorkoutEntryEntity>) {
            check(!rejectInsert) { "Insert failed" }
            for (entry in entries) {
                savedSets.add(entry.copy(id = savedSets.size + 1L))
            }
        }

        override suspend fun getWorkoutByExerciseAndDate(exerciseId: Long, date: Long) =
            savedSets.toList()

        override suspend fun getWorkoutsByExercise(exerciseId: Long) = savedSets.toList()

        override suspend fun getWorkoutByDate(date: Long): List<WorkoutWithExercise> = emptyList()

        override suspend fun getSetCountsByDate(
            start: LocalDate,
            endExclusive: LocalDate,
        ): Map<LocalDate, Int> {
            val zone = TimeZone.currentSystemDefault()
            return savedSets.asSequence()
                .map { Instant.fromEpochMilliseconds(it.date).toLocalDateTime(zone).date }
                .filter { it in start..<endExclusive }
                .groupingBy { it }
                .eachCount()
        }

        override suspend fun deleteSetById(id: Long) {
            savedSets.removeAll { it.id == id }
        }
        override suspend fun getMaxWeightByExercise(exerciseId: Long): Float? = null
    }

    private class StubExerciseRepository(private val exercise: ExerciseEntity) : ExerciseRepository {
        override suspend fun getExerciseById(id: Long) = exercise.takeIf { it.id == id }
        override suspend fun insertExercises(exercises: List<ExerciseEntity>) = Unit
        override fun observeExercises() = kotlinx.coroutines.flow.flowOf(listOf(exercise))
    }

    private class StubOneRepMaxRepository : OneRepMaxRepository {
        override suspend fun replaceTimeline(
            exerciseId: Long,
            records: List<OneRepMaxEntity>
        ) = Unit
        override val updates = MutableSharedFlow<Unit>()

        override suspend fun insert(entity: OneRepMaxEntity) = Unit
        override suspend fun getChangePercentageForDate(exerciseId: Long, date: Long): Double? = null
        override suspend fun getOneRepMaxForDate(date: Long): List<OneRepMaxEntity> = emptyList()
        override suspend fun getLatest(exerciseId: Long): OneRepMaxEntity? = null
        override suspend fun getPersonalBestBefore(exerciseId: Long, date: Long): OneRepMaxEntity? = null
        override suspend fun getNext(exerciseId: Long, date: Long): OneRepMaxEntity? = null
        override suspend fun deleteOneRepMax(exerciseId: Long, date: Long) = Unit
        override suspend fun deleteByExercise(exerciseId: Long) = Unit
        override suspend fun update(entity: OneRepMaxEntity) = Unit
        override suspend fun getByDate(exerciseId: Long, date: Long): OneRepMaxEntity? = null
    }
}
