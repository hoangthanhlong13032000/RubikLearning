package htlong.xiii.rubiklearning.domain.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CubeStateTest {

    private val solved = CubeState.SOLVED
    private val allMoves = MoveBase.entries.flatMap { b -> listOf(1, -1, 2).map { Move.of(b, it) } }

    @Test fun `khối mới có 26 viên và đã giải`() {
        assertEquals(26, solved.cubies.size)
        assertTrue(solved.isSolved())
        Face.entries.forEach { f -> assertEquals(List(9) { f }, solved.faceColors(f)) }
    }

    @Test fun `mỗi lượt xoay lặp 4 lần thì về như cũ`() {
        for (base in MoveBase.entries) {
            val mv = Move.of(base)
            val s = solved.apply(List(4) { mv })
            assertEquals("${base.symbol} x4", solved, s)
        }
    }

    @Test fun `lượt xoay mặt ngoài làm khối bị xáo`() {
        for (base in MoveBase.FACES) assertFalse(base.symbol, solved.apply(Move.of(base)).isSolved())
    }

    @Test fun `xoay cả khối vẫn được tính là đã giải`() {
        for (alg in listOf("x", "y", "z", "x y2 z'")) assertTrue(alg, solved.apply(alg).isSolved())
    }

    @Test fun `sexy move lặp 6 lần thì về như cũ`() {
        assertEquals(solved, solved.apply(List(6) { "R U R' U'" }.joinToString(" ")))
        assertNotEquals(solved, solved.apply(List(3) { "R U R' U'" }.joinToString(" ")))
    }

    @Test fun `T perm và Y perm làm 2 lần thì về như cũ`() {
        val tPerm = "R U R' U' R' F R2 U' R' U' R U R' F'"
        val yPerm = "F R U' R' U' R U R' F' R U R' U' R' F R F'"
        for (alg in listOf(tPerm, yPerm)) {
            val once = solved.apply(alg)
            assertFalse(once.isSolved())
            // Không so tuyệt đối: T perm còn xoay ngầm ô tâm U 90° (không nhìn thấy), nên so theo màu.
            assertTrue(alg, once.apply(alg).sameColorsAs(solved))
        }
    }

    @Test fun `công thức rồi công thức nghịch đảo thì về như cũ`() {
        val rnd = Random(42)
        repeat(50) {
            val moves = List(25) { allMoves[rnd.nextInt(allMoves.size)] }
            assertEquals(solved, solved.apply(moves).apply(Alg.invert(moves)))
        }
    }

    // --- Chiều xoay: so với quy ước chuẩn của khối thật ---

    @Test fun `sau R, ô ở mặt trước đi lên mặt trên`() {
        val s = solved.apply("R")
        // cột phải của mặt U (khi nhìn từ trên) giờ là màu của F
        assertEquals(listOf(Face.F, Face.F, Face.F), s.faceColors(Face.U).slice(listOf(2, 5, 8)))
        assertEquals(listOf(Face.D, Face.D, Face.D), s.faceColors(Face.F).slice(listOf(2, 5, 8)))
    }

    @Test fun `sau U, hàng trên của mặt trước sang mặt trái`() {
        val s = solved.apply("U")
        assertEquals(listOf(Face.F, Face.F, Face.F), s.faceColors(Face.L).take(3))
        assertEquals(listOf(Face.R, Face.R, Face.R), s.faceColors(Face.F).take(3))
    }

    @Test fun `sau F, hàng dưới của mặt trên sang mặt phải`() {
        val s = solved.apply("F")
        assertEquals(listOf(Face.U, Face.U, Face.U), s.faceColors(Face.R).slice(listOf(0, 3, 6)))
    }

    @Test fun `M đi theo chiều L, E theo D, S theo F`() {
        // x = R M' L'  (cả khối theo chiều R), y = U E' D', z = F S B'
        assertEquals(solved.apply("x"), solved.apply("R M' L'"))
        assertEquals(solved.apply("y"), solved.apply("U E' D'"))
        assertEquals(solved.apply("z"), solved.apply("F S B'"))
    }

    @Test fun `xoay 2 lớp bằng mặt cộng lớp giữa`() {
        assertEquals(solved.apply("r"), solved.apply("R M'"))
        assertEquals(solved.apply("u"), solved.apply("U E'"))
        assertEquals(solved.apply("f"), solved.apply("F S"))
    }

    // --- Hướng cầm khối ---

    @Test fun `có đúng 24 phép xoay khối`() {
        assertEquals(24, Mat3.ROTATIONS.size)
    }

    @Test fun `frame nhận ra hướng cầm khối sau khi xoay cả khối`() {
        assertEquals(Mat3.IDENTITY, solved.apply("R U R'").frame())
        assertEquals(Mat3.turn(Axis.X, 1), solved.apply("x").frame())
        assertEquals(Mat3.turn(Axis.Y, 2), solved.apply("y2 R").frame())
    }

    @Test fun `conjugate - xoay khối rồi lượt mới giống lượt cũ rồi xoay khối`() {
        val base = solved.apply("R U F' D2 L B'")
        for (r in Mat3.ROTATIONS) for (mv in allMoves) {
            val a = base.apply(mv).rotateWhole(r)
            val b = base.rotateWhole(r).apply(mv.conjugate(r))
            assertEquals("$mv với $r", a, b)
        }
    }

    @Test fun `sau y, lượt R cũ trở thành lượt F`() {
        // y xoay cả khối theo chiều U: mặt F cũ sang trái, mặt R cũ ra trước.
        assertEquals("F", Move.of(MoveBase.R).conjugate(solved.apply("y").frame()).name)
    }

    @Test fun `stickerAt trả null khi không có ô màu theo hướng đó`() {
        assertEquals(null, solved.stickerAt(Vec3(0, 0, 1), Vec3(0, -1, 0))) // tâm F không có ô quay lên
        assertEquals(Face.F, solved.stickerAt(Vec3(0, 0, 1), Vec3(0, 0, 1)))
    }
}
