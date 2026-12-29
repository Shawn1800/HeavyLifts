package com.ghostbug.heavyliftsapp.presentation.screens.settings

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ghostbug.heavyLifts.BuildConfig
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.presentation.ui.components.SelectionSheet
import com.ghostbug.heavyliftsapp.presentation.ui.components.SheetSelectionCheck
import com.ghostbug.heavyliftsapp.presentation.ui.components.sheetPress
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppAppearance
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont
import com.ghostbug.heavyliftsapp.presentation.ui.theme.DarkPalette
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsType
import com.ghostbug.heavyliftsapp.presentation.ui.theme.LightPalette
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit

@Composable
internal fun SettingsScreen(
    onOpenProfile: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
    onExerciseWeightUnitChange: (ExerciseWeightUnit) -> Unit,
    bottomBarPadding: Dp,
) {
    val weightUnit = LocalExerciseWeightUnit.current
    var showWeightUnits by rememberSaveable { mutableStateOf(false) }
    SettingsPage(
        title = stringResource(R.string.nav_settings),
        bottomBarPadding = bottomBarPadding,
    ) {
        item {
            val colors = MaterialTheme.colorScheme
            val palette = HeavyLiftsColors
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.settings_profile),
                    description = stringResource(R.string.settings_profile_description),
                    icon = Icons.Filled.Person,
                    iconBackground = colors.primaryContainer,
                    iconColor = colors.onPrimaryContainer,
                    onClick = onOpenProfile,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.outlineVariant,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_appearance),
                    description = stringResource(R.string.settings_appearance_description),
                    icon = Icons.Filled.Palette,
                    iconBackground = palette.InfoSoft,
                    iconColor = palette.OnInfoSoft,
                    onClick = onOpenAppearance,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.outlineVariant,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_exercise_weight_unit),
                    description = stringResource(weightUnit.labelRes),
                    icon = Icons.Filled.FitnessCenter,
                    iconBackground = colors.tertiaryContainer,
                    iconColor = colors.onTertiaryContainer,
                    onClick = { showWeightUnits = true },
                )
            }
        }
        item {
            val colors = MaterialTheme.colorScheme
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.settings_about),
                    description = stringResource(R.string.settings_about_description),
                    icon = Icons.Filled.Info,
                    iconBackground = colors.secondaryContainer,
                    iconColor = colors.onSecondaryContainer,
                    onClick = onOpenAbout,
                )
            }
        }
    }
    if (showWeightUnits) {
        SettingsPicker(
            title = stringResource(R.string.settings_exercise_weight_unit),
            options = ExerciseWeightUnit.entries,
            selected = weightUnit,
            labelRes = { it.labelRes },
            onSelect = { selected ->
                showWeightUnits = false
                onExerciseWeightUnitChange(selected)
            },
            onDismiss = { showWeightUnits = false },
        )
    }
}

private val ExerciseWeightUnit.labelRes: Int
    get() = when (this) {
        ExerciseWeightUnit.KG -> R.string.settings_unit_kilograms
        ExerciseWeightUnit.LBS -> R.string.settings_unit_pounds
    }

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    SettingsPage(
        title = stringResource(R.string.settings_about),
        onBack = onBack,
    ) {
        item {
            val colors = MaterialTheme.colorScheme
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = R.mipmap.heavylifts_bean_launcher,
                    contentDescription = null,
                    modifier = Modifier.size(112.dp).clip(CircleShape),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        item {
            SettingsCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_thanks),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppearanceScreen(
    appearance: AppAppearance,
    onAppearanceChange: (AppAppearance) -> Unit,
    onBack: () -> Unit,
    onFontChange: (AppFont) -> Unit = {},
) {
    val font = HeavyLiftsType
    var showThemes by rememberSaveable { mutableStateOf(false) }
    var showFonts by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.background, contentColor = colors.onSurface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
        ) {
            FilledTonalIconButton(onClick = onBack, shape = CircleShape) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.settings_back),
                    modifier = Modifier.size(23.dp),
                )
            }
            Text(
                text = stringResource(R.string.settings_appearance),
                modifier = Modifier
                    .padding(start = 8.dp, top = 6.dp, bottom = 20.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                fontFamily = font.RoundedDisplay,
                fontWeight = FontWeight.SemiBold,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                letterSpacing = (-1).sp,
            )
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppearanceCard(
                    title = stringResource(R.string.settings_app_theme),
                    description = stringResource(R.string.settings_app_theme_description),
                    selection = stringResource(appearance.labelRes),
                    icon = Icons.Outlined.LightMode,
                    shape = RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp),
                    onClick = { showThemes = true },
                )
                AppearanceCard(
                    title = stringResource(R.string.settings_app_font),
                    description = stringResource(R.string.settings_app_font_description),
                    selection = stringResource(font.labelRes),
                    icon = Icons.Outlined.TextFields,
                    shape = RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp),
                    onClick = { showFonts = true },
                )
            }
        }
    }
    if (showThemes) {
        ThemePicker(
            appearance = appearance,
            onSelect = { selected ->
                showThemes = false
                onAppearanceChange(selected)
            },
            onDismiss = { showThemes = false },
        )
    }
    if (showFonts) {
        SettingsPicker(
            title = stringResource(R.string.settings_app_font),
            options = AppFont.entries,
            selected = font,
            labelRes = { it.labelRes },
            previewFont = { it.Display },
            onSelect = { selected ->
                showFonts = false
                onFontChange(selected)
            },
            onDismiss = { showFonts = false },
        )
    }
}

