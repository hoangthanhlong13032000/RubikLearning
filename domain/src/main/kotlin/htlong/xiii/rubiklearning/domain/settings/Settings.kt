package htlong.xiii.rubiklearning.domain.settings

import kotlinx.coroutines.flow.Flow

/** Tốc độ phát công thức. [factor] nhân với tốc độ chuẩn (1 lượt 90° ≈ 300 ms). */
enum class PlaybackSpeed(val factor: Float, val label: String) {
    SLOW(0.5f, "Chậm"),
    NORMAL(1f, "Vừa"),
    FAST(2f, "Nhanh"),
}

/** Cài đặt của người dùng. Interface nằm ở domain; data hiện thực bằng DataStore. */
interface SettingsRepository {
    val playbackSpeed: Flow<PlaybackSpeed>
    suspend fun setPlaybackSpeed(speed: PlaybackSpeed)
}
