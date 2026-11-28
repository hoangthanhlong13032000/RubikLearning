package htlong.xiii.rubiklearning.presentation.feature.free

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.player.Playback
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Một lượt đang chờ quay, kèm việc nó làm với trình phát (nếu có). */
private data class QueuedTurn(val move: Move, val effect: Effect) {
    enum class Effect { NONE, FORWARD, BACK }
}

/**
 * Tab Xoay tự do: xoay tay từng lượt, xáo trộn, và nhập một công thức để phát từng bước.
 *
 * Các lượt được xếp hàng: UI quay lượt [FreeTurnUiState.turn] rồi gọi [onTurnFinished],
 * lúc đó lượt mới được ghi vào khối và lượt kế tiếp (nếu có) bắt đầu. Nhờ vậy bấm nhanh nhiều nút không bị mất lượt.
 */
class FreeTurnViewModel(
    private val generateScramble: GenerateScrambleUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(FreeTurnUiState())
    val state: StateFlow<FreeTurnUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<QueuedTurn>()
    private var current: QueuedTurn? = null
    private var nextTurnId = 0L

    init {
        viewModelScope.launch {
            observeSpeed().collect { speed -> _state.update { it.copy(speed = speed) } }
        }
    }

    // ---- Xoay tay ----

    fun turn(move: Move) {
        // Xoay tay làm khối lệch khỏi công thức đang phát, nên bỏ trình phát.
        if (_state.value.playback != null) _state.update { it.copy(playback = null, isPlaying = false) }
        queue.removeAll { it.effect != QueuedTurn.Effect.NONE }
        enqueue(QueuedTurn(move, QueuedTurn.Effect.NONE))
    }

    fun scramble() {
        val moves = generateScramble()
        jumpTo(CubeState.SOLVED.apply(moves))
        _state.update { it.copy(playback = null, isPlaying = false, scramble = Alg.toString(moves)) }
    }

    fun resetCube() {
        jumpTo(CubeState.SOLVED)
        _state.update { it.copy(playback = null, isPlaying = false, scramble = null) }
    }

    // ---- Công thức ----

    fun onAlgInputChange(text: String) = _state.update { it.copy(algInput = text, algError = null) }

    fun loadAlgorithm() {
        when (val r = prepareAlgorithm(_state.value.algInput)) {
            is PrepareAlgorithmUseCase.Result.Invalid -> _state.update { it.copy(algError = r.message) }
            is PrepareAlgorithmUseCase.Result.Ready -> {
                jumpTo(r.playback.start)
                _state.update {
                    it.copy(playback = r.playback, isPlaying = false, algError = null, scramble = null,
                        algInput = Alg.toString(r.playback.moves))
                }
            }
        }
    }

    fun closeAlgorithm() = _state.update { it.copy(playback = null, isPlaying = false) }

    fun stepForward() {
        _state.update { it.copy(isPlaying = false) }
        scheduleForward()
    }

    fun stepBack() {
        _state.update { it.copy(isPlaying = false) }
        if (current != null || queue.isNotEmpty()) return // đợi lượt đang quay xong để không lệch vị trí
        val pb = _state.value.playback ?: return
        pb.undoMove?.let { enqueue(QueuedTurn(it, QueuedTurn.Effect.BACK)) }
    }

    fun togglePlay() {
        val pb = _state.value.playback ?: return
        if (_state.value.isPlaying) {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        if (pb.isFinished) {
            // Phát lại từ đầu.
            jumpTo(pb.start)
            _state.update { it.copy(playback = pb.seek(0)) }
        }
        _state.update { it.copy(isPlaying = true) }
        scheduleForward()
    }

    /** Về đầu công thức (không animation). */
    fun restart() {
        val pb = _state.value.playback ?: return
        jumpTo(pb.start)
        _state.update { it.copy(playback = pb.seek(0), isPlaying = false) }
    }

    fun setSpeed(speed: PlaybackSpeed) {
        _state.update { it.copy(speed = speed) }
        viewModelScope.launch { setSpeed.invoke(speed) }
    }

    // ---- Vòng đời animation, do UI gọi ----

    fun onTurnFinished(turnId: Long) {
        val done = current ?: return
        if (turnId != _state.value.turnId) return // lời báo trễ của một lượt đã bị huỷ
        current = null
        _state.update { s ->
            val pb = s.playback?.let {
                when (done.effect) {
                    QueuedTurn.Effect.FORWARD -> it.forward()
                    QueuedTurn.Effect.BACK -> it.back()
                    QueuedTurn.Effect.NONE -> it
                }
            }
            s.copy(cube = s.cube.apply(done.move), turn = null, playback = pb,
                isPlaying = s.isPlaying && pb?.canForward == true)
        }
        if (queue.isEmpty() && _state.value.isPlaying) scheduleForward() else startNext()
    }

    // ---- Nội bộ ----

    private fun scheduleForward() {
        if (current != null || queue.isNotEmpty()) return
        val move = _state.value.playback?.nextMove ?: run {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        enqueue(QueuedTurn(move, QueuedTurn.Effect.FORWARD))
    }

    private fun enqueue(t: QueuedTurn) {
        queue.addLast(t)
        if (current == null) startNext()
    }

    private fun startNext() {
        val next = queue.removeFirstOrNull() ?: return
        current = next
        nextTurnId++
        _state.update { it.copy(turn = next.move, turnId = nextTurnId) }
    }

    /** Đặt khối về một trạng thái ngay lập tức, huỷ mọi lượt đang chờ hoặc đang quay. */
    private fun jumpTo(cube: CubeState) {
        queue.clear()
        current = null
        nextTurnId++
        _state.update { it.copy(cube = cube, turn = null, turnId = nextTurnId) }
    }
}

data class FreeTurnUiState(
    /** Khối đã ghi nhận, chưa tính lượt đang quay dở. */
    val cube: CubeState = CubeState.SOLVED,
    /** Lượt UI đang quay, hoặc null. */
    val turn: Move? = null,
    /** Định danh của lượt đang quay, để UI khởi động lại animation và báo đúng lượt khi xong. */
    val turnId: Long = 0,
    val scramble: String? = null,
    val algInput: String = "",
    val algError: String? = null,
    val playback: Playback? = null,
    val isPlaying: Boolean = false,
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
) {
    val isSolved: Boolean get() = turn == null && cube.isSolved()
}
