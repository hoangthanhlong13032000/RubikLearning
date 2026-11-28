package htlong.xiii.rubiklearning.data.progress

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal val Context.progressStore: DataStore<Preferences> by preferencesDataStore(name = "progress")

class DataStoreProgressRepository(context: Context) : ProgressRepository {

    private val store = context.applicationContext.progressStore
    private val json = Json

    override val learned: Flow<Set<String>> = store.data.map { it[KEY_LEARNED] ?: emptySet() }

    override val chosenAlgs: Flow<Map<String, String>> = store.data.map { prefs ->
        prefs[KEY_CHOSEN]?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() } ?: emptyMap()
    }

    override suspend fun setLearned(algorithmId: String, learned: Boolean) {
        store.edit { prefs ->
            val cur = prefs[KEY_LEARNED] ?: emptySet()
            prefs[KEY_LEARNED] = if (learned) cur + algorithmId else cur - algorithmId
        }
    }

    override val pinned: Flow<Set<String>> = store.data.map { it[KEY_PINNED] ?: emptySet() }

    override suspend fun setPinned(algorithmId: String, pinned: Boolean) {
        store.edit { prefs ->
            val cur = prefs[KEY_PINNED] ?: emptySet()
            prefs[KEY_PINNED] = if (pinned) cur + algorithmId else cur - algorithmId
        }
    }

    override suspend fun chooseAlg(algorithmId: String, alg: String) {
        store.edit { prefs ->
            val cur = prefs[KEY_CHOSEN]?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() } ?: emptyMap()
            prefs[KEY_CHOSEN] = json.encodeToString<Map<String, String>>(cur + (algorithmId to alg))
        }
    }

    private companion object {
        val KEY_LEARNED = stringSetPreferencesKey("learned")
        val KEY_PINNED = stringSetPreferencesKey("pinned")
        val KEY_CHOSEN = stringPreferencesKey("chosen_algs")
    }
}
