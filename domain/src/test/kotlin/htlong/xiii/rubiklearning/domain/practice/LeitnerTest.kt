package htlong.xiii.rubiklearning.domain.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LeitnerTest {

    @Test fun `đã nhớ lên một hộp tới tối đa, chưa nhớ về hộp 0`() {
        assertEquals(1, Leitner.grade(null, knew = true))
        assertEquals(3, Leitner.grade(2, knew = true))
        assertEquals(Leitner.MAX_BOX, Leitner.grade(Leitner.MAX_BOX, knew = true))
        assertEquals(0, Leitner.grade(3, knew = false))
    }

    @Test fun `thẻ ở hộp thấp được hỏi thường xuyên hơn theo đúng tỉ lệ trọng số`() {
        val boxes = mapOf("a" to 0, "b" to 4)
        val rnd = Random(11)
        val picks = List(9_000) { Leitner.pick(listOf("a", "b"), { boxes[it] }, random = rnd)!! }
        val ratio = picks.count { it == "a" }.toDouble() / picks.count { it == "b" }
        assertTrue("tỉ lệ $ratio, mong đợi gần 8", ratio in 7.0..9.0)
    }

    @Test fun `không hỏi lại đúng thẻ vừa hỏi khi còn thẻ khác`() {
        val rnd = Random(1)
        repeat(200) { assertEquals("b", Leitner.pick(listOf("a", "b"), { 0 }, previous = "a", random = rnd)) }
        assertEquals("a", Leitner.pick(listOf("a"), { 0 }, previous = "a", random = rnd))
        assertNull(Leitner.pick(emptyList<String>(), { 0 }))
    }

    @Test fun `thống kê mới, đang học, đã vững`() {
        val boxes = mapOf("b" to 1, "c" to 3, "d" to 4)
        assertEquals(Leitner.Stats(new = 1, learning = 1, solid = 2), Leitner.stats(listOf("a", "b", "c", "d")) { boxes[it] })
    }
}
