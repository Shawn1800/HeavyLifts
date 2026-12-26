package com.ghostbug.heavyliftsapp.presentation.units

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Exercise loads use a device preference separate from the profile's body-weight selector. */
internal class ExerciseWeightPreferences(private val preferences: SharedPreferences) {
    var unit by mutableStateOf(readUnit())
        private set

    private fun readUnit(): ExerciseWeightUnit {
        val saved = preferences.getString(KEY, null)
        return ExerciseWeightUnit.entries.firstOrNull { it.name == saved } ?: ExerciseWeightUnit.KG
    }

    fun select(selected: ExerciseWeightUnit) {
        if (selected == unit) return
        unit = selected
        preferences.edit().putString(KEY, selected.name).apply()
    }

    private companion object {
        const val KEY = "exercise_weight_unit"
    }
}
