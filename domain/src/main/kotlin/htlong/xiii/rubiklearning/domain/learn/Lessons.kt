package htlong.xiii.rubiklearning.domain.learn

import htlong.xiii.rubiklearning.domain.cube.StickerMask

/** Một lộ trình học (vd. Người mới). */
data class Track(
    val id: String,
    val name: String,
    val description: String,
    val lessons: List<Lesson>,
)

/** Một bước trong lộ trình: mục tiêu, phần giải thích và các tình huống mẫu để xem trên khối 3D. */
data class Lesson(
    val id: String,
    val title: String,
    val goal: String,
    val body: List<String>,
    val cases: List<LessonCase>,
)

data class LessonCase(
    val id: String,
    val name: String,
    val alg: String,
    val prefix: String,
    val mask: StickerMask,
)

interface LessonRepository {
    suspend fun tracks(): List<Track>
}
