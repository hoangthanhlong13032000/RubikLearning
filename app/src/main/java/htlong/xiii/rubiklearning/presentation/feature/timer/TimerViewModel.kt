package htlong.xiii.rubiklearning.presentation.feature.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.timer.Clock
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.SolveStats
import htlong.xiii.rubiklearning.domain.timer.SolveStatsCalculator
import htlong.xiii.rubiklearning.domain.usecase.AddSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.ClearSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.DeleteSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPenaltyUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TimerPhase { IDLE, RUNNING, STOPPED }

data class TimerUiState(
    val scramble: String = "",
    val phase: TimerPhase = TimerPhase.IDLE,
    /** Mốc bắt đầu (theo [Clock] đơn điệu) khi đang chạy. UI tự tính thời gian trôi để vẽ từng khung hình. */
    val startedAt: Long = 0,
    /** Lần giải vừa xong, để gắn phạt nhanh (null trong tích tắc trước khi lưu xong). */
    val last: Solve? = null,
    /** Thời gian đo được của lần vừa dừng, có ngay cả khi [last] chưa lưu xong. */
    val lastElapsedMs: Long = 0,
    /** Mới nhất trước. */
    val solves: List<Solve> = emptyList(),
    val stats: SolveStats = SolveStatsCalculator.stats(emptyList()),
)

/**
 * Bấm giờ: chạm để bắt đầu, chạm để dừng. Mỗi lần dừng lưu một lần giải kèm chuỗi xáo đã dùng, rồi đổi chuỗi xáo mới.
 * [clock] đo khoảng thời gian (đơn điệu); [wallClock] cho mốc thời gian thật để ghi lịch sử.
 */
class TimerViewModel(
    private val generateScramble: GenerateScrambleUseCase,
    observeSolves: ObserveSolvesUseCase,
    private val addSolve: AddSolveUseCase,
    private val setPenalty: SetPenaltyUseCase,
    private val deleteSolve: DeleteSolveUseCase,
    private val clearSolves: ClearSolvesUseCase,
    private val clock: Clock,
    private val wallClock: Clock,
) : ViewModel() {

    private data class Session(
        val scramble: String,
        val phase: TimerPhase = TimerPhase.IDLE,
        val startedAt: Long = 0,
        val lastId: Long? = null,
        val lastElapsedMs: Long = 0,
    )

    private val session = MutableStateFlow(Session(newScramble()))

    val state: StateFlow<TimerUiState> = combine(session, observeSolves()) { s, data ->
        TimerUiState(
            scramble = s.scramble,
            phase = s.phase,
            startedAt = s.startedAt,
            last = data.solves.lastOrNull { it.id == s.lastId },
            lastElapsedMs = s.lastElapsedMs,
            solves = data.solves.asReversed(),
            stats = data.stats,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TimerUiState(scramble = session.value.scramble))

    fun elapsedMs(): Long = clock.nowMs() - session.value.startedAt

    /** Chạm vào đồng hồ. */
    fun toggle() {
        val s = session.value
        if (s.phase == TimerPhase.RUNNING) {
            val solve = Solve(id = wallClock.nowMs(), timeMs = clock.nowMs() - s.startedAt, scramble = s.scramble, at = wallClock.nowMs())
            session.update { it.copy(phase = TimerPhase.STOPPED, scramble = newScramble(), lastId = solve.id, lastElapsedMs = solve.timeMs) }
            viewModelScope.launch { addSolve(solve) }
        } else {
            session.update { it.copy(phase = TimerPhase.RUNNING, startedAt = clock.nowMs(), lastId = null) }
        }
    }

    fun newScrambleNow() {
        if (session.value.phase == TimerPhase.RUNNING) return
        session.update { it.copy(scramble = newScramble()) }
    }

    fun setPenalty(id: Long, penalty: Penalty) {
        viewModelScope.launch { setPenalty.invoke(id, penalty) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteSolve(id) }
    }

    fun clearAll() {
        session.update { it.copy(lastId = null) }
        viewModelScope.launch { clearSolves() }
    }

    private fun newScramble() = Alg.toString(generateScramble())
}
