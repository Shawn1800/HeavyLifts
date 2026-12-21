package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T : Any> SelectionSheet(
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    content: @Composable ColumnScope.(T?, (T) -> Unit) -> Unit,
) {
    var pending by remember { mutableStateOf<T?>(null) }
    var finished by remember { mutableStateOf(false) }
    val currentOnSelect by rememberUpdatedState(onSelect)

    // A back or scrim dismissal can finish the same hide animation as a row tap.
    fun finish() {
        if (finished) return
        finished = true
        val choice = pending
        if (choice == null) onDismiss() else currentOnSelect(choice)
    }

    LaunchedEffect(pending) {
        if (pending == null) return@LaunchedEffect
        try {
            sheetState.hide()
            if (!sheetState.isVisible) finish()
        } finally {
            if (!finished && sheetState.targetValue != SheetValue.Hidden) pending = null
        }
    }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = ::finish,
        sheetGesturesEnabled = pending == null,
        dragHandle = { ExpressiveSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        content(pending ?: selected) { choice ->
            if (!finished && pending == null && sheetState.targetValue != SheetValue.Hidden) {
                pending = choice
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExpressiveSheetHandle() {
    var held by remember { mutableStateOf(false) }
    val stretch by animateFloatAsState(
        targetValue = if (held) 1.35f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "Sheet handle width",
    )
    BottomSheetDefaults.DragHandle(
        modifier = Modifier
            .pointerInput(Unit) {
                // Observe without consuming taps or competing with Material's drag gesture.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    held = true
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                        } while (event.changes.any { it.pressed })
                    } finally {
                        held = false
                    }
                }
            }
            .graphicsLayer { scaleX = stretch },
    )
}

@Composable
internal fun Modifier.sheetPress(interactions: InteractionSource): Modifier {
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "Sheet row press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun SheetSelectionCheck(selected: Boolean, tint: Color) {
    val motion = MaterialTheme.motionScheme
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(motion.fastSpatialSpec(), initialScale = 0.55f) + fadeIn(motion.fastEffectsSpec()),
            exit = scaleOut(motion.fastSpatialSpec(), targetScale = 0.55f) + fadeOut(motion.fastEffectsSpec()),
            label = "Sheet selection",
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = tint)
        }
    }
}
