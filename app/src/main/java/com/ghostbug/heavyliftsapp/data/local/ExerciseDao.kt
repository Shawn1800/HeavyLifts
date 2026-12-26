package com.ghostbug.heavyliftsapp.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY id")
    fun observeAll(): Flow<List<CachedExercise>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun findById(id: Long): CachedExercise?

    // Every row in a complete catalog snapshot has the same timestamp.
    @Query("SELECT fetchedAtMillis FROM exercises LIMIT 1")
    suspend fun lastRefreshMillis(): Long?

    @Query("DELETE FROM exercises")
    suspend fun clear()

    @Upsert
    suspend fun upsert(rows: List<CachedExercise>)

    @Transaction
    suspend fun replaceAll(rows: List<CachedExercise>) {
        require(rows.isNotEmpty())
        clear()
        upsert(rows)
    }
}
