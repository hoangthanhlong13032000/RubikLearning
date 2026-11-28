package htlong.xiii.rubiklearning.domain.cube

/**
 * Nhóm ô màu cần nhìn trong một bước học. Ô không thuộc nhóm được tô xám để người học tập trung.
 *
 * Quy tắc dựa trên **vị trí gốc** của viên ([home], lúc khối đã giải với trắng trên) và **hướng gốc** của ô
 * ([stickerNormal], trong hệ toạ độ của viên), nên không đổi khi khối bị xoay hay xáo.
 * Nhắc lại: trục y hướng xuống, nên tầng trắng là y = -1 và tầng vàng là y = +1.
 */
enum class StickerMask {
    /** Hiện tất cả. */
    ALL,
    /** Chữ thập trắng: các tâm và 4 cạnh trắng. */
    CROSS,
    /** Tầng trắng đầy đủ. */
    FIRST_LAYER,
    /** Hai tầng đầu (trắng và giữa). */
    F2L,
    /** Hai tầng đầu + các ô vàng của 4 cạnh tầng vàng. */
    YELLOW_CROSS,
    /** Hai tầng đầu + mọi ô vàng (nhận dạng OLL). */
    OLL,
    /** Hai tầng đầu + các cạnh tầng vàng (đủ màu). */
    LL_EDGES;

    fun shows(home: Vec3, stickerNormal: Vec3): Boolean {
        val zeros = listOf(home.x, home.y, home.z).count { it == 0 }
        val isCenter = zeros == 2
        val isEdge = zeros == 1
        val firstTwoLayers = home.y <= 0
        val yellowSticker = stickerNormal.y == 1
        return when (this) {
            ALL -> true
            CROSS -> isCenter || (isEdge && home.y == -1)
            FIRST_LAYER -> isCenter || home.y == -1
            F2L -> isCenter || firstTwoLayers
            YELLOW_CROSS -> isCenter || firstTwoLayers || (isEdge && yellowSticker)
            OLL -> firstTwoLayers || yellowSticker
            LL_EDGES -> isCenter || firstTwoLayers || isEdge
        }
    }
}
