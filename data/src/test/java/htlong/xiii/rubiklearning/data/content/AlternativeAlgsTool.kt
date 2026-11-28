package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.LastLayer
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.Algorithm
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Công cụ soạn dữ liệu (không phải test thường): nhận danh sách công thức "id dự kiến|công thức",
 * chạy thử từng công thức trên khối mô phỏng, **tự nhận ra** nó giải trường hợp nào trong thư viện,
 * rồi chỉ giữ những cách giải đúng.
 *
 *   ./gradlew :data:testDebugUnitTest --tests '*AlternativeAlgsTool*' -Dalts.in=in.txt -Dalts.out=out.txt
 *
 * "id dự kiến" là id trong thư viện (vd oll-13), hoặc "*F2L" / "*OLL" / "*PLL" khi chưa biết là trường hợp nào.
 * File ra gồm các dòng:
 *   OK|id|công thức           – giải đúng trường hợp dự kiến (hoặc trường hợp tự nhận ra khi dùng "*")
 *   KHÁC|dự kiến|thật|công thức – giải đúng, nhưng là một trường hợp khác với dự kiến (dùng để dò số hiệu)
 *   TRÙNG|id|công thức         – đúng nhưng đã có trong thư viện
 *   BỎ|dự kiến|công thức|lý do  – sai (phá 2 tầng dưới, ký hiệu lạ...)
 */
class AlternativeAlgsTool {

    private val library = ContentJson.parseLibrary(File("src/main/assets/algorithms.json").readText())
    private val setOf = library.groups.associate { it.id to it.set }

    /** Bộ dùng để nhận dạng: OLL / PLL / F2L đầy đủ (các mục 2 bước nhận dạng theo bộ đầy đủ tương ứng). */
    private fun kind(a: Algorithm): AlgSet? = when {
        setOf[a.groupId] == AlgSet.OLL || a.groupId == "2oll-corner" -> AlgSet.OLL
        setOf[a.groupId] == AlgSet.PLL || a.groupId.startsWith("2pll") -> AlgSet.PLL
        setOf[a.groupId] == AlgSet.F2L -> AlgSet.F2L
        else -> null
    }

    private val start = CubeState.SOLVED.apply("z2")

    /** Khoá nhận dạng của tình huống mà [moves] giải, hoặc lý do nếu công thức không phải loại [set]. */
    private fun keyOf(set: AlgSet, moves: List<Move>): Pair<String?, String?> {
        val rawCase = start.apply(Alg.invert(moves))
        // Tình huống phải giữ mặt vàng ở trên; nếu không, app sẽ dựng tình huống với khối bị lật, khó theo dõi.
        if (!ContentChecks.yellowOnTop(rawCase)) return null to "kết thúc với khối bị lật (thiếu xoay ngược lại ở cuối)"
        // Áp công thức lên tình huống gốc (đúng hướng cầm mà công thức giả định), rồi mới đưa về hướng chuẩn để so.
        val after = ContentChecks.normalized(rawCase.apply(moves))
        val case = ContentChecks.normalized(rawCase)
        return when (set) {
            AlgSet.OLL -> when {
                !LastLayer.isF2LSolved(case) -> null to "phá 2 tầng dưới"
                !LastLayer.isOriented(after) -> null to "không định hướng xong tầng trên"
                LastLayer.isOriented(case) -> null to "không phải OLL (tầng trên đã định hướng sẵn)"
                else -> LastLayer.orientationKey(case) to null
            }
            AlgSet.PLL -> when {
                !LastLayer.isF2LSolved(case) -> null to "phá 2 tầng dưới"
                !LastLayer.isOriented(case) -> null to "không phải PLL (làm lệch hướng tầng trên)"
                LastLayer.isSolvedUpToAuf(case) -> null to "không làm gì cả"
                else -> LastLayer.permutationKey(start, Alg.invert(moves)) to null
            }
            AlgSet.F2L -> {
                val off = ContentChecks.displacedF2L(case)
                when {
                    !LastLayer.isF2LSolved(after) -> null to "không ghép xong cặp"
                    off.isEmpty() -> null to "không làm gì cả"
                    !ContentChecks.frontRightPair(case).containsAll(off) -> null to "làm lệch cả khe khác (không phải công thức cho khe trước-phải)"
                    else -> ContentChecks.f2lKey(case) to null
                }
            }
            else -> null to "bộ này chưa hỗ trợ"
        }
    }

