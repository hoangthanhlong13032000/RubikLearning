package htlong.xiii.rubiklearning.data.content

import android.content.Context
import htlong.xiii.rubiklearning.domain.learn.LessonRepository
import htlong.xiii.rubiklearning.domain.learn.Track
import htlong.xiii.rubiklearning.domain.library.AlgGroup
import htlong.xiii.rubiklearning.domain.library.Algorithm
import htlong.xiii.rubiklearning.domain.library.AlgorithmRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Nội dung đi kèm app, đọc từ assets một lần rồi giữ trong bộ nhớ. */
class AssetContentRepository(context: Context) : AlgorithmRepository, LessonRepository {

    private val assets = context.applicationContext.assets
    private val lock = Mutex()
    private var library: ContentJson.Library? = null
    private var tracks: List<Track>? = null

    override suspend fun groups(): List<AlgGroup> = library().groups
    override suspend fun algorithms(): List<Algorithm> = library().algorithms

    override suspend fun tracks(): List<Track> = lock.withLock {
        tracks ?: ContentJson.parseTracks(read("lessons.json")).also { tracks = it }
    }

    private suspend fun library(): ContentJson.Library = lock.withLock {
        library ?: ContentJson.parseLibrary(read("algorithms.json")).also { library = it }
    }

    private suspend fun read(name: String): String = withContext(Dispatchers.IO) {
        assets.open(name).bufferedReader().use { it.readText() }
    }
}
