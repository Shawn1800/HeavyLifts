package com.ghostbug.heavyliftsapp.presentation.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.DarkPalette
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors

@Composable
internal fun ExerciseCategoryIcon(
    category: String,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit
) {
    val categoryIcon = remember(category) { exerciseCategoryIcon(category) }
    val darkTheme = HeavyLiftsColors === DarkPalette
    val colorFilter = remember(categoryIcon, darkTheme) {
        if (darkTheme) categoryIcon?.let(::darkCategoryColorFilter) else null
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (categoryIcon == null) {
            fallback()
        } else {
            // Center-crop the white margins, which vary between the supplied PNGs.
            val imageScale = when (categoryIcon) {
                R.drawable.back -> 1.12f
                R.drawable.biceps -> 1.10f
                R.drawable.chest -> 1.17f
                R.drawable.legs -> 1.13f
                R.drawable.shoulders -> 1.09f
                R.drawable.tricep -> 1.16f
                else -> 1f
            }
            AsyncImage(
                model = categoryIcon,
                contentDescription = null,
                colorFilter = colorFilter,
                modifier = if (categoryIcon == R.drawable.ic_muscle_core) {
                    Modifier.size(36.dp)
                } else {
                    Modifier.fillMaxSize().scale(imageScale)
                }
            )
        }
    }
}

private fun darkCategoryColorFilter(icon: Int): ColorFilter {
    val foreground = when (icon) {
        R.drawable.back -> Color(0xFF9DBDFF)
        R.drawable.biceps -> Color(0xFFE5AEFF)
        R.drawable.chest -> Color(0xFFFFADA0)
        R.drawable.legs -> Color(0xFFABDEA1)
        R.drawable.shoulders -> Color(0xFF82DEDA)
        R.drawable.tricep -> Color(0xFFFFCB86)
        else -> Color(0xFFF0DF93)
    }
    val background = DarkPalette.BgElevated

    // Map the original dark artwork to the category tint and the pale tile to charcoal.
    fun channel(ink: Float, tile: Float): FloatArray {
        val slope = (tile - ink) * 255f / 190f
        return floatArrayOf(0.2126f * slope, 0.7152f * slope, 0.0722f * slope, 0f, ink * 255f - 25f * slope)
    }

    return ColorFilter.colorMatrix(
        ColorMatrix(
            channel(foreground.red, background.red) +
                channel(foreground.green, background.green) +
                channel(foreground.blue, background.blue) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f)
        )
    )
}

private fun exerciseCategoryIcon(category: String): Int? {
    val words = category.lowercase().split(Regex("[^a-z]+"))
    return when {
        words.any { it in setOf("triceps", "tricep") } -> R.drawable.tricep
        words.any { it in setOf("biceps", "bicep", "arm", "arms", "forearms", "forearm") } ->
            R.drawable.biceps
        words.any { it in setOf("shoulder", "shoulders", "delts", "deltoids") } ->
            R.drawable.shoulders
        words.any { it in setOf("chest", "pecs", "pectorals") } -> R.drawable.chest
        words.any { it in setOf("back", "lats", "traps") } -> R.drawable.back
        words.any { it in setOf("leg", "legs", "quads", "quadriceps", "hamstrings", "calves", "glutes") } ->
            R.drawable.legs
        words.any { it in setOf("core", "abs", "abdominals", "obliques") } -> R.drawable.ic_muscle_core
        else -> null
    }
}