    @Test fun `kiểm chứng công thức thay thế`() {
        val input = System.getProperty("alts.in")
        val output = System.getProperty("alts.out")
        assumeTrue("chỉ chạy khi có -Dalts.in và -Dalts.out", input != null && output != null)

        // Khoá của mọi trường hợp đang có, để nhận ra công thức lạ thuộc trường hợp nào.
        val byKey = HashMap<Pair<AlgSet, String>, MutableList<String>>()
        library.algorithms.forEach { a ->
            val set = kind(a) ?: return@forEach
            keyOf(set, Alg.parse(a.algs.first())).first?.let { byKey.getOrPut(set to it) { mutableListOf() } += a.id }
        }
        // Ưu tiên id của bộ đầy đủ (oll-27) hơn mục 2 bước (2oll-sune) khi tự nhận dạng.
        fun primary(ids: List<String>) = ids.firstOrNull { !it.startsWith("2") } ?: ids.first()

        val known = HashMap<String, MutableSet<String>>()
        library.algorithms.forEach { a -> known[a.id] = a.algs.map(Alg::normalize).toMutableSet() }

        val out = File(input!!).readLines().filter { it.isNotBlank() }.map { line ->
            val (expected, alg) = line.split("|", limit = 2)
            val set = when {
                expected.startsWith("*") -> AlgSet.valueOf(expected.drop(1))
                else -> library.algorithms.firstOrNull { it.id == expected }?.let(::kind)
                    ?: return@map "BỎ|$expected|$alg|không có trường hợp này"
            }
            val moves = try { Alg.parse(alg) } catch (e: Alg.ParseException) { return@map "BỎ|$expected|$alg|ký hiệu lạ: ${e.message}" }
            val (key, reason) = keyOf(set, moves)
            if (key == null) return@map "BỎ|$expected|$alg|$reason"
            val ids = byKey[set to key] ?: return@map "BỎ|$expected|$alg|giải một trường hợp không có trong thư viện"
            val target = if (expected in ids) expected else if (expected.startsWith("*")) primary(ids) else null
            val norm = Alg.normalize(alg)
            when {
                target == null -> "KHÁC|$expected|${primary(ids)}|$norm"
                !known.getValue(target).add(norm) -> "TRÙNG|$target|$norm"
                else -> "OK|$target|$norm"
            }
        }
        File(output!!).writeText(out.joinToString("\n") + "\n")
        println(out.groupingBy { it.substringBefore('|') }.eachCount())
    }

    /**
     * Kiểm chứng setup: "id|setup" (id có thể là *F2L / *OLL / *PLL để tự tìm trường hợp).
     *   ./gradlew :data:testDebugUnitTest --tests '*AlternativeAlgsTool*' -Dsetups.in=in.txt -Dsetups.out=out.txt
     * Ra "OK|id|setup" khi làm setup, chỉnh U rồi làm công thức chính của id là xong bước đó; không thì "BỎ|...".
     */
    @Test fun `kiểm chứng setup`() {
        val input = System.getProperty("setups.in")
        val output = System.getProperty("setups.out")
        assumeTrue("chỉ chạy khi có -Dsetups.in và -Dsetups.out", input != null && output != null)
        val out = File(input!!).readLines().filter { it.isNotBlank() }.map { line ->
            val (expected, setup) = line.split("|", limit = 2)
            try { Alg.parse(setup) } catch (e: Alg.ParseException) { return@map "BỎ|$expected|$setup|ký hiệu lạ" }
            val candidates = if (expected.startsWith("*")) {
                library.algorithms.filter { kind(it)?.name == expected.drop(1) && !it.id.startsWith("2") }
            } else listOfNotNull(library.algorithms.firstOrNull { it.id == expected })
            val hit = candidates.firstOrNull { a ->
                val done = ContentChecks.doneCheck(setOf[a.groupId], a.groupId) ?: return@firstOrNull false
                ContentChecks.solvesAfterSetup(a.prefix, setup, a.algs.first(), done)
            }
            if (hit == null) "BỎ|$expected|$setup|không tạo ra tình huống mà công thức chính giải"
            else "OK|${hit.id}|${Alg.normalize(setup)}"
        }
        File(output!!).writeText(out.joinToString("\n") + "\n")
        println(out.groupingBy { it.substringBefore('|') }.eachCount())
    }
}
