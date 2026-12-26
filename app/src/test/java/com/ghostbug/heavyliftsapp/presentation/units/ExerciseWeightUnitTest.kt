package com.ghostbug.heavyliftsapp.presentation.units

import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit.KG
import com.ghostbug.heavyliftsapp.presentation.units.ExerciseWeightUnit.LBS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class ExerciseWeightUnitTest {
    @Test
    fun conversionUsesFullPrecisionAndFormattingUsesTheLocale() {
        assertEquals(100.0, KG.fromKilograms(100.0), 0.0)
        assertEquals(220.462262, LBS.fromKilograms(100.0), 0.000001)
        assertEquals("220.46 lbs", LBS.formatWithUnit(100f, Locale.US))
        assertEquals("220,46", LBS.format(100f, Locale.GERMANY))
        assertEquals("82.25", KG.inputText(82.25f))
        assertEquals("220.46", LBS.inputText(100f))
        assertEquals("102.06", KG.inputText(LBS.parseKilograms("225")!!))
        assertEquals(82.25f, KG.parseKilograms("82,25"))
        assertEquals(102.05828f, LBS.parseKilograms("225")!!, 0.00001f)
        assertEquals(LBS.parseKilograms("12.5"), LBS.parseKilograms("12,5"))
    }

    @Test
    fun roundedPrefillsKeepExactLoadsButEditedValuesUseTheNewWeight() {
        assertEquals(100f, LBS.parseKilograms("220,460", originalWeightKg = 100f))
        assertEquals(102.05828f, LBS.parseKilograms("225", originalWeightKg = 100f)!!, 0.00001f)
        val originalKg = LBS.parseKilograms("225")!!
        assertEquals(originalKg, KG.parseKilograms("102.06", originalWeightKg = originalKg))
        assertNull(LBS.parseKilograms("", originalWeightKg = 100f))
        assertNull(LBS.parseKilograms("2205", originalWeightKg = 100f))
    }

    @Test
    fun displayedEndpointsMapBackToTheOriginalPhysicalLimits() {
        for (unit in ExerciseWeightUnit.entries) {
            for (weight in listOf(0.5f, 1000f)) {
                assertEquals(weight, unit.parseKilograms(unit.inputText(weight)))
            }
            for (text in listOf(null, "", "0", "-5", "NaN", "Infinity", "2.3.4")) {
                assertNull(unit.parseKilograms(text))
            }
        }
        assertNull(KG.parseKilograms("0.49999999"))
        assertNull(KG.parseKilograms("1000.00001"))
        assertNull(LBS.parseKilograms("1.09"))
        assertNull(LBS.parseKilograms("2204.63"))
        assertEquals(0.5f, LBS.parseKilograms("1,10"))
        assertEquals(1000f, LBS.parseKilograms("2204.62"))
    }
}
