package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.CubeState
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Công cụ soạn dữ liệu (không phải test thường): đọc bộ COLL và WV trong dữ liệu của repo mẫu (sdb.js),
 * kiểm chứng từng công thức và setup trên khối mô phỏng, rồi in ra các dòng JSON để thêm vào algorithms.json.
 *
 *   ./gradlew :data:testDebugUnitTest --tests '*CollWvImportTool*' -Dimport.sdb=.../sdb.js -Dimport.out=out.txt
 */
class CollWvImportTool {

    private val start = CubeState.SOLVED.apply("z2")

    private val COLL_GROUPS = linkedMapOf(
        "Sune" to ("coll-sune" to "Sune"), "Anti Sune" to ("coll-antisune" to "Antisune"), "H" to ("coll-h" to "H"),
        "Pi" to ("coll-pi" to "Pi"), "U" to ("coll-u" to "U"), "T" to ("coll-t" to "T"), "L" to ("coll-l" to "L"),
    )

    @Test fun `nhập COLL và WV`() {
        val sdb = System.getProperty("import.sdb")
        val out = System.getProperty("import.out")
        assumeTrue("chỉ chạy khi có -Dimport.sdb và -Dimport.out", sdb != null && out != null)

        val text = File(sdb!!).readText()
        val raw = Regex("""const data = (\{.*?\});\s*\n""", RegexOption.DOT_MATCHES_ALL).find(text)!!.groupValues[1]
        val sets = Json.parseToJsonElement(raw).jsonObject["sets"]!!.jsonObject

        val groups = mutableListOf<String>()
        val algs = mutableListOf<String>()
        val report = mutableListOf<String>()

        COLL_GROUPS.values.forEach { (id, label) -> groups += """    { "id": "$id", "set": "COLL", "name": "COLL · $label" }""" }
        groups += """    { "id": "wv", "set": "WV", "name": "WV · Đưa cặp cuối vào khe và lật luôn các góc vàng" }"""

        var collNo = 0
        for (c in sets["coll"]!!.jsonArray.map { it.jsonObject }) {
            val (gid, label) = COLL_GROUPS.getValue(c.str("g"))
            val num = c.str("n").substringAfterLast(' ')
            collNo++
            val line = importCase(
                c, id = "coll-%02d".format(collNo), group = gid, name = "$label $num", mask = "ALL",
                isCase = ContentChecks::isCollCase, done = ContentChecks::collDone,
                key = { moves -> ContentChecks.collKey(start, Alg.invert(moves)) }, report = report,
            )
            line?.let { algs += it }
        }
        for (c in sets["wv"]!!.jsonArray.map { it.jsonObject }) {
            val num = c.str("n").substringAfterLast(' ').toInt()
            val line = importCase(
                c, id = "wv-%02d".format(num), group = "wv", name = "WV $num", mask = "OLL",
                isCase = ContentChecks::isWvCase, done = ContentChecks::wvDone,
                key = { moves -> ContentChecks.wvKey(start.apply(Alg.invert(moves))) }, report = report,
            )
            line?.let { algs += it }
        }
        File(out!!).writeText("GROUPS\n" + groups.joinToString(",\n") + "\nALGORITHMS\n" + algs.joinToString(",\n") + "\nREPORT\n" + report.joinToString("\n") + "\n")
        println("COLL+WV: ${algs.size} trường hợp, ${report.size} công thức/setup bị loại")
    }

    private fun JsonObject.str(k: String) = this[k]!!.jsonPrimitive.content

    /** Kiểm chứng một trường hợp; trả về dòng JSON hoặc null nếu không còn công thức nào hợp lệ. */
    private fun importCase(
        c: JsonObject, id: String, group: String, name: String, mask: String,
        isCase: (CubeState) -> Boolean, done: (CubeState) -> Boolean,
        key: (List<htlong.xiii.rubiklearning.domain.cube.Move>) -> String, report: MutableList<String>,
    ): String? {
        val candidates = c["a"]!!.jsonArray[0].jsonArray.map { it.jsonPrimitive.content }
        var mainKey: String? = null
        val kept = mutableListOf<String>()
        for (alg in candidates) {
            val moves = try { Alg.parse(alg) } catch (e: Alg.ParseException) { report += "$id BỎ [$alg] ký hiệu lạ"; continue }
            val case = start.apply(Alg.invert(moves))
            val reason = when {
                !ContentChecks.yellowOnTop(case) -> "khối bị lật"
                !isCase(ContentChecks.normalized(case)) -> "không phải tình huống của bộ này"
                !done(case.apply(moves)) -> "không giải xong"
                else -> null
            }
            if (reason != null) { report += "$id BỎ [$alg] $reason"; continue }
            val k = key(moves)
            if (mainKey == null) mainKey = k
            val norm = Alg.normalize(alg)
            val body = norm.replace(Regex("^(y2|y'|y) "), "")
            when {
                k != mainKey -> report += "$id BỎ [$alg] giải trường hợp khác"
                norm in kept -> Unit
                body != norm && body in kept -> report += "$id BỎ [$alg] chỉ khác ở lượt xoay cả khối đầu tiên"
                else -> kept += norm
            }
        }
        if (kept.isEmpty()) { report += "$id: không còn công thức hợp lệ"; return null }
        val setup = c.str("s").takeIf { s ->
            runCatching { ContentChecks.solvesAfterSetup("z2", s, kept.first(), done) }.getOrDefault(false)
        }?.let(Alg::normalize)
        if (setup == null) report += "$id BỎ setup [${c.str("s")}]"
        val list = kept.joinToString(", ") { "\"$it\"" }
        val setupJson = setup?.let { """, "setup": "$it"""" } ?: ""
        return """    { "id": "$id", "group": "$group", "name": "$name", "algs": [$list], "prefix": "z2", "mask": "$mask"$setupJson }"""
    }
}
