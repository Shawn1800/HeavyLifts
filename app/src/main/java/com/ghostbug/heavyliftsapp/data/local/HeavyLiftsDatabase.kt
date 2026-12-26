package com.ghostbug.heavyliftsapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CachedExercise::class], version = 1)
abstract class HeavyLiftsDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
}
