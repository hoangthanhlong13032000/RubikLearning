package htlong.xiii.rubiklearning.domain.practice

import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

/**
 * Ôn tập kiểu hộp Leitner: mỗi công thức nằm trong một hộp 0..[MAX_BOX].
 * "Đã nhớ" thì lên một hộp, "chưa nhớ" thì về hộp 0. Hộp càng thấp càng được hỏi thường xuyên.
 */
object Leitner {
    const val MAX_BOX = 4

    /** Trọng số chọn thẻ theo hộp: thẻ ở hộp 0 hay được hỏi gấp 8 lần thẻ ở hộp 4. */
    val WEIGHTS = listOf(8, 5, 3, 2, 1)

    /** Từ hộp này trở lên được coi là "đã vững". */
    const val SOLID_FROM = 3

    fun grade(box: Int?, knew: Boolean): Int = if (knew) minOf(MAX_BOX, (box ?: 0) + 1) else 0

    /**
     * Chọn thẻ tiếp theo theo trọng số. Thẻ chưa từng ôn được tính như hộp 0.
     * Tránh hỏi lại đúng thẻ vừa hỏi khi còn thẻ khác.
     */
    fun <T> pick(pool: List<T>, boxOf: (T) -> Int?, previous: T? = null, random: Random = Random.Default): T? {
        val candidates = if (pool.size > 1) pool.filter { it != previous } else pool
        if (candidates.isEmpty()) return null
        val weights = candidates.map { WEIGHTS[(boxOf(it) ?: 0).coerceIn(0, MAX_BOX)] }
        var r = random.nextInt(weights.sum())
        for ((i, w) in weights.withIndex()) {
            r -= w
            if (r < 0) return candidates[i]
        }
        return candidates.last()
    }

    data class Stats(val new: Int, val learning: Int, val solid: Int)

    fun <T> stats(pool: List<T>, boxOf: (T) -> Int?): Stats {
        val boxes = pool.map(boxOf)
        return Stats(
            new = boxes.count { it == null },
            learning = boxes.count { it != null && it < SOLID_FROM },
            solid = boxes.count { it != null && it >= SOLID_FROM },
        )
    }
}

/** Lưu hộp Leitner của từng công thức. */
interface PracticeRepository {
    /** id trường hợp → hộp. Trường hợp chưa từng ôn không có trong map. */
    val boxes: Flow<Map<String, Int>>
    suspend fun setBox(algorithmId: String, box: Int)
}
