package htlong.xiii.rubiklearning.domain.solver

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.Axis
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Cubie
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.LastLayer
import htlong.xiii.rubiklearning.domain.cube.Mat3
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import htlong.xiii.rubiklearning.domain.cube.Vec3
import htlong.xiii.rubiklearning.domain.cube.conjugate

/** Một công thức có tên trong thư viện, để lời giải gọi đúng tên khi dùng nó. */
data class NamedAlg(val name: String, val alg: String)

/** Một đoạn của lời giải. */
data class SolutionStep(val title: String, val moves: List<Move>, val detail: String? = null)

data class Solution(val steps: List<SolutionStep>) {
    val moves: List<Move> get() = steps.flatMap { it.moves }
    /** Số lượt, không tính xoay cả khối. */
    val length: Int get() = moves.count { !it.base.isRotation }
}

/**
 * Giải khối theo CFOP như người giải: lật trắng xuống dưới, chữ thập trắng, 4 cặp F2L, OLL, PLL.
 *
 * Chữ thập và từng cặp F2L tìm bằng [MeetInTheMiddle] (lời giải ngắn, nhưng do máy tìm).
 * OLL và PLL dùng đúng công thức trong thư viện ([oll], [pll]) nên mỗi đoạn có tên để tra lại và học.
 */
class CfopSolver(private val oll: List<NamedAlg>, private val pll: List<NamedAlg>) {

    private val ollMoves = oll.map { it to Alg.parse(it.alg) }
    private val pllMoves = pll.map { it to Alg.parse(it.alg) }

    class UnsolvableException(message: String) : Exception(message)

    fun solve(input: CubeState): Solution {
        val steps = mutableListOf<SolutionStep>()
        var s = input

        // 1. Cầm khối cho trắng ở dưới (giữ nguyên mặt trước nếu được).
        val orient = ORIENTATIONS.first { alg -> whiteCenterAt(s.apply(alg)) == Vec3(0, 1, 0) }
        if (orient.isNotEmpty()) {
            steps += SolutionStep("Lật khối", Alg.parse(orient), "Lật cho mặt trắng xuống dưới. Từ đây giữ nguyên hướng cầm.")
            s = s.apply(orient)
        }

        // 2. Chữ thập trắng.
        val crossHomes = crossEdges(s)
        val cross = crossSearch.solve(PieceCode.read(s, crossHomes), goalCodes(s, crossHomes))
            ?: throw UnsolvableException("Không tìm được chữ thập")
        if (cross.isNotEmpty()) {
            steps += SolutionStep("Chữ thập trắng", cross, "Đưa 4 cạnh trắng xuống mặt dưới, màu hông khớp với tâm.")
            s = s.apply(cross)
        }

        // 3. Bốn cặp F2L: mỗi vòng chọn khe giải được ngắn nhất.
        var pairNo = 1
        while (true) {
            val unsolved = SLOT_CORNERS.indices.filter { !isSlotSolved(s, it) }
            if (unsolved.isEmpty()) break
            val best = unsolved.mapNotNull { slot -> solvePair(s, slot)?.let { slot to it } }.minByOrNull { it.second.size }
                ?: throw UnsolvableException("Không tìm được cặp F2L")
            val (slot, moves) = best
            steps += SolutionStep("Cặp F2L $pairNo · khe ${SLOT_NAMES[slot]}", moves, "Ghép góc trắng với cạnh cùng màu rồi đưa vào khe.")
            s = s.apply(moves)
            pairNo++
        }

        // 4. OLL: định hướng tầng trên bằng một công thức trong thư viện.
        if (!LastLayer.isOriented(s)) {
            val (auf, alg) = findLastLayer(s, ollMoves) { LastLayer.isOriented(it) && LastLayer.isF2LSolved(it) }
                ?: throw UnsolvableException("Không nhận ra trường hợp OLL")
            steps += SolutionStep("OLL · ${alg.first.name}", auf + alg.second, aufNote(auf))
            s = s.apply(auf + alg.second)
        }

        // 5. PLL: hoán vị tầng trên, rồi xoay U cho khớp.
        if (!LastLayer.isSolvedUpToAuf(s)) {
            val (auf, alg) = findLastLayer(s, pllMoves) { LastLayer.isSolvedUpToAuf(it) }
                ?: throw UnsolvableException("Không nhận ra trường hợp PLL")
            steps += SolutionStep("PLL · ${alg.first.name}", auf + alg.second, aufNote(auf))
            s = s.apply(auf + alg.second)
        }
        val finalAuf = AUFS.first { s.apply(it).isSolved() }
        if (finalAuf.isNotEmpty()) {
            steps += SolutionStep("Xoay tầng trên cho khớp", finalAuf)
            s = s.apply(finalAuf)
        }
        check(s.isSolved()) { "lời giải không về được khối đã giải" }
        return Solution(steps)
    }

    // ---- F2L ----

    /** Giải một khe: nếu viên của khe đang kẹt ở khe khác thì đẩy ra trước, rồi tìm kiếm trong <U, R, F> của khe đó. */
    private fun solvePair(state: CubeState, slot: Int): List<Move>? =
        solvePairOnce(state, slot)
            // Hiếm khi cần: viên nằm sai hướng trong chính khe đó mà quá sâu để tìm thấy; đẩy ra rồi tìm lại.
            ?: EXTRACT.map { it.conjugate(SLOT_ROT[slot]) }.let { out -> solvePairOnce(state.apply(out), slot)?.let { Alg.simplify(out + it) } }

