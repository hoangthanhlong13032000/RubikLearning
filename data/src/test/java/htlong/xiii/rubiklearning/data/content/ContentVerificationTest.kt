package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.LastLayer
import htlong.xiii.rubiklearning.domain.cube.Vec3
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.Algorithm
import htlong.xiii.rubiklearning.domain.solver.CfopSolver
import htlong.xiii.rubiklearning.domain.solver.NamedAlg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Chạy thử **mọi** công thức trong assets trên khối mô phỏng. Dữ liệu sai (gõ nhầm một lượt, nhầm nhóm,
 * hai trường hợp trùng nhau, thiếu trường hợp) sẽ làm test đỏ trước khi tới tay người học.
 */
class ContentVerificationTest {

    private val library = ContentJson.parseLibrary(File("src/main/assets/algorithms.json").readText())
    private val tracks = ContentJson.parseTracks(File("src/main/assets/lessons.json").readText())
    private val groupSet = library.groups.associate { it.id to it.set }

    private fun inSet(set: AlgSet) = library.algorithms.filter { groupSet[it.groupId] == set }
    private fun inGroup(group: String) = library.algorithms.filter { it.groupId == group }

    /** Khối của tình huống: xoay theo prefix rồi chạy ngược công thức. */
    private fun caseOf(a: Algorithm, alg: String) = CubeState.SOLVED.apply(a.prefix).apply(Alg.invert(Alg.parse(alg)))

    private fun forEachAlg(list: List<Algorithm>, check: (Algorithm, String) -> Unit) {
        val errors = mutableListOf<String>()
        for (a in list) for (alg in a.algs) {
            try { check(a, alg) } catch (e: Throwable) { errors += "${a.id} [$alg]: ${e.message}" }
        }
        if (errors.isNotEmpty()) fail(errors.joinToString("\n"))
    }

    @Test fun `id không trùng, mọi nhóm đều có trường hợp`() {
        val ids = library.algorithms.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        library.groups.forEach { g -> assertTrue("nhóm ${g.id} trống", inGroup(g.id).isNotEmpty()) }
    }

    @Test fun `mọi công thức đọc được và không trùng cách xoay trong cùng một trường hợp`() {
        forEachAlg(library.algorithms) { a, alg ->
            Alg.parse(alg)
            assertEquals("trùng cách xoay", a.algs.size, a.algs.map(Alg::normalize).toSet().size)
        }
    }

    @Test fun `các tổ hợp cơ bản lặp 6 lần thì về như cũ`() {
        forEachAlg(inSet(AlgSet.TRIGGER)) { _, alg ->
            assertTrue(CubeState.SOLVED.apply(List(6) { alg }.joinToString(" ")).sameColorsAs(CubeState.SOLVED))
        }
    }

    // ---- OLL ----

    @Test fun `OLL - công thức giữ nguyên 2 tầng dưới và định hướng xong tầng trên`() {
        forEachAlg(inSet(AlgSet.OLL) + inGroup("2oll-corner")) { a, alg ->
            val case = caseOf(a, alg)
            assertTrue("tình huống làm hỏng 2 tầng dưới", LastLayer.isF2LSolved(case))
            assertFalse("tình huống đã định hướng sẵn", LastLayer.isOriented(case))
            assertTrue("chưa định hướng xong", LastLayer.isOriented(case.apply(alg)))
        }
    }

