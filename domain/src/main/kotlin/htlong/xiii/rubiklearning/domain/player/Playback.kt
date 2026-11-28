package htlong.xiii.rubiklearning.domain.player

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move

/**
 * Trạng thái phát một công thức: khối lúc bắt đầu, danh sách lượt và vị trí hiện tại.
 * Bất biến và thuần logic: tiến / lùi / tua đều trả về một Playback mới, không có hiệu ứng phụ.
 *
 * [index] là số lượt đã thực hiện (0..moves.size). Khối hiện tại = [start] + moves[0 until index].
 */
data class Playback(
    val start: CubeState,
    val moves: List<Move>,
    val index: Int = 0,
) {
    init {
        require(index in 0..moves.size) { "index $index ngoài khoảng 0..${moves.size}" }
    }

    val cube: CubeState get() = start.apply(moves.subList(0, index))

    val canForward: Boolean get() = index < moves.size
    val canBack: Boolean get() = index > 0
    val isFinished: Boolean get() = index == moves.size

    /** Lượt sẽ xoay khi tiến một bước, hoặc null nếu đã hết. */
    val nextMove: Move? get() = moves.getOrNull(index)

    /** Lượt sẽ xoay (đã đảo chiều) khi lùi một bước, hoặc null nếu đang ở đầu. */
    val undoMove: Move? get() = moves.getOrNull(index - 1)?.inverse()

    fun forward(): Playback = if (canForward) copy(index = index + 1) else this
    fun back(): Playback = if (canBack) copy(index = index - 1) else this
    fun seek(to: Int): Playback = copy(index = to.coerceIn(0, moves.size))
}
