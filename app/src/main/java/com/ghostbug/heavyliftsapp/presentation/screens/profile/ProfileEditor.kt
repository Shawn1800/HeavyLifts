package com.ghostbug.heavyliftsapp.presentation.screens.profile

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.Gender
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.HeightUnit
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.WeightUnit

@Composable
internal fun ProfileEditor(state: ProfileState, onEvent: (ProfileEvent) -> Unit) {
    val enabled = !state.isSaving
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorSection(R.string.profile_details) {
            ProfileField(
                label = R.string.profile_username,
                value = state.userName,
                onValueChange = { onEvent(ProfileEvent.OnUserNameChanged(it)) },
                enabled = enabled,
                error = state.userNameError,
            )
            Column(
                modifier = Modifier.padding(horizontal = 4.dp).semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_email),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = state.email.ifBlank { "—" },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            ProfileField(
                label = R.string.profile_age,
                value = state.ageInputText,
                onValueChange = { onEvent(ProfileEvent.OnAgeChanged(it)) },
                enabled = enabled,
                keyboardType = KeyboardType.Number,
            )
            Text(
                text = stringResource(R.string.profile_gender),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Gender.entries.forEach { gender ->
                    EditorChoice(
                        label = gender.displayName(),
                        selected = state.gender == gender,
                        enabled = enabled,
                    ) { onEvent(ProfileEvent.OnGenderChanged(gender)) }
                }
            }
        }
        EditorSection(R.string.profile_editor_measurements) {
            val centimeters = state.heightUnit == HeightUnit.CM
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileField(
                    label = R.string.profile_height,
                    value = state.heightInputText,
                    onValueChange = { input ->
                        if (centimeters || (input.count(Char::isDigit) <= 3)) {
                            onEvent(ProfileEvent.OnHeightChanged(input))
                        }
                    },
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    keyboardType = if (centimeters) KeyboardType.Decimal else KeyboardType.Number,
                    hint = if (centimeters) R.string.profile_editor_cm_hint else R.string.profile_editor_ft_hint,
                )
                UnitPicker(
                    metric = centimeters,
                    metricLabel = R.string.profile_editor_cm,
                    imperialLabel = R.string.profile_editor_ft,
                    enabled = enabled,
                ) { metric ->
                    onEvent(ProfileEvent.OnHeightUnitChanged(if (metric) HeightUnit.CM else HeightUnit.FEET))
                }
            }
            val kilograms = state.weightUnit == WeightUnit.KG
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileField(
                    label = R.string.profile_weight,
                    value = state.weightInputText,
                    onValueChange = { onEvent(ProfileEvent.OnUserWeightChanged(it)) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal,
                    hint = if (kilograms) R.string.profile_editor_kg_hint else R.string.profile_editor_lbs_hint,
                )
                UnitPicker(
                    metric = kilograms,
                    metricLabel = R.string.profile_editor_kg,
                    imperialLabel = R.string.profile_editor_lbs,
                    enabled = enabled,
                ) { metric ->
                    onEvent(ProfileEvent.OnWeightUnitChanged(if (metric) WeightUnit.KG else WeightUnit.LBS))
                }
            }
        }
        EditorSection(R.string.profile_location) {
            ProfileField(
                label = R.string.profile_editor_city,
                value = state.city.orEmpty(),
                onValueChange = { onEvent(ProfileEvent.OnCityChanged(it)) },
                enabled = enabled,
            )
            ProfileField(
                label = R.string.profile_editor_country,
                value = state.country.orEmpty(),
                onValueChange = { onEvent(ProfileEvent.OnCountryChanged(it)) },
                enabled = enabled,
                imeAction = ImeAction.Done,
            )
        }
    }
}

@Composable
private fun EditorSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(title),
                modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            content()
        }
    }
}

@Composable
private fun ProfileField(
    @StringRes label: Int,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    @StringRes hint: Int? = null,
    error: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(label)) },
        placeholder = hint?.let { { Text(stringResource(it)) } },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.primaryContainer,
            unfocusedContainerColor = colors.surfaceContainerHigh,
            errorContainerColor = colors.errorContainer,
            focusedLabelColor = colors.onPrimaryContainer,
            cursorColor = colors.onPrimaryContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun UnitPicker(
    metric: Boolean,
    @StringRes metricLabel: Int,
    @StringRes imperialLabel: Int,
    enabled: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .selectableGroup()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .padding(4.dp),
    ) {
        EditorChoice(stringResource(metricLabel), metric, enabled) { onSelect(true) }
        EditorChoice(stringResource(imperialLabel), !metric, enabled) { onSelect(false) }
    }
}

@Composable
private fun EditorChoice(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "profileChoice",
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) {
                if (!selected) onClick()
            }
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onPrimary else colors.onSurface,
        )
    }
}
