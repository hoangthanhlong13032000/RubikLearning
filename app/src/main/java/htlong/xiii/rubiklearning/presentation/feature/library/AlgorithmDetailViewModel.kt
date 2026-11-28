package htlong.xiii.rubiklearning.presentation.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.library.LibraryItem
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.usecase.ChooseAlgUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryItemUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetLearnedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.presentation.components.player.PlayerController
import htlong.xiii.rubiklearning.presentation.components.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlgorithmDetailUiState(
    val item: LibraryItem? = null,
    val notFound: Boolean = false,
    val player: PlayerState = PlayerState(),
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
)

/** Chi tiết một trường hợp: phát trên khối 3D, chọn cách xoay, đánh dấu đã thuộc. */
class AlgorithmDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeItem: ObserveLibraryItemUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    private val chooseAlg: ChooseAlgUseCase,
    private val setLearned: SetLearnedUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
) : ViewModel() {

    val id: String = checkNotNull(savedStateHandle[ARG_ID]) { "thiếu id trường hợp" }
    val player = PlayerController()

    private val item = MutableStateFlow<LibraryItem?>(null)
    private val notFound = MutableStateFlow(false)
    private val speed = MutableStateFlow(PlaybackSpeed.NORMAL)
    private var loadedAlg: String? = null

    val state: StateFlow<AlgorithmDetailUiState> = combine(item, notFound, player.state, speed) { i, nf, p, s ->
        AlgorithmDetailUiState(i, nf, p, s)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AlgorithmDetailUiState())

    init {
        viewModelScope.launch { observeSpeed().collect { speed.value = it } }
        viewModelScope.launch {
            observeItem(id).collect { i ->
                item.value = i
                notFound.value = i == null
                // Chỉ nạp lại khối khi cách xoay đổi, không phải mỗi lần đánh dấu đã thuộc.
                if (i != null && i.chosenAlg != loadedAlg) {
                    loadedAlg = i.chosenAlg
                    load(i)
                }
            }
        }
    }

    fun choose(alg: String) {
        viewModelScope.launch { chooseAlg(id, alg) }
    }

    fun toggleLearned(learned: Boolean) {
        viewModelScope.launch { setLearned(id, learned) }
    }

    fun setSpeed(value: PlaybackSpeed) {
        speed.value = value
        viewModelScope.launch { setSpeed.invoke(value) }
    }

    private fun load(i: LibraryItem) {
        val r = prepareAlgorithm(i.chosenAlg, i.algorithm.prefix)
        if (r is PrepareAlgorithmUseCase.Result.Ready) player.load(r.playback, i.algorithm.mask)
    }

    companion object {
        const val ARG_ID = "id"
    }
}
