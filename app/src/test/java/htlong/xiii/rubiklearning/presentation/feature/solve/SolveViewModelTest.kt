package htlong.xiii.rubiklearning.presentation.feature.solve

import htlong.xiii.rubiklearning.data.content.ContentJson
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryUseCase
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Facelets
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

    private class Progress : ProgressRepository {
        override val learned = MutableStateFlow(emptySet<String>())
        override val pinned = MutableStateFlow(emptySet<String>())
        override suspend fun setPinned(algorithmId: String, pinned: Boolean) = Unit
        override val chosenAlgs = MutableStateFlow(emptyMap<String, String>())
        override suspend fun setLearned(algorithmId: String, learned: Boolean) = Unit
        override suspend fun chooseAlg(algorithmId: String, alg: String) { chosenAlgs.value = chosenAlgs.value + (algorithmId to alg) }
    }

    private val progress = Progress()

    private object Settings : SettingsRepository {
        override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)
        override suspend fun setPlaybackSpeed(speed: PlaybackSpeed) = Unit
    }

    private lateinit var vm: SolveViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = SolveViewModel(
            SolveCubeUseCase(ObserveLibraryUseCase(RealLibrary, progress)), GenerateScrambleUseCase(Random(8)),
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

    @Test fun `đổi cách xoay ở thư viện thì lời giải dùng đúng cách mới chọn`() = runBlocking {
        val solve = SolveCubeUseCase(ObserveLibraryUseCase(RealLibrary, progress))
        val lib = ContentJson.parseLibrary(File("../data/src/main/assets/algorithms.json").readText())
        val rnd = Random(21)
        // Tìm một khối mà lời giải có bước PLL.
        var colors: Map<Face, List<Face?>>
        var pllStep: htlong.xiii.rubiklearning.domain.solver.SolutionStep
        while (true) {
            colors = Facelets.of(CubeState.SOLVED.apply(Alg.randomScramble(25, rnd)))
            val r = solve(colors) as SolveCubeUseCase.Result.Solved
            pllStep = r.solution.steps.firstOrNull { it.title.startsWith("PLL") } ?: continue
            break
        }
        val case = lib.algorithms.first { "PLL · ${it.name}" == pllStep.title && it.groupId.startsWith("pll-") }
        val other = case.algs.first { Alg.normalize(it) !in Alg.toString(pllStep.moves) }
        progress.chooseAlg(case.id, other)

        val again = solve(colors) as SolveCubeUseCase.Result.Solved
        val step = again.solution.steps.first { it.title == pllStep.title }
        assertTrue("phải dùng cách mới chọn: $other, nhưng là ${Alg.toString(step.moves)}", Alg.toString(step.moves).endsWith(Alg.normalize(other)))
    }
}
