package com.ghostbug.heavyliftsapp.data.repository_impl

import com.ghostbug.heavyliftsapp.data.local.CachedExercise
import com.ghostbug.heavyliftsapp.data.local.ExerciseDao
import com.ghostbug.heavyliftsapp.data.remote.ExerciseRemoteDataSource
import com.ghostbug.heavyliftsapp.data.remote.dto.ExerciseEntityDto
import com.ghostbug.heavyliftsapp.data.remote.dto.toDto
import com.ghostbug.heavyliftsapp.domain.model.ExerciseEntity
import com.ghostbug.heavyliftsapp.domain.repository.ExerciseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit

internal class ExerciseRepositoryImpl(
    private val dao: ExerciseDao,
    private val remote: ExerciseRemoteDataSource,
    private val appScope: CoroutineScope,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : ExerciseRepository {
    private val refreshLock = Mutex()

    override fun observeExercises(): Flow<List<ExerciseEntity>> = dao.observeAll()
        .onStart {
            val lastRefresh = dao.lastRefreshMillis()
            if (lastRefresh == null) {
                // Only the first download needs to block the picker.
                refreshLock.withLock {
                    if (dao.lastRefreshMillis() == null) downloadCatalog()
                }
            } else {
                refreshIfStale(lastRefresh)
            }
        }
        .map { rows -> rows.map(CachedExercise::toDomain) }
        .distinctUntilChanged()

    override suspend fun getExerciseById(id: Long): ExerciseEntity? {
        dao.findById(id)?.let {
            refreshIfStale(it.fetchedAtMillis)
            return it.toDomain()
        }
        // A workout can reference an exercise added since the last refresh.
        return refreshLock.withLock {
            if (dao.findById(id) == null) downloadCatalog()
            dao.findById(id)?.toDomain()
        }
    }

    private fun refreshIfStale(lastRefresh: Long) {
        if (nowMillis() - lastRefresh in 0L until TimeUnit.DAYS.toMillis(1)) return

        appScope.launch {
            if (!refreshLock.tryLock()) return@launch
            try {
                if (dao.lastRefreshMillis() == lastRefresh) downloadCatalog()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the previous snapshot and retry on the next catalog read.
            } finally {
                refreshLock.unlock()
            }
        }
    }

    private suspend fun downloadCatalog() {
        val exercises = remote.fetchAll()
        if (exercises.isEmpty()) return
        val timestamp = nowMillis()
        dao.replaceAll(exercises.map { it.toCached(timestamp) })
    }

    override suspend fun insertExercises(exercises: List<ExerciseEntity>) {
        val rows = exercises.map { it.toDto() }
        refreshLock.withLock {
            remote.insert(rows)
            // A few inserted rows alone do not constitute a full catalog.
            val timestamp = dao.lastRefreshMillis() ?: return
            dao.upsert(rows.map { it.toCached(timestamp) })
        }
    }

    private fun ExerciseEntityDto.toCached(timestamp: Long) =
        CachedExercise(id, exerciseName, category, timestamp)
}
