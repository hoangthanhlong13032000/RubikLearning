package htlong.xiii.rubiklearning.domain.cube

/**
 * Toạ độ nguyên 3 chiều của khối 3x3.
 *
 * Quy ước trục (giống CSS 3D để dễ đối chiếu với bản web): x sang phải, **y hướng xuống**, z hướng về người nhìn.
 *   U: y = -1   D: y = +1   R: x = +1   L: x = -1   F: z = +1   B: z = -1
 */
data class Vec3(val x: Int, val y: Int, val z: Int) {
    operator fun get(axis: Axis): Int = when (axis) {
        Axis.X -> x
        Axis.Y -> y
        Axis.Z -> z
    }

    override fun toString() = "($x,$y,$z)"

    companion object {
        fun unit(axis: Axis, sign: Int = 1) = when (axis) {
            Axis.X -> Vec3(sign, 0, 0)
            Axis.Y -> Vec3(0, sign, 0)
            Axis.Z -> Vec3(0, 0, sign)
        }
    }
}

enum class Axis { X, Y, Z }

/** Ma trận 3x3 số nguyên, lưu theo hàng. Chỉ dùng cho các phép xoay 90° nên mọi phần tử là -1, 0 hoặc 1. */
class Mat3 private constructor(private val m: IntArray) {

    operator fun get(row: Int, col: Int): Int = m[row * 3 + col]

    operator fun times(o: Mat3): Mat3 = Mat3(IntArray(9) { i ->
        val r = i / 3
        val c = i % 3
        this[r, 0] * o[0, c] + this[r, 1] * o[1, c] + this[r, 2] * o[2, c]
    })

    operator fun times(v: Vec3): Vec3 = Vec3(
        this[0, 0] * v.x + this[0, 1] * v.y + this[0, 2] * v.z,
        this[1, 0] * v.x + this[1, 1] * v.y + this[1, 2] * v.z,
        this[2, 0] * v.x + this[2, 1] * v.y + this[2, 2] * v.z,
    )

    /** Với ma trận xoay, chuyển vị cũng là nghịch đảo. */
    fun transpose(): Mat3 = Mat3(IntArray(9) { i -> this[i % 3, i / 3] })

    fun pow(n: Int): Mat3 {
        var out = IDENTITY
        repeat(n) { out = this * out }
        return out
    }

    override fun equals(other: Any?) = other is Mat3 && m.contentEquals(other.m)
    override fun hashCode() = m.contentHashCode()
    override fun toString() = m.joinToString(prefix = "[", postfix = "]")

    companion object {
        fun of(vararg v: Int): Mat3 {
            require(v.size == 9)
            return Mat3(v.copyOf())
        }

        val IDENTITY = of(1, 0, 0, 0, 1, 0, 0, 0, 1)

        /** Xoay +90° quanh từng trục, cùng chiều với rotateX/rotateY/rotateZ dương của CSS. */
        val QUARTER: Map<Axis, Mat3> = mapOf(
            Axis.X to of(1, 0, 0, 0, 0, -1, 0, 1, 0),
            Axis.Y to of(0, 0, 1, 0, 1, 0, -1, 0, 0),
            Axis.Z to of(0, -1, 0, 1, 0, 0, 0, 0, 1),
        )

        /** Ma trận cho [turns] lượt 90° (có dấu) quanh [axis]. */
        fun turn(axis: Axis, turns: Int): Mat3 {
            val q = QUARTER.getValue(axis)
            val n = Math.floorMod(turns, 4)
            return q.pow(n)
        }

        /** Đủ 24 phép xoay của hình lập phương, sinh bằng cách ghép các lượt 90° quanh ba trục. */
        val ROTATIONS: List<Mat3> = run {
            val seen = LinkedHashSet<Mat3>()
            val queue = ArrayDeque(listOf(IDENTITY))
            seen += IDENTITY
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (q in QUARTER.values) {
                    val next = q * cur
                    if (seen.add(next)) queue.addLast(next)
                }
            }
            seen.toList()
        }
    }
}
