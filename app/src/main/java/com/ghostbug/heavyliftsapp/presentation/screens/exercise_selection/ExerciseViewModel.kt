package com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.domain.repository.ExerciseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class ExerciseViewModel(
    private val repository: ExerciseRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _categories = MutableStateFlow<Map<String, List<String>>?>(null)

    private val _uiEvent = MutableSharedFlow<ExerciseUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    // ── UI State ──────────────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    private val filteredExercises = combine(
        _searchQuery.debounce(300),
        _selectedCategory
    ) { query, category ->
        query to category
    }.flatMapLatest { (query, category) ->
        flow<FilterResult?> {
            val exercises = try {
                val isUnfiltered = query.isBlank() && category == null
                val catalog = if (isUnfiltered || _categories.value == null) {
                    loadCatalog()
                } else {
                    emptyList()
                }

                when {
                    category != null -> _categories.value?.get(category).orEmpty()
                        .flatMap { storedCategory ->
                            if (query.isBlank()) repository.getExerciseByCategory(storedCategory)
                            else repository.searchExerciseByCategory(query, storedCategory)
                        }
                        .distinctBy { it.id }
                    query.isNotBlank() -> repository.searchExercises(query)
                    else -> catalog
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            emit(FilterResult(query, category, exercises))
        }.onStart { emit(null) }
    }

    private suspend fun loadCatalog(): List<ExerciseEntity> {
        return try {
            repository.getAllExercises().also { exercises ->
                _categories.value = exercises.map { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .groupBy { it.trim().lowercase().replaceFirstChar(Char::titlecase) }
                    .toSortedMap(String.CASE_INSENSITIVE_ORDER)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    val state: StateFlow<ExerciseState> = combine(
        _searchQuery,
        _selectedCategory,
        _categories,
        filteredExercises
    ) { query, category, categories, result ->
        val matchingResult = result?.takeIf { it.query == query && it.category == category }
        ExerciseState(
            exercises = matchingResult?.exercises.orEmpty(),
            searchQuery = query,
            selectedCategory = category,
            isSearching = matchingResult == null,
            categories = categories.orEmpty().keys.toList(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseState(isSearching = true)
    )

    private data class FilterResult(
        val query: String,
        val category: String?,
        val exercises: List<ExerciseEntity>,
    )

    fun onEvent(event: ExerciseEvent) {
        when (event) {
            is ExerciseEvent.OnSearchQueryChange -> {
                _searchQuery.value = event.query
            }
            is ExerciseEvent.OnSelectCategory -> {
                _selectedCategory.value = event.category
            }
            is ExerciseEvent.OnClearCategory -> {
                _selectedCategory.value = null
            }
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
