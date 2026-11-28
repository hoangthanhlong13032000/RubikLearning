package htlong.xiii.rubiklearning.domain.solver

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Mat3
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.Vec3

/**
 * Mã hoá một viên (vị trí + hướng) thành số 0..647: vị trí 0..26 nhân 24 hướng.
 * Tìm kiếm chỉ theo dõi vài viên cần thiết thay vì cả khối, nên mỗi bước chỉ là tra bảng.
 */
internal object PieceCode {
    const val SIZE = 27 * 24
    private val rotIndex: Map<Mat3, Int> = Mat3.ROTATIONS.withIndex().associate { (i, m) -> m to i }

    fun posIndex(v: Vec3) = (v.x + 1) * 9 + (v.y + 1) * 3 + (v.z + 1)
    fun posOf(i: Int) = Vec3(i / 9 - 1, (i / 3) % 3 - 1, i % 3 - 1)
    fun encode(pos: Vec3, rot: Mat3) = posIndex(pos) * 24 + rotIndex.getValue(rot)
    fun pos(code: Int) = posOf(code / 24)
    fun rot(code: Int) = Mat3.ROTATIONS[code % 24]

    /** Mã của các viên có vị trí gốc [homes], đọc từ [state], theo đúng thứ tự [homes]. */
    fun read(state: CubeState, homes: List<Vec3>): IntArray {
        val byHome = state.cubies.associateBy { it.home }
        return IntArray(homes.size) { i -> byHome.getValue(homes[i]).let { encode(it.pos, it.rot) } }
    }
}

/** Bảng chuyển trạng thái: lượt thứ m biến mã viên c thành [next][m][c]. Tính một lần cho mỗi tập lượt. */
internal class MoveTable(val moves: List<Move>) {
    val next: Array<IntArray> = Array(moves.size) { mi ->
        val m = moves[mi]
        val turn = Mat3.turn(m.axis, m.turns)
        IntArray(PieceCode.SIZE) { code ->
            val p = PieceCode.pos(code)
            if (p[m.axis] in m.layers) PieceCode.encode(turn * p, turn * PieceCode.rot(code)) else code
        }
    }

    /** Hai lượt cùng mặt liền nhau là thừa (gộp được), nên bỏ khi tìm kiếm. */
    val sameFace: Array<BooleanArray> = Array(moves.size) { a -> BooleanArray(moves.size) { b -> moves[a].base == moves[b].base } }

    /** Cặp lượt hai mặt đối nhau giao hoán (vd R L = L R): chỉ giữ một thứ tự để khỏi duyệt trùng. */
    val commuteSkip: Array<BooleanArray> = Array(moves.size) { a ->
        BooleanArray(moves.size) { b ->
            moves[a].axis == moves[b].axis && moves[a].base != moves[b].base && moves[a].base.ordinal > moves[b].base.ordinal
        }
    }
}

/**
 * Tìm đường ngắn nhất từ [start] tới [goal] (mảng mã viên) bằng tìm kiếm hai chiều:
 * loang từ cả hai đầu mỗi bên tối đa [depthEach] lượt rồi nối ở giữa. Với 9 lượt và 6 lượt mỗi bên,
 * mỗi bên chỉ khoảng 70 nghìn trạng thái, đủ nhanh để chạy trên điện thoại.
 */
internal class MeetInTheMiddle(private val table: MoveTable, private val depthEach: Int) {

    private class Key(val a: Long, val b: Long) {
        override fun equals(other: Any?) = other is Key && a == other.a && b == other.b
        override fun hashCode() = (a * 31 + b).hashCode()
    }

    private fun key(s: IntArray): Key {
        var a = 0L
        var b = 0L
        for (i in s.indices) {
            if (i < 6) a = a * PieceCode.SIZE + s[i] else b = b * PieceCode.SIZE + s[i]
        }
        return Key(a, b)
    }

    private class Node(val state: IntArray, val path: IntArray)

    /** Loang theo từng lớp độ sâu; trả về mọi trạng thái gặp được kèm đường đi ngắn nhất tới đó. */
    private fun explore(from: IntArray, depth: Int, visit: (Key, Node) -> Boolean): Map<Key, IntArray> {
        val seen = HashMap<Key, IntArray>()
        var frontier = listOf(Node(from, IntArray(0)))
        seen[key(from)] = IntArray(0)
        if (!visit(key(from), frontier[0])) return seen
        repeat(depth) {
            val nextFrontier = ArrayList<Node>()
            for (n in frontier) {
                val last = n.path.lastOrNull()
                for (m in table.moves.indices) {
                    if (last != null && (table.sameFace[last][m] || table.commuteSkip[last][m])) continue
                    val t = table.next[m]
                    val s = IntArray(n.state.size) { t[n.state[it]] }
                    val k = key(s)
                    if (k in seen) continue
                    val path = n.path + m
                    seen[k] = path
                    val node = Node(s, path)
                    if (!visit(k, node)) return seen
                    nextFrontier += node
                }
            }
            frontier = nextFrontier
        }
        return seen
    }

    fun solve(start: IntArray, goal: IntArray): List<Move>? {
        if (start.contentEquals(goal)) return emptyList()
        val forward = explore(start, depthEach) { _, _ -> true }
        forward[key(goal)]?.let { return it.map(table.moves::get) }

        var best: IntArray? = null
        explore(goal, depthEach) { k, node ->
            val f = forward[k]
            if (f != null) {
                val candidate = f + node.path.reversedArray().map { inverseIndex(it) }.toIntArray()
                if (best == null || candidate.size < best!!.size) best = candidate
            }
            // Loang theo lớp nên lần gặp đầu tiên ở lớp nhỏ nhất; dừng khi không thể ngắn hơn được nữa.
            best == null || node.path.size + 1 < best!!.size
        }
        return best?.map(table.moves::get)
    }

    private val inverse = IntArray(table.moves.size) { i -> table.moves.indexOf(table.moves[i].inverse()) }
    private fun inverseIndex(i: Int) = inverse[i].also { require(it >= 0) { "tập lượt phải đóng với phép nghịch đảo" } }
}
