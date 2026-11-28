package htlong.xiii.rubiklearning.domain.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

class FaceletsTest {

    private fun valid(colors: Map<Face, List<Face?>>): CubeState = when (val r = Facelets.parse(colors)) {
        is Facelets.Result.Valid -> r.state
        is Facelets.Result.Invalid -> { fail("không hợp lệ: ${r.errors}"); error("") }
    }

    private fun errors(colors: Map<Face, List<Face?>>): List<String> =
        (Facelets.parse(colors) as? Facelets.Result.Invalid)?.errors ?: emptyList()

    private fun MutableMap<Face, List<Face?>>.set(face: Face, i: Int, c: Face?) {
        this[face] = this.getValue(face).toMutableList().also { it[i] = c }
    }

    @Test fun `đọc lại đúng khối đã xáo (cả khi đang cầm nghiêng)`() {
        val rnd = Random(9)
        repeat(100) {
            val s = CubeState.SOLVED.apply(Alg.randomScramble(25, rnd)).apply(listOf("", "y", "x z", "z2").random(rnd))
            val back = valid(Facelets.of(s))
            assertTrue(back.sameColorsAs(s))
        }
    }

    @Test fun `khối thật luôn có độ xoay góc chia hết 3, cạnh lật chẵn, hai hoán vị cùng chẵn lẻ`() {
        val rnd = Random(4)
        repeat(200) {
            val s = CubeState.SOLVED.apply(Alg.randomScramble(30, rnd))
            assertEquals(0, Facelets.cornerTwist(s) % 3)
            assertEquals(0, Facelets.edgeFlip(s) % 2)
            assertEquals(Facelets.permutationParity(s, Cubie.Kind.CORNER), Facelets.permutationParity(s, Cubie.Kind.EDGE))
        }
    }

    @Test fun `báo ô chưa tô và sai số lượng màu`() {
        val c = Facelets.of(CubeState.SOLVED).toMutableMap()
        c.set(Face.F, 0, null)
        assertEquals(listOf("Còn 1 ô chưa tô màu."), errors(c))
        c.set(Face.F, 0, Face.R)
        assertTrue(errors(c).any { "xanh lá có 8" in it })
    }

    @Test fun `báo góc bị xoay tại chỗ`() {
        // Xoay một góc: đổi vòng 3 màu của góc trên-trước-phải.
        val c = Facelets.of(CubeState.SOLVED).toMutableMap()
        c.set(Face.U, 8, Face.F); c.set(Face.F, 2, Face.R); c.set(Face.R, 0, Face.U)
        assertTrue(errors(c).toString(), errors(c).any { "góc bị xoay" in it })
    }

    @Test fun `báo cạnh bị lật`() {
        val c = Facelets.of(CubeState.SOLVED).toMutableMap()
        c.set(Face.U, 7, Face.F); c.set(Face.F, 1, Face.U)
        assertTrue(errors(c).toString(), errors(c).any { "cạnh bị lật" in it })
    }

    @Test fun `báo hai viên đổi chỗ`() {
        // Đổi chỗ hai cạnh trên-trước và trên-phải (giữ hướng): một phép đổi chỗ lẻ.
        val c = Facelets.of(CubeState.SOLVED).toMutableMap()
        c.set(Face.F, 1, Face.R); c.set(Face.R, 1, Face.F)
        assertTrue(errors(c).toString(), errors(c).any { "đổi chỗ" in it })
    }

    @Test fun `báo viên không tồn tại`() {
        // Cạnh trên-trước có hai màu trắng và vàng (đối nhau) là không thể.
        val c = Facelets.of(CubeState.SOLVED).toMutableMap()
        c.set(Face.F, 1, Face.D); c.set(Face.D, 1, Face.F)
        assertTrue(errors(c).toString(), errors(c).any { "không có viên nào" in it })
    }
}
