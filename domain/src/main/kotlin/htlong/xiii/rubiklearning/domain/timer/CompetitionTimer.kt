package htlong.xiii.rubiklearning.domain.timer

import kotlinx.coroutines.flow.Flow

/**
 * Đồng hồ kiểu thi đấu (theo cách các đồng hồ Stackmat / luật WCA vận hành), thuần logic để test bằng đồng hồ giả:
 *
 *  - Giữ tay trên đồng hồ ít nhất [HOLD_MS] cho tới khi "sẵn sàng", thả ra thì bắt đầu. Thả sớm thì huỷ.
 *  - Đang chạy: chạm xuống là dừng ngay (không đợi nhấc tay), cho chính xác.
 *  - Nếu bật quan sát: chạm lần đầu để bắt đầu 15 giây quan sát, rồi giữ – thả để giải.
 *    Bắt đầu giải sau 15 giây bị +2, sau 17 giây là DNF.
 */
class CompetitionTimer(private val clock: Clock) {

    enum class Phase { IDLE, INSPECTING, HOLDING, READY, RUNNING, STOPPED }

    /** Kết quả khi đồng hồ dừng: thời gian đo được và phạt do quan sát quá giờ. */
    data class Finished(val timeMs: Long, val penalty: Penalty)

    var inspectionEnabled: Boolean = false
        set(value) {
            field = value
            // Tắt quan sát giữa chừng thì quay về trạng thái chờ, tránh kẹt ở đếm ngược.
            if (!value && (phase == Phase.INSPECTING || returnTo == Phase.INSPECTING)) reset()
        }

    var phase: Phase = Phase.IDLE
        private set

    private var inspectionStartedAt: Long? = null
    private var holdStartedAt = 0L
    private var runStartedAt = 0L
    private var returnTo = Phase.IDLE
    private var startInspectionOnRelease = false
    private var penalty = Penalty.NONE

    /** Đang trong (hoặc vừa qua) 15 giây quan sát, chưa bắt đầu giải. */
    val isInspecting: Boolean get() = inspectionStartedAt != null && phase != Phase.RUNNING

    /** Thời gian quan sát đã trôi qua (ms), hoặc null nếu không quan sát. */
    fun inspectionElapsedMs(): Long? = inspectionStartedAt?.let { clock.nowMs() - it }

    /** Thời gian giải đang chạy (ms). */
    fun elapsedMs(): Long = if (phase == Phase.RUNNING) clock.nowMs() - runStartedAt else 0

    /** Ngón tay chạm xuống. Trả về kết quả nếu lần chạm này dừng đồng hồ. */
    fun pressDown(): Finished? {
        val now = clock.nowMs()
        when (phase) {
            Phase.IDLE, Phase.STOPPED -> if (inspectionEnabled) {
                startInspectionOnRelease = true
            } else {
                // Thả sớm thì quay về đúng trạng thái cũ: vừa giải xong thì vẫn giữ kết quả trên màn hình.
                hold(now, returnTo = phase)
            }
            Phase.INSPECTING -> hold(now, returnTo = Phase.INSPECTING)
            Phase.RUNNING -> {
                phase = Phase.STOPPED
                val result = Finished(now - runStartedAt, penalty)
                inspectionStartedAt = null
                return result
            }
            Phase.HOLDING, Phase.READY -> Unit
        }
        return null
    }

    /** Ngón tay nhấc lên. */
    fun pressUp() {
        val now = clock.nowMs()
        if (startInspectionOnRelease) {
            startInspectionOnRelease = false
            inspectionStartedAt = now
            phase = Phase.INSPECTING
            return
        }
        tick()
        when (phase) {
            Phase.READY -> {
                penalty = inspectionPenalty(now)
                runStartedAt = now
                phase = Phase.RUNNING
            }
            Phase.HOLDING -> phase = returnTo // thả sớm: chưa đủ lâu thì huỷ
            else -> Unit
        }
    }

    /** Gọi đều đặn (mỗi khung hình) để chuyển từ "đang giữ" sang "sẵn sàng" đúng lúc. */
    fun tick() {
        if (phase == Phase.HOLDING && clock.nowMs() - holdStartedAt >= HOLD_MS) phase = Phase.READY
    }

    /**
     * Bắt đầu ngay, bỏ qua bước giữ tay (dùng cho trình đọc màn hình, nơi không giữ – thả được).
     * Vẫn tính phạt quan sát nếu đang quan sát.
     */
    fun startNow() {
        if (phase == Phase.RUNNING) return
        val now = clock.nowMs()
        startInspectionOnRelease = false
        penalty = inspectionPenalty(now)
        runStartedAt = now
        phase = Phase.RUNNING
    }

    fun reset() {
        phase = Phase.IDLE
        inspectionStartedAt = null
        startInspectionOnRelease = false
        returnTo = Phase.IDLE
        penalty = Penalty.NONE
    }

    private fun hold(now: Long, returnTo: Phase) {
        this.returnTo = returnTo
        holdStartedAt = now
        phase = Phase.HOLDING
    }

    private fun inspectionPenalty(now: Long): Penalty {
        val start = inspectionStartedAt ?: return Penalty.NONE
        val used = now - start
        return when {
            used > INSPECTION_MS + 2_000 -> Penalty.DNF
            used > INSPECTION_MS -> Penalty.PLUS_TWO
            else -> Penalty.NONE
        }
    }

    companion object {
        /** Thời gian phải giữ tay trước khi được bắt đầu (giống đồng hồ thi đấu). */
        const val HOLD_MS = 550L
        const val INSPECTION_MS = 15_000L
    }
}

/** Cài đặt riêng của đồng hồ. */
interface TimerPreferences {
    val inspectionEnabled: Flow<Boolean>
    suspend fun setInspectionEnabled(enabled: Boolean)
}
