package com.ghostbug.heavyliftsapp.data.remote

import com.ghostbug.heavyliftsapp.data.remote.dto.ExerciseEntityDto
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order

internal interface ExerciseRemoteDataSource {
    suspend fun fetchAll(): List<ExerciseEntityDto>
    suspend fun insert(exercises: List<ExerciseEntityDto>)
}

internal class SupabaseExerciseDataSource(
    private val postgrest: Postgrest,
) : ExerciseRemoteDataSource {
    // A server row limit must never turn a partial response into a complete cache.
    override suspend fun fetchAll(): List<ExerciseEntityDto> {
        val rows = mutableListOf<ExerciseEntityDto>()
        var total: Long? = null
        do {
            val afterId = rows.lastOrNull()?.id
            val result = postgrest.from("exercises").select {
                if (afterId == null) count(Count.EXACT)
                else filter { gt("id", afterId) }
                order("id", Order.ASCENDING)
                limit(1_000L)
            }
            if (afterId == null) total = result.countOrNull()
            val page = result.decodeList<ExerciseEntityDto>()
            if (page.isEmpty()) break
            rows.addAll(page)
        } while (total == null || (rows.size < total))
        check(total == null || rows.size >= total) { "Incomplete exercise catalog" }
        return rows
    }

    override suspend fun insert(exercises: List<ExerciseEntityDto>) {
        postgrest.from("exercises").insert(exercises)
    }
}