@Preview(widthDp = 412, heightDp = 540, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 360, heightDp = 540)
@Preview(widthDp = 320, heightDp = 700, fontScale = 1.3f)
@Composable
private fun FlexAppearancePreview() {
    val dark = isSystemInDarkTheme()
    Demo103Theme(palette = if (dark) DarkPalette else LightPalette, font = AppFont.FLEX) {
        AppearanceScreen(
            appearance = if (dark) AppAppearance.DARK else AppAppearance.LIGHT,
            onAppearanceChange = {},
            onBack = {},
        )
    }
}

private val AppFont.labelRes: Int
    get() = when (this) {
        AppFont.DEFAULT -> R.string.settings_font_default
        AppFont.FLEX -> R.string.settings_font_flex
    }

@Composable
private fun AppearanceCard(
    title: String,
    description: String,
    selection: String,
    icon: ImageVector,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val emphasis = HeavyLiftsColors.NavyStrong
    Surface(
        shape = shape,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = emphasis,
                modifier = Modifier.padding(top = 2.dp).size(24.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = HeavyLiftsType.RoundedDisplay,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = description,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    letterSpacing = 0.2.sp,
                    color = colors.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.background,
                    contentColor = emphasis,
                ) {
                    Text(
                        text = selection,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = HeavyLiftsType.RoundedDisplay,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    title: String,
    bottomBarPadding: Dp = 0.dp,
    onBack: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing.union(WindowInsets(bottom = bottomBarPadding)),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (onBack != null) {
                        FilledTonalIconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.settings_back),
                            )
                        }
                    }
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.onSurface,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    description: String,
    icon: ImageVector,
    iconBackground: Color,
    iconColor: Color,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(iconBackground, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )

        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ThemePicker(
    appearance: AppAppearance,
    onSelect: (AppAppearance) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsPicker(
        title = stringResource(R.string.settings_app_theme),
        options = AppAppearance.entries,
        selected = appearance,
        labelRes = { it.labelRes },
        icon = { it.icon },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T : Any> SettingsPicker(
    title: String,
    options: List<T>,
    selected: T,
    labelRes: (T) -> Int,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    icon: ((T) -> ImageVector)? = null,
    previewFont: ((T) -> FontFamily)? = null,
) {
    SelectionSheet(
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) { selectedOption, select ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = title,
                    modifier = Modifier
                        .padding(start = 4.dp, top = 4.dp, bottom = 8.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            item {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { option ->
                        SettingsOption(
                            label = stringResource(labelRes(option)),
                            icon = icon?.invoke(option),
                            previewFont = previewFont?.invoke(option),
                            selected = option == selectedOption,
                            onSelect = { select(option) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsOption(
    label: String,
    icon: ImageVector?,
    previewFont: FontFamily?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val motion = MaterialTheme.motionScheme
    val background by animateColorAsState(
        if (selected) colors.primaryContainer else colors.background,
        motion.fastEffectsSpec(),
        label = "Settings option background",
    )
    val foreground by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface,
        motion.fastEffectsSpec(),
        label = "Settings option content",
    )
    Surface(
        modifier = Modifier.fillMaxWidth().sheetPress(interactions),
        shape = MaterialTheme.shapes.medium,
        color = background,
        contentColor = foreground,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(
                    selected = selected,
                    interactionSource = interactions,
                    indication = LocalIndication.current,
                    role = Role.RadioButton,
                    onClick = onSelect,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                fontFamily = previewFont,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            SheetSelectionCheck(selected, tint = foreground)
        }
    }
}

private val AppAppearance.icon: ImageVector
    get() = when (this) {
        AppAppearance.LIGHT -> Icons.Filled.LightMode
        AppAppearance.LIGHT_BLUE -> Icons.Filled.WaterDrop
        AppAppearance.DARK -> Icons.Filled.DarkMode
        AppAppearance.SYSTEM -> Icons.Filled.SettingsBrightness
    }

private val AppAppearance.labelRes: Int
    get() = when (this) {
        AppAppearance.LIGHT -> R.string.settings_theme_light
        AppAppearance.LIGHT_BLUE -> R.string.settings_theme_light_blue
        AppAppearance.DARK -> R.string.settings_theme_dark
        AppAppearance.SYSTEM -> R.string.settings_theme_system
    }
