package htlong.xiii.rubiklearning.domain.cube

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Đếm ô được hiện trên khối đã giải. 54 ô chia theo tầng:
 * tầng trắng 21 (tâm 1 + 4 cạnh × 2 + 4 góc × 3), tầng giữa 12 (4 tâm + 4 cạnh × 2), tầng vàng 21.
 */
class StickerMaskTest {

    private fun shown(mask: StickerMask): Int = CubeState.SOLVED.cubies.sumOf { c ->
        Face.entries.count { f ->
            val n = f.normal
            val axis = Axis.entries.first { n[it] != 0 }
            c.home[axis] == n[axis] && mask.shows(c.home, n)
        }
    }

    @Test fun `số ô được hiện của từng mask`() {
        assertEquals(54, shown(StickerMask.ALL))
        assertEquals(6 + 8, shown(StickerMask.CROSS))              // 6 tâm + 4 cạnh trắng
        assertEquals(21 + 5, shown(StickerMask.FIRST_LAYER))       // tầng trắng + 5 tâm còn lại
        assertEquals(21 + 12 + 1, shown(StickerMask.F2L))          // 2 tầng đầu + tâm vàng
        assertEquals(21 + 12 + 1 + 4, shown(StickerMask.YELLOW_CROSS)) // + ô vàng của 4 cạnh
        assertEquals(21 + 12 + 9, shown(StickerMask.OLL))          // 2 tầng đầu + 9 ô vàng
        assertEquals(21 + 12 + 1 + 8, shown(StickerMask.LL_EDGES)) // + đủ 2 ô của 4 cạnh vàng
    }
}
