package com.ghostbug.heavyliftsapp.presentation.screens.profile

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.domain.model.Gender
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExpressiveLoadingIndicator
import com.ghostbug.heavyliftsapp.presentation.ui.components.SetBadgeShape
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsColors
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    bottomBarPadding: Dp = 0.dp,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.profile_saved)

    LaunchedEffect(viewModel) {
        viewModel.onEvent(ProfileEvent.LoadProfile)
        viewModel.uiEvent.collect { event ->
            when (event) {
                ProfileUiEvent.NavigateToSignIn, ProfileUiEvent.AccountDeleted -> onLogoutClick()
                ProfileUiEvent.ProfileSaved -> snackbarHostState.showSnackbar(savedMessage)
                is ProfileUiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    ProfileContent(state, viewModel::onEvent, onBackClick, bottomBarPadding, snackbarHostState)
}

@Composable
internal fun ProfileContent(
    state: ProfileState,
    onEvent: (ProfileEvent) -> Unit,
    onBackClick: () -> Unit,
    bottomBarPadding: Dp = 0.dp,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    if (state.showLogoutDialog || state.showDeleteDialog) {
        AccountDialog(deleting = state.showDeleteDialog, onEvent = onEvent)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.union(WindowInsets(bottom = bottomBarPadding)),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.isLoading || state.isDeleting) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveLoadingIndicator(color = HeavyLiftsColors.NavyStrong, modifier = Modifier.size(32.dp))
                }
                return@Column
            }

            Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                ProfileActions(state.isEditing, state.isSaving, onBackClick, onEvent)
                Crossfade(
                    targetState = state.isEditing,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "Profile mode",
                ) { editing ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (editing) {
                            Text(
                                text = stringResource(R.string.profile_edit),
                                style = MaterialTheme.typography.displaySmall,
                                modifier = Modifier.padding(start = 4.dp).semantics { heading() },
                            )
                            ProfileEditor(state, onEvent)
                        } else {
                            ProfileIdentity(state)
                            Measurements(state)
                            PersonalDetails(state)
                            AccountActions(onEvent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActions(
    editing: Boolean,
    saving: Boolean,
    onBack: () -> Unit,
    onEvent: (ProfileEvent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, end = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = { if (editing) onEvent(ProfileEvent.CancelEditing) else onBack() },
            enabled = !saving,
        ) {
            Icon(
                imageVector = if (editing) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(if (editing) R.string.profile_cancel_edit else R.string.settings_back),
            )
        }
        Button(
            onClick = { onEvent(if (editing) ProfileEvent.SaveProfile else ProfileEvent.StartEditing) },
            enabled = !saving,
        ) {
            if (saving) {
                ExpressiveLoadingIndicator(color = HeavyLiftsColors.NavyStrong, modifier = Modifier.size(18.dp))
            } else {
                Icon(
                    imageVector = if (editing) Icons.Default.Check else Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (editing) R.string.profile_save else R.string.profile_edit))
        }
    }
}

@Composable
private fun ProfileIdentity(state: ProfileState) {
    val colors = MaterialTheme.colorScheme
    val name = state.userName.ifBlank { stringResource(R.string.profile_lifter) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AccentLabel(stringResource(R.string.settings_profile))
            Text(
                text = name,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                modifier = Modifier.semantics { heading() },
            )
            if (state.email.isNotBlank()) {
                Text(state.email, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        Box {
            Box(
                modifier = Modifier.size(88.dp).clip(MaterialTheme.shapes.extraLarge)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.take(1).uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.onPrimaryContainer,
                )
                if (!state.profilePic.isNullOrBlank()) {
                    AsyncImage(
                        model = state.profilePic,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 5.dp, y = 5.dp)
                    .size(34.dp).background(HeavyLiftsColors.Reward, SetBadgeShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = HeavyLiftsColors.OnReward,
                    modifier = Modifier.size(18.dp).rotate(-45f),
                )
            }
        }
    }
}

@Composable
private fun AccentLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontSize = 13.sp,
        letterSpacing = 1.5.sp,
        fontWeight = FontWeight.Bold,
        color = HeavyLiftsColors.NavyStrong,
    )
}

@Composable
private fun Measurements(state: ProfileState) {
    val height = state.height?.takeIf { it.isFinite() }
    val inches = height?.let { (it / 2.54f).roundToInt() }
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Measurement(
            icon = Icons.Outlined.Height,
            label = stringResource(R.string.profile_height),
            value = height?.let { "%.1f".format(it) },
            unit = stringResource(R.string.profile_editor_cm),
            alternate = inches?.let { stringResource(R.string.profile_feet_inches, it / 12, it % 12) },
        )
        Measurement(
            icon = Icons.Outlined.MonitorWeight,
            label = stringResource(R.string.profile_weight),
            value = state.userWeight?.let { "%.1f".format(it) },
            unit = stringResource(R.string.profile_editor_kg),
            alternate = state.userWeight?.let { stringResource(R.string.profile_pounds, it * 2.20462f) },
        )
    }
}

@Composable
private fun RowScope.Measurement(
    icon: ImageVector,
    label: String,
    value: String?,
    unit: String,
    alternate: String?,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(colors.surfaceContainer, MaterialTheme.shapes.extraLarge)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = HeavyLiftsColors.NavyStrong, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            AccentLabel(label)
        }
        val unitStyle = MaterialTheme.typography.titleMedium.toSpanStyle()
        Text(
            text = buildAnnotatedString {
                append(value ?: "—")
                if (value != null) withStyle(unitStyle) { append(" $unit") }
            },
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = alternate ?: stringResource(R.string.profile_not_set),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
internal fun Gender.displayName(): String = stringResource(
    when (this) {
        Gender.MALE -> R.string.profile_male
        Gender.FEMALE -> R.string.profile_female
        Gender.OTHER -> R.string.profile_other
        Gender.PREFER_NOT_TO_SAY -> R.string.profile_unspecified
    }
)

@Composable
private fun PersonalDetails(state: ProfileState) {
    val colors = MaterialTheme.colorScheme
    val location = listOfNotNull(state.city, state.country).filter { it.isNotBlank() }.joinToString(", ")
    ProfileGroup(stringResource(R.string.profile_details)) {
        ProfileRow(
            icon = Icons.Outlined.CalendarToday,
            label = stringResource(R.string.profile_age),
            value = state.age?.let { stringResource(R.string.profile_years, it) },
            iconBackground = colors.primaryContainer,
            iconColor = colors.onPrimaryContainer,
        )
        RowDivider()
        ProfileRow(
            icon = Icons.Outlined.PersonOutline,
            label = stringResource(R.string.profile_gender),
            value = state.gender?.displayName(),
            iconBackground = colors.tertiaryContainer,
            iconColor = colors.onTertiaryContainer,
        )
        RowDivider()
        ProfileRow(
            icon = Icons.Outlined.LocationOn,
            label = stringResource(R.string.profile_location),
            value = location,
            iconBackground = HeavyLiftsColors.SuccessSoft,
            iconColor = HeavyLiftsColors.Success,
        )
    }
}

@Composable
private fun AccountActions(onEvent: (ProfileEvent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    ProfileGroup(stringResource(R.string.profile_account)) {
        ProfileRow(
            icon = Icons.AutoMirrored.Filled.ExitToApp,
            label = stringResource(R.string.profile_sign_out),
            iconBackground = colors.secondaryContainer,
            iconColor = colors.onSecondaryContainer,
            onClick = { onEvent(ProfileEvent.ShowLogoutDialog) },
        )
        RowDivider()
        ProfileRow(
            icon = Icons.Outlined.DeleteOutline,
            label = stringResource(R.string.profile_delete_account),
            iconBackground = colors.errorContainer,
            iconColor = colors.onErrorContainer,
            labelColor = colors.error,
            onClick = { onEvent(ProfileEvent.ShowDeleteDialog) },
        )
    }
}

@Composable
private fun ProfileGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp).semantics { heading() },
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    iconBackground: Color,
    iconColor: Color,
    value: String? = null,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.semantics(mergeDescendants = true) {}
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(iconBackground, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = labelColor,
            modifier = if (onClick != null) Modifier.weight(1f) else Modifier,
        )
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = secondary)
        } else {
            Text(
                text = value?.takeIf { it.isNotBlank() } ?: stringResource(R.string.profile_not_set),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = secondary,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun AccountDialog(deleting: Boolean, onEvent: (ProfileEvent) -> Unit) {
    val dismiss = { onEvent(if (deleting) ProfileEvent.HideDeleteDialog else ProfileEvent.HideLogoutDialog) }
    val actionColor = if (deleting) MaterialTheme.colorScheme.error else HeavyLiftsColors.NavyStrong
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(stringResource(if (deleting) R.string.profile_delete_title else R.string.profile_sign_out_title))
        },
        text = {
            Text(stringResource(if (deleting) R.string.profile_delete_body else R.string.profile_sign_out_body))
        },
        dismissButton = {
            TextButton(onClick = dismiss) {
                Text(stringResource(R.string.profile_cancel), color = MaterialTheme.colorScheme.onSurface)
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(if (deleting) ProfileEvent.DeleteAccount else ProfileEvent.Logout) }) {
                Text(
                    text = stringResource(if (deleting) R.string.profile_delete else R.string.profile_sign_out),
                    color = actionColor,
                )
            }
        },
    )
}
