package htlong.xiii.rubiklearning.domain.library

import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import kotlinx.coroutines.flow.Flow

/** Bộ công thức lớn, dùng làm bộ lọc trong thư viện. Thứ tự khai báo = thứ tự học. */
enum class AlgSet(val title: String) {
    TRIGGER("Cơ bản"),
    TWO_LOOK("2 bước"),
    F2L("F2L"),
    OLL("OLL"),
    PLL("PLL"),
    COLL("COLL"),
    WV("WV"),
}

/** Một nhóm trường hợp trong một bộ (vd. "OLL · Hình chữ T"). */
data class AlgGroup(
    val id: String,
    val set: AlgSet,
    val name: String,
)

/**
 * Một trường hợp và các cách xoay nó. [algs] có ít nhất một phần tử; phần tử đầu là cách mặc định.
 * Tình huống được dựng bằng cách xoay cả khối theo [prefix] rồi chạy ngược công thức.
 */
data class Algorithm(
    val id: String,
    val groupId: String,
    val name: String,
    val algs: List<String>,
    val prefix: String,
    val mask: StickerMask,
    val note: String? = null,
    /**
     * Chuỗi xoay ngắn để tạo tình huống từ khối đã giải (cầm theo [prefix]), nếu có. Có thể cần chỉnh U
     * trước khi làm công thức. Khác với [setupFor], vốn là công thức chạy ngược nên khớp tuyệt đối.
     */
    val setup: String? = null,
) {
    init {
        require(algs.isNotEmpty()) { "$id không có công thức nào" }
    }
}

/** Nguồn dữ liệu thư viện (chỉ đọc). */
interface AlgorithmRepository {
    suspend fun groups(): List<AlgGroup>
    suspend fun algorithms(): List<Algorithm>
}

/** Tiến độ học của người dùng: trường hợp nào đã thuộc, chọn cách xoay nào. */
interface ProgressRepository {
    val learned: Flow<Set<String>>
    /** id trường hợp → công thức đã chọn (nếu khác mặc định). */
    val chosenAlgs: Flow<Map<String, String>>
    suspend fun setLearned(algorithmId: String, learned: Boolean)
    /** Trường hợp được ghim lên đầu thư viện để học tiếp. */
    val pinned: Flow<Set<String>>
    suspend fun setPinned(algorithmId: String, pinned: Boolean)
    suspend fun chooseAlg(algorithmId: String, alg: String)
}

/** Một trường hợp kèm trạng thái của người dùng, như thư viện hiển thị. */
data class LibraryItem(
    val algorithm: Algorithm,
    val group: AlgGroup,
    val chosenAlg: String,
    val learned: Boolean,
    val pinned: Boolean = false,
) {
    /** Setup khớp tuyệt đối với cách đang chọn: làm setup này rồi làm [chosenAlg] là khối về đã giải. */
    val chosenSetup: String get() = setupFor(chosenAlg)

    /** Setup ngắn trong dữ liệu, chỉ khi nó khác [chosenSetup] (không thì hiện hai lần cùng một chuỗi). */
    val shortSetup: String? get() = algorithm.setup?.takeIf { Alg.normalize(it) != chosenSetup }
}

/** Chuỗi xoay tạo ra tình huống mà [alg] giải: chạy ngược [alg] (đã rút gọn). */
fun setupFor(alg: String): String = Alg.toString(Alg.simplify(Alg.invert(Alg.parse(alg))))
