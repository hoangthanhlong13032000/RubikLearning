package htlong.xiii.rubiklearning.presentation.feature.timer

import htlong.xiii.rubiklearning.domain.timer.Clock
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.SolveRepository
import htlong.xiii.rubiklearning.domain.usecase.AddSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.ClearSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.DeleteSolveUseCase
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveSolvesUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPenaltyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {

    private class FakeSolves : SolveRepository {
        override val solves = MutableStateFlow(emptyList<Solve>())
        override suspend fun add(solve: Solve) { solves.value = solves.value + solve }
        override suspend fun setPenalty(id: Long, penalty: Penalty) {
            solves.value = solves.value.map { if (it.id == id) it.copy(penalty = penalty) else it }
        }
        override suspend fun delete(id: Long) { solves.value = solves.value.filterNot { it.id == id } }
        override suspend fun clear() { solves.value = emptyList() }
    }

    private var now = 1_000L
    private var wall = 1_700_000_000_000L
    private val repo = FakeSolves()
    private lateinit var vm: TimerViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = TimerViewModel(
            GenerateScrambleUseCase(Random(5)), ObserveSolvesUseCase(repo), AddSolveUseCase(repo),
            SetPenaltyUseCase(repo), DeleteSolveUseCase(repo), ClearSolvesUseCase(repo),
            clock = Clock { now }, wallClock = Clock { wall++ },
        )
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private fun solve(ms: Long) {
        vm.toggle()
        now += ms
        vm.toggle()
    }

    @Test fun `bấm bắt đầu rồi dừng thì lưu đúng thời gian kèm chuỗi xáo đã dùng, rồi đổi chuỗi mới`() {
        val scramble = vm.state.value.scramble
        vm.toggle()
        assertEquals(TimerPhase.RUNNING, vm.state.value.phase)
        now += 12_345
        assertEquals(12_345, vm.elapsedMs())
        vm.toggle()

        val s = vm.state.value
        assertEquals(TimerPhase.STOPPED, s.phase)
        assertEquals(12_345, s.last!!.timeMs)
        assertEquals(scramble, s.last!!.scramble)
        assertNotEquals(scramble, s.scramble)
    }

    @Test fun `thống kê cập nhật theo lịch sử, mới nhất đứng đầu danh sách`() {
        listOf(10_000L, 12_000, 8_000, 15_000, 11_000).forEach(::solve)
        val s = vm.state.value
        assertEquals(5, s.stats.count)
        assertEquals(11_000L, s.stats.ao5!!.ms)
        assertEquals(11_000L, s.solves.first().timeMs)
    }

    @Test fun `gắn phạt cho lần vừa giải`() {
        solve(9_000)
        val id = vm.state.value.last!!.id
        vm.setPenalty(id, Penalty.DNF)
        assertTrue(vm.state.value.stats.best!!.isDnf)
        vm.setPenalty(id, Penalty.PLUS_TWO)
        assertEquals(11_000L, vm.state.value.stats.best!!.ms)
    }

    @Test fun `xoá một lần và xoá hết`() {
        solve(9_000); solve(10_000)
        vm.delete(vm.state.value.solves.first().id)
        assertEquals(1, vm.state.value.solves.size)
        vm.clearAll()
        assertEquals(0, vm.state.value.stats.count)
    }

    @Test fun `không đổi chuỗi xáo khi đang chạy`() {
        vm.toggle()
        val scramble = vm.state.value.scramble
        vm.newScrambleNow()
        assertEquals(scramble, vm.state.value.scramble)
    }
}
