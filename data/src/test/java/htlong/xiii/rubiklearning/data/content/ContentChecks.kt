package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Cubie
import htlong.xiii.rubiklearning.domain.cube.Vec3

/**
 * Các phép kiểm tra F2L dùng chung cho test nội dung và công cụ soạn dữ liệu.
 * Mọi thứ tính **tương đối với các tâm** (qua frame), nên công thức có xoay cả khối (y, d...) vẫn được nhận đúng.
 */
internal object ContentChecks {

    /** Viên thuộc 2 tầng dưới (chỗ đúng của nó, frame * home, nằm ở y >= 0) mà đang lệch khỏi chỗ. */
    fun displacedF2L(s: CubeState): Set<Vec3> {
        val frame = s.frame()
        return s.cubies
            .filter { (frame * it.home).y >= 0 && it.kind != Cubie.Kind.CENTER }
            .filter { it.pos != frame * it.home || it.rot != frame }
            .map { it.home }.toSet()
    }

    /** Hướng cầm khi bắt đầu F2L / tầng cuối: trắng ở dưới, xanh lá ở trước. */
    val START: CubeState = CubeState.SOLVED.apply("z2")

    /**
     * Góc và cạnh của khe trước-phải: luôn là **cùng hai viên** (trắng–xanh lá–đỏ và xanh lá–đỏ),
     * không phụ thuộc khối đang được cầm theo hướng nào.
     */
    @Suppress("UNUSED_PARAMETER")
    fun frontRightPair(s: CubeState): Set<Vec3> {
        val inv = START.frame().transpose()
        return setOf(inv * Vec3(1, 1, 1), inv * Vec3(1, 0, 1))
    }

    /** Xoay cả khối về hướng cầm chuẩn ([START]), giữ nguyên mọi thứ tương đối giữa các viên. */
    fun normalized(s: CubeState): CubeState = s.rotateWhole(START.frame() * s.frame().transpose())

    /** Mặt vàng vẫn ở trên (công thức chỉ xoay cả khối quanh trục dọc, nếu có). */
    fun yellowOnTop(s: CubeState): Boolean = s.frame() * Vec3(0, 1, 0) == Vec3(0, -1, 0)

    /** Khoá nhận dạng trường hợp F2L của khe trước-phải: chỗ và hướng của cặp, tương đối với tâm, bỏ qua lệch U. */
    fun f2lKey(s: CubeState): String {
        val pair = frontRightPair(s).sortedBy { it.toString() }
        return (0 until 4).minOf { k ->
            val t = s.apply(List(k) { "U" }.joinToString(" "))
            val inv = t.frame().transpose()
            pair.joinToString("|") { h -> t.cubies.first { it.home == h }.let { "${inv * it.pos}${inv * it.rot}" } }
        }
    }
}
