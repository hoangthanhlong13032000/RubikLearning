package htlong.xiii.rubiklearning.di

import android.content.Context
import htlong.xiii.rubiklearning.data.content.AssetContentRepository
import htlong.xiii.rubiklearning.data.progress.DataStorePracticeRepository
import htlong.xiii.rubiklearning.data.progress.DataStoreProgressRepository
import htlong.xiii.rubiklearning.data.timer.DataStoreSolveRepository
import htlong.xiii.rubiklearning.domain.timer.Clock
import htlong.xiii.rubiklearning.data.settings.DataStoreSettingsRepository
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import htlong.xiii.rubiklearning.domain.usecase.AddSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.ChooseAlgUseCase
import htlong.xiii.rubiklearning.domain.usecase.ClearSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.DeleteSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.GradeCardUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePracticeDeckUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveInspectionUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetInspectionUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPenaltyUseCase
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.GetTracksUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryItemUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetLearnedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPinnedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SolveCubeUseCase

/**
 * Nơi duy nhất ghép các tầng lại với nhau (composition root): tạo repository của data,
 * truyền vào use case của domain, để presentation chỉ thấy use case.
 *
 * DI viết tay cho gọn; khi số phụ thuộc lớn lên có thể thay bằng Hilt mà không phải sửa domain.
 */
class AppContainer(context: Context) {

    // ---- data ----
    private val settingsStore by lazy { DataStoreSettingsRepository(context) }
    private val settingsRepository: SettingsRepository get() = settingsStore
    private val contentRepository by lazy { AssetContentRepository(context) }
    private val progressRepository: ProgressRepository by lazy { DataStoreProgressRepository(context) }
    private val practiceRepository by lazy { DataStorePracticeRepository(context) }
    private val solveRepository by lazy { DataStoreSolveRepository(context) }

    // ---- nguồn thời gian ----
    /** Đơn điệu, không nhảy khi người dùng chỉnh giờ hệ thống: dùng để đo thời gian giải. */
    val monotonicClock = Clock { android.os.SystemClock.elapsedRealtime() }
    val wallClock = Clock { System.currentTimeMillis() }

    // ---- use case ----
    val generateScramble by lazy { GenerateScrambleUseCase() }
    val prepareAlgorithm by lazy { PrepareAlgorithmUseCase() }
    val observePlaybackSpeed by lazy { ObservePlaybackSpeedUseCase(settingsRepository) }
    val setPlaybackSpeed by lazy { SetPlaybackSpeedUseCase(settingsRepository) }

    val observeLibrary by lazy { ObserveLibraryUseCase(contentRepository, progressRepository) }
    val observeLibraryItem by lazy { ObserveLibraryItemUseCase(observeLibrary) }
    val setLearned by lazy { SetLearnedUseCase(progressRepository) }
    val setPinned by lazy { SetPinnedUseCase(progressRepository) }
    val chooseAlg by lazy { ChooseAlgUseCase(progressRepository) }
    val getTracks by lazy { GetTracksUseCase(contentRepository) }

    val observePracticeDeck by lazy { ObservePracticeDeckUseCase(observeLibrary, practiceRepository) }
    val gradeCard by lazy { GradeCardUseCase(practiceRepository) }

    val observeSolves by lazy { ObserveSolvesUseCase(solveRepository) }
    val addSolve by lazy { AddSolveUseCase(solveRepository) }
    val setPenalty by lazy { SetPenaltyUseCase(solveRepository) }
    val deleteSolve by lazy { DeleteSolveUseCase(solveRepository) }
    val clearSolves by lazy { ClearSolvesUseCase(solveRepository) }
    val observeInspection by lazy { ObserveInspectionUseCase(settingsStore) }
    val setInspection by lazy { SetInspectionUseCase(settingsStore) }

    val solveCube by lazy { SolveCubeUseCase(observeLibrary) }
}
