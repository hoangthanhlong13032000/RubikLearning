package htlong.xiii.rubiklearning.presentation.components.player

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.player.Playback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Trạng thái khối đang hiển thị và trình phát, dùng chung cho mọi màn có khối 3D. */
data class PlayerState(
    /** Khối đã ghi nhận, chưa tính lượt đang quay dở. */
    val cube: CubeState = CubeState.SOLVED,
    /** Lượt UI đang quay, hoặc null. */
    val turn: Move? = null,
    /** Định danh của lượt đang quay, để UI khởi động lại animation và báo đúng lượt khi xong. */
    val turnId: Long = 0,
    val playback: Playback? = null,
    val isPlaying: Boolean = false,
    val mask: StickerMask = StickerMask.ALL,
) {
    val isSolved: Boolean get() = turn == null && cube.isSolved()
}

/**
 * Điều khiển khối 3D: xếp hàng các lượt xoay và phát công thức từng bước.
 *
 * Không phụ thuộc Android hay coroutine; ViewModel sở hữu một PlayerController và chuyển sự kiện UI vào đây.
 * UI quay lượt [PlayerState.turn] rồi gọi [onTurnFinished]; lúc đó lượt được ghi vào khối và lượt kế tiếp bắt đầu,
 * nên bấm nhanh nhiều nút không bị mất lượt.
 */
class PlayerController {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private enum class Effect { NONE, FORWARD, BACK }
    private data class QueuedTurn(val move: Move, val effect: Effect)

    private val queue = ArrayDeque<QueuedTurn>()
    private var current: QueuedTurn? = null
    private var nextTurnId = 0L

    /** Xoay tay một lượt. Nếu đang phát công thức thì bỏ trình phát vì khối đã lệch khỏi công thức. */
    fun turn(move: Move) {
        if (_state.value.playback != null) _state.update { it.copy(playback = null, isPlaying = false) }
        queue.removeAll { it.effect != Effect.NONE }
        enqueue(QueuedTurn(move, Effect.NONE))
    }

    /** Đặt khối ngay lập tức (không animation), bỏ trình phát. */
    fun show(cube: CubeState, mask: StickerMask = StickerMask.ALL) {
        jumpTo(cube)
        _state.update { it.copy(playback = null, isPlaying = false, mask = mask) }
    }

    /** Nạp một công thức để phát, khối nhảy về đầu công thức. */
    fun load(playback: Playback, mask: StickerMask = StickerMask.ALL) {
        jumpTo(playback.start)
        _state.update { it.copy(playback = playback, isPlaying = false, mask = mask) }
    }

    fun close() = _state.update { it.copy(playback = null, isPlaying = false) }

    fun stepForward() {
        _state.update { it.copy(isPlaying = false) }
        scheduleForward()
    }

    fun stepBack() {
        _state.update { it.copy(isPlaying = false) }
        if (current != null || queue.isNotEmpty()) return // đợi lượt đang quay xong để không lệch vị trí
        _state.value.playback?.undoMove?.let { enqueue(QueuedTurn(it, Effect.BACK)) }
    }

    fun togglePlay() {
        val pb = _state.value.playback ?: return
        if (_state.value.isPlaying) {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        if (pb.isFinished) {
            jumpTo(pb.start)
            _state.update { it.copy(playback = pb.seek(0)) }
        }
        _state.update { it.copy(isPlaying = true) }
        scheduleForward()
    }

    /** Nhảy tới sau lượt thứ [index] (không animation), vd. khi chọn một đoạn trong lời giải. */
    fun seek(index: Int) {
        val pb = _state.value.playback?.seek(index) ?: return
        jumpTo(pb.cube)
        _state.update { it.copy(playback = pb, isPlaying = false) }
    }

    /** Về đầu công thức (không animation). */
    fun restart() {
        val pb = _state.value.playback ?: return
        jumpTo(pb.start)
        _state.update { it.copy(playback = pb.seek(0), isPlaying = false) }
    }

    /** UI báo đã quay xong lượt [turnId]. Lời báo của lượt đã bị huỷ thì bỏ qua. */
    fun onTurnFinished(turnId: Long) {
        val done = current ?: return
        if (turnId != _state.value.turnId) return
        current = null
        _state.update { s ->
            val pb = s.playback?.let {
                when (done.effect) {
                    Effect.FORWARD -> it.forward()
                    Effect.BACK -> it.back()
                    Effect.NONE -> it
                }
            }
            s.copy(cube = s.cube.apply(done.move), turn = null, playback = pb,
                isPlaying = s.isPlaying && pb?.canForward == true)
        }
        if (queue.isEmpty() && _state.value.isPlaying) scheduleForward() else startNext()
    }

    private fun scheduleForward() {
        if (current != null || queue.isNotEmpty()) return
        val move = _state.value.playback?.nextMove ?: run {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        enqueue(QueuedTurn(move, Effect.FORWARD))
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

    private fun jumpTo(cube: CubeState) {
        queue.clear()
        current = null
        nextTurnId++
        _state.update { it.copy(cube = cube, turn = null, turnId = nextTurnId) }
    }
}
