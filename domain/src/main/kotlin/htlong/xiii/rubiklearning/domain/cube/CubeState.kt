package htlong.xiii.rubiklearning.domain.cube

/** Sáu mặt. Màu của một ô được gọi theo mặt mà ô đó thuộc về khi khối đã giải (U = trắng, F = xanh lá...). */
enum class Face(val normal: Vec3) {
    U(Vec3(0, -1, 0)),
    D(Vec3(0, 1, 0)),
    R(Vec3(1, 0, 0)),
    L(Vec3(-1, 0, 0)),
    F(Vec3(0, 0, 1)),
    B(Vec3(0, 0, -1));

    companion object {
        fun of(normal: Vec3): Face = entries.first { it.normal == normal }
    }
}

/**
 * Một viên nhỏ: [home] là chỗ của nó khi khối đã giải, [pos] là chỗ hiện tại,
 * [rot] là phép xoay đã đưa nó từ hướng gốc tới hướng hiện tại.
 */
data class Cubie(val home: Vec3, val pos: Vec3, val rot: Mat3) {
    val kind: Kind
        get() = when (listOf(home.x, home.y, home.z).count { it != 0 }) {
            1 -> Kind.CENTER
            2 -> Kind.EDGE
            else -> Kind.CORNER
        }

    enum class Kind { CENTER, EDGE, CORNER }
}

/**
 * Trạng thái khối 3x3, **bất biến**: mỗi lượt xoay trả về trạng thái mới (thuận tiện cho Compose và cho bộ giải).
 * 26 viên (bỏ viên lõi ở giữa); tâm cũng là một viên nên xoay cả khối (x y z) hay lớp giữa (M E S) đều đúng.
 */
class CubeState internal constructor(val cubies: List<Cubie>) {

    fun apply(move: Move): CubeState {
        val axis = move.axis
        val layers = move.layers
        val m = Mat3.turn(axis, move.turns)
        return CubeState(cubies.map { c ->
            if (c.pos[axis] in layers) c.copy(pos = m * c.pos, rot = m * c.rot) else c
        })
    }

    fun apply(moves: List<Move>): CubeState = moves.fold(this) { s, mv -> s.apply(mv) }

    fun apply(alg: String): CubeState = apply(Alg.parse(alg))

    /** Xoay cả khối theo một ma trận bất kỳ trong 24 phép xoay (không cần ứng với ký hiệu nào). */
    fun rotateWhole(r: Mat3): CubeState = CubeState(cubies.map { it.copy(pos = r * it.pos, rot = r * it.rot) })

    /**
     * Màu của ô đang nằm ở vị trí [pos] và quay về hướng [dir] (một vector đơn vị trục).
     * Trả về null nếu không có viên nào ở đó hoặc viên đó không có ô màu quay về hướng ấy.
     */
    fun stickerAt(pos: Vec3, dir: Vec3): Face? {
        val c = byPos[pos] ?: return null
        val local = c.rot.transpose() * dir // hướng đó, nhìn trong hệ toạ độ gốc của viên
        val axis = Axis.entries.first { local[it] != 0 }
        if (c.home[axis] != local[axis]) return null
        return Face.of(local)
    }

    /**
     * 9 ô màu của mặt [face] theo thứ tự đọc khi nhìn thẳng vào mặt đó (trái sang phải, trên xuống dưới),
     * với mặt U nhìn từ trên xuống có F ở cạnh dưới, mặt D nhìn từ dưới lên có F ở cạnh trên,
     * và các mặt bên có U ở phía trên. Đây cũng là thứ tự của hình trải khối.
     */
    fun faceColors(face: Face): List<Face> = gridFor(face).map { pos -> stickerAt(pos, face.normal)!! }

    /** Đã giải khi mỗi mặt chỉ có một màu (cầm khối theo hướng nào cũng được). */
    fun isSolved(): Boolean = Face.entries.all { f -> faceColors(f).distinct().size == 1 }

    /** Hướng cầm khối hiện tại: phép xoay đưa các tâm từ chỗ gốc tới chỗ đang nằm. */
    fun frame(): Mat3 {
        val centers = cubies.filter { it.kind == Cubie.Kind.CENTER }
        return Mat3.ROTATIONS.first { r -> centers.all { r * it.home == it.pos } }
    }

    override fun equals(other: Any?): Boolean = other is CubeState && byPos == other.byPos
    override fun hashCode(): Int = byPos.hashCode()

    /** Hai trạng thái giống nhau về màu sắc nhìn thấy, không phân biệt hướng của các tâm (ô tâm không có hướng). */
    fun sameColorsAs(other: CubeState): Boolean =
        Face.entries.all { faceColors(it) == other.faceColors(it) }

    private val byPos: Map<Vec3, Cubie> by lazy { cubies.associateBy { it.pos } }

    companion object {
        private val RANGE = -1..1

        val SOLVED: CubeState = CubeState(buildList {
            for (x in RANGE) for (y in RANGE) for (z in RANGE) {
                if (x == 0 && y == 0 && z == 0) continue
                val v = Vec3(x, y, z)
                add(Cubie(home = v, pos = v, rot = Mat3.IDENTITY))
            }
        })

        /** Vị trí 9 ô của một mặt theo thứ tự đọc (xem [faceColors]). */
        fun gridFor(face: Face): List<Vec3> = buildList {
            for (row in RANGE) for (col in RANGE) {
                add(
                    when (face) {
                        Face.U -> Vec3(col, -1, row)    // nhìn từ trên: hàng trên là phía sau (z = -1)
                        Face.D -> Vec3(col, 1, -row)    // nhìn từ dưới: hàng trên là phía trước (z = +1)
                        Face.F -> Vec3(col, row, 1)
                        Face.B -> Vec3(-col, row, -1)
                        Face.R -> Vec3(1, row, -col)
                        Face.L -> Vec3(-1, row, col)
                    }
                )
            }
        }
    }
}

/**
 * Viết lại lượt [move] sau khi cả khối đã bị xoay bởi [r]: kết quả m' thoả r·m = m'·r,
 * tức là xoay khối rồi làm m' giống hệt làm m rồi mới xoay khối.
 */
fun Move.conjugate(r: Mat3): Move {
    val v = r * Vec3.unit(axis)
    val newAxis = Axis.entries.first { v[it] != 0 }
    val sign = v[newAxis]
    return Move.fromSpec(newAxis, layers.map { it * sign }.toSet(), turns * sign)!!
}
