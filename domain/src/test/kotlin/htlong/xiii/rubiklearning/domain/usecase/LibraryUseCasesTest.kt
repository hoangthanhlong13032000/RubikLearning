package htlong.xiii.rubiklearning.domain.usecase

import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.library.AlgGroup
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.Algorithm
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import htlong.xiii.rubiklearning.domain.library.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryUseCasesTest {

    private class FakeAlgorithms : AlgorithmRepository {
        override suspend fun groups() = listOf(
            AlgGroup("pll", AlgSet.PLL, "PLL"),
            AlgGroup("oll", AlgSet.OLL, "OLL"),
        )
        override suspend fun algorithms() = listOf(
            Algorithm("oll-1", "oll", "OLL 1", listOf("R U R'"), "z2", StickerMask.OLL),
            Algorithm("pll-a", "pll", "A", listOf("R U", "R2"), "z2", StickerMask.ALL),
            Algorithm("pll-b", "pll", "B", listOf("F"), "z2", StickerMask.ALL),
        )
    }

    private class FakeProgress : ProgressRepository {
        override val learned = MutableStateFlow(emptySet<String>())
        override val pinned = MutableStateFlow(emptySet<String>())
        override suspend fun setPinned(algorithmId: String, pinned: Boolean) {
            this.pinned.value = if (pinned) this.pinned.value + algorithmId else this.pinned.value - algorithmId
        }
        override val chosenAlgs = MutableStateFlow(emptyMap<String, String>())
        override suspend fun setLearned(algorithmId: String, learned: Boolean) {
            this.learned.value = if (learned) this.learned.value + algorithmId else this.learned.value - algorithmId
        }
        override suspend fun chooseAlg(algorithmId: String, alg: String) {
            chosenAlgs.value = chosenAlgs.value + (algorithmId to alg)
        }
    }

    private val progress = FakeProgress()
    private val observe = ObserveLibraryUseCase(FakeAlgorithms(), progress)

    @Test fun `sắp theo thứ tự nhóm, giữ thứ tự trong nhóm`() = runTest {
        assertEquals(listOf("pll-a", "pll-b", "oll-1"), observe().first().map { it.algorithm.id })
    }

    @Test fun `mặc định dùng cách xoay đầu tiên, đổi khi người dùng chọn`() = runTest {
        assertEquals("R U", observe().first().first { it.algorithm.id == "pll-a" }.chosenAlg)
        ChooseAlgUseCase(progress)("pll-a", "R2")
        assertEquals("R2", observe().first().first { it.algorithm.id == "pll-a" }.chosenAlg)
    }

    @Test fun `lựa chọn đã lưu nhưng không còn trong dữ liệu thì quay về mặc định`() = runTest {
        progress.chooseAlg("pll-a", "U U U")
        assertEquals("R U", observe().first().first { it.algorithm.id == "pll-a" }.chosenAlg)
    }

    @Test fun `đánh dấu đã thuộc`() = runTest {
        SetLearnedUseCase(progress)("oll-1", true)
        assertTrue(observe().first().first { it.algorithm.id == "oll-1" }.learned)
        SetLearnedUseCase(progress)("oll-1", false)
        assertFalse(observe().first().first { it.algorithm.id == "oll-1" }.learned)
    }

    @Test fun `ghim và bỏ ghim, không đổi thứ tự thư viện`() = runTest {
        SetPinnedUseCase(progress)("oll-1", true)
        val list = observe().first()
        assertEquals(listOf("oll-1"), list.filter { it.pinned }.map { it.algorithm.id })
        assertEquals(listOf("pll-a", "pll-b", "oll-1"), list.map { it.algorithm.id })
        SetPinnedUseCase(progress)("oll-1", false)
        assertTrue(observe().first().none { it.pinned })
    }

    @Test fun `tìm một trường hợp theo id`() = runTest {
        val one = ObserveLibraryItemUseCase(observe)
        assertEquals("B", one("pll-b").first()?.algorithm?.name)
        assertNull(one("khong-co").first())
    }
}
