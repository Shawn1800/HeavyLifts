package com.ghostbug.heavyliftsapp.presentation.ui.theme

enum class AppAppearance {
    LIGHT,
    DARK,
    SYSTEM;

    internal fun isDark(systemDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemDark
    }
}
