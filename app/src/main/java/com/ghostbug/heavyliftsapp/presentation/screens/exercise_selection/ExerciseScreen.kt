package com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExpressiveLoadingIndicator
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExerciseCategoryIcon
import com.ghostbug.heavyliftsapp.presentation.ui.components.sheetPress
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsType

@Composable
internal fun ExerciseSelectionSheetContent(
    viewModel: ExerciseViewModel,
    onExerciseSelected: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnExerciseSelected by rememberUpdatedState(onExerciseSelected)
    val currentOnClose by rememberUpdatedState(onClose)

    LaunchedEffect(viewModel) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ExerciseUiEvent.AddExercise -> currentOnExerciseSelected(event.exercise.id)
                is ExerciseUiEvent.NavigateBack -> currentOnClose()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SelectionTopBar(onClose = onClose)

        if (state.categories.isNotEmpty()) {
            ExerciseCategoryPills(
                categories = state.categories,
                selectedCategory = state.selectedCategory,
                onCategorySelected = { category ->
                    viewModel.onEvent(
                        if (category == null) ExerciseEvent.OnClearCategory
                        else ExerciseEvent.OnSelectCategory(category)
                    )
                },
            )
        }

        ExerciseSearchField(
            query = state.searchQuery,
            onQueryChange = { viewModel.onEvent(ExerciseEvent.OnSearchQueryChange(it)) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(HeavyLiftsColors.BgElevated)
        ) {
            when {
                state.isSearching -> ExerciseLoadingIndicator()
                state.loadFailed -> ExerciseErrorMessage(
                    message = stringResource(R.string.exercise_catalog_unavailable),
                    onRetry = { viewModel.onEvent(ExerciseEvent.RetryCatalog) },
                )
                state.exercises.isEmpty() -> ExerciseEmptyState(
                    hasQuery = state.searchQuery.isNotBlank(),
                    hasCategory = state.selectedCategory != null,
                )
                else -> ExerciseList(
                    exercises = state.exercises,
                    onClickExercise = { viewModel.onEvent(ExerciseEvent.OnAddExercise(it)) }
                )
            }
        }
    }
}

@Composable
private fun SelectionTopBar(onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.add_exercise),
            modifier = Modifier.weight(1f),
            color = HeavyLiftsColors.Fg1,
            fontFamily = HeavyLiftsType.Display,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp
        )

        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(android.R.string.cancel),
                tint = HeavyLiftsColors.Navy
            )
        }
    }
}

// ─── Search Field ─────────────────────────────────────────────────────────────

@Composable
private fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        placeholder = {
            Text(
                text = "Search exercises",
                color = HeavyLiftsColors.Fg3,
                fontSize = 15.sp,
                fontFamily = HeavyLiftsType.Body
            )
        },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = HeavyLiftsColors.Fg2,
                modifier = Modifier.size(22.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Default.Clear,
                        contentDescription = "Clear",
                        tint = HeavyLiftsColors.Fg2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(26.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = HeavyLiftsColors.Fg1,
            unfocusedTextColor = HeavyLiftsColors.Fg1,
            focusedBorderColor = HeavyLiftsColors.NavyStrong,
            unfocusedBorderColor = HeavyLiftsColors.BorderSubtle,
            focusedPlaceholderColor = HeavyLiftsColors.Fg3,
            unfocusedPlaceholderColor = HeavyLiftsColors.Fg3,
            cursorColor = HeavyLiftsColors.NavyStrong,
            focusedContainerColor = HeavyLiftsColors.BgOverlay,
            unfocusedContainerColor = HeavyLiftsColors.BgElevated,
        )
    )
}

@Composable
private fun ExerciseCategoryPills(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .horizontalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExerciseCategoryPill(
            label = stringResource(R.string.exercise_category_all),
            selected = selectedCategory == null,
            onClick = { onCategorySelected(null) },
        )
        categories.forEach { category ->
            ExerciseCategoryPill(
                label = category,
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
            )
        }
    }
}

@Composable
private fun ExerciseCategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val motion = MaterialTheme.motionScheme
    val background by animateColorAsState(
        if (selected) HeavyLiftsColors.AccentStrong else HeavyLiftsColors.BgChip,
        motion.fastEffectsSpec(),
        label = "Category background",
    )
    val foreground by animateColorAsState(
        if (selected) HeavyLiftsColors.OnAccent else HeavyLiftsColors.Fg1,
        motion.fastEffectsSpec(),
        label = "Category text",
    )
    Box(
        modifier = Modifier
            .sheetPress(interactions)
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(background)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = foreground,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

// ─── Exercise List ────────────────────────────────────────────────────────────

@Composable
fun ExerciseList(
    exercises: List<ExerciseEntity>,
    onClickExercise: (ExerciseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 32.dp)
    ) {
        items(items = exercises, key = { it.id }) { exercise ->
            ExerciseCard(
                exercise = exercise,
                onClickExercise = { onClickExercise(exercise) }
            )
        }
    }
}

// ─── Exercise Item ────────────────────────────────────────────────────────────

@Composable
private fun ExerciseCard(
    exercise: ExerciseEntity,
    onClickExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactions = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .sheetPress(interactions)
            .clip(RoundedCornerShape(28.dp))
            .background(HeavyLiftsColors.BgChip)
            .clickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClickExercise,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExerciseCategoryIcon(
            category = exercise.category,
            modifier = Modifier.size(54.dp),
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = HeavyLiftsColors.NavyStrong,
                modifier = Modifier.size(25.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.exerciseName,
                color = HeavyLiftsColors.Fg1,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = HeavyLiftsType.Display,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = exercise.category,
                color = HeavyLiftsColors.Fg3,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = HeavyLiftsType.Body
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(HeavyLiftsColors.AccentStrong),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = HeavyLiftsColors.OnAccent,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

// ─── Loading ──────────────────────────────────────────────────────────────────

@Composable
private fun ExerciseLoadingIndicator() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ExpressiveLoadingIndicator(
                color = HeavyLiftsColors.NavyStrong,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Searching…",
                color = HeavyLiftsColors.Fg2,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// ─── Empty State ──────────────────────────────────────────────────────────────

@Composable
private fun ExerciseEmptyState(hasQuery: Boolean, hasCategory: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(HeavyLiftsColors.AccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasQuery) Icons.Default.Search else Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = HeavyLiftsColors.OnAccentSoft,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (hasQuery || hasCategory) "No matches" else "No exercises yet",
                color = HeavyLiftsColors.Fg1,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    hasQuery -> "Try a different search term."
                    hasCategory -> stringResource(R.string.exercise_category_empty)
                    else -> "Exercises will appear here when available."
                },
                color = HeavyLiftsColors.Fg2,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── Error ────────────────────────────────────────────────────────────────────

@Composable
private fun ExerciseErrorMessage(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(HeavyLiftsColors.DangerSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = HeavyLiftsColors.Danger,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Something went wrong",
                color = HeavyLiftsColors.Fg1,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = HeavyLiftsColors.Fg2,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
                lineHeight = 20.sp
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.exercise_retry))
            }
        }
    }
}
