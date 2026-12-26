package com.ghostbug.heavyliftsapp.presentation.screens.log_workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghostbug.heavyliftsapp.domain.model.ProgressMetric
import com.ghostbug.heavyliftsapp.domain.model.ProgressRange
import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.domain.repository.ExerciseRepository
import com.ghostbug.heavyliftsapp.domain.repository.OneRepMaxRepository
import com.ghostbug.heavyliftsapp.domain.repository.WorkoutRepository
import com.ghostbug.heavyliftsapp.domain.usecase.GetExerciseProgressUseCase
import com.ghostbug.heavyliftsapp.domain.usecase.OneRepMaxUseCase
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ProgressLoadState
import com.ghostbug.heavyliftsapp.presentation.screens.progress.chartState
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class LogWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val oneRepMaxRepository: OneRepMaxRepository,
    private val oneRepMaxUseCase: OneRepMaxUseCase,
    private val exerciseRepository: ExerciseRepository,
    private val getExerciseProgress: GetExerciseProgressUseCase = GetExerciseProgressUseCase(workoutRepository),
) : ViewModel() {
    private val _state = MutableStateFlow(LogWorkoutState())
    val state: StateFlow<LogWorkoutState> = _state.asStateFlow()
    private val _uiEvent = MutableSharedFlow<LogWorkoutUiEvent>(extraBufferCapacity = 1)
    val uiEvent: SharedFlow<LogWorkoutUiEvent> = _uiEvent.asSharedFlow()
    private var loadJob: Job? = null
    private var progressJob: Job? = null

    fun onEvent(event: LogWorkoutEvent) {
        when (event) {
            is LogWorkoutEvent.OnAddingSets -> handleAddSet(event)
            is LogWorkoutEvent.DeleteSet -> handleDeleteSet(event.id)
            is LogWorkoutEvent.UpdateReps -> handleUpdateReps(event.id, event.reps)
            is LogWorkoutEvent.UpdateWeight -> handleUpdateWeight(event.id, event.weight)
            is LogWorkoutEvent.SetExerciseById -> handleSetExerciseById(event)
            is LogWorkoutEvent.SaveWorkout -> saveWorkout(event)
            LogWorkoutEvent.RetryProgress -> _state.value.exercise?.id?.let(::loadExerciseProgress)
        }
    }

    private fun handleSetExerciseById(event: LogWorkoutEvent.SetExerciseById) {
        loadJob?.cancel()
        progressJob?.cancel()
        _state.update {
            it.copy(
                exercise = null,
                sets = emptyList(),
                hasDeletedSet = false,
                dateMillis = event.dateMillis,
                progress = ProgressLoadState.Loading,
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val exercise = exerciseRepository.getExerciseById(event.exerciseId)
                if (exercise != null) {
                    val list = workoutRepository.getWorkoutByExerciseAndDate(event.exerciseId, event.dateMillis)
                    ensureActive()
                    _state.update {
                        it.copy(exercise = exercise, dateMillis = event.dateMillis, sets = list)
                    }
                    loadExerciseProgress(exercise.id)
                } else {
                    sendSnackbar("Exercise not found")
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                sendSnackbar("Error loading exercise: ${e.message}")
            }
        }
    }

    private fun loadExerciseProgress(exerciseId: Long) {
        progressJob?.cancel()
        _state.update { it.copy(progress = ProgressLoadState.Loading) }
        progressJob = viewModelScope.launch {
            val progress = try {
                getExerciseProgress(exerciseId).chartState(ProgressMetric.TopWeight, ProgressRange.Month)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ProgressLoadState.Error
            }
            ensureActive()
            _state.update { it.copy(progress = progress) }
        }
    }

    private fun handleAddSet(event: LogWorkoutEvent.OnAddingSets) {
        val currentState = _state.value
        if (currentState.isUpdatingSets || currentState.exercise?.id != event.exerciseId) return

        val newSet = createDraftSet(
            currentState, event.weight, event.reps, event.unit, event.originalWeightKg,
        ) ?: return
        _state.update { it.copy(sets = it.sets + newSet) }
    }

    private fun handleDeleteSet(id: Long) {
        val currentState = _state.value
        val exerciseId = currentState.exercise?.id ?: return
        if (currentState.isUpdatingSets || currentState.sets.none { it.id == id }) return
        val updatedSets = currentState.sets.filter { it.id != id }

        if (id <= 0L) {
            _state.update { it.copy(sets = updatedSets, hasDeletedSet = true) }
            return
        }

        _state.update { it.copy(isUpdatingSets = true) }
        viewModelScope.launch {
            try {
                workoutRepository.deleteSetById(id)

                val openWorkout = _state.value
                if (openWorkout.exercise?.id == exerciseId &&
                    openWorkout.dateMillis == currentState.dateMillis
                ) {
                    _state.update { it.copy(sets = updatedSets, hasDeletedSet = true) }
                    loadExerciseProgress(exerciseId)
                }

                val normalizedDate = getNormalizedDate(currentState.dateMillis)
                if (updatedSets.none { it.id > 0L }) {
                    oneRepMaxRepository.deleteOneRepMax(exerciseId, normalizedDate)
                } else {
                    oneRepMaxUseCase(exerciseId, normalizedDate, updatedSets)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                sendSnackbar("Error deleting: ${e.message}")
            } finally {
                _state.update { it.copy(isUpdatingSets = false) }
            }
        }
    }

    private fun handleUpdateReps(id: Long, reps: String) {
        // no-op: logged set text fields use local Compose state; not synced to VM
    }

    private fun handleUpdateWeight(id: Long, weight: String) {
        // no-op: logged set text fields use local Compose state; not synced to VM
    }


    private fun createDraftSet(
        currentState: LogWorkoutState,
        weightInput: String?,
        repsInput: String?,
        unit: ExerciseWeightUnit,
        originalWeightKg: Float?,
    ): WorkoutEntryEntity? {
        val input = parseSetInput(weightInput, repsInput, unit, originalWeightKg)
        if (input == null) {
            val limits = unit.inputRange
            sendSnackbar(
                "Enter ${limits.start}–${limits.endInclusive} ${unit.symbol} " +
                    "and ${SetRepRange.first}–${SetRepRange.last} reps"
            )
            return null
        }
        val (weight, reps) = input
        val setNumber = currentState.nextSetNumber
        return WorkoutEntryEntity(
            id = -setNumber.toLong(),
            exerciseId = currentState.exercise?.id ?: return null,
            weight = weight,
            reps = reps,
            sets = setNumber,
            date = currentState.dateMillis,
            userId = ""
        )
    }

    private fun saveWorkout(event: LogWorkoutEvent.SaveWorkout) {
        val currentState = _state.value
        val exerciseId = currentState.exercise?.id ?: return
        if (currentState.isUpdatingSets) return

        val pendingSet = if (event.currentWeight != null || event.currentReps != null) {
            createDraftSet(
                currentState, event.currentWeight, event.currentReps, event.unit, event.originalWeightKg,
            ) ?: return
        } else {
            null
        }

        val dateToSave = getNormalizedDate(currentState.dateMillis)
        val newSets = (currentState.sets.filter { it.id <= 0L } + listOfNotNull(pendingSet))
            .map { it.copy(id = 0L, date = dateToSave) }

        if (newSets.isEmpty() && currentState.sets.isEmpty() && !currentState.hasDeletedSet) {
            sendSnackbar("Add at least 1 set")
            return
        }

        _state.update { it.copy(isUpdatingSets = true) }
        viewModelScope.launch {
            try {
                if (newSets.isNotEmpty()) {
                    workoutRepository.insertWorkoutEntry(newSets)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendSnackbar("Error saving: ${e.message}")
                return@launch
            } finally {
                _state.update { it.copy(isUpdatingSets = false) }
            }

            _uiEvent.emit(LogWorkoutUiEvent.NavBackToHome)

            if (newSets.isNotEmpty()) {
                try {
                    val allSets = currentState.sets.filter { it.id > 0L } + newSets
                    oneRepMaxUseCase(exerciseId, dateToSave, allSets)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The sets are saved even if personal records cannot be refreshed.
                }
            }
        }
    }

    private fun getNormalizedDate(millis: Long): Long {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    private fun sendSnackbar(message: String) {
        viewModelScope.launch { _uiEvent.emit(LogWorkoutUiEvent.SendSnackbar(message)) }
    }
}

internal val SetRepRange = 1..1000

internal fun parseSetInput(
    weight: String?,
    reps: String?,
    unit: ExerciseWeightUnit = ExerciseWeightUnit.KG,
    originalWeightKg: Float? = null,
): Pair<Float, Int>? {
    val parsedWeight = unit.parseKilograms(weight, originalWeightKg) ?: return null
    val parsedReps = reps?.toIntOrNull()?.takeIf { it in SetRepRange } ?: return null
    return parsedWeight to parsedReps
}