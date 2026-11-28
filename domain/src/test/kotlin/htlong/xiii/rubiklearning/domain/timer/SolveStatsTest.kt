package htlong.xiii.rubiklearning.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolveStatsTest {

    private fun solves(vararg ms: Long?) = ms.mapIndexed { i, t ->
        Solve(id = i.toLong(), timeMs = t ?: 10_000, scramble = "", at = i.toLong(), penalty = if (t == null) Penalty.DNF else Penalty.NONE)
    }

    @Test fun `ao5 bỏ nhanh nhất và chậm nhất`() {
        // 10, 12, 8, 15, 11 → bỏ 8 và 15 → (10+12+11)/3 = 11
        assertEquals(Result(11_000), SolveStatsCalculator.stats(solves(10_000, 12_000, 8_000, 15_000, 11_000)).ao5)
    }

    @Test fun `ao5 có một DNF thì DNF bị bỏ như lần chậm nhất`() {
        assertEquals(Result(11_000), SolveStatsCalculator.stats(solves(10_000, 12_000, 8_000, null, 11_000)).ao5)
    }

    @Test fun `ao5 có hai DNF thì là DNF`() {
        assertTrue(SolveStatsCalculator.stats(solves(10_000, null, 8_000, null, 11_000)).ao5!!.isDnf)
    }

    @Test fun `chưa đủ lần giải thì chưa có trung bình`() {
        val s = SolveStatsCalculator.stats(solves(10_000, 12_000, 8_000, 15_000))
        assertNull(s.ao5)
        assertNull(s.ao12)
        assertEquals(Result(8_000), s.best)
        assertEquals(Result(11_250), s.mean)
    }

    @Test fun `ao5 chỉ lấy 5 lần gần nhất, best ao5 lấy cửa sổ tốt nhất`() {
        val s = SolveStatsCalculator.stats(solves(5_000, 5_000, 5_000, 5_000, 5_000, 20_000, 20_000, 20_000))
        assertEquals(Result(15_000), s.ao5) // 5, 5, 20, 20, 20 → bỏ 5 và 20 → (5+20+20)/3
        assertEquals(Result(5_000), s.bestAo5)
    }

    @Test fun `phạt +2 giây được cộng vào kết quả`() {
        val s = Solve(1, 9_870, "", 0, Penalty.PLUS_TWO)
        assertEquals(11_870L, s.resultMs)
        assertEquals("11.87", formatTime(s.resultMs))
    }

    @Test fun `định dạng thời gian`() {
        assertEquals("0.00", formatTime(0))
        assertEquals("9.87", formatTime(9_879)) // cắt, không làm tròn lên, đúng kiểu đồng hồ thi đấu
        assertEquals("1:02.35", formatTime(62_350))
        assertEquals("DNF", formatTime(null))
    }
}
