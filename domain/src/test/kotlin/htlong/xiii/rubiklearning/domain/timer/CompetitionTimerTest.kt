package htlong.xiii.rubiklearning.domain.timer

import htlong.xiii.rubiklearning.domain.timer.CompetitionTimer.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompetitionTimerTest {

    private var now = 10_000L
    private val timer = CompetitionTimer { now }

    private fun advance(ms: Long) { now += ms; timer.tick() }

    @Test fun `giữ đủ lâu thì sẵn sàng, thả ra thì chạy, chạm xuống là dừng ngay`() {
        timer.pressDown()
        assertEquals(Phase.HOLDING, timer.phase)
        advance(CompetitionTimer.HOLD_MS)
        assertEquals(Phase.READY, timer.phase)
        timer.pressUp()
        assertEquals(Phase.RUNNING, timer.phase)
        advance(8_765)
        assertEquals(8_765, timer.elapsedMs())
        val r = timer.pressDown()
        assertEquals(CompetitionTimer.Finished(8_765, Penalty.NONE), r)
        assertEquals(Phase.STOPPED, timer.phase)
        timer.pressUp() // nhấc tay sau khi dừng không làm gì
        assertEquals(Phase.STOPPED, timer.phase)
    }

    @Test fun `thả sớm thì huỷ, không bắt đầu`() {
        timer.pressDown()
        advance(300)
        timer.pressUp()
        assertEquals(Phase.IDLE, timer.phase)
    }

    @Test fun `thả đúng lúc đủ giờ vẫn được tính là sẵn sàng dù chưa có khung hình nào`() {
        timer.pressDown()
        now += CompetitionTimer.HOLD_MS // không gọi tick
        timer.pressUp()
        assertEquals(Phase.RUNNING, timer.phase)
    }

    @Test fun `quan sát - chạm để bắt đầu đếm, giữ thả để giải, không phạt nếu kịp 15 giây`() {
        timer.inspectionEnabled = true
        timer.pressDown(); timer.pressUp()
        assertEquals(Phase.INSPECTING, timer.phase)
        advance(10_000)
        assertEquals(10_000L, timer.inspectionElapsedMs())
        timer.pressDown(); advance(600); timer.pressUp()
        assertEquals(Phase.RUNNING, timer.phase)
        advance(5_000)
        assertEquals(Penalty.NONE, timer.pressDown()!!.penalty)
        assertNull(timer.inspectionElapsedMs())
    }

    @Test fun `quan sát quá 15 giây bị +2, quá 17 giây là DNF`() {
        timer.inspectionEnabled = true
        timer.pressDown(); timer.pressUp(); advance(15_500)
        timer.pressDown(); advance(600); timer.pressUp()
        advance(1_000)
        assertEquals(Penalty.PLUS_TWO, timer.pressDown()!!.penalty)

        timer.pressDown(); timer.pressUp(); advance(17_500)
        timer.pressDown(); advance(600); timer.pressUp()
        advance(1_000)
        assertEquals(Penalty.DNF, timer.pressDown()!!.penalty)
    }

    @Test fun `thả sớm khi đang quan sát thì quay lại đếm ngược`() {
        timer.inspectionEnabled = true
        timer.pressDown(); timer.pressUp()
        timer.pressDown(); advance(200); timer.pressUp()
        assertEquals(Phase.INSPECTING, timer.phase)
        assertTrue(timer.isInspecting)
    }

    @Test fun `tắt quan sát giữa chừng thì về trạng thái chờ`() {
        timer.inspectionEnabled = true
        timer.pressDown(); timer.pressUp()
        timer.inspectionEnabled = false
        assertEquals(Phase.IDLE, timer.phase)
        assertNull(timer.inspectionElapsedMs())
    }
}
