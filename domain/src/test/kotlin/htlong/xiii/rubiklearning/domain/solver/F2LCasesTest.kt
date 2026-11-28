package htlong.xiii.rubiklearning.domain.solver

import htlong.xiii.rubiklearning.domain.cube.Alg
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class F2LCasesTest {

    @Test fun `có đúng 41 trường hợp, chia nhóm 8-16-6-6-5`() {
        val cases = F2LCases.generate()
        assertEquals(41, cases.size)
        assertEquals(
            listOf(8, 16, 6, 6, 5),
            F2LCases.Group.entries.map { g -> cases.count { it.group == g } },
        )
    }

    /**
     * Sinh phần F2L cho data/src/main/assets/algorithms.json. Chỉ chạy khi được yêu cầu:
     *   ./gradlew :domain:test --tests '*F2LCasesTest*' -Df2l.out=/đường/dẫn/f2l.json
     */
    @Test fun `sinh dữ liệu F2L`() {
        val out = System.getProperty("f2l.out")
        assumeTrue("chỉ chạy khi có -Df2l.out", out != null)
        val cases = F2LCases.generate()
        val groups = F2LCases.Group.entries.joinToString(",\n") {
            """    { "id": "${it.id}", "set": "F2L", "name": "F2L · ${it.title}" }"""
        }
        val algs = cases.withIndex().joinToString(",\n") { (i, c) ->
            val n = i + 1
            val list = c.algs.joinToString(", ") { "\"$it\"" }
            """    { "id": "f2l-%02d", "group": "${c.group.id}", "name": "F2L %d", "algs": [$list], "prefix": "z2", "mask": "F2L" }""".format(n, n)
        }
        File(out!!).writeText("GROUPS\n$groups\nALGORITHMS\n$algs\n")
        println("Đã ghi ${cases.size} trường hợp, ${cases.sumOf { c -> c.algs.sumOf { Alg.parse(it).size } }} lượt")
    }
}
