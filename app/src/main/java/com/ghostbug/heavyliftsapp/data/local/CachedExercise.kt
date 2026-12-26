package com.ghostbug.heavyliftsapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity

@Entity(tableName = "exercises")
data class CachedExercise(
    @PrimaryKey val id: Long,
    val exerciseName: String,
    val category: String,
    val fetchedAtMillis: Long,
) {
    fun toDomain() = ExerciseEntity(id, exerciseName, category)
}
