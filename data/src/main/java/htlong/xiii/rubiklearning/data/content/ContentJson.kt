package htlong.xiii.rubiklearning.data.content

import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.learn.Lesson
import htlong.xiii.rubiklearning.domain.learn.LessonCase
import htlong.xiii.rubiklearning.domain.learn.Track
import htlong.xiii.rubiklearning.domain.library.AlgGroup
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.library.Algorithm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Đọc nội dung (thư viện công thức, bài học) từ JSON và chuyển sang model của domain.
 * Thuần Kotlin, không cần Context, để test đọc thẳng file trong assets.
 */
object ContentJson {

    private val json = Json { ignoreUnknownKeys = true }

    data class Library(val groups: List<AlgGroup>, val algorithms: List<Algorithm>)

    fun parseLibrary(text: String): Library {
        val dto = json.decodeFromString<LibraryDto>(text)
        val groups = dto.groups.map { AlgGroup(it.id, AlgSet.valueOf(it.set), it.name) }
        val groupIds = groups.map { it.id }.toSet()
        val algorithms = dto.algorithms.map {
            require(it.group in groupIds) { "${it.id}: nhóm \"${it.group}\" không tồn tại" }
            Algorithm(it.id, it.group, it.name, it.algs, it.prefix, StickerMask.valueOf(it.mask), it.note, it.setup)
        }
        return Library(groups, algorithms)
    }

    fun parseTracks(text: String): List<Track> = json.decodeFromString<LessonsDto>(text).tracks.map { t ->
        Track(t.id, t.name, t.description, t.lessons.map { l ->
            Lesson(l.id, l.title, l.goal, l.body, l.cases.map { c ->
                LessonCase(c.id, c.name, c.alg, c.prefix, StickerMask.valueOf(c.mask))
            })
        })
    }

    // ---- DTO: hình dạng của file JSON, tách khỏi model domain ----

    @Serializable private data class LibraryDto(val groups: List<GroupDto>, val algorithms: List<AlgorithmDto>)
    @Serializable private data class GroupDto(val id: String, val set: String, val name: String)
    @Serializable private data class AlgorithmDto(
        val id: String,
        val group: String,
        val name: String,
        val algs: List<String>,
        val prefix: String = "",
        val mask: String = "ALL",
        val note: String? = null,
        val setup: String? = null,
    )

    @Serializable private data class LessonsDto(val tracks: List<TrackDto>)
    @Serializable private data class TrackDto(val id: String, val name: String, val description: String, val lessons: List<LessonDto>)
    @Serializable private data class LessonDto(
        val id: String,
        val title: String,
        val goal: String,
        val body: List<String>,
        val cases: List<CaseDto>,
    )
    @Serializable private data class CaseDto(
        val id: String,
        val name: String,
        val alg: String,
        @SerialName("prefix") val prefix: String = "",
        val mask: String = "ALL",
    )
}
