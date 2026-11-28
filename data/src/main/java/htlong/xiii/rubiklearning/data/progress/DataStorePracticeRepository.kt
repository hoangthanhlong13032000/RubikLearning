package htlong.xiii.rubiklearning.data.progress

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import htlong.xiii.rubiklearning.domain.practice.PracticeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Hộp Leitner, lưu chung file "progress" với tiến độ thư viện (cùng là tiến độ học của người dùng). */
class DataStorePracticeRepository(context: Context) : PracticeRepository {

    private val store = context.applicationContext.progressStore

    override val boxes: Flow<Map<String, Int>> = store.data.map { decode(it[KEY_BOXES]) }

    override suspend fun setBox(algorithmId: String, box: Int) {
        store.edit { prefs -> prefs[KEY_BOXES] = Json.encodeToString(MAP, decode(prefs[KEY_BOXES]) + (algorithmId to box)) }
    }

    private fun decode(raw: String?): Map<String, Int> =
        raw?.let { runCatching { Json.decodeFromString(MAP, it) }.getOrNull() } ?: emptyMap()

    private companion object {
        val KEY_BOXES = stringPreferencesKey("leitner_boxes")
        val MAP = MapSerializer(String.serializer(), Int.serializer())
    }
}