    private fun solvePairOnce(state: CubeState, slot: Int): List<Move>? {
        var s = state
        val prefix = mutableListOf<Move>()
        val (cornerHome, edgeHome) = slotPieces(s, slot)
        for (home in listOf(cornerHome, edgeHome)) {
            val pos = s.cubies.first { it.home == home }.pos
            val stuckIn = SLOT_CORNERS.indices.firstOrNull { j -> j != slot && pos.y >= 0 && pos.x == SLOT_CORNERS[j].x && pos.z == SLOT_CORNERS[j].z }
            if (stuckIn != null) {
                val out = EXTRACT.map { it.conjugate(SLOT_ROT[stuckIn]) }
                prefix += out
                s = s.apply(out)
            }
        }
        val keep = crossEdges(s) + SLOT_CORNERS.indices.filter { it != slot && isSlotSolved(s, it) }.flatMap { slotPieces(s, it).toList() }
        val homes = keep + listOf(cornerHome, edgeHome)
        val found = pairSearch[slot].solve(PieceCode.read(s, homes), goalCodes(s, homes)) ?: return null
        return Alg.simplify(prefix + found)
    }

    private fun isSlotSolved(s: CubeState, slot: Int): Boolean {
        val frame = s.frame()
        return slotPieces(s, slot).toList().all { h -> s.cubies.first { it.home == h }.let { it.pos == frame * h && it.rot == frame } }
    }

    /** Góc và cạnh thuộc khe [slot] (theo vị trí trong thế giới), tính ngược về vị trí gốc qua hướng cầm hiện tại. */
    private fun slotPieces(s: CubeState, slot: Int): Pair<Vec3, Vec3> {
        val inv = s.frame().transpose()
        val c = SLOT_CORNERS[slot]
        return inv * c to inv * Vec3(c.x, 0, c.z)
    }

    private fun crossEdges(s: CubeState): List<Vec3> {
        val inv = s.frame().transpose()
        return listOf(Vec3(0, 1, 1), Vec3(1, 1, 0), Vec3(0, 1, -1), Vec3(-1, 1, 0)).map { inv * it }
    }

    private fun goalCodes(s: CubeState, homes: List<Vec3>): IntArray {
        val frame = s.frame()
        return IntArray(homes.size) { PieceCode.encode(frame * homes[it], frame) }
    }

    private fun whiteCenterAt(s: CubeState): Vec3 = s.cubies.first { it.kind == Cubie.Kind.CENTER && it.home == Face.U.normal }.pos

    // ---- Tầng cuối ----

    private fun <T> findLastLayer(s: CubeState, algs: List<Pair<T, List<Move>>>, done: (CubeState) -> Boolean): Pair<List<Move>, Pair<T, List<Move>>>? {
        // Duyệt theo công thức trước, lượt chỉnh U sau: công thức đứng trước (cách người học đã chọn) luôn được ưu tiên,
        // kể cả khi nó cần chỉnh U còn một cách dự phòng thì không.
        val befores = AUFS.map { it to s.apply(it) }
        for (a in algs) for ((auf, before) in befores) if (done(before.apply(a.second))) return auf to a
        return null
    }

    private fun aufNote(auf: List<Move>) = if (auf.isEmpty()) null else "Trước tiên xoay ${Alg.toString(auf)} để đặt đúng hướng nhận dạng."

    private companion object {
        val ORIENTATIONS = listOf("", "z2", "x", "x'", "z", "z'")
        val AUFS: List<List<Move>> = listOf("", "U", "U2", "U'").map(Alg::parse)

        /** Khe theo vị trí góc ở tầng dưới: trước-phải, trước-trái, sau-trái, sau-phải. */
        val SLOT_CORNERS = listOf(Vec3(1, 1, 1), Vec3(-1, 1, 1), Vec3(-1, 1, -1), Vec3(1, 1, -1))
        val SLOT_NAMES = listOf("trước phải", "trước trái", "sau trái", "sau phải")

        /** Phép xoay quanh trục dọc đưa khe trước-phải tới khe thứ i (để viết lại lượt R U F cho khe đó). */
        val SLOT_ROT: List<Mat3> = SLOT_CORNERS.map { target ->
            (0 until 4).map { Mat3.turn(Axis.Y, it) }.first { it * SLOT_CORNERS[0] == target }
        }

        /** Đẩy viên ra khỏi khe trước-phải mà không phá chữ thập hay khe khác. */
        val EXTRACT = Alg.parse("R U R'")

        val FACE_MOVES: List<Move> = MoveBase.FACES.flatMap { b -> listOf(1, -1, 2).map { Move.of(b, it) } }

        val crossSearch by lazy { MeetInTheMiddle(MoveTable(FACE_MOVES), depthEach = 4) }

        /** Mỗi khe tìm trong <U, R, F> của riêng khe đó (viết lại qua phép xoay khe). */
        val pairSearch: List<MeetInTheMiddle> by lazy {
            val base = listOf(MoveBase.U, MoveBase.R, MoveBase.F).flatMap { b -> listOf(1, -1, 2).map { Move.of(b, it) } }
            SLOT_ROT.map { r -> MeetInTheMiddle(MoveTable(base.map { it.conjugate(r) }), depthEach = 6) }
        }
    }
}
