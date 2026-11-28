package htlong.xiii.rubiklearning.presentation.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import htlong.xiii.rubiklearning.domain.library.AlgSet
import htlong.xiii.rubiklearning.domain.practice.Leitner
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.domain.usecase.GradeCardUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePlaybackSpeedUseCase
import htlong.xiii.rubiklearning.domain.usecase.ObservePracticeDeckUseCase
import htlong.xiii.rubiklearning.domain.usecase.PracticeCard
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
import kotlin.random.Random

data class PracticeUiState(
    val loading: Boolean = true,
    val sets: List<AlgSet> = emptyList(),
    val selected: AlgSet? = null,
    val stats: Leitner.Stats = Leitner.Stats(0, 0, 0),
    val card: PracticeCard? = null,
    val revealed: Boolean = false,
    val player: PlayerState = PlayerState(),
    val speed: PlaybackSpeed = PlaybackSpeed.NORMAL,
)

/**
 * Luyện tập: hiện một tình huống, người học tự nhớ công thức rồi lật đáp án và tự chấm.
 * Thẻ được chọn theo hộp Leitner nên công thức hay quên được hỏi lại thường xuyên hơn.
 */
class PracticeViewModel(
    observeDeck: ObservePracticeDeckUseCase,
    private val gradeCard: GradeCardUseCase,
    private val prepareAlgorithm: PrepareAlgorithmUseCase,
    observeSpeed: ObservePlaybackSpeedUseCase,
    private val setSpeed: SetPlaybackSpeedUseCase,
    private val random: Random = Random.Default,
) : ViewModel() {

    val player = PlayerController()

    private data class Session(
        val selected: AlgSet? = null,
        val currentId: String? = null,
        val revealed: Boolean = false,
    )

    private val session = MutableStateFlow(Session())
    private val deck = MutableStateFlow<List<PracticeCard>?>(null)
    private val speed = MutableStateFlow(PlaybackSpeed.NORMAL)

    val state: StateFlow<PracticeUiState> = combine(deck, session, player.state, speed) { d, s, p, sp ->
        if (d == null) return@combine PracticeUiState(player = p, speed = sp)
        val sets = AlgSet.entries.filter { set -> d.any { it.item.group.set == set } }
        val pool = d.filter { it.item.group.set == s.selected }
        PracticeUiState(
            loading = false,
            sets = sets,
            selected = s.selected,
            stats = Leitner.stats(pool) { it.box },
            card = pool.firstOrNull { it.item.algorithm.id == s.currentId },
            revealed = s.revealed,
            player = p,
            speed = sp,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PracticeUiState())

    init {
        viewModelScope.launch { observeSpeed().collect { speed.value = it } }
        viewModelScope.launch {
            observeDeck().collect { cards ->
                deck.value = cards
                // Lần đầu: chọn bộ 2 bước nếu có (bộ hợp với người mới học), không thì bộ đầu tiên.
                if (session.value.selected == null) {
                    val sets = AlgSet.entries.filter { set -> cards.any { it.item.group.set == set } }
                    session.update { it.copy(selected = if (AlgSet.TWO_LOOK in sets) AlgSet.TWO_LOOK else sets.firstOrNull()) }
                }
                // Chấm điểm làm bộ thẻ phát lại; chỉ chọn thẻ mới khi chưa có thẻ hợp lệ.
                if (pool().none { it.item.algorithm.id == session.value.currentId }) next()
            }
        }
    }

    fun select(set: AlgSet) {
        if (set == session.value.selected) return
        session.update { it.copy(selected = set, currentId = null) }
        next()
    }

    fun reveal() = session.update { it.copy(revealed = true) }

    fun grade(knew: Boolean) {
        val id = session.value.currentId ?: return
        viewModelScope.launch {
            gradeCard(id, knew)
            next()
        }
    }

    fun skip() = next()

    fun setSpeed(value: PlaybackSpeed) {
        speed.value = value
        viewModelScope.launch { setSpeed.invoke(value) }
    }

    private fun pool() = deck.value.orEmpty().filter { it.item.group.set == session.value.selected }

    private fun next() {
        val previous = pool().firstOrNull { it.item.algorithm.id == session.value.currentId }
        val card = Leitner.pick(pool(), { it.box }, previous, random)
        session.update { it.copy(currentId = card?.item?.algorithm?.id, revealed = false) }
        if (card != null) {
            val a = card.item.algorithm
            val r = prepareAlgorithm(card.item.chosenAlg, a.prefix)
            if (r is PrepareAlgorithmUseCase.Result.Ready) player.load(r.playback, a.mask)
        }
    }
}
