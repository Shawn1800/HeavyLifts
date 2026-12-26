package com.ghostbug.heavyliftsapp.presentation.units

import androidx.compose.runtime.compositionLocalOf
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

internal val LocalExerciseWeightUnit = compositionLocalOf { ExerciseWeightUnit.KG }

private const val KILOGRAMS_PER_POUND = 0.45359237
private val KilogramsPerPound = BigDecimal.valueOf(KILOGRAMS_PER_POUND)
private val KilogramRange = BigDecimal("0.5")..BigDecimal("1000")

private fun BigDecimal.toDisplayPounds(): BigDecimal =
    divide(KilogramsPerPound, 2, RoundingMode.HALF_UP)

/** Workout weights and strength records always use kilograms internally. */
enum class ExerciseWeightUnit(
    val symbol: String,
    val step: BigDecimal,
    val inputRange: ClosedRange<BigDecimal>,
) {
    KG("kg", BigDecimal("0.5"), KilogramRange),
    LBS("lbs", BigDecimal.ONE, KilogramRange.start.toDisplayPounds()..KilogramRange.endInclusive.toDisplayPounds());

    fun fromKilograms(value: Double): Double =
        if (this == KG) value else value / KILOGRAMS_PER_POUND

    fun parseKilograms(text: String?, originalWeightKg: Float? = null): Float? {
        val entered = text?.replace(',', '.')?.toBigDecimalOrNull() ?: return null
        // Reusing a rounded prefill (including stepping away and back) must not create a false PR.
        if (originalWeightKg != null && originalWeightKg.isFinite()) {
            val original = BigDecimal(originalWeightKg.toString())
            if (original in KilogramRange && entered.compareTo(inputValue(original)) == 0) {
                return originalWeightKg
            }
        }
        val kilograms = when {
            this == KG -> entered
            // The exact kg limits have repeating decimal expansions in pounds.
            entered.compareTo(inputRange.start) == 0 -> KilogramRange.start
            entered.compareTo(inputRange.endInclusive) == 0 -> KilogramRange.endInclusive
            else -> entered * KilogramsPerPound
        }
        return kilograms.takeIf { it in KilogramRange }?.toFloat()
    }

    private fun inputValue(kilograms: BigDecimal): BigDecimal = when (this) {
        KG -> if (kilograms.scale() <= 2) kilograms
            else kilograms.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        LBS -> kilograms.toDisplayPounds().stripTrailingZeros()
    }

    /** No grouping separators in the editable field. Both comma and point are accepted on input. */
    fun inputText(weightKg: Float): String =
        if (weightKg.isFinite()) inputValue(BigDecimal(weightKg.toString())).toPlainString() else ""

    fun format(valueKg: Number, locale: Locale, minimumFractionDigits: Int = 0): String =
        weightNumberFormat(locale, minimumFractionDigits).format(fromKilograms(valueKg.toDouble()))

    fun formatWithUnit(valueKg: Number, locale: Locale, minimumFractionDigits: Int = 0): String =
        "${format(valueKg, locale, minimumFractionDigits)} $symbol"
}

internal fun weightNumberFormat(locale: Locale, minimumFractionDigits: Int = 0): NumberFormat =
    NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
        this.minimumFractionDigits = minimumFractionDigits
        roundingMode = RoundingMode.HALF_UP
    }
