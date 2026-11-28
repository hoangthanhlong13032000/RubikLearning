package htlong.xiii.rubiklearning.domain.library

import htlong.xiii.rubiklearning.domain.cube.StickerMask
import kotlinx.coroutines.flow.Flow

/** Bộ công thức lớn, dùng làm bộ lọc trong thư viện. Thứ tự khai báo = thứ tự học. */
enum class AlgSet(val title: String) {
    TRIGGER("Cơ bản"),
    TWO_LOOK("2 bước"),
    F2L("F2L"),
    OLL("OLL"),
    PLL("PLL"),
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
    suspend fun chooseAlg(algorithmId: String, alg: String)
}

/** Một trường hợp kèm trạng thái của người dùng, như thư viện hiển thị. */
data class LibraryItem(
    val algorithm: Algorithm,
    val group: AlgGroup,
    val chosenAlg: String,
    val learned: Boolean,
)
