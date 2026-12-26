package com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghostbug.heavyliftsapp.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExerciseViewModel(
    repository: ExerciseRepository,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val retry = MutableSharedFlow<Unit>()

    private val _uiEvent = MutableSharedFlow<ExerciseUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val catalog = repository.observeExercises()
        .map { exercises ->
            val categories = exercises.map { it.category.displayCategory() }
                .filter { it.isNotBlank() }
                .distinct()
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
            if (_selectedCategory.value !in categories) _selectedCategory.value = null
            ExerciseState(exercises = exercises, categories = categories)
        }
        .retryWhen { cause, _ ->
            if (cause !is Exception) return@retryWhen false
            emit(ExerciseState(loadFailed = true))
            retry.first()
            emit(ExerciseState(isSearching = true))
            true
        }

    // Search and category changes filter the current Room snapshot without another fetch.
    val state: StateFlow<ExerciseState> = combine(
        catalog, _searchQuery, _selectedCategory,
    ) { snapshot, query, category ->
        val search = query.trim()
        snapshot.copy(
            searchQuery = query,
            selectedCategory = category,
            exercises = snapshot.exercises.filter { exercise ->
                (category == null || exercise.category.displayCategory() == category) &&
                    exercise.exerciseName.contains(search, ignoreCase = true)
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseState(isSearching = true),
    )

    private fun String.displayCategory() = trim().lowercase().replaceFirstChar(Char::titlecase)

    fun onEvent(event: ExerciseEvent) {
        when (event) {
            is ExerciseEvent.OnSearchQueryChange -> _searchQuery.value = event.query
            is ExerciseEvent.OnSelectCategory -> _selectedCategory.value = event.category
            ExerciseEvent.OnClearCategory -> _selectedCategory.value = null
            ExerciseEvent.RetryCatalog -> viewModelScope.launch { retry.emit(Unit) }
            is ExerciseEvent.OnAddExercise -> {
                val currentState = state.value
                if (currentState.searchQuery != _searchQuery.value ||
                    currentState.selectedCategory != _selectedCategory.value ||
                    currentState.exercises.none { it.id == event.exercise.id }
                ) return

                viewModelScope.launch {
                    _uiEvent.emit(ExerciseUiEvent.AddExercise(exercise = event.exercise))
                }
            }
        }
    }
}
