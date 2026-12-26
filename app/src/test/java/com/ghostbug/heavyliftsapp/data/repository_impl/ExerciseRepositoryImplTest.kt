package com.ghostbug.heavyliftsapp.data.repository_impl

import com.ghostbug.heavyliftsapp.data.local.CachedExercise
import com.ghostbug.heavyliftsapp.data.local.ExerciseDao
import com.ghostbug.heavyliftsapp.data.remote.ExerciseRemoteDataSource
import com.ghostbug.heavyliftsapp.data.remote.dto.ExerciseEntityDto
import com.ghostbug.heavyliftsapp.data.remote.dto.toDomain
import java.io.IOException
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ExerciseRepositoryImplTest {
    private val squat = ExerciseEntityDto(1L, "Squat", "Legs")
    private val dao = FakeDao()
    private val remote = FakeRemote { listOf(squat) }
    private var now = 1_000L

    private fun CoroutineScope.repository() = ExerciseRepositoryImpl(dao, remote, this) { now }

    @Test
    fun firstLoadPopulatesCacheAndFreshLookupsReuseIt() = runBlocking {
        assertEquals(listOf(squat.toDomain()), repository().getAllExercises())
        now += 1.days.inWholeMilliseconds - 1

        val reopened = repository()
        assertEquals(squat.toDomain(), reopened.getExerciseById(squat.id))
        assertEquals(listOf(squat.toDomain()), reopened.getAllExercises())
        assertEquals(1, remote.fetchCount)
    }

    @Test
    fun simultaneousFirstReadsShareOneDownload() = runBlocking {
        val repository = repository()
        val response = CompletableDeferred<List<ExerciseEntityDto>>()
        remote.fetch = { response.await() }

        withTimeout(5.seconds) {
            val picker = async(start = CoroutineStart.UNDISPATCHED) { repository.getAllExercises() }
            val log = async(start = CoroutineStart.UNDISPATCHED) { repository.getExerciseById(squat.id) }
            response.complete(listOf(squat))
            assertEquals(listOf(squat.toDomain()), picker.await())
            assertEquals(squat.toDomain(), log.await())
        }
        assertEquals(1, remote.fetchCount)
    }

    @Test
    fun staleCatalogIsShownBeforeTheRefreshFinishes() = runBlocking {
        val repository = repository()
        repository.getAllExercises()
        now += 1.days.inWholeMilliseconds
        val updated = squat.copy(exerciseName = "Back Squat")
        val cacheShown = CompletableDeferred<Unit>()
        remote.fetch = {
            cacheShown.await()
            listOf(updated)
        }

        val snapshots = withTimeout(5.seconds) {
            repository.observeExercises().onEach { cacheShown.complete(Unit) }.take(2).toList()
        }
        assertEquals(listOf(listOf(squat.toDomain()), listOf(updated.toDomain())), snapshots)
    }

    @Test
    fun offlineRefreshKeepsCachedRowsAndTheirOriginalTimestamp() = runBlocking {
        repository().getAllExercises()
        val cached = dao.findById(squat.id)
        now += 1.days.inWholeMilliseconds
        remote.fetch = { throw IOException("Offline") }

        coroutineScope {
            assertEquals(listOf(squat.toDomain()), repository().getAllExercises())
        }
        assertEquals(2, remote.fetchCount)
        assertEquals(cached, dao.findById(squat.id))
    }

    @Test
    fun firstLoadWithoutNetworkReportsFailure() = runBlocking {
        val failure = IOException("Offline")
        remote.fetch = { throw failure }

        val result = runCatching { repository().getAllExercises() }
        assertSame(failure, result.exceptionOrNull())
    }

    private class FakeRemote(var fetch: suspend () -> List<ExerciseEntityDto>) : ExerciseRemoteDataSource {
        var fetchCount = 0

        override suspend fun fetchAll(): List<ExerciseEntityDto> {
            fetchCount++
            return fetch()
        }

        override suspend fun insert(exercises: List<ExerciseEntityDto>) = error("Unexpected insert")
    }

    private class FakeDao : ExerciseDao {
        private val catalog = MutableStateFlow(emptyList<CachedExercise>())

        override fun observeAll() = catalog
        override suspend fun findById(id: Long) = catalog.value.find { it.id == id }
        override suspend fun lastRefreshMillis() = catalog.value.firstOrNull()?.fetchedAtMillis
        override suspend fun clear() { catalog.value = emptyList() }
        override suspend fun upsert(rows: List<CachedExercise>) {
            catalog.value = (catalog.value + rows).associateBy { it.id }.values.sortedBy { it.id }
        }
    }
}
