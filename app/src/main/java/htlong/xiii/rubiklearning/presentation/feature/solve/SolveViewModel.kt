package htlong.xiii.rubiklearning.presentation.feature.solve

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Facelets
import htlong.xiii.rubiklearning.domain.player.Playback
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.solver.Solution
import htlong.xiii.rubiklearning.domain.usecase.GenerateScrambleUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SetPlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.SolveCubeUseCase
import htlong.xiii.rubiklearning.presentation.components.player.PlayerController
import htlong.xiii.rubiklearning.presentation.components.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SolveUiState(
    /** 9 ô mỗi mặt theo thứ tự hình trải; null là chưa tô. Ô giữa (tâm) luôn có màu. */
    val colors: Map<Face, List<Face?>> = emptyColors(),
    val brush: Face = Face.U,
    val errors: List<String> = emptyList(),
    val solving: Boolean = false,
    val solution: Solution? = null,
    val player: PlayerState = PlayerState(),
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
) {
    val filled: Int get() = colors.values.sumOf { l -> l.count { it != null } }

    /** Lượt bắt đầu của từng đoạn trong lời giải, để biết đang ở đoạn nào. */
    val stepStarts: List<Int> get() = solution?.steps?.runningFold(0) { acc, s -> acc + s.moves.size }?.dropLast(1).orEmpty()

    val currentStep: Int get() {
        val index = player.playback?.index ?: return 0
        // Đứng đúng ở đầu đoạn k nghĩa là sắp xoay đoạn k; đã xoay hết thì là đoạn cuối.
        return stepStarts.indexOfLast { it <= index }.coerceAtLeast(0)
    }
}

/** Hình trải chỉ có 6 tâm, các ô khác chưa tô. */
fun emptyColors(): Map<Face, List<Face?>> = Face.entries.associateWith { f -> List(9) { i -> if (i == 4) f else null } }

/** Giải khối: người dùng tô màu khối thật lên hình trải, app kiểm tra rồi chỉ lời giải từng đoạn trên khối 3D. */
class SolveViewModel(
    private val solveCube: SolveCubeUseCase,
    private val generateScramble: GenerateScrambleUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
) : ViewModel() {

    val player = PlayerController()

    private data class Editor(
        val colors: Map<Face, List<Face?>> = emptyColors(),
        val brush: Face = Face.U,
        val errors: List<String> = emptyList(),
        val solving: Boolean = false,
        val solution: Solution? = null,
    )

    private val editor = MutableStateFlow(Editor())
    private val speed = MutableStateFlow(PlaybackSpeed.NORMAL)

    val state: StateFlow<SolveUiState> = combine(editor, player.state, speed) { e, p, s ->
        SolveUiState(e.colors, e.brush, e.errors, e.solving, e.solution, p, s)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SolveUiState())

    init {
        viewModelScope.launch { observeSpeed().collect { speed.value = it } }
    }

    fun pickBrush(face: Face) = editor.update { it.copy(brush = face) }

    /** Tô ô [index] của mặt [face] bằng màu đang chọn; chạm lại ô cùng màu thì xoá. Tâm không đổi được. */
    fun paint(face: Face, index: Int) {
        if (index == 4) return
        editor.update { e ->
            val cells = e.colors.getValue(face).toMutableList()
            cells[index] = if (cells[index] == e.brush) null else e.brush
            e.copy(colors = e.colors + (face to cells), errors = emptyList())
        }
    }

    fun clear() = editor.update { it.copy(colors = emptyColors(), errors = emptyList()) }

    /** Điền sẵn màu của một khối xáo ngẫu nhiên, để thử bộ giải mà không cần khối thật. */
    fun randomize() = editor.update {
        it.copy(colors = Facelets.of(CubeState.SOLVED.apply(generateScramble())), errors = emptyList())
    }

    fun solve() {
        if (editor.value.solving) return
        editor.update { it.copy(solving = true, errors = emptyList()) }
        viewModelScope.launch {
            when (val r = solveCube(editor.value.colors)) {
                is SolveCubeUseCase.Result.Invalid -> editor.update { it.copy(solving = false, errors = r.errors) }
                is SolveCubeUseCase.Result.Solved -> {
                    player.load(Playback(r.start, r.solution.moves))
                    editor.update { it.copy(solving = false, solution = r.solution) }
                }
            }
        }
    }

    /** Quay lại sửa màu (giữ nguyên màu đã tô). */
    fun edit() {
        player.close()
        editor.update { it.copy(solution = null) }
    }

    fun jumpToStep(step: Int) {
        state.value.stepStarts.getOrNull(step)?.let(player::seek)
    }

    fun setSpeed(value: PlaybackSpeed) {
        speed.value = value
        viewModelScope.launch { setSpeed.invoke(value) }
    }
}
