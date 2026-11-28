package htlong.xiii.rubiklearning.presentation.feature.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.timer.Clock
import htlong.xiii.rubiklearning.domain.timer.CompetitionTimer
import htlong.xiii.rubiklearning.domain.timer.CompetitionTimer.Phase
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.SolveStats
import htlong.xiii.rubiklearning.domain.timer.SolveStatsCalculator
import htlong.xiii.rubiklearning.domain.usecase.AddSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.ClearSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.DeleteSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveInspectionUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetInspectionUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPenaltyUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerUiState(
    val scramble: String = "",
    val phase: Phase = Phase.IDLE,
    /** Đang trong 15 giây quan sát (kể cả khi đang giữ tay chờ bắt đầu). */
    val inspecting: Boolean = false,
    val inspectionEnabled: Boolean = false,
    /** Lần giải vừa xong, để gắn phạt nhanh (null trong tích tắc trước khi lưu xong). */
    val last: Solve? = null,
    /** Kết quả của lần vừa dừng, có ngay cả khi [last] chưa lưu xong. */
    val lastResult: CompetitionTimer.Finished? = null,
    /** Mới nhất trước. */
    val solves: List<Solve> = emptyList(),
    val stats: SolveStats = SolveStatsCalculator.stats(emptyList()),
) {
    /** Đang bận (đếm, giữ tay, chạy): khoá các nút khác và giữ màn hình sáng. */
    val busy: Boolean get() = phase != Phase.IDLE && phase != Phase.STOPPED
}

/**
 * Bấm giờ kiểu thi đấu: giữ tay tới khi sẵn sàng rồi thả để bắt đầu, chạm để dừng, tuỳ chọn 15 giây quan sát.
 * Luật nằm trong [CompetitionTimer] (domain); ViewModel chỉ chuyển sự kiện chạm vào đó và lưu kết quả.
 * [clock] đo khoảng thời gian (đơn điệu); [wallClock] cho mốc thời gian thật để ghi lịch sử.
 */
class TimerViewModel(
    private val generateScramble: GenerateScrambleUseCase,
    observeSolves: ObserveSolvesUseCase,
    private val addSolve: AddSolveUseCase,
    private val setPenalty: SetPenaltyUseCase,
    private val deleteSolve: DeleteSolveUseCase,
    private val clearSolves: ClearSolvesUseCase,
    observeInspection: ObserveInspectionUseCase,
    private val setInspection: SetInspectionUseCase,
    private val clock: Clock,
    private val wallClock: Clock,
) : ViewModel() {

    private val timer = CompetitionTimer(clock)

    private data class Session(
        val scramble: String,
        val phase: Phase = Phase.IDLE,
        val inspecting: Boolean = false,
        val inspectionEnabled: Boolean = false,
        val lastId: Long? = null,
        val lastResult: CompetitionTimer.Finished? = null,
    )

    private val session = MutableStateFlow(Session(newScramble()))

    val state: StateFlow<TimerUiState> = combine(session, observeSolves()) { s, data ->
        TimerUiState(
            scramble = s.scramble,
            phase = s.phase,
            inspecting = s.inspecting,
            inspectionEnabled = s.inspectionEnabled,
            last = data.solves.lastOrNull { it.id == s.lastId },
            lastResult = s.lastResult,
            solves = data.solves.asReversed(),
            stats = data.stats,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TimerUiState(scramble = session.value.scramble))

    init {
        viewModelScope.launch {
            observeInspection().collect { on ->
                timer.inspectionEnabled = on
                sync()
                session.update { it.copy(inspectionEnabled = on) }
            }
        }
    }

    // ---- Sự kiện chạm, do UI gọi ----

    fun pressDown() {
        timer.pressDown()?.let(::record)
        sync()
    }

    fun pressUp() {
        timer.pressUp()
        sync()
    }

    /** Gọi mỗi khung hình khi đang bận, để chuyển sang "sẵn sàng" đúng lúc. */
    fun onFrame() {
        timer.tick()
        if (timer.phase != session.value.phase) sync()
    }

    /** Cho trình đọc màn hình: một lần chạm là bắt đầu ngay (bỏ qua giữ tay) hoặc dừng. */
    fun toggleAccessible() {
        if (timer.phase == Phase.RUNNING) {
            pressDown(); pressUp()
        } else {
            timer.startNow()
            sync()
        }
    }

    fun elapsedMs(): Long = timer.elapsedMs()

    fun inspectionElapsedMs(): Long? = timer.inspectionElapsedMs()

    // ---- Các thao tác khác ----

    fun setInspectionEnabled(enabled: Boolean) {
        if (state.value.busy) return
        timer.inspectionEnabled = enabled
        session.update { it.copy(inspectionEnabled = enabled) }
        viewModelScope.launch { setInspection(enabled) }
    }

    fun newScrambleNow() {
        if (state.value.busy) return
        session.update { it.copy(scramble = newScramble()) }
    }

    fun setPenalty(id: Long, penalty: Penalty) {
        viewModelScope.launch { setPenalty.invoke(id, penalty) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteSolve(id) }
    }

    fun clearAll() {
        session.update { it.copy(lastId = null, lastResult = null) }
        viewModelScope.launch { clearSolves() }
    }

    // ---- Nội bộ ----

    private fun record(result: CompetitionTimer.Finished) {
        val solve = Solve(
            id = wallClock.nowMs(), timeMs = result.timeMs, scramble = session.value.scramble,
            at = wallClock.nowMs(), penalty = result.penalty,
        )
        session.update { it.copy(scramble = newScramble(), lastId = solve.id, lastResult = result) }
        viewModelScope.launch { addSolve(solve) }
    }

    private fun sync() = session.update { it.copy(phase = timer.phase, inspecting = timer.isInspecting) }

    private fun newScramble() = Alg.toString(generateScramble())
}
