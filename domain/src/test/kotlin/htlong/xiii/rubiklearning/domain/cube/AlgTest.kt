package htlong.xiii.rubiklearning.domain.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AlgTest {

    @Test fun `đọc các dạng ký hiệu thường gặp`() {
        assertEquals("R U R' U'", Alg.normalize("R U R' U'"))
        assertEquals("r U2 r'", Alg.normalize("Rw U2 Rw'"))
        assertEquals("R U' x y2 M2 f", Alg.normalize("(R U3) [x y2] M2 f"))
        assertEquals("U2", Alg.normalize("U2'"))
        assertEquals("R'", Alg.normalize("R’")) // dấu phẩy kiểu chữ, hay gặp khi chép từ web
        assertEquals("U2 U2", Alg.normalize("  U2 U2  ")) // normalize chỉ chuẩn hoá cách viết, không rút gọn
        assertEquals(emptyList<Move>(), Alg.parse(""))
    }

    @Test fun `ký hiệu lạ bị báo lỗi`() {
        assertThrows(Alg.ParseException::class.java) { Alg.parse("R Q") }
        assertThrows(Alg.ParseException::class.java) { Alg.parse("Mw") }
        assertThrows(Alg.ParseException::class.java) { Alg.parse("U4") }
    }

    @Test fun `tên lượt khớp ký hiệu kể cả khi trục ngược chiều`() {
        val u = Move.of(MoveBase.U)
        assertEquals("U", u.name)
        assertEquals(-1, u.turns) // trục y hướng xuống nên U thuận là âm theo trục
        assertEquals("U'", u.inverse().name)
        assertEquals("U2", Move.of(MoveBase.U, 2).inverse().name)
    }

    @Test fun `nghịch đảo công thức`() {
        assertEquals("U R U' R'", Alg.toString(Alg.invert(Alg.parse("R U R' U'"))))
        assertEquals("F' R2 x'", Alg.toString(Alg.invert(Alg.parse("x R2 F"))))
    }

    @Test fun `rút gọn gộp lượt cùng loại`() {
        fun s(t: String) = Alg.toString(Alg.simplify(Alg.parse(t)))
        assertEquals("", s("U U'"))
        assertEquals("U2", s("U U"))
        assertEquals("U'", s("U2 U"))
        assertEquals("R", s("R U U' R2 R2"))
        assertEquals("", s("R U R' R U' R'"))
        assertEquals("R L R", s("R L R")) // khác loại thì không gộp, kể cả cùng trục
    }

    @Test fun `rút gọn không đổi kết quả trên khối`() {
        val rnd = Random(7)
        val pool = MoveBase.entries.map { Move.of(it) }
        repeat(100) {
            val moves = List(30) { pool[rnd.nextInt(pool.size)] }
            assertEquals(CubeState.SOLVED.apply(moves), CubeState.SOLVED.apply(Alg.simplify(moves)))
        }
    }

    @Test fun `xáo trộn đúng độ dài, chỉ mặt ngoài, không lặp mặt liền nhau`() {
        val rnd = Random(1)
        repeat(200) {
            val sc = Alg.randomScramble(20, rnd)
            assertEquals(20, sc.size)
            assertTrue(sc.all { it.base in MoveBase.FACES })
            sc.zipWithNext().forEach { (a, b) -> assertNotEquals(a.base, b.base) }
            sc.windowed(3).forEach { (a, b, c) -> assertTrue(!(a.base == c.base && a.axis == b.axis)) }
            assertEquals(sc, Alg.parse(Alg.toString(sc)))
        }
    }
}
