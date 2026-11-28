package htlong.xiii.rubiklearning.di

import android.content.Context
import htlong.xiii.rubiklearning.data.settings.DataStoreSettingsRepository
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase

/**
 * Nơi duy nhất ghép các tầng lại với nhau (composition root): tạo repository của data,
 * truyền vào use case của domain, để presentation chỉ thấy use case.
 *
 * DI viết tay cho gọn; khi số phụ thuộc lớn lên có thể thay bằng Hilt mà không phải sửa domain.
 */
class AppContainer(context: Context) {

    private val settingsRepository: SettingsRepository by lazy { DataStoreSettingsRepository(context) }

    val generateScramble by lazy { GenerateScrambleUseCase() }
    val prepareAlgorithm by lazy { PrepareAlgorithmUseCase() }
    val observePlaybackSpeed by lazy { ObservePlaybackSpeedUseCase(settingsRepository) }
    val setPlaybackSpeed by lazy { SetPlaybackSpeedUseCase(settingsRepository) }
}
