package htlong.xiii.rubiklearning.presentation.components.cube

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeProjectionTest {

    private fun stickers(state: CubeState, view: ViewAngles = ViewAngles(), turn: TurnAnimation? = null) =
        CubeProjection.project(state, view, turn).mapNotNull { it.color }

    @Test fun `góc nhìn mặc định thấy đúng 3 mặt trên, trước, phải`() {
        val seen = stickers(CubeState.SOLVED)
        assertEquals(27, seen.size)
        assertEquals(setOf(Face.U, Face.F, Face.R), seen.toSet())
        Face.entries.filter { it in seen }.forEach { f -> assertEquals(9, seen.count { it == f }) }
    }

    @Test fun `xoay góc nhìn ra sau thì thấy mặt sau và trái`() {
        val seen = stickers(CubeState.SOLVED, ViewAngles(yaw = 145f, pitch = 28f)).toSet()
        assertEquals(setOf(Face.D, Face.B, Face.L), seen)
    }

    @Test fun `quay xong một lượt trông giống khối đã ghi lượt đó`() {
        val r = Move.of(MoveBase.R)
        val animatedEnd = CubeProjection.project(CubeState.SOLVED, ViewAngles(), TurnAnimation(r, 1f))
        val committed = CubeProjection.project(CubeState.SOLVED.apply(r), ViewAngles())
        assertEquals(committed.mapNotNull { it.color }.sorted(), animatedEnd.mapNotNull { it.color }.sorted())
    }

    @Test fun `các tứ giác được sắp từ xa tới gần`() {
        val depths = CubeProjection.project(CubeState.SOLVED.apply("R U F"), ViewAngles()).map { it.depth }
        assertTrue(depths.zipWithNext().all { (a, b) -> a <= b })
    }
}
