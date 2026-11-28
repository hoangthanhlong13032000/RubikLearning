package htlong.xiii.rubiklearning.presentation.feature.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.learn.Lesson
import htlong.xiii.rubiklearning.domain.learn.Track
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.usecase.GetTracksUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.PrepareAlgorithmUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.presentation.components.player.PlayerController
import htlong.xiii.rubiklearning.presentation.components.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LearnUiState(
    val loading: Boolean = true,
    val tracks: List<Track> = emptyList(),
    val trackIndex: Int = 0,
    val lessonIndex: Int = 0,
    val caseIndex: Int = 0,
    val player: PlayerState = PlayerState(),
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
) {
    val track: Track? get() = tracks.getOrNull(trackIndex)
    val lesson: Lesson? get() = track?.lessons?.getOrNull(lessonIndex)
    val hasPrevLesson: Boolean get() = lessonIndex > 0
    val hasNextLesson: Boolean get() = track?.let { lessonIndex < it.lessons.lastIndex } ?: false
}

/** Học theo lộ trình: chọn bài, chọn tình huống mẫu, xem lời giải trên khối 3D. */
class LearnViewModel(
    private val getTracks: GetTracksUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
) : ViewModel() {

    val player = PlayerController()

    private data class Selection(
        val loading: Boolean = true,
        val tracks: List<Track> = emptyList(),
        val track: Int = 0,
        val lesson: Int = 0,
        val case: Int = 0,
    )

    private val selection = MutableStateFlow(Selection())
    private val speed = MutableStateFlow(PlaybackSpeed.NORMAL)

    val state: StateFlow<LearnUiState> = combine(selection, player.state, speed) { sel, p, s ->
        LearnUiState(sel.loading, sel.tracks, sel.track, sel.lesson, sel.case, p, s)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LearnUiState())

    init {
        viewModelScope.launch { observeSpeed().collect { speed.value = it } }
        viewModelScope.launch {
            selection.update { it.copy(loading = false, tracks = getTracks()) }
            loadCase()
        }
    }

    fun selectTrack(index: Int) {
        selection.update { it.copy(track = index, lesson = 0, case = 0) }
        loadCase()
    }

    fun selectLesson(index: Int) {
        val count = state.value.track?.lessons?.size ?: return
        if (index !in 0 until count) return
        selection.update { it.copy(lesson = index, case = 0) }
        loadCase()
    }

    fun selectCase(index: Int) {
        selection.update { it.copy(case = index) }
        loadCase()
    }

    fun setSpeed(value: PlaybackSpeed) {
        speed.value = value
        viewModelScope.launch { setSpeed.invoke(value) }
    }

    private fun loadCase() {
        val sel = selection.value
        val case = sel.tracks.getOrNull(sel.track)?.lessons?.getOrNull(sel.lesson)?.cases?.getOrNull(sel.case) ?: return
        val r = prepareAlgorithm(case.alg, case.prefix)
        if (r is PrepareAlgorithmUseCase.Result.Ready) player.load(r.playback, case.mask)
    }
}
