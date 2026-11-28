package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.Flow

class ObservePlaybackSpeedUseCase(private val repo: SettingsRepository) {
    operator fun invoke(): Flow<PlaybackSpeed> = repo.playbackSpeed
}

class SetPlaybackSpeedUseCase(private val repo: SettingsRepository) {
    suspend operator fun invoke(speed: PlaybackSpeed) = repo.setPlaybackSpeed(speed)
}
