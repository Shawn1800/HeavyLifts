package com.ghostbug.heavyliftsapp.domain.repository

import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface ExerciseRepository {
    fun observeExercises(): Flow<List<ExerciseEntity>>

    suspend fun getAllExercises(): List<ExerciseEntity> = observeExercises().first()

    suspend fun getExerciseById(id: Long): ExerciseEntity?

    suspend fun insertExercises(exercises: List<ExerciseEntity>)
}
