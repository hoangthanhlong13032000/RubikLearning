package htlong.xiii.rubiklearning.presentation.feature.practice

import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.library.AlgGroup
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.Algorithm
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import htlong.xiii.rubiklearning.domain.practice.PracticeRepository
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.settings.SettingsRepository
import htlong.xiii.rubiklearning.domain.usecase.GradeCardUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObserveLibraryUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePracticeDeckUseCase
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
class PracticeViewModelTest {

    private object Algorithms : AlgorithmRepository {
        override suspend fun groups() = listOf(AlgGroup("g2", AlgSet.TWO_LOOK, "2 bước"), AlgGroup("go", AlgSet.OLL, "OLL"))
        override suspend fun algorithms() = listOf(
            Algorithm("a", "g2", "A", listOf("R U R' U R U2 R'"), "z2", StickerMask.OLL),
            Algorithm("b", "g2", "B", listOf("R U2 R' U' R U' R'"), "z2", StickerMask.OLL),
            Algorithm("o", "go", "O", listOf("F R U R' U' F'"), "z2", StickerMask.OLL),
        )
    }

    private object NoProgress : ProgressRepository {
        override val learned = MutableStateFlow(emptySet<String>())
        override val pinned = MutableStateFlow(emptySet<String>())
        override suspend fun setPinned(algorithmId: String, pinned: Boolean) = Unit
        override val chosenAlgs = MutableStateFlow(emptyMap<String, String>())
        override suspend fun setLearned(algorithmId: String, learned: Boolean) = Unit
        override suspend fun chooseAlg(algorithmId: String, alg: String) = Unit
    }

    private class FakePractice : PracticeRepository {
        override val boxes = MutableStateFlow(emptyMap<String, Int>())
        override suspend fun setBox(algorithmId: String, box: Int) { boxes.value = boxes.value + (algorithmId to box) }
    }

    private object Settings : SettingsRepository {
        override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)
        override suspend fun setPlaybackSpeed(speed: PlaybackSpeed) = Unit
    }

    private val practice = FakePractice()
    private lateinit var vm: PracticeViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = PracticeViewModel(
            ObservePracticeDeckUseCase(ObserveLibraryUseCase(Algorithms, NoProgress), practice),
            GradeCardUseCase(practice), PrepareAlgorithmUseCase(),
            ObservePlaybackSpeedUseCase(Settings), SetPlaybackSpeedUseCase(Settings), Random(2),
        )
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `mở đầu với bộ 2 bước, có thẻ và khối hiện đúng tình huống chưa giải`() {
        val s = vm.state.value
        assertEquals(AlgSet.TWO_LOOK, s.selected)
        assertNotNull(s.card)
        assertEquals(AlgSet.TWO_LOOK, s.card!!.item.group.set)
        assertFalse(s.revealed)
        assertFalse(s.player.cube.isSolved())
        assertEquals(StickerMask.OLL, s.player.mask)
    }

    @Test fun `đã nhớ thì lên hộp, chưa nhớ thì về hộp 0, rồi sang thẻ khác`() {
        val first = vm.state.value.card!!.item.algorithm.id
        vm.reveal()
        assertTrue(vm.state.value.revealed)
        vm.grade(knew = true)
        assertEquals(1, practice.boxes.value[first])
        assertFalse(vm.state.value.revealed)
        assertTrue(vm.state.value.card!!.item.algorithm.id != first) // không hỏi lại ngay thẻ vừa hỏi

        val second = vm.state.value.card!!.item.algorithm.id
        vm.grade(knew = false)
        assertEquals(0, practice.boxes.value[second])
        // Bộ 2 bước có 2 thẻ, cả hai đã ôn (hộp 1 và hộp 0) nên đều là "đang học".
        assertEquals(0, vm.state.value.stats.new)
        assertEquals(2, vm.state.value.stats.learning)
    }

    @Test fun `đổi bộ thì chỉ hỏi thẻ trong bộ đó`() {
        vm.select(AlgSet.OLL)
        assertEquals("o", vm.state.value.card!!.item.algorithm.id)
        assertEquals(1, vm.state.value.stats.new)
    }

    @Test fun `bỏ qua không chấm điểm`() {
        vm.skip()
        assertNull(practice.boxes.value.values.firstOrNull())
    }
}
