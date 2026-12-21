package com.ghostbug.heavyliftsapp.domain.repository

import com.ghostbug.heavyliftsapp.domain.model.WorkoutEntryEntity
import com.ghostbug.heavyliftsapp.domain.model.WorkoutWithExercise
import kotlinx.datetime.LocalDate

interface WorkoutRepository {
    suspend fun insertWorkoutEntry(entries: List<WorkoutEntryEntity>)
    
    suspend fun getWorkoutByDate(date: Long): List<WorkoutWithExercise>

    /** Counts sets from [start] up to [endExclusive] in local time. Days without sets are omitted. */
    suspend fun getSetCountsByDate(start: LocalDate, endExclusive: LocalDate): Map<LocalDate, Int>
    
    suspend fun deleteSetById(id: Long)
    
    suspend fun getWorkoutByExerciseAndDate(exerciseId: Long, date: Long): List<WorkoutEntryEntity>

    suspend fun getWorkoutsByExercise(exerciseId: Long): List<WorkoutEntryEntity>

    suspend fun getMaxWeightByExercise(exerciseId: Long): Float?
}
