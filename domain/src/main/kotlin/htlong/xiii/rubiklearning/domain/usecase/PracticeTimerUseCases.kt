package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.library.LibraryItem
import htlong.xiii.rubiklearning.domain.practice.Leitner
import htlong.xiii.rubiklearning.domain.practice.PracticeRepository
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.SolveRepository
import htlong.xiii.rubiklearning.domain.timer.SolveStats
import htlong.xiii.rubiklearning.domain.timer.SolveStatsCalculator
import htlong.xiii.rubiklearning.domain.timer.TimerPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Một thẻ luyện tập: trường hợp trong thư viện kèm hộp Leitner hiện tại (null nếu chưa ôn lần nào). */
data class PracticeCard(val item: LibraryItem, val box: Int?)

/** Bộ thẻ để luyện = toàn bộ thư viện kèm hộp Leitner. */
class ObservePracticeDeckUseCase(
    private val observeLibrary: ObserveLibraryUseCase,
    private val practice: PracticeRepository,
) {
    operator fun invoke(): Flow<List<PracticeCard>> =
        combine(observeLibrary(), practice.boxes) { items, boxes -> items.map { PracticeCard(it, boxes[it.algorithm.id]) } }
}

/** Chấm một thẻ: đã nhớ thì lên hộp, chưa nhớ thì về hộp 0. */
class GradeCardUseCase(private val practice: PracticeRepository) {
    suspend operator fun invoke(algorithmId: String, knew: Boolean) {
        val current = practice.boxes.first()[algorithmId]
        practice.setBox(algorithmId, Leitner.grade(current, knew))
    }
}

class ObserveSolvesUseCase(private val repo: SolveRepository) {
    data class Data(val solves: List<Solve>, val stats: SolveStats)

    operator fun invoke(): Flow<Data> = repo.solves.map { Data(it, SolveStatsCalculator.stats(it)) }
}

class AddSolveUseCase(private val repo: SolveRepository) {
    suspend operator fun invoke(solve: Solve) = repo.add(solve)
}

class SetPenaltyUseCase(private val repo: SolveRepository) {
    suspend operator fun invoke(id: Long, penalty: Penalty) = repo.setPenalty(id, penalty)
}

class DeleteSolveUseCase(private val repo: SolveRepository) {
    suspend operator fun invoke(id: Long) = repo.delete(id)
}

class ClearSolvesUseCase(private val repo: SolveRepository) {
    suspend operator fun invoke() = repo.clear()
}

class ObserveInspectionUseCase(private val prefs: TimerPreferences) {
    operator fun invoke(): Flow<Boolean> = prefs.inspectionEnabled
}

class SetInspectionUseCase(private val prefs: TimerPreferences) {
    suspend operator fun invoke(enabled: Boolean) = prefs.setInspectionEnabled(enabled)
}
