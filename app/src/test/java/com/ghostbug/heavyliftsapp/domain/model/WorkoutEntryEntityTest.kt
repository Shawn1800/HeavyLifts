package com.ghostbug.heavyliftsapp.domain.model

import junit.framework.TestCase.assertEquals
import org.junit.Test

class WorkoutEntryEntityTest {

    @Test
    fun estimatedOneRepMax_whenSixReps_returns120() {
        //Arrange
        val workout = WorkoutEntryEntity(
            exerciseId = 1L,
            weight = 100f,
            reps = 6,
            sets = 1,
            date = 0L,
            userId = "test-user"
        )
        val result = workout.estimatedOneRepMax()

        assertEquals(120f, result ,0.001f)

    }

}