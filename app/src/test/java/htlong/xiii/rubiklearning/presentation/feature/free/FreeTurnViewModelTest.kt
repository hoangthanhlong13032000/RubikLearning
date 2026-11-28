package htlong.xiii.rubiklearning.presentation.feature.free

import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class FreeTurnViewModelTest {

    private class FakeSettings : SettingsRepository {
        override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)
        override suspend fun setPlaybackSpeed(speed: PlaybackSpeed) { playbackSpeed.value = speed }
    }

    private lateinit var settings: FakeSettings
    private lateinit var vm: FreeTurnViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        settings = FakeSettings()
        vm = FreeTurnViewModel(
            GenerateScrambleUseCase(Random(3)), PrepareAlgorithmUseCase(),
            ObservePlaybackSpeedUseCase(settings), SetPlaybackSpeedUseCase(settings),
        )
    }

    @After fun tearDown() = Dispatchers.resetMain()

    /** Giả lập UI: quay xong mọi lượt đang chờ. */
    private fun finishAllTurns(limit: Int = 100) {
        repeat(limit) {
            val s = vm.state.value.player
            if (s.turn == null) return
            vm.player.onTurnFinished(s.turnId)
        }
        error("Lượt quay không dừng")
    }

    @Test fun `bấm nhanh nhiều lượt thì lượt nào cũng được ghi, theo đúng thứ tự`() {
        vm.turn(Move.of(MoveBase.R))
        vm.turn(Move.of(MoveBase.U))
        vm.turn(Move.of(MoveBase.R, -1))
        assertEquals("R", vm.state.value.player.turn?.name) // chỉ một lượt quay cùng lúc
        finishAllTurns()
        assertEquals(CubeState.SOLVED.apply("R U R'"), vm.state.value.player.cube)
    }

    @Test fun `lời báo xong của lượt đã huỷ bị bỏ qua`() {
        vm.turn(Move.of(MoveBase.R))
        val staleId = vm.state.value.player.turnId
        vm.resetCube()
        vm.player.onTurnFinished(staleId)
        assertEquals(CubeState.SOLVED, vm.state.value.player.cube)
        assertNull(vm.state.value.player.turn)
    }

    @Test fun `xáo trộn đặt khối ngay, không quay từng lượt`() {
        vm.scramble()
        val s = vm.state.value
        assertNull(s.player.turn)
        assertNotNull(s.scramble)
        assertFalse(s.player.cube.isSolved())
    }

    @Test fun `phát công thức tới hết thì khối được giải và tự dừng`() {
        vm.onAlgInputChange("R U R' U R U2 R'")
        vm.loadAlgorithm()
        assertFalse(vm.state.value.player.cube.isSolved())
        vm.player.togglePlay()
        assertTrue(vm.state.value.player.isPlaying)
        finishAllTurns()
        val s = vm.state.value.player
        assertTrue(s.isSolved)
        assertFalse(s.isPlaying)
        assertTrue(s.playback!!.isFinished)
    }

    @Test fun `tiến rồi lùi về đúng khối ban đầu`() {
        vm.onAlgInputChange("F R U R' U' F'")
        vm.loadAlgorithm()
        val start = vm.state.value.player.cube
        repeat(3) { vm.player.stepForward(); finishAllTurns() }
        assertEquals(3, vm.state.value.player.playback!!.index)
        repeat(3) { vm.player.stepBack(); finishAllTurns() }
        assertEquals(0, vm.state.value.player.playback!!.index)
        assertEquals(start, vm.state.value.player.cube)
    }

    @Test fun `xoay tay trong lúc phát thì bỏ trình phát`() {
        vm.onAlgInputChange("R U")
        vm.loadAlgorithm()
        vm.turn(Move.of(MoveBase.F))
        assertNull(vm.state.value.player.playback)
    }

    @Test fun `công thức sai hiện lỗi và giữ nguyên khối`() {
        vm.onAlgInputChange("R Q")
        vm.loadAlgorithm()
        assertNotNull(vm.state.value.algError)
        assertNull(vm.state.value.player.playback)
        assertEquals(CubeState.SOLVED, vm.state.value.player.cube)
    }

    @Test fun `đổi tốc độ được lưu lại`() {
        vm.setSpeed(PlaybackSpeed.FAST)
        assertEquals(PlaybackSpeed.FAST, settings.playbackSpeed.value)
        assertEquals(PlaybackSpeed.FAST, vm.state.value.speed)
    }
}
