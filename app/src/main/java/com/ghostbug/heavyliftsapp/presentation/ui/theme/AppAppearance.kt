package com.ghostbug.heavyliftsapp.presentation.ui.theme

enum class AppAppearance {
    LIGHT,
    LIGHT_BLUE,
    DARK,
    SYSTEM;

    internal fun palette(systemDark: Boolean): HeavyLiftsPalette = when (this)  {
        LIGHT -> LightPalette
        LIGHT_BLUE -> LightBluePalette
        DARK -> DarkPalette
        SYSTEM -> if (systemDark) DarkPalette else LightPalette
    }
}
