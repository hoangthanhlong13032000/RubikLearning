package htlong.xiii.rubiklearning.presentation.feature.free

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.presentation.components.player.PlayerController
import htlong.xiii.rubiklearning.presentation.components.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tab Xoay tự do: xoay tay, xáo trộn, và nhập một công thức để phát từng bước. */
class FreeTurnViewModel(
    private val generateScramble: GenerateScrambleUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
) : ViewModel() {

    val player = PlayerController()

    private data class Local(
        val scramble: String? = null,
        val algInput: String = "",
        val algError: String? = null,
    )

    private val local = MutableStateFlow(Local())
    private val speed = MutableStateFlow(PlaybackSpeed.NORMAL)

    val state: StateFlow<FreeTurnUiState> = combine(player.state, local, speed) { p, l, s ->
        FreeTurnUiState(p, l.scramble, l.algInput, l.algError, s)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FreeTurnUiState())

    init {
        viewModelScope.launch { observeSpeed().collect { speed.value = it } }
    }

    fun turn(move: Move) = player.turn(move)

    fun scramble() {
        val moves = generateScramble()
        player.show(CubeState.SOLVED.apply(moves))
        local.update { it.copy(scramble = Alg.toString(moves)) }
    }

    fun resetCube() {
        player.show(CubeState.SOLVED)
        local.update { it.copy(scramble = null) }
    }

    fun onAlgInputChange(text: String) = local.update { it.copy(algInput = text, algError = null) }

    fun loadAlgorithm() {
        when (val r = prepareAlgorithm(local.value.algInput)) {
            is PrepareAlgorithmUseCase.Result.Invalid -> local.update { it.copy(algError = r.message) }
            is PrepareAlgorithmUseCase.Result.Ready -> {
                player.load(r.playback)
                local.update { it.copy(algError = null, scramble = null, algInput = Alg.toString(r.playback.moves)) }
            }
        }
    }

    fun closeAlgorithm() = player.close()

    fun setSpeed(value: PlaybackSpeed) {
        speed.value = value
        viewModelScope.launch { setSpeed.invoke(value) }
    }
}

data class FreeTurnUiState(
    val player: PlayerState = PlayerState(),
    val scramble: String? = null,
    val algInput: String = "",
    val algError: String? = null,
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
)
