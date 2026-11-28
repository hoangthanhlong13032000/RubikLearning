package htlong.xiii.rubiklearning.presentation.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.LibraryItem
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetLearnedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPinnedUseCase
import htlong.xiii.rubiklearning.presentation.components.cube.Diagram
import htlong.xiii.rubiklearning.presentation.components.cube.diagramOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryCard(
    val id: String,
    val name: String,
    val alg: String,
    val learned: Boolean,
    val pinned: Boolean,
    /** Số cách xoay có trong thư viện cho trường hợp này. */
    val algCount: Int,
    /** Sơ đồ tầng trên của tình huống, đã tính sẵn. */
    val diagram: Diagram,
)

data class LibrarySection(val title: String, val cards: List<LibraryCard>)

data class LibraryUiState(
    val loading: Boolean = true,
    val sets: List<AlgSet> = emptyList(),
    val selected: AlgSet = AlgSet.TRIGGER,
    val sections: List<LibrarySection> = emptyList(),
    /** Các trường hợp đã ghim, của mọi bộ, để vào app là thấy ngay dù đang chọn bộ nào. */
    val pinned: List<LibraryCard> = emptyList(),
    val learnedCount: Int = 0,
    val totalCount: Int = 0,
)

class LibraryViewModel(
    observeLibrary: ObserveLibraryUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    private val setLearned: SetLearnedUseCase,
    private val setPinned: SetPinnedUseCase,
    /** Luồng tính sơ đồ các thẻ, để không chặn giao diện. */
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val selected = MutableStateFlow<AlgSet?>(null)

    // Sơ đồ chỉ phụ thuộc công thức đã chọn; nhớ lại để không tính lại mỗi lần đánh dấu đã thuộc.
    private val diagramCache = HashMap<String, Diagram>()

    val state: StateFlow<LibraryUiState> = combine(observeLibrary(), selected) { items, sel ->
        val sets = AlgSet.entries.filter { s -> items.any { it.group.set == s } }
        val current = sel ?: sets.firstOrNull() ?: AlgSet.TRIGGER
        val inSet = items.filter { it.group.set == current }
        LibraryUiState(
            loading = false,
            sets = sets,
            selected = current,
            sections = inSet.groupBy { it.group }.map { (g, list) -> LibrarySection(g.name, list.map(::toCard)) },
            pinned = items.filter { it.pinned }.map(::toCard),
            learnedCount = inSet.count { it.learned },
            totalCount = inSet.size,
        )
    }.flowOn(computeDispatcher).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun select(set: AlgSet) {
        selected.value = set
    }

    fun toggleLearned(id: String, learned: Boolean) {
        viewModelScope.launch { setLearned(id, learned) }
    }

    fun togglePinned(id: String, pinned: Boolean) {
        viewModelScope.launch { setPinned(id, pinned) }
    }

    private fun toCard(item: LibraryItem): LibraryCard {
        val a = item.algorithm
        val diagram = diagramCache.getOrPut(a.id + "|" + item.chosenAlg) {
            val preview = when (val r = prepareAlgorithm(item.chosenAlg, a.prefix)) {
                is PrepareAlgorithmUseCase.Result.Ready -> r.playback.start
                is PrepareAlgorithmUseCase.Result.Invalid -> CubeState.SOLVED
            }
            diagramOf(preview, a.mask)
        }
        return LibraryCard(a.id, a.name, item.chosenAlg, item.learned, item.pinned, a.algs.size, diagram)
    }
}
