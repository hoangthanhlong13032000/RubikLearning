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

    /** Tâm (trung bình toạ độ màn hình) các ô xanh lá (mặt trước) đang nhìn thấy. */
    private fun frontCenter(view: ViewAngles): Pair<Float, Float> {
        val pts = CubeProjection.project(CubeState.SOLVED, view).filter { it.color == Face.F }.flatMap { q ->
            (0 until 4).map { q.points[it * 2] to q.points[it * 2 + 1] }
        }
        return pts.map { it.first }.average().toFloat() to pts.map { it.second }.average().toFloat()
    }

    @Test fun `kéo sang phải thì mặt khối đi sang phải, kéo sang trái thì sang trái`() {
        val start = ViewAngles()
        val (x0, _) = frontCenter(start)
        assertTrue(frontCenter(start.dragBy(40f, 0f)).first > x0)
        assertTrue(frontCenter(start.dragBy(-40f, 0f)).first < x0)
    }

    @Test fun `kéo xuống thì mặt khối đi xuống, kéo lên thì đi lên`() {
        val start = ViewAngles()
        val (_, y0) = frontCenter(start)
        assertTrue(frontCenter(start.dragBy(0f, 40f)).second > y0) // trục y màn hình hướng xuống
        assertTrue(frontCenter(start.dragBy(0f, -40f)).second < y0)
    }

    @Test fun `các tứ giác được sắp từ xa tới gần`() {
        val depths = CubeProjection.project(CubeState.SOLVED.apply("R U F"), ViewAngles()).map { it.depth }
        assertTrue(depths.zipWithNext().all { (a, b) -> a <= b })
    }
}
