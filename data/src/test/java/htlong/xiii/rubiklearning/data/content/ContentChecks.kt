package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Cubie
import htlong.xiii.rubiklearning.domain.cube.LastLayer
import htlong.xiii.rubiklearning.domain.library.AlgSet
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

    /**
     * Setup có tạo đúng tình huống mà [alg] giải không: từ khối đã giải (cầm theo [prefix]) làm [setup],
     * chỉnh U từ 0 tới 3 lượt rồi làm [alg], thì [done] phải đúng. Setup không được làm sẵn xong [done].
     */
    fun solvesAfterSetup(prefix: String, setup: String, alg: String, done: (CubeState) -> Boolean): Boolean {
        val s = CubeState.SOLVED.apply(prefix).apply(setup)
        if (done(s) || !yellowOnTop(s)) return false
        return (0 until 4).any { k -> done(s.apply(List(k) { "U" }.joinToString(" ")).apply(alg)) }
    }

    /** Điều kiện "đã xong bước này" theo loại công thức. */
    fun doneCheck(set: AlgSet?, groupId: String): ((CubeState) -> Boolean)? = when {
        set == AlgSet.OLL || groupId == "2oll-corner" -> { st -> LastLayer.isOriented(st) && LastLayer.isF2LSolved(st) }
        set == AlgSet.PLL || groupId.startsWith("2pll") -> { st -> LastLayer.isSolvedUpToAuf(st) }
        set == AlgSet.F2L -> { st -> LastLayer.isF2LSolved(st) }
        set == AlgSet.COLL -> ::collDone
        set == AlgSet.WV -> ::wvDone
        else -> null
    }

    // ---- COLL: từ tình huống đã có chữ thập vàng, định hướng và hoán vị xong 4 góc (cạnh có thể còn lệch) ----

    private val UP = Vec3(0, -1, 0)
    private val CORNERS = LastLayer.RING.filterIndexed { i, _ -> i % 2 == 0 }

    /** Các hướng ra ngoài của một vị trí góc tầng trên: lên trên và hai mặt bên. */
    private fun dirsOf(p: Vec3) = listOf(UP, Vec3(p.x, 0, 0), Vec3(0, 0, p.z))

    /** Màu tâm ở hướng [dir]. */
    private fun centerAt(s: CubeState, dir: Vec3) = s.stickerAt(dir, dir)

    /** 4 góc tầng trên đều đúng chỗ và đúng hướng so với các tâm. */
    private fun cornersSolved(s: CubeState) = CORNERS.all { p -> dirsOf(p).all { d -> s.stickerAt(p, d) == centerAt(s, d) } }

    fun collDone(s: CubeState): Boolean =
        LastLayer.isF2LSolved(s) && LastLayer.isOriented(s) && (0 until 4).any { k -> cornersSolved(s.apply(List(k) { "U" }.joinToString(" "))) }

    /** Tình huống COLL hợp lệ: 2 tầng dưới xong, đủ chữ thập vàng, góc chưa xong. */
    fun isCollCase(s: CubeState): Boolean {
        if (!LastLayer.isF2LSolved(s) || collDone(s)) return false
        val top = centerAt(s, UP)
        return LastLayer.RING.filterIndexed { i, _ -> i % 2 == 1 }.all { s.stickerAt(it, UP) == top }
    }

    /** Khoá nhận dạng COLL: màu các ô góc (ghi theo hướng có tâm cùng màu), bỏ qua lệch U trước và sau. */
    fun collKey(start: CubeState, caseMoves: List<htlong.xiii.rubiklearning.domain.cube.Move>): String = (0 until 4).flatMap { a ->
        val c = start.apply(List(a) { "U" }.joinToString(" ")).apply(caseMoves)
        (0 until 4).map { b -> c.apply(List(b) { "U" }.joinToString(" ")) }
    }.minOf { s ->
        val dirs = listOf(UP, Vec3(0, 1, 0), Vec3(1, 0, 0), Vec3(-1, 0, 0), Vec3(0, 0, 1), Vec3(0, 0, -1))
        val faceOfColor = dirs.associateBy { centerAt(s, it) }
        CORNERS.joinToString("|") { p -> dirsOf(p).joinToString("") { d -> dirs.indexOf(faceOfColor[s.stickerAt(p, d)]).toString() } }
    }

    // ---- WV: đưa cặp cuối vào khe trước-phải và định hướng luôn tầng trên ----

    fun wvDone(s: CubeState): Boolean = LastLayer.isF2LSolved(s) && LastLayer.isOriented(s)

    /** Tình huống WV hợp lệ: chỉ cặp khe trước-phải chưa vào khe, các cạnh vàng đã ngửa. */
    fun isWvCase(s: CubeState): Boolean {
        val off = displacedF2L(s)
        if (off.isEmpty() || !frontRightPair(s).containsAll(off)) return false
        val top = centerAt(s, UP)
        return LastLayer.RING.filterIndexed { i, _ -> i % 2 == 1 }.filter { p -> s.cubies.first { it.pos == p }.home !in frontRightPair(s) }
            .all { s.stickerAt(it, UP) == top }
    }

    /** Khoá nhận dạng WV: chỗ của cặp + hướng ô vàng trên tầng trên, bỏ qua lệch U trước khi làm công thức. */
    fun wvKey(case: CubeState): String = (0 until 4).minOf { k ->
        val t = normalized(case.apply(List(k) { "U" }.joinToString(" ")))
        val inv = t.frame().transpose()
        val pair = frontRightPair(t).sortedBy { it.toString() }
            .joinToString("|") { h -> t.cubies.first { it.home == h }.let { "${inv * it.pos}${inv * it.rot}" } }
        val top = centerAt(t, UP)
        pair + "#" + LastLayer.RING.joinToString("") { p ->
            (listOf(UP) + listOf(Vec3(1, 0, 0), Vec3(-1, 0, 0), Vec3(0, 0, 1), Vec3(0, 0, -1)))
                .indexOfFirst { d -> t.stickerAt(p, d) == top }.toString()
        }
    }
}
