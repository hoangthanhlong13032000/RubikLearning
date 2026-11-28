package htlong.xiii.rubiklearning.domain.timer

import kotlinx.coroutines.flow.Flow

/** Phạt theo luật WCA: +2 giây, hoặc DNF (không hoàn thành). */
enum class Penalty { NONE, PLUS_TWO, DNF }

/** Một lần giải. [timeMs] là thời gian đo được, chưa cộng phạt. */
data class Solve(
    val id: Long,
    val timeMs: Long,
    val scramble: String,
    val at: Long,
    val penalty: Penalty = Penalty.NONE,
) {
    /** Thời gian tính điểm, hoặc null nếu DNF. */
    val resultMs: Long? get() = when (penalty) {
        Penalty.NONE -> timeMs
        Penalty.PLUS_TWO -> timeMs + 2_000
        Penalty.DNF -> null
    }
}

/**
 * Một kết quả thống kê: [ms] là thời gian, null nghĩa là DNF; còn cả object null nghĩa là chưa đủ lần giải.
 */
data class Result(val ms: Long?) {
    val isDnf: Boolean get() = ms == null
}

data class SolveStats(
    val count: Int,
    val best: Result?,
    val worst: Result?,
    val mean: Result?,
    val ao5: Result?,
    val ao12: Result?,
    val bestAo5: Result?,
    val bestAo12: Result?,
)

/** Thống kê theo cách tính chuẩn của WCA. Mọi danh sách đều theo thứ tự cũ → mới. */
object SolveStatsCalculator {

    fun stats(solves: List<Solve>): SolveStats {
        val results = solves.map { it.resultMs }
        return SolveStats(
            count = solves.size,
            best = results.filterNotNull().minOrNull()?.let { Result(it) } ?: if (results.isNotEmpty()) Result(null) else null,
            worst = if (results.isEmpty()) null else if (results.any { it == null }) Result(null) else Result(results.filterNotNull().max()),
            mean = results.filterNotNull().takeIf { it.isNotEmpty() }?.let { Result(it.average().toLong()) },
            ao5 = averageOf(results.takeLast(5), 5),
            ao12 = averageOf(results.takeLast(12), 12),
            bestAo5 = bestAverage(results, 5),
            bestAo12 = bestAverage(results, 12),
        )
    }

    /**
     * Trung bình "aoN" kiểu WCA: bỏ lần nhanh nhất và chậm nhất (DNF tính là chậm nhất), lấy trung bình phần còn lại.
     * Có từ 2 DNF trở lên thì cả trung bình là DNF. Trả null nếu chưa đủ N lần.
     */
    fun averageOf(results: List<Long?>, n: Int): Result? {
        if (results.size < n) return null
        val window = results.takeLast(n)
        if (window.count { it == null } >= 2) return Result(null)
        val sorted = window.sortedWith(compareBy(nullsLast()) { it })
        val middle = sorted.subList(1, n - 1).filterNotNull()
        return Result(middle.average().toLong())
    }

    private fun bestAverage(results: List<Long?>, n: Int): Result? {
        if (results.size < n) return null
        val all = (n..results.size).mapNotNull { end -> averageOf(results.subList(end - n, end), n) }
        return all.filter { !it.isDnf }.minByOrNull { it.ms!! } ?: Result(null)
    }
}

/** Định dạng thời gian kiểu đồng hồ rubik: 9.87, 1:02.35, DNF. */
fun formatTime(ms: Long?): String {
    if (ms == null) return "DNF"
    val totalCs = ms / 10
    val cs = totalCs % 100
    val s = (totalCs / 100) % 60
    val m = totalCs / 6000
    return if (m > 0) "%d:%02d.%02d".format(m, s, cs) else "%d.%02d".format(s, cs)
}

interface SolveRepository {
    /** Mọi lần giải, cũ → mới. */
    val solves: Flow<List<Solve>>
    suspend fun add(solve: Solve)
    suspend fun setPenalty(id: Long, penalty: Penalty)
    suspend fun delete(id: Long)
    suspend fun clear()
}

/** Nguồn thời gian, để test không phụ thuộc đồng hồ thật. */
fun interface Clock {
    /** Mốc thời gian đơn điệu tính bằng mili giây, dùng để đo khoảng. */
    fun nowMs(): Long
}
