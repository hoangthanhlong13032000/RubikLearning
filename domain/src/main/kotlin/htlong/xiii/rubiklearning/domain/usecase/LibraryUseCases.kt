package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.learn.LessonRepository
import htlong.xiii.rubiklearning.domain.learn.Track
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.library.LibraryItem
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Toàn bộ thư viện kèm tiến độ người dùng, theo thứ tự học (thứ tự nhóm rồi thứ tự trong nhóm).
 * Cập nhật mỗi khi người dùng đánh dấu đã thuộc hay chọn cách xoay khác.
 */
class ObserveLibraryUseCase(
    private val algorithms: AlgorithmRepository,
    private val progress: ProgressRepository,
) {
    operator fun invoke(): Flow<List<LibraryItem>> {
        val static = flow {
            val groups = algorithms.groups()
            val byId = groups.associateBy { it.id }
            val order = groups.withIndex().associate { (i, g) -> g.id to i }
            val algs = algorithms.algorithms().sortedBy { order[it.groupId] ?: Int.MAX_VALUE } // sortedBy ổn định
            emit(algs.map { it to byId.getValue(it.groupId) })
        }
        return combine(static, progress.learned, progress.chosenAlgs, progress.pinned) { items, learned, chosen, pinned ->
            items.map { (alg, group) ->
                LibraryItem(
                    algorithm = alg,
                    group = group,
                    // Chỉ dùng lựa chọn đã lưu nếu nó còn nằm trong dữ liệu hiện tại.
                    chosenAlg = chosen[alg.id]?.takeIf { it in alg.algs } ?: alg.algs.first(),
                    learned = alg.id in learned,
                    pinned = alg.id in pinned,
                )
            }
        }
    }
}

class ObserveLibraryItemUseCase(private val observeLibrary: ObserveLibraryUseCase) {
    operator fun invoke(id: String): Flow<LibraryItem?> = observeLibrary().map { list -> list.firstOrNull { it.algorithm.id == id } }
}

class SetLearnedUseCase(private val progress: ProgressRepository) {
    suspend operator fun invoke(algorithmId: String, learned: Boolean) = progress.setLearned(algorithmId, learned)
}

class SetPinnedUseCase(private val progress: ProgressRepository) {
    suspend operator fun invoke(algorithmId: String, pinned: Boolean) = progress.setPinned(algorithmId, pinned)
}

class ChooseAlgUseCase(private val progress: ProgressRepository) {
    suspend operator fun invoke(algorithmId: String, alg: String) = progress.chooseAlg(algorithmId, alg)
}

class GetTracksUseCase(private val lessons: LessonRepository) {
    suspend operator fun invoke(): List<Track> = lessons.tracks()
}
