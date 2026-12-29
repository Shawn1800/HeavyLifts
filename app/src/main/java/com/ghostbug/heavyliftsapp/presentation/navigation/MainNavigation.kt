package com.ghostbug.heavyliftsapp.presentation.navigation


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.ghostbug.heavyLifts.R
import com.ghostbug.heavyliftsapp.di.HeavyLifts
import com.ghostbug.heavyliftsapp.presentation.screens.profile.ProfileViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection.ExerciseSelectionSheetContent
import com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection.ExerciseViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.exercise_selection.ExerciseViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.home.HomeScreen
import com.ghostbug.heavyliftsapp.presentation.screens.home.HomeViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.home.HomeViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.log_workout.LogWorkoutScreen
import com.ghostbug.heavyliftsapp.presentation.screens.log_workout.LogWorkoutViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.log_workout.LogWorkoutViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.profile.ProfileScreen
import com.ghostbug.heavyliftsapp.presentation.screens.profile.ProfileViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ProgressScreen
import com.ghostbug.heavyliftsapp.presentation.screens.progress.ProgressViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.progress.progressViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.root.AuthGate
import com.ghostbug.heavyliftsapp.presentation.screens.root.RootViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.settings.AboutScreen
import com.ghostbug.heavyliftsapp.presentation.screens.settings.AppearanceScreen
import com.ghostbug.heavyliftsapp.presentation.screens.settings.SettingsScreen
import com.ghostbug.heavyliftsapp.presentation.screens.signin.SignInScreen
import com.ghostbug.heavyliftsapp.presentation.screens.signin.SignInViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.signin.SignInViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.UserProfileScreen1
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.UserProfileScreen2
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.UserProfileScreen3
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.UserProfileViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.user_onboarding.new_user_profile.UserProfileViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.ui.components.ExpressiveLoadingIndicator
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppAppearance
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit

@Composable
fun MainNavigation(
    rootViewModel: RootViewModel,
    modifier: Modifier = Modifier,
    onInitialScreenReady: () -> Unit = {},
    appearance: AppAppearance = AppAppearance.SYSTEM,
    onAppearanceChange: (AppAppearance) -> Unit = {},
    onFontChange: (AppFont) -> Unit = {},
    onExerciseWeightUnitChange: (ExerciseWeightUnit) -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as HeavyLifts
    val container = app.appContainer

    val gate by rootViewModel.gate.collectAsStateWithLifecycle()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModelFactory(
            container.workoutRepository,
            container.oneRepMaxRepository
        )
    )

    val exerciseViewModel: ExerciseViewModel = viewModel(
        factory = ExerciseViewModelFactory(container.exerciseRepository)
    )

    val logWorkoutViewModel: LogWorkoutViewModel = viewModel(
        factory = LogWorkoutViewModelFactory(
            container.workoutRepository,
            container.oneRepMaxRepository,
            container.oneRepMaxUseCase,
            container.exerciseRepository,
            container.getExerciseProgress
        )
    )

    val signInViewModel: SignInViewModel = viewModel(
        factory = SignInViewModelFactory(container.authRepository)
    )

    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModelFactory(container.userProfileRepository, container.authRepository)
    )
    val navigationState = rememberNavigationState(
        startRoute = Route.HomeScreen,
        topLevelRoutes = TOP_LEVEL_DESTINATIONS.keys
    )

    val navigator = remember(navigationState) {
        Navigator(navigationState)
    }

    when (gate) {
        AuthGate.Loading, AuthGate.RestoringSession, AuthGate.ProfileUnavailable,
        AuthGate.SigningOut, AuthGate.SignOutFailed -> {
            if (gate != AuthGate.Loading) SideEffect(onInitialScreenReady)
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (gate) {
                    AuthGate.ProfileUnavailable -> {
                        Text(stringResource(R.string.auth_profile_unavailable))
                        Button(onClick = rootViewModel::retryProfile) {
                            Text(stringResource(R.string.auth_retry))
                        }
                    }
                    AuthGate.SignOutFailed -> {
                        Text(stringResource(R.string.auth_sign_out_failed))
                        Button(onClick = rootViewModel::switchAccount) {
                            Text(stringResource(R.string.auth_retry))
                        }
                    }
                    AuthGate.RestoringSession -> {
                        ExpressiveLoadingIndicator()
                        Text(stringResource(R.string.auth_reconnecting))
                    }
                    else -> ExpressiveLoadingIndicator()
                }
                if (gate == AuthGate.ProfileUnavailable || gate == AuthGate.RestoringSession) {
                    TextButton(onClick = rootViewModel::switchAccount) {
                        Text(stringResource(R.string.auth_switch_account))
                    }
                }
            }
            return
        }
        else -> Unit
    }

    val currentRoute = navigationState.currentRoute
    val onAuthScreen = currentRoute == Route.SignInScreen || currentRoute == Route.SignUpScreen
    val onOnboarding = currentRoute == Route.UserProfileScreen1 ||
            currentRoute == Route.UserProfileScreen2 ||
            currentRoute == Route.UserProfileScreen3
    val redirect = when (gate) {
        AuthGate.SignedOut -> Route.SignInScreen.takeUnless { onAuthScreen }
        AuthGate.NeedsOnboarding -> Route.UserProfileScreen1.takeUnless {
            onOnboarding && navigationState.backStacks[navigationState.startRoute]?.getOrNull(1) == Route.SignInScreen
        }
        AuthGate.Ready -> Route.HomeScreen.takeIf { onAuthScreen || onOnboarding }
        else -> null
    }
    var appliedGate by remember { mutableStateOf<AuthGate?>(null) }
    LaunchedEffect(gate) {
        redirect?.let { route ->
            navigator.clearAll()
            // Give Navigation 3 a safe destination to preview when backing out of setup.
            if (route == Route.UserProfileScreen1) navigator.navigate(Route.SignInScreen)
            navigator.navigate(route)
        }
        appliedGate = gate
    }
    if (appliedGate != gate && redirect != null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ExpressiveLoadingIndicator()
        }
        return
    }

    // Share one draft across the steps and discard it (and its jobs) when setup ends.
    val userProfileViewModel = if (gate == AuthGate.NeedsOnboarding) {
        viewModel<UserProfileViewModel>(
            viewModelStoreOwner = rememberViewModelStoreOwner(),
            factory = UserProfileViewModelFactory(container.userProfileRepository),
        )
    } else null

    SideEffect(onInitialScreenReady)
    val showBottomNav = currentRoute == navigationState.topLevelRoute || currentRoute == Route.ExerciseScreen
    var openProgressPicker by remember { mutableStateOf<(() -> Unit)?>(null) }
    val signInContent: @Composable () -> Unit = {
        val state by signInViewModel.state.collectAsStateWithLifecycle()
        SignInScreen(
            state = state,
            onEvent = signInViewModel::onEvent,
            errors = signInViewModel.errors,
        )
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomNav) {
                AnimatedVisibility(
                    visible = showBottomNav,
                    enter = expandVertically(expandFrom = Alignment.Top),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    val canAddExercise = if (currentRoute == Route.HomeScreen) {
                        val homeState by homeViewModel.state.collectAsStateWithLifecycle()
                        homeState.isTodaySelected
                    } else {
                        false
                    }
                    BottomNavigationBar(
                        selectedKey = navigationState.topLevelRoute,
                        onSelectKey = navigator::navigate,
                        onPickExercise = openProgressPicker.takeIf { currentRoute == Route.ProgressScreen },
                        onAddExercise = if (canAddExercise) {
                            {
                                if (navigationState.currentRoute == Route.HomeScreen) {
                                    navigator.navigate(Route.ExerciseScreen)
                                }
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    ) { innerPadding ->
        val bottomPadding = PaddingValues(
            bottom = if (showBottomNav) 0.dp else innerPadding.calculateBottomPadding(),
        )
        NavDisplay(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottomPadding)
                .consumeWindowInsets(bottomPadding),

            onBack = {
                when (navigationState.currentRoute) {
                    Route.UserProfileScreen1 -> rootViewModel.switchAccount()
                    Route.SignInScreen, Route.SignUpScreen -> Unit
                    else -> navigator.goBack()
                }
            },

            transitionSpec = {
                slideInHorizontally(initialOffsetX = { it }) togetherWith
                        slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut()
            },
            popTransitionSpec = {
                slideInHorizontally(initialOffsetX = { -it }) togetherWith
                        slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut()
            },
            predictivePopTransitionSpec = {
                slideInHorizontally(initialOffsetX = { -it }) togetherWith
                        slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut()
            },


            sceneStrategy = ExerciseSheetSceneStrategy,
            entries = navigationState.toEntries(
                entryProvider {
                    entry<Route.HomeScreen> {
                        HomeScreen(
                            homeViewModel = homeViewModel,
                            bottomBarPadding = innerPadding.calculateBottomPadding(),
                            onNavigateToLogWorkout = { exerciseId ->
                                val date = homeViewModel.state.value.selectedDateMillis
                                    ?: System.currentTimeMillis()
                                navigator.navigate(Route.LogWorkoutScreen(exerciseId, date))
                            },
                        )
                    }


                    entry<Route.ExerciseScreen>(
                        metadata = ExerciseSheetSceneStrategy.entryMetadata,
                    ) {
                        ExerciseSelectionSheetContent(
                            viewModel = exerciseViewModel,
                            onExerciseSelected = { exerciseId ->
                                if (navigationState.currentRoute == Route.ExerciseScreen) {
                                    val date = homeViewModel.state.value.selectedDateMillis
                                        ?: System.currentTimeMillis()
                                    navigator.goBack()
                                    navigator.navigate(Route.LogWorkoutScreen(exerciseId, date))
                                }
                            },
                            onClose = {
                                if (navigationState.currentRoute == Route.ExerciseScreen) {
                                    navigator.goBack()
                                }
                            },
                        )
                    }

                    entry<Route.LogWorkoutScreen> { entry ->
                        LogWorkoutScreen(
                            exerciseId = entry.exerciseId,
                            dateMillis = entry.dateMillis,
                            logWorkoutViewModel = logWorkoutViewModel,
                            onBack = { navigator.clearCurrentStack() }
                        )
                    }



                    entry<Route.SignInScreen> { signInContent() }
                    entry<Route.SignUpScreen> { signInContent() }

                    if (userProfileViewModel != null) {
                        entry<Route.UserProfileScreen1> {
                            UserProfileScreen1(
                                viewModel = userProfileViewModel,
                                onNext = { navigator.navigate(Route.UserProfileScreen2) },
                                onSwitchAccount = rootViewModel::switchAccount,
                            )
                        }

                        entry<Route.UserProfileScreen2> {
                            UserProfileScreen2(
                                viewModel = userProfileViewModel,
                                onNext = { navigator.navigate(Route.UserProfileScreen3) },
                                onBack = navigator::goBack,
                            )
                        }

                        entry<Route.UserProfileScreen3> {
                            UserProfileScreen3(
                                viewModel = userProfileViewModel,
                                onBack = navigator::goBack,
                                onNext = rootViewModel::onProfileCompleted,
                            )
                        }
                    }

                    entry<Route.SettingsScreen> {
                        SettingsScreen(
                            onExerciseWeightUnitChange = onExerciseWeightUnitChange,
                            onOpenProfile = {
                                if (navigationState.currentRoute == Route.SettingsScreen) {
                                    navigator.navigate(Route.ProfileScreen)
                                }
                            },
                            onOpenAppearance = {
                                if (navigationState.currentRoute == Route.SettingsScreen) {
                                    navigator.navigate(Route.AppearanceScreen)
                                }
                            },
                            onOpenAbout = {
                                if (navigationState.currentRoute == Route.SettingsScreen) {
                                    navigator.navigate(Route.AboutScreen)
                                }
                            },
                            bottomBarPadding = innerPadding.calculateBottomPadding(),
                        )
                    }

                    entry<Route.AppearanceScreen> {
                        AppearanceScreen(
                            appearance = appearance,
                            onAppearanceChange = onAppearanceChange,
                            onFontChange = onFontChange,
                            onBack = navigator::goBack,
                        )
                    }

                    entry<Route.AboutScreen> {
                        AboutScreen(onBack = navigator::goBack)
                    }

                    entry<Route.ProfileScreen> {
                        ProfileScreen(
                            viewModel = profileViewModel,
                            onBackClick = navigator::goBack,
                            onLogoutClick = {
                                navigator.clearAll()
                                navigator.navigate(Route.SignInScreen)
                            }
                        )
                    }

                    entry<Route.ProgressScreen> {
                        val progressViewModel: ProgressViewModel = viewModel(
                            factory = progressViewModelFactory(
                                container.getExerciseProgress,
                                container.exerciseRepository,
                            )
                        )
                        ProgressScreen(
                            progressViewModel = progressViewModel,
                            onPickerActionChange = { openProgressPicker = it },
                            bottomBarPadding = innerPadding.calculateBottomPadding(),
                        )
                    }
                }
            ).let { entries ->
                // Keep Home out of the visible and predictive back stacks until setup is complete.
                if (gate == AuthGate.Ready) entries else entries.drop(1)
            }
        )
    }
}
