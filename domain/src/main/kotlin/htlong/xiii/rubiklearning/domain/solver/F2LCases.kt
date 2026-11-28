package htlong.xiii.rubiklearning.domain.solver

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Mat3
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import htlong.xiii.rubiklearning.domain.cube.Vec3

/**
 * Liệt kê đủ 41 trường hợp F2L của khe trước-phải và tìm công thức cho từng trường hợp bằng tìm kiếm.
 *
 * Chỉ theo dõi chữ thập, 3 khe còn lại và cặp của khe trước-phải; tầng trên bỏ qua. Vì vậy có thể đặt góc
 * và cạnh vào bất kỳ chỗ nào mà không phải lo khối có hợp lệ hay không (tầng trên tự "gánh" phần chẵn lẻ).
 * Dùng khi soạn dữ liệu thư viện (xem test sinh dữ liệu), không chạy lúc app hoạt động.
 */
object F2LCases {

    enum class Group(val id: String, val title: String) {
        TOP_UP("f2l-top-up", "Cả hai ở tầng trên, ô trắng hướng lên"),
        TOP_SIDE("f2l-top-side", "Cả hai ở tầng trên, ô trắng quay sang bên"),
        CORNER_SLOT("f2l-corner-slot", "Góc trong khe, cạnh ở tầng trên"),
        EDGE_SLOT("f2l-edge-slot", "Cạnh trong khe, góc ở tầng trên"),
        BOTH_SLOT("f2l-both-slot", "Cả góc và cạnh nằm trong khe"),
    }

    data class Case(val group: Group, val algs: List<String>)

    /** Khối gốc: trắng ở dưới, xanh lá ở trước (như khi bắt đầu F2L). */
    private val BASE = CubeState.SOLVED.apply("z2")

    fun generate(): List<Case> {
        val frame = BASE.frame()
        val inv = frame.transpose()
        val cornerPos = Vec3(1, 1, 1)
        val edgePos = Vec3(1, 0, 1)
        val cornerHome = inv * cornerPos
        val edgeHome = inv * edgePos
        val keep = listOf(Vec3(0, 1, 1), Vec3(1, 1, 0), Vec3(0, 1, -1), Vec3(-1, 1, 0)).map { inv * it } +
            listOf(Vec3(-1, 1, 1), Vec3(-1, 0, 1), Vec3(-1, 1, -1), Vec3(-1, 0, -1), Vec3(1, 1, -1), Vec3(1, 0, -1)).map { inv * it }
        val homes = keep + listOf(cornerHome, edgeHome)
        val goal = PieceCode.read(BASE, homes)

        val topCorners = listOf(Vec3(1, -1, 1), Vec3(-1, -1, 1), Vec3(-1, -1, -1), Vec3(1, -1, -1))
        val topEdges = listOf(Vec3(0, -1, 1), Vec3(1, -1, 0), Vec3(0, -1, -1), Vec3(-1, -1, 0))
        fun placements(home: Vec3, positions: List<Vec3>) = positions.flatMap { p ->
            Mat3.ROTATIONS.filter { it * home == p }.map { PieceCode.encode(p, it) }
        }
        val corners = placements(cornerHome, topCorners + cornerPos)
        val edges = placements(edgeHome, topEdges + edgePos)

        val uTable = MoveTable(listOf(Move.of(MoveBase.U)))
        fun canonical(c: Int, e: Int): Pair<Int, Int> {
            var best = c to e
            var cur = c to e
            repeat(3) {
                cur = uTable.next[0][cur.first] to uTable.next[0][cur.second]
                if (cur.first * PieceCode.SIZE + cur.second < best.first * PieceCode.SIZE + best.second) best = cur
            }
            return best
        }
        val solved = goal[goal.size - 2] to goal[goal.size - 1]
        val cases = corners.flatMap { c -> edges.map { e -> canonical(c, e) } }.toSet().filter { it != canonical(solved.first, solved.second) }

        val urf = MeetInTheMiddle(MoveTable(movesOf(MoveBase.U, MoveBase.R, MoveBase.F)), depthEach = 6)
        val ur = MeetInTheMiddle(MoveTable(movesOf(MoveBase.U, MoveBase.R)), depthEach = 8)
        // Chỉ U và F: chính là kiểu "y' rồi làm R U" mà người giải hay dùng cho cặp nằm phía trước.
        val uf = MeetInTheMiddle(MoveTable(movesOf(MoveBase.U, MoveBase.F)), depthEach = 8)

        return cases.map { (c, e) ->
            val start = goal.copyOf().also { it[it.size - 2] = c; it[it.size - 1] = e }
            val main = checkNotNull(urf.solve(start, goal)) { "không tìm được công thức cho trường hợp ($c, $e)" }
            val alts = listOfNotNull(ur.solve(start, goal), uf.solve(start, goal))
                .filter { it.size <= main.size + 4 && it != main }
                .distinct()
            val cornerUp = PieceCode.pos(c).y == -1
            val edgeUp = PieceCode.pos(e).y == -1
            val whiteUp = cornerUp && PieceCode.rot(c) * WHITE_NORMAL == Vec3(0, -1, 0)
            val group = when {
                cornerUp && edgeUp && whiteUp -> Group.TOP_UP
                cornerUp && edgeUp -> Group.TOP_SIDE
                !cornerUp && edgeUp -> Group.CORNER_SLOT
                cornerUp -> Group.EDGE_SLOT
                else -> Group.BOTH_SLOT
            }
            Case(group, (listOf(main) + alts).map(Alg::toString))
        }.sortedWith(compareBy({ it.group.ordinal }, { Alg.parse(it.algs.first()).size }, { it.algs.first() }))
    }

    /** Hướng của ô trắng trên một góc trắng, trong hệ toạ độ gốc của viên (trắng là mặt U lúc khối đã giải). */
    private val WHITE_NORMAL = Vec3(0, -1, 0)

    private fun movesOf(vararg bases: MoveBase) = bases.flatMap { b -> listOf(1, -1, 2).map { Move.of(b, it) } }
}
