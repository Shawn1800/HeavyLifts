package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val LoadingPolygons = listOf(
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Pill,
    MaterialShapes.Triangle,
    MaterialShapes.SoftBurst,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = LoadingIndicatorDefaults.indicatorColor,
) {
    LoadingIndicator(
        modifier = modifier,
        color = color,
        polygons = LoadingPolygons,
    )
}
