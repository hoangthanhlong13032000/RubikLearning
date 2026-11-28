package htlong.xiii.rubiklearning.domain.player

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTest {

    private val sexy = Alg.parse("R U R' U'")

    @Test fun `tiến lùi và tua giữ đúng vị trí`() {
        var pb = Playback(CubeState.SOLVED, sexy)
        assertFalse(pb.canBack)
        assertNull(pb.undoMove)
        assertEquals("R", pb.nextMove?.name)

        pb = pb.forward().forward()
        assertEquals(2, pb.index)
        assertEquals("U'", pb.undoMove?.name) // lùi lượt U nghĩa là xoay U'
        assertEquals(CubeState.SOLVED.apply("R U"), pb.cube)

        pb = pb.seek(99)
        assertTrue(pb.isFinished)
        assertEquals(pb, pb.forward())
        assertEquals(0, pb.seek(-5).index)
    }

    @Test fun `lượt kế tiếp áp lên khối hiện tại cho ra khối ở bước sau`() {
        var pb = Playback(CubeState.SOLVED.apply("F2 D"), Alg.parse("r U2 R' x M2"))
        while (pb.canForward) {
            val after = pb.cube.apply(pb.nextMove!!)
            pb = pb.forward()
            assertEquals(after, pb.cube)
            assertEquals(pb.back().cube, pb.cube.apply(pb.undoMove!!))
        }
    }

    @Test fun `dựng tình huống - phát hết công thức thì khối được giải`() {
        val prepare = PrepareAlgorithmUseCase()
        for ((alg, prefix) in listOf("R U R' U R U2 R'" to "z2", "M2 U M2 U2 M2 U M2" to "", "F R U R' U' F'" to "z2")) {
            val r = prepare(alg, prefix) as PrepareAlgorithmUseCase.Result.Ready
            assertFalse(alg, r.playback.cube.isSolved())
            assertTrue(alg, r.playback.seek(r.playback.moves.size).cube.isSolved())
        }
    }

    @Test fun `công thức sai hoặc trống được báo lỗi`() {
        val prepare = PrepareAlgorithmUseCase()
        assertTrue(prepare("R Q") is PrepareAlgorithmUseCase.Result.Invalid)
        assertTrue(prepare("   ") is PrepareAlgorithmUseCase.Result.Invalid)
    }
}
