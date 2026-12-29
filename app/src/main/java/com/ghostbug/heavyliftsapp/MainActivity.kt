package com.ghostbug.heavyliftsapp


import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.ViewModelProvider
import com.ghostbug.heavyliftsapp.di.AUTH_CALLBACK_HOST
import com.ghostbug.heavyliftsapp.di.AUTH_CALLBACK_SCHEME
import com.ghostbug.heavyliftsapp.di.HeavyLifts
import com.ghostbug.heavyliftsapp.presentation.navigation.MainNavigation
import com.ghostbug.heavyliftsapp.presentation.screens.root.RootViewModel
import com.ghostbug.heavyliftsapp.presentation.screens.root.RootViewModelFactory
import com.ghostbug.heavyliftsapp.presentation.ui.components.SplashExit
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppAppearance
import com.ghostbug.heavyliftsapp.presentation.ui.theme.AppFont
import com.ghostbug.heavyliftsapp.presentation.ui.theme.DarkPalette
import com.ghostbug.heavyliftsapp.presentation.ui.theme.Demo103Theme
import com.ghostbug.heavyliftsapp.presentation.ui.theme.HeavyLiftsPalette
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightPreferences
import com.ghostbug.heavyliftsapp.presentation.units.LocalExerciseWeightUnit
import io.github.jan.supabase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        var initialScreenReady = false
        splashScreen.setKeepOnScreenCondition { !initialScreenReady }

        // Only animate an actual launcher splash, never a recreation or an OAuth callback.
        var exitingSplash by mutableStateOf<SplashScreenViewProvider?>(null)
        if (savedInstanceState == null && intent.action == Intent.ACTION_MAIN) {
            splashScreen.setOnExitAnimationListener { exitingSplash = it }
        }

        val exerciseWeights = ExerciseWeightPreferences(getSharedPreferences("exercise", MODE_PRIVATE))
        val preferences = getSharedPreferences("appearance", MODE_PRIVATE)
        val savedFont = preferences.getString("font", null)
        val initialFont = AppFont.entries.firstOrNull { it.name == savedFont } ?: AppFont.DEFAULT
        val savedAppearance = preferences.getString("mode", null)
        val initialAppearance = AppAppearance.entries.firstOrNull { it.name == savedAppearance }
            ?: when {
                !preferences.contains("dark_mode") -> AppAppearance.SYSTEM
                preferences.getBoolean("dark_mode", false) -> AppAppearance.DARK
                else -> AppAppearance.LIGHT
            }
        val systemDark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        var appliedPalette = initialAppearance.palette(systemDark)
        applyAppearance(appliedPalette)
        // Establish the session at launch before a fresh OAuth callback can sign in.
        val container = (application as HeavyLifts).appContainer
        val rootViewModel = ViewModelProvider(
            this,
            RootViewModelFactory(container.supabase.auth, container.userProfileRepository, container.authRepository),
        )[RootViewModel::class.java]
        if (savedInstanceState == null) handleAuthLink(intent)

        setContent {
            var appearance by remember { mutableStateOf(initialAppearance) }
            var font by remember { mutableStateOf(initialFont) }
            val palette = appearance.palette(isSystemInDarkTheme())
            SideEffect {
                if (palette !== appliedPalette) {
                    applyAppearance(palette)
                    appliedPalette = palette
                }
            }

            Demo103Theme(palette = palette, font = font) {
                CompositionLocalProvider(LocalExerciseWeightUnit provides exerciseWeights.unit) {
                    MainNavigation(
                        rootViewModel = rootViewModel,
                        onInitialScreenReady = { initialScreenReady = true },
                        appearance = appearance,
                        onAppearanceChange = { selected ->
                            appearance = selected
                            preferences.edit().putString("mode", selected.name).apply()
                        },
                        onFontChange = { selected ->
                            font = selected
                            preferences.edit().putString("font", selected.name).apply()
                        },
                        onExerciseWeightUnitChange = exerciseWeights::select,
                    )
                }
                exitingSplash?.let { splash ->
                    DisposableEffect(splash) {
                        onDispose {
                            splash.remove()
                            // Splash removal restores the XML theme's bars over the user's palette.
                            applySystemBars(appliedPalette)
                        }
                    }
                    SplashExit(
                        onSplashAlphaChange = { splash.view.alpha = it },
                        onFinished = { exitingSplash = null },
                    )
                }
            }
        }
    }

    private fun applyAppearance(palette: HeavyLiftsPalette) {
        window.setBackgroundDrawable(ColorDrawable(palette.Bg.toArgb()))
        applySystemBars(palette)
    }

    private fun applySystemBars(palette: HeavyLiftsPalette) {
        val bars = if (palette.isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, DarkPalette.Bg.toArgb())
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthLink(intent)
    }

    private fun handleAuthLink(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.scheme != AUTH_CALLBACK_SCHEME || uri.encodedAuthority != AUTH_CALLBACK_HOST) return
        val path = uri.encodedPath.orEmpty()
        if (path.isNotEmpty() && path != "/") {
            Log.w("AUTH", "GitHub sign-in returned to an unexpected callback path")
            return
        }

        val code = uri.getQueryParameters("code").singleOrNull()?.takeIf {
            it.isNotBlank() &&
                uri.encodedFragment.isNullOrEmpty() &&
                uri.getQueryParameter("error") == null
        }
        if (code == null) Log.w("AUTH", "GitHub callback did not contain a usable PKCE code")
        (application as HeavyLifts).appContainer.authRepository.completeGitHubSignIn(code)
    }
}



