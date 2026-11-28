package htlong.xiii.rubiklearning.presentation.feature.solve

import htlong.xiii.rubiklearning.data.content.ContentJson
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SolveCubeUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class SolveViewModelTest {

    /** Thư viện thật trong assets, để bộ giải có đủ OLL / PLL như trong app. */
    private object RealLibrary : AlgorithmRepository {
        private val lib = ContentJson.parseLibrary(File("../data/src/main/assets/algorithms.json").readText())
        override suspend fun groups() = lib.groups
        override suspend fun algorithms() = lib.algorithms
    }

    private object Settings : SettingsRepository {
        override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)
        override suspend fun setPlaybackSpeed(speed: PlaybackSpeed) = Unit
    }

    private lateinit var vm: SolveViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = SolveViewModel(
            SolveCubeUseCase(RealLibrary), GenerateScrambleUseCase(Random(8)),
            ObservePlaybackSpeedUseCase(Settings), SetPlaybackSpeedUseCase(Settings),
        )
    }

    @After fun tearDown() = Dispatchers.resetMain()

    /** Bộ giải chạy trên luồng tính toán; chờ tới khi có kết quả. */
    private fun awaitResult() = runBlocking {
        withTimeout(20_000) { vm.state.first { !it.solving && (it.solution != null || it.errors.isNotEmpty()) } }
    }

    @Test fun `ban đầu chỉ có 6 tâm, tô và xoá ô`() {
        assertEquals(6, vm.state.value.filled)
        vm.pickBrush(Face.R)
        vm.paint(Face.F, 0)
        assertEquals(Face.R, vm.state.value.colors.getValue(Face.F)[0])
        vm.paint(Face.F, 0) // chạm lại cùng màu thì xoá
        assertNull(vm.state.value.colors.getValue(Face.F)[0])
        vm.paint(Face.F, 4) // tâm không đổi được
        assertEquals(Face.F, vm.state.value.colors.getValue(Face.F)[4])
    }

    @Test fun `tô chưa đủ thì báo lỗi, không giải`() {
        vm.solve()
        val s = awaitResult()
        assertNull(s.solution)
        assertTrue(s.errors.single().contains("chưa tô"))
    }

    @Test fun `khối xáo ngẫu nhiên được giải, phát hết lời giải thì khối về đã giải`() {
        vm.randomize()
        assertEquals(54, vm.state.value.filled)
        vm.solve()
        val s = awaitResult()
        val solution = assertNotNull(s.solution).let { s.solution!! }
        assertTrue(solution.steps.first().title.startsWith("Lật khối")) // trắng đang ở trên nên phải lật xuống
        assertTrue(solution.steps.any { it.title.startsWith("OLL") || it.title.startsWith("PLL") })

        // Nhảy tới đoạn cuối rồi xem hết: khối phải được giải.
        vm.jumpToStep(solution.steps.lastIndex)
        assertEquals(solution.steps.lastIndex, vm.state.value.currentStep)
        vm.player.seek(solution.moves.size)
        assertTrue(vm.state.value.player.cube.isSolved())

        vm.edit()
        assertNull(vm.state.value.solution)
        assertEquals(54, vm.state.value.filled) // giữ nguyên màu đã tô
    }
}