    @Test fun `OLL - đủ 57 trường hợp khác nhau, mọi cách xoay của một trường hợp cùng một hình`() {
        val oll = inSet(AlgSet.OLL)
        assertEquals(57, oll.size)
        val keys = oll.associate { a ->
            val k = a.algs.map { LastLayer.orientationKey(caseOf(a, it)) }.toSet()
            assertEquals("${a.id}: các cách xoay cho ra hình khác nhau", 1, k.size)
            a.id to k.single()
        }
        val dup = keys.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 }
        assertTrue("trùng hình: $dup", dup.isEmpty())
    }

    @Test fun `OLL - nhóm khớp với số cạnh đã ngửa`() {
        fun edgesUp(s: CubeState): Int {
            val top = s.stickerAt(Vec3(0, -1, 0), Face.U.normal)
            return LastLayer.RING.filterIndexed { i, _ -> i % 2 == 1 }.count { s.stickerAt(it, Face.U.normal) == top }
        }
        fun cornersUp(s: CubeState): Int {
            val top = s.stickerAt(Vec3(0, -1, 0), Face.U.normal)
            return LastLayer.RING.filterIndexed { i, _ -> i % 2 == 0 }.count { s.stickerAt(it, Face.U.normal) == top }
        }
        forEachAlg(inSet(AlgSet.OLL)) { a, alg ->
            val s = caseOf(a, alg)
            when (a.groupId) {
                "oll-ocll" -> { assertEquals("cạnh", 4, edgesUp(s)); assertTrue("góc", cornersUp(s) < 4) }
                "oll-co" -> { assertEquals("góc", 4, cornersUp(s)); assertTrue("cạnh", edgesUp(s) < 4) }
                "oll-dot" -> assertEquals("cạnh", 0, edgesUp(s))
                else -> assertEquals("cạnh", 2, edgesUp(s))
            }
        }
    }

    @Test fun `OLL 2 bước - bước chữ thập chỉ cần lật cạnh`() {
        forEachAlg(inGroup("2oll-cross")) { a, alg ->
            val after = caseOf(a, alg).apply(alg)
            assertTrue(LastLayer.isF2LSolved(caseOf(a, alg)))
            assertTrue(after.isSolved())
        }
    }

    // ---- PLL ----

    @Test fun `PLL - giữ 2 tầng dưới, tầng trên đã định hướng, công thức giải xong khối`() {
        forEachAlg(inSet(AlgSet.PLL) + inGroup("2pll-corner") + inGroup("2pll-edge")) { a, alg ->
            val case = caseOf(a, alg)
            assertTrue("tình huống làm hỏng 2 tầng dưới", LastLayer.isF2LSolved(case))
            assertTrue("tình huống chưa định hướng", LastLayer.isOriented(case))
            assertFalse("tình huống đã giải sẵn", LastLayer.isSolvedUpToAuf(case))
            assertTrue("chưa giải xong", LastLayer.isSolvedUpToAuf(case.apply(alg)))
        }
    }

    @Test fun `PLL - đủ 21 trường hợp khác nhau`() {
        val pll = inSet(AlgSet.PLL)
        assertEquals(21, pll.size)
        val keys = pll.associate { a ->
            val k = a.algs.map { LastLayer.permutationKey(CubeState.SOLVED.apply(a.prefix), Alg.invert(Alg.parse(it))) }.toSet()
            assertEquals("${a.id}: các cách xoay cho ra trường hợp khác nhau", 1, k.size)
            a.id to k.single()
        }
        val dup = keys.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 }
        assertTrue("trùng trường hợp: $dup", dup.isEmpty())
    }

    /** Ngược lại với "không trùng": cùng một trường hợp nhìn từ hướng khác hoặc lệch U phải ra **cùng** khoá. */
    @Test fun `khoá nhận dạng gom đúng những tình huống thật ra là một`() {
        fun alg(id: String) = library.algorithms.first { it.id == id }
        fun pllKey(a: Algorithm, around: String = "", after: String = "") = LastLayer.permutationKey(
            CubeState.SOLVED.apply(a.prefix),
            Alg.parse(around) + Alg.invert(Alg.parse(a.algs.first())) + Alg.invert(Alg.parse(around)) + Alg.parse(after),
        )
        fun ollKey(a: Algorithm, around: String = "") =
            LastLayer.orientationKey(CubeState.SOLVED.apply(a.prefix).apply(around).apply(Alg.invert(Alg.parse(a.algs.first()))).apply(Alg.invert(Alg.parse(around))))

        val t = alg("pll-t")
        assertEquals(pllKey(t), pllKey(t, around = "y"))       // T perm nhìn từ mặt khác
        assertEquals(pllKey(t), pllKey(t, around = "U2"))
        assertEquals(pllKey(t), pllKey(t, after = "U'"))
        assertEquals(pllKey(t), pllKey(alg("2pll-adj")))
        assertEquals(pllKey(alg("pll-ua")), pllKey(alg("2pll-ua")))
        assertTrue(pllKey(alg("pll-ua")) != pllKey(alg("pll-ub")))

        val sune = alg("oll-27")
        assertEquals(ollKey(sune), ollKey(sune, around = "U"))
        assertEquals(ollKey(sune), ollKey(alg("2oll-sune")))
        assertTrue(ollKey(sune) != ollKey(alg("oll-26")))      // Sune và Antisune là hai hình khác nhau
    }

    @Test fun `PLL - nhóm khớp với việc góc có đứng yên hay không`() {
        // EPLL chỉ đổi cạnh: mọi góc tầng trên đã đúng chỗ (sau một lượt U thích hợp).
        forEachAlg(inGroup("pll-epll") + inGroup("2pll-edge")) { a, alg ->
            val case = caseOf(a, alg)
            val ok = (0 until 4).any { k ->
                val s = case.apply(List(k) { "U" }.joinToString(" "))
                val frame = s.frame()
                s.cubies.filter { it.pos.y == -1 && it.kind.name == "CORNER" }.all { it.pos == frame * it.home }
            }
            assertTrue("có góc bị đổi chỗ", ok)
        }
    }

    // ---- F2L ----
    // Các phép so dùng ContentChecks: tính tương đối với các tâm, nên công thức có xoay cả khối (y, d...) vẫn được nhận đúng.

    @Test fun `F2L - chỉ cặp khe trước-phải bị lệch, công thức đưa cặp vào khe mà không phá gì`() {
        forEachAlg(inSet(AlgSet.F2L)) { a, alg ->
            val case = caseOf(a, alg)
            assertTrue("khối bị lật", ContentChecks.yellowOnTop(case))
            val off = ContentChecks.displacedF2L(case)
            assertTrue("lệch $off, chỉ được lệch cặp khe trước-phải", off.isNotEmpty() && ContentChecks.frontRightPair(case).containsAll(off))
            assertTrue("chưa ghép xong", LastLayer.isF2LSolved(case.apply(alg)))
        }
    }

    @Test fun `F2L - đủ 41 trường hợp khác nhau, mọi cách xoay của một trường hợp là cùng một tình huống`() {
        val f2l = inSet(AlgSet.F2L)
        assertEquals(41, f2l.size)
        val keys = f2l.associate { a ->
            val k = a.algs.map { ContentChecks.f2lKey(ContentChecks.normalized(caseOf(a, it))) }.toSet()
            assertEquals("${a.id}: các cách xoay cho ra tình huống khác nhau", 1, k.size)
            a.id to k.single()
        }
        assertEquals(41, keys.values.toSet().size)
    }

    // ---- COLL / WV ----

    @Test fun `COLL - đủ 40 trường hợp khác nhau, mỗi công thức hoán vị và định hướng xong 4 góc`() {
        val coll = inSet(AlgSet.COLL)
        assertEquals(40, coll.size)
        forEachAlg(coll) { a, alg ->
            val case = caseOf(a, alg)
            assertTrue("không phải tình huống COLL", ContentChecks.isCollCase(ContentChecks.normalized(case)))
            assertTrue("chưa xong góc", ContentChecks.collDone(case.apply(alg)))
        }
        val keys = coll.associate { a ->
            val k = a.algs.map { ContentChecks.collKey(CubeState.SOLVED.apply(a.prefix), Alg.invert(Alg.parse(it))) }.toSet()
            assertEquals("${a.id}: các cách xoay cho ra trường hợp khác nhau", 1, k.size)
            a.id to k.single()
        }
        assertEquals(40, keys.values.toSet().size)
    }

    @Test fun `WV - đủ 27 trường hợp khác nhau, mỗi công thức đưa cặp vào khe và lật xong góc vàng`() {
        val wv = inSet(AlgSet.WV)
        assertEquals(27, wv.size)
        forEachAlg(wv) { a, alg ->
            val case = caseOf(a, alg)
            assertTrue("không phải tình huống WV", ContentChecks.isWvCase(ContentChecks.normalized(case)))
            assertTrue("chưa xong", ContentChecks.wvDone(case.apply(alg)))
        }
        val keys = wv.associate { a ->
            val k = a.algs.map { ContentChecks.wvKey(caseOf(a, it)) }.toSet()
            assertEquals("${a.id}: các cách xoay cho ra trường hợp khác nhau", 1, k.size)
            a.id to k.single()
        }
        assertEquals(27, keys.values.toSet().size)
    }

    // ---- Setup ----

    @Test fun `setup ngắn - làm setup, chỉnh U rồi làm công thức chính thì xong bước đó`() {
        val withSetup = library.algorithms.filter { it.setup != null }
        assertTrue("phải có setup cho OLL, PLL, F2L", withSetup.size >= 57 + 21 + 41)
        val errors = withSetup.mapNotNull { a ->
            val done = ContentChecks.doneCheck(groupSet[a.groupId], a.groupId) ?: return@mapNotNull "${a.id}: không kiểm được loại này"
            a.algs.filterNot { ContentChecks.solvesAfterSetup(a.prefix, a.setup!!, it, done) }
                .takeIf { it.isNotEmpty() }?.let { "${a.id} setup [${a.setup}] không khớp với: $it" }
        }
        if (errors.isNotEmpty()) fail(errors.joinToString("\n"))
    }

    @Test fun `setup theo cách đang chọn - làm setup rồi làm công thức là về đúng khối ban đầu`() {
        forEachAlg(library.algorithms) { a, alg ->
            val start = CubeState.SOLVED.apply(a.prefix)
            val back = start.apply(htlong.xiii.rubiklearning.domain.library.setupFor(alg)).apply(alg)
            assertTrue(back.sameColorsAs(start))
        }
    }

    // ---- Bộ giải ----

    @Test fun `bộ giải CFOP giải được khối xáo ngẫu nhiên bằng công thức trong thư viện`() {
        val solver = CfopSolver(
            oll = inSet(AlgSet.OLL).map { NamedAlg(it.name, it.algs.first()) },
            pll = inSet(AlgSet.PLL).map { NamedAlg(it.name, it.algs.first()) },
        )
        val rnd = java.util.Random(2024)
        var total = 0
        val started = System.nanoTime()
        repeat(300) { i ->
            val scramble = Alg.randomScramble(25, kotlin.random.Random(rnd.nextLong()))
            val s = CubeState.SOLVED.apply(scramble)
            val sol = solver.solve(s)
            assertTrue("lần $i không giải xong: ${Alg.toString(scramble)}", s.apply(sol.moves).isSolved())
            total += sol.length
        }
        val ms = (System.nanoTime() - started) / 1_000_000
        println("300 khối: trung bình ${total / 300} lượt, ${ms / 300} ms mỗi khối")
        assertTrue("trung bình quá dài: ${total / 300}", total / 300 < 80)
    }

    // ---- Bài học ----

    @Test fun `bài học - mọi tình huống mẫu đọc được, không trống, dựng ra khối chưa giải`() {
        val errors = mutableListOf<String>()
        for (t in tracks) for (l in t.lessons) {
            if (l.cases.isEmpty()) errors += "${l.id}: không có tình huống mẫu"
            for (c in l.cases) {
                try {
                    val moves = Alg.parse(c.alg)
                    val case = CubeState.SOLVED.apply(c.prefix).apply(Alg.invert(moves))
                    if (case.sameColorsAs(CubeState.SOLVED.apply(c.prefix))) errors += "${c.id}: tình huống đã giải sẵn"
                    if (!case.apply(moves).sameColorsAs(CubeState.SOLVED.apply(c.prefix))) errors += "${c.id}: không giải về được"
                } catch (e: Exception) {
                    errors += "${c.id}: ${e.message}"
                }
            }
        }
        if (errors.isNotEmpty()) fail(errors.joinToString("\n"))
    }

    @Test fun `bài 7 - lặp R' D' R D xoay đúng một góc mà không phá gì khi lặp đủ 6 lần`() {
        assertTrue(CubeState.SOLVED.apply(List(6) { "R' D' R D" }.joinToString(" ")).sameColorsAs(CubeState.SOLVED))
    }
}
