package com.ghostbug.heavyliftsapp.presentation.navigation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors

private val TabSize = 48.dp

@Composable
fun BottomNavigationBar(
    selectedKey: NavKey,
    onSelectKey: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    onAddExercise: (() -> Unit)? = null,
    onPickExercise: (() -> Unit)? = null,
) {
    val motion = MaterialTheme.motionScheme
    val exerciseAction = when (selectedKey) {
        Route.HomeScreen -> onAddExercise
        Route.ProgressScreen -> onPickExercise
        else -> null
    }
    val indicatorColor = MaterialTheme.colorScheme.primary
    val selectedIndex by animateFloatAsState(
        targetValue = TOP_LEVEL_DESTINATIONS.keys.indexOf(selectedKey).toFloat(),
        animationSpec = motion.defaultSpatialSpec(),
        label = "navIndicatorIndex",
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Tighten the gaps before shrinking the label. Each tab keeps its 48 dp target.
        val compact = maxWidth < 328.dp
        val tabSpacing = if (compact) 2.dp else 8.dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = HeavyLiftsColors.NavBackground,
                shadowElevation = 12.dp,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Row(
                    modifier = Modifier
                        .selectableGroup()
                        .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 8.dp)
                        .drawBehind {
                            // Only the labels change width. The remaining space is the pill,
                            // even while two labels are transitioning or the bar is constrained.
                            val step = TabSize.roundToPx() + tabSpacing.roundToPx()
                            val travel = step * (TOP_LEVEL_DESTINATIONS.size - 1)
                            val width = (size.width - travel).coerceAtLeast(0f)
                            val start = selectedIndex * step
                            val x = if (layoutDirection == LayoutDirection.Ltr) start else travel - start
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(x, 0f),
                                size = Size(width, size.height),
                                cornerRadius = CornerRadius(size.height / 2),
                            )
                        },
                    horizontalArrangement = Arrangement.spacedBy(tabSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TOP_LEVEL_DESTINATIONS.forEach { (route, item) ->
                        val selected = route == selectedKey
                        NavTabItem(
                            item = item,
                            selected = selected,
                            onClick = { onSelectKey(route) },
                            modifier = if (selected) Modifier.weight(1f, fill = false) else Modifier,
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = exerciseAction != null,
                enter = expandHorizontally(motion.fastSpatialSpec(), Alignment.Start, clip = false) +
                    scaleIn(motion.fastSpatialSpec(), initialScale = 0.8f) +
                    fadeIn(motion.fastEffectsSpec()),
                exit = shrinkHorizontally(motion.fastSpatialSpec(), Alignment.Start, clip = false) +
                    scaleOut(motion.fastSpatialSpec(), targetScale = 0.8f) +
                    fadeOut(motion.fastEffectsSpec()),
                label = "exerciseActionVisibility",
            ) {
                ExerciseActionButton(selectedKey, onClick = exerciseAction)
            }
        }
    }
}

@Composable
private fun ExerciseActionButton(selectedKey: NavKey, onClick: (() -> Unit)?) {
    val motion = MaterialTheme.motionScheme
    val isPicker = selectedKey == Route.ProgressScreen
    val label = stringResource(if (isPicker) R.string.progress_select_exercise else R.string.add_exercise)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "exerciseActionPress",
    )
    val radius by animateDpAsState(
        targetValue = when {
            pressed || onClick == null -> 28.dp
            isPicker -> 18.dp
            else -> 22.dp
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "exerciseActionCorner",
    )
    FloatingActionButton(
        onClick = { onClick?.invoke() },
        modifier = Modifier
            .padding(start = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick == null) Modifier.clearAndSetSemantics {}
                else Modifier.semantics { contentDescription = label }
            ),
        interactionSource = interactions,
        shape = RoundedCornerShape(radius),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Crossfade(
            targetState = selectedKey.takeIf { onClick != null },
            animationSpec = motion.fastEffectsSpec(),
            label = "exerciseActionIcon",
        ) { route ->
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                when (route) {
                    Route.HomeScreen -> Icon(Icons.Default.Add, contentDescription = null)
                    Route.ProgressScreen -> Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "Progress · dark", widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Progress · light", widthDp = 360)
@Preview(name = "Progress · compact", widthDp = 320, fontScale = 1.3f)
@Composable
private fun ProgressNavigationPreview() {
    Demo103Theme(darkMode = isSystemInDarkTheme()) {
        BottomNavigationBar(
            selectedKey = Route.ProgressScreen,
            onSelectKey = {},
            onPickExercise = {},
            modifier = Modifier.background(HeavyLiftsColors.Bg),
        )
    }
}

@Composable
private fun NavTabItem(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(item.labelRes)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "tabPress",
    )
    val colors = MaterialTheme.colorScheme
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "tabForeground",
    )
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { contentDescription = label }
            .sizeIn(minWidth = TabSize, minHeight = TabSize)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(width = TabSize, height = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = item.iconRotation },
            )
        }
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(motion.defaultSpatialSpec(), Alignment.Start) +
                fadeIn(motion.fastEffectsSpec()),
            exit = shrinkHorizontally(motion.defaultSpatialSpec(), Alignment.Start) +
                fadeOut(motion.fastEffectsSpec()),
            label = "tabLabel",
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(end = 12.dp).clearAndSetSemantics {},
                style = MaterialTheme.typography.labelLarge,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
                ),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
