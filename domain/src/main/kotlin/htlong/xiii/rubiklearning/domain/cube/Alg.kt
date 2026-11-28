package htlong.xiii.rubiklearning.domain.cube

import kotlin.random.Random

/** Đọc, viết và biến đổi chuỗi công thức. */
object Alg {

    class ParseException(message: String) : IllegalArgumentException(message)

    // Một token: chữ cái lượt xoay, tuỳ chọn "w" (2 lớp), tuỳ chọn số lượt (1-3), tuỳ chọn dấu phẩy.
    private val TOKEN = Regex("([RLUDFBMESxyzrludfb])(w?)([123]?)(['’]?)")

    // Ký tự được phép đứng giữa các lượt: khoảng trắng và ngoặc nhóm (bị bỏ qua, không lặp lại nhóm).
    private val SEPARATORS = Regex("[\\s()\\[\\]]+")

    /**
     * Đọc một chuỗi ký hiệu như "R U R' U'", "Rw U2 r'", "(R U R') y2", "U2'".
     * Ký tự lạ sẽ gây [ParseException] thay vì bị lặng lẽ bỏ qua, để lỗi dữ liệu lộ ra sớm.
     */
    fun parse(text: String): List<Move> {
        val moves = mutableListOf<Move>()
        var i = 0
        while (i < text.length) {
            val sep = SEPARATORS.matchAt(text, i)
            if (sep != null) {
                i = sep.range.last + 1
                continue
            }
            val m = TOKEN.matchAt(text, i)
                ?: throw ParseException("Ký hiệu không hợp lệ ở vị trí $i: \"${text.substring(i).take(8)}\"")
            val (letter, wide, count, prime) = m.destructured
            var symbol = letter
            if (wide.isNotEmpty()) {
                if (letter !in "RLUDFB") throw ParseException("\"$letter$wide\" không phải lượt xoay hợp lệ")
                symbol = letter.lowercase()
            }
            val base = MoveBase.fromSymbol(symbol)!!
            val n = count.ifEmpty { "1" }.toInt().let { if (prime.isNotEmpty()) -it else it }
            val normalized = Math.floorMod(n, 4)
            if (normalized != 0) moves += Move.of(base, if (normalized == 3) -1 else normalized)
            i = m.range.last + 1
        }
        return moves
    }

    fun toString(moves: List<Move>): String = moves.joinToString(" ") { it.name }

    /** Chuẩn hoá cách viết (vd. "Rw" thành "r", "U3" thành "U'"). */
    fun normalize(text: String): String = toString(parse(text))

    fun invert(moves: List<Move>): List<Move> = moves.asReversed().map { it.inverse() }

    /** Gộp các lượt liền nhau trên cùng một loại lượt: U U' biến mất, U U thành U2, U2 U thành U'. */
    fun simplify(moves: List<Move>): List<Move> {
        val out = ArrayList<Move>()
        for (m in moves) {
            val last = out.lastOrNull()
            if (last == null || last.base != m.base) {
                out += m
                continue
            }
            out.removeAt(out.lastIndex)
            val t = Math.floorMod(last.turns + m.turns, 4)
            when (t) {
                0 -> Unit
                1 -> out += Move(m.base, 1)
                3 -> out += Move(m.base, -1)
                else -> out += Move(m.base, 2 * m.base.dir)
            }
        }
        return out
    }

    /**
     * Chuỗi xáo trộn ngẫu nhiên chỉ dùng 6 mặt ngoài. Không xoay cùng một mặt hai lần liền nhau,
     * và không có kiểu R L R (cùng trục, lặp lại mặt cách một lượt) vì nó rút gọn được.
     */
    fun randomScramble(length: Int = 20, random: Random = Random.Default): List<Move> {
        val out = ArrayList<Move>(length)
        while (out.size < length) {
            val base = MoveBase.FACES[random.nextInt(MoveBase.FACES.size)]
            val last = out.getOrNull(out.lastIndex)?.base
            val beforeLast = out.getOrNull(out.lastIndex - 1)?.base
            if (base == last) continue
            if (last != null && base == beforeLast && base.axis == last.axis) continue
            out += Move.of(base, listOf(1, -1, 2)[random.nextInt(3)])
        }
        return out
    }
}
