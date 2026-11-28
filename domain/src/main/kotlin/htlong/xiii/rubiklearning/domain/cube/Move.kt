package htlong.xiii.rubiklearning.domain.cube

/**
 * Một lượt xoay theo ký hiệu chuẩn (Singmaster mở rộng).
 *
 * [turns] là số lượt 90° có dấu **theo chiều của trục** (chiều CSS), không phải theo chiều kim đồng hồ của ký hiệu.
 * Ví dụ U thuận chiều kim đồng hồ là turns = -1 quanh trục y, vì trục y hướng xuống.
 */
data class Move(val base: MoveBase, val turns: Int) {
    init {
        require(turns in -2..2 && turns != 0) { "turns phải là ±1 hoặc ±2, nhận $turns" }
    }

    val axis: Axis get() = base.axis
    val layers: Set<Int> get() = base.layers

    /** Theo chiều kim đồng hồ của ký hiệu: 1, -1 (dấu ') hoặc 2. */
    val notationTurns: Int get() = if (turns == 2 || turns == -2) 2 else turns * base.dir

    val name: String
        get() = base.symbol + when (notationTurns) {
            2 -> "2"
            -1 -> "'"
            else -> ""
        }

    fun inverse(): Move = Move(base, if (turns == 2 || turns == -2) turns else -turns)

    override fun toString() = name

    companion object {
        /** Tạo lượt xoay từ ký hiệu: [notationTurns] là 1 (thuận), -1 (ngược) hoặc 2. */
        fun of(base: MoveBase, notationTurns: Int = 1): Move = when (notationTurns) {
            1, -1 -> Move(base, notationTurns * base.dir)
            2, -2 -> Move(base, 2 * base.dir)
            else -> throw IllegalArgumentException("notationTurns phải là ±1 hoặc ±2")
        }

        /** Lượt xoay ứng với [axis], tập lớp [layers] và số lượt theo chiều trục; null nếu không có ký hiệu nào khớp. */
        fun fromSpec(axis: Axis, layers: Set<Int>, turns: Int): Move? {
            val base = MoveBase.entries.firstOrNull { it.axis == axis && it.layers == layers } ?: return null
            val t = Math.floorMod(turns, 4)
            if (t == 0) return null
            return Move(base, if (t == 3) -1 else if (t == 2) 2 * base.dir else t)
        }
    }
}

/**
 * Các loại lượt xoay. [dir] là chiều theo trục ứng với chiều kim đồng hồ khi nhìn thẳng vào mặt tương ứng.
 * Lớp giữa theo quy ước chuẩn: M theo chiều L, E theo chiều D, S theo chiều F.
 */
enum class MoveBase(val symbol: String, val axis: Axis, val layers: Set<Int>, val dir: Int) {
    R("R", Axis.X, setOf(1), 1),
    L("L", Axis.X, setOf(-1), -1),
    U("U", Axis.Y, setOf(-1), -1),
    D("D", Axis.Y, setOf(1), 1),
    F("F", Axis.Z, setOf(1), 1),
    B("B", Axis.Z, setOf(-1), -1),
    M("M", Axis.X, setOf(0), -1),
    E("E", Axis.Y, setOf(0), 1),
    S("S", Axis.Z, setOf(0), 1),
    Rw("r", Axis.X, setOf(0, 1), 1),
    Lw("l", Axis.X, setOf(-1, 0), -1),
    Uw("u", Axis.Y, setOf(-1, 0), -1),
    Dw("d", Axis.Y, setOf(0, 1), 1),
    Fw("f", Axis.Z, setOf(0, 1), 1),
    Bw("b", Axis.Z, setOf(-1, 0), -1),
    X("x", Axis.X, setOf(-1, 0, 1), 1),
    Y("y", Axis.Y, setOf(-1, 0, 1), -1),
    Z("z", Axis.Z, setOf(-1, 0, 1), 1);

    val isRotation: Boolean get() = layers.size == 3

    companion object {
        private val bySymbol = entries.associateBy { it.symbol }
        fun fromSymbol(s: String): MoveBase? = bySymbol[s]

        /** Sáu mặt ngoài, dùng cho xáo trộn và nút xoay nhanh. */
        val FACES = listOf(R, L, U, D, F, B)
    }
}
