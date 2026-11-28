package htlong.xiii.rubiklearning.data.timer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.SolveRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.solvesStore: DataStore<Preferences> by preferencesDataStore(name = "solves")

/**
 * Lịch sử bấm giờ, lưu dạng JSON trong DataStore. Giữ tối đa [MAX_SOLVES] lần gần nhất để file không phình mãi.
 * Dữ liệu nhỏ nên chưa cần Room; interface ở domain nên đổi sang Room sau này không ảnh hưởng tầng khác.
 */
class DataStoreSolveRepository(context: Context) : SolveRepository {

    private val store = context.applicationContext.solvesStore
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(SolveDto.serializer())

    override val solves: Flow<List<Solve>> = store.data.map { prefs -> read(prefs).map { it.toDomain() } }

    override suspend fun add(solve: Solve) = update { (it + SolveDto.from(solve)).takeLast(MAX_SOLVES) }

    override suspend fun setPenalty(id: Long, penalty: Penalty) =
        update { list -> list.map { if (it.id == id) it.copy(penalty = penalty.name) else it } }

    override suspend fun delete(id: Long) = update { list -> list.filterNot { it.id == id } }

    override suspend fun clear() = update { emptyList() }

    private suspend fun update(transform: (List<SolveDto>) -> List<SolveDto>) {
        store.edit { prefs -> prefs[KEY] = json.encodeToString(serializer, transform(read(prefs))) }
    }

    private fun read(prefs: Preferences): List<SolveDto> =
        prefs[KEY]?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } ?: emptyList()

    @Serializable
    private data class SolveDto(val id: Long, val timeMs: Long, val scramble: String, val at: Long, val penalty: String) {
        fun toDomain() = Solve(id, timeMs, scramble, at, Penalty.entries.firstOrNull { it.name == penalty } ?: Penalty.NONE)

        companion object {
            fun from(s: Solve) = SolveDto(s.id, s.timeMs, s.scramble, s.at, s.penalty.name)
        }
    }

    private companion object {
        const val MAX_SOLVES = 1000
        val KEY = stringPreferencesKey("solves")
    }
}
