package com.ghostbug.heavyliftsapp.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExpressiveSheetHandle
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors

internal object ExerciseSheetSceneStrategy : SceneStrategy<NavKey> {
    private const val EXERCISE_SHEET_KEY = "is_exercise_sheet"

    val entryMetadata: Map<String, Any> = mapOf(EXERCISE_SHEET_KEY to true)

    override fun SceneStrategyScope<NavKey>.calculateScene(
        entries: List<NavEntry<NavKey>>,
    ): OverlayScene<NavKey>? {
        val entry = entries.lastOrNull() ?: return null
        if ((entry.metadata[EXERCISE_SHEET_KEY] != true) || (entries.size < 2)) return null

        return ExerciseSheetScene(
            entry = entry,
            previousEntries = entries.dropLast(1),
            onBack = onBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private data class ExerciseSheetScene(
    private val entry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    private val onBack: () -> Unit,
) : OverlayScene<NavKey> {

    override val key: Any = entry.contentKey
    override val entries: List<NavEntry<NavKey>> = listOf(entry)
    override val overlaidEntries: List<NavEntry<NavKey>> = previousEntries
    private var sheetState: SheetState? = null

    override val content: @Composable () -> Unit = {
        val state = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
        )
        SideEffect { sheetState = state }

        ModalBottomSheet(
            onDismissRequest = onBack,
            sheetState = state,
            containerColor = HeavyLiftsColors.BgElevated,
            dragHandle = { ExpressiveSheetHandle() },
        ) {
            val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            LaunchedEffect(keyboardVisible) {
                if (keyboardVisible) state.expand()
            }
            Box(Modifier.fillMaxHeight(0.85f)) {
                entry.Content()
            }
        }
    }
}
