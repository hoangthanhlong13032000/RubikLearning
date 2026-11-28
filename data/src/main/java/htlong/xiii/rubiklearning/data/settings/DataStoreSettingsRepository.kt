package htlong.xiii.rubiklearning.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStoreSettingsRepository(context: Context) : SettingsRepository {

    private val store = context.applicationContext.settingsStore

    override val playbackSpeed: Flow<PlaybackSpeed> = store.data.map { prefs ->
        // Giá trị lạ (vd. từ phiên bản cũ) thì quay về mặc định thay vì crash.
        prefs[KEY_SPEED]?.let { name -> PlaybackSpeed.entries.firstOrNull { it.name == name } } ?: PlaybackSpeed.NORMAL
    }

    override suspend fun setPlaybackSpeed(speed: PlaybackSpeed) {
        store.edit { it[KEY_SPEED] = speed.name }
    }

    private companion object {
        val KEY_SPEED = stringPreferencesKey("playback_speed")
    }
}
