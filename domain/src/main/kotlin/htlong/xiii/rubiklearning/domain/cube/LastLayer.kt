package htlong.xiii.rubiklearning.domain.cube

/**
 * Nhận dạng tầng trên cùng (tầng cuối, khi đã lật mặt cần giải lên trên).
 *
 * Mọi hàm ở đây nhìn theo **thế giới**: tầng trên là y = -1, so màu với tâm hiện có, nên không phụ thuộc
 * khối đang được cầm theo hướng nào hay mặt nào đang ở trên.
 */
object LastLayer {

    private val UP = Face.U.normal
    private val SIDES = listOf(Face.F, Face.R, Face.B, Face.L).map { it.normal }

    /** 8 vị trí quanh tâm của tầng trên, theo vòng: góc và cạnh xen kẽ. */
    val RING: List<Vec3> = listOf(
        Vec3(-1, -1, -1), Vec3(0, -1, -1), Vec3(1, -1, -1), Vec3(1, -1, 0),
        Vec3(1, -1, 1), Vec3(0, -1, 1), Vec3(-1, -1, 1), Vec3(-1, -1, 0),
    )

    private val U_MOVE = Move.of(MoveBase.U)

    /**
     * Hai tầng dưới (y = 0 và y = 1) đã giải: mọi viên ở đó nằm đúng chỗ và đúng hướng so với các tâm.
     * Hướng của chính các tâm thì bỏ qua: ô tâm một màu nên tâm bị xoay ngầm (vd. sau Ua, H perm) trông vẫn như đã giải.
     */
    fun isF2LSolved(state: CubeState): Boolean {
        val frame = state.frame()
        return state.cubies.filter { it.pos.y >= 0 }.all {
            it.pos == frame * it.home && (it.kind == Cubie.Kind.CENTER || it.rot == frame)
        }
    }

    /** Mọi ô của tầng trên đều cùng màu với tâm trên (đã xong OLL). */
    fun isOriented(state: CubeState): Boolean {
        val top = topColor(state)
        return RING.all { state.stickerAt(it, UP) == top }
    }

    /** Cả khối đã giải, có thể chỉ lệch một lượt U (chưa xoay khớp tầng trên). */
    fun isSolvedUpToAuf(state: CubeState): Boolean =
        (0 until 4).any { k -> state.apply(List(k) { U_MOVE }).isSolved() }

    /**
     * Khoá nhận dạng hình OLL: với mỗi vị trí trên vòng, ô màu-trên đang quay về hướng nào.
     * Lấy nhỏ nhất qua 4 lượt U, nên hai tình huống chỉ khác nhau một lượt U có cùng khoá.
     */
    fun orientationKey(state: CubeState): String = aufVariants(state).minOf { s ->
        val top = topColor(s)
        RING.joinToString("") { pos ->
            val dir = (listOf(UP) + SIDES).indexOfFirst { s.stickerAt(pos, it) == top }
            if (dir < 0) "-" else dir.toString()
        }
    }

    /**
     * Khoá nhận dạng hình PLL (giả định tầng trên đã định hướng): màu các ô bên hông của tầng trên,
     * ghi theo **mặt có tâm cùng màu** thay vì theo màu, rồi lấy nhỏ nhất qua lượt U trước và sau.
     * Nhờ vậy cùng một trường hợp nhìn từ mặt nào hay lệch U thế nào cũng cho cùng khoá.
     *
     * [setup] là khối trước khi dựng tình huống, [caseMoves] là chuỗi dựng tình huống (thường là nghịch đảo công thức).
     */
    fun permutationKey(setup: CubeState, caseMoves: List<Move>): String = (0 until 4).flatMap { a ->
        aufVariants(setup.apply(List(a) { U_MOVE }).apply(caseMoves))
    }.minOf { s ->
        val centerFace = SIDES.associateBy { n -> s.stickerAt(Vec3(n.x, 0, n.z), n) }
        RING.joinToString("") { pos ->
            SIDES.filter { n -> (n.x != 0 && n.x == pos.x) || (n.z != 0 && n.z == pos.z) }
                .joinToString("") { n -> SIDES.indexOf(centerFace[s.stickerAt(pos, n)]).toString() }
        } + "|"
    }

    private fun topColor(state: CubeState) = state.stickerAt(Vec3(0, -1, 0), UP)

    private fun aufVariants(state: CubeState): List<CubeState> =
        (0 until 4).map { k -> state.apply(List(k) { U_MOVE }) }
}
