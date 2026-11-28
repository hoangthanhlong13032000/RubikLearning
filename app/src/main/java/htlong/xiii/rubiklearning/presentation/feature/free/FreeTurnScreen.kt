package htlong.xiii.rubiklearning.presentation.feature.free

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.presentation.components.cube.Cube3DView
import htlong.xiii.rubiklearning.presentation.components.cube.TurnAnimation
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import kotlin.math.abs

/** Màn có trạng thái: lấy ViewModel và nối sự kiện. Phần giao diện thuần nằm ở [FreeTurnContent]. */
@Composable
fun FreeTurnScreen(viewModel: FreeTurnViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FreeTurnContent(
        state = state,
        onTurn = viewModel::turn,
        onTurnFinished = viewModel::onTurnFinished,
        onScramble = viewModel::scramble,
        onReset = viewModel::resetCube,
        onAlgInputChange = viewModel::onAlgInputChange,
        onLoadAlg = viewModel::loadAlgorithm,
        onCloseAlg = viewModel::closeAlgorithm,
        onRestart = viewModel::restart,
        onBack = viewModel::stepBack,
        onTogglePlay = viewModel::togglePlay,
        onForward = viewModel::stepForward,
        onSpeedChange = viewModel::setSpeed,
    )
}

@Composable
fun FreeTurnContent(
    state: FreeTurnUiState,
    onTurn: (Move) -> Unit,
    onTurnFinished: (Long) -> Unit,
    onScramble: () -> Unit,
    onReset: () -> Unit,
    onAlgInputChange: (String) -> Unit,
    onLoadAlg: () -> Unit,
    onCloseAlg: () -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onForward: () -> Unit,
    onSpeedChange: (PlaybackSpeed) -> Unit,
) {
    // Mỗi lượt có Animatable riêng (theo turnId) nên lượt mới luôn bắt đầu từ 0, không loé hình.
    val progress = remember(state.turnId) { Animatable(0f) }
    LaunchedEffect(state.turnId) {
        val move = state.turn ?: return@LaunchedEffect
        progress.animateTo(1f, tween(turnDurationMs(move, state.speed), easing = FastOutSlowInEasing))
        onTurnFinished(state.turnId)
    }
    val turn = state.turn?.let { TurnAnimation(it, progress.value) }

    val cube = @Composable { modifier: Modifier ->
        Cube3DView(state.cube, modifier, turn)
    }
    val controls = @Composable { modifier: Modifier ->
        Controls(state, onTurn, onScramble, onReset, onAlgInputChange, onLoadAlg, onCloseAlg,
            onRestart, onBack, onTogglePlay, onForward, onSpeedChange, modifier)
    }

    if (LocalConfiguration.current.screenWidthDp >= 720) {
        Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            cube(Modifier.weight(1f).align(Alignment.CenterVertically))
            controls(Modifier.weight(1f).verticalScroll(rememberScrollState()))
        }
    } else {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            cube(Modifier.widthIn(max = 420.dp).fillMaxWidth())
            controls(Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(
    state: FreeTurnUiState,
    onTurn: (Move) -> Unit,
    onScramble: () -> Unit,
    onReset: () -> Unit,
    onAlgInputChange: (String) -> Unit,
    onLoadAlg: () -> Unit,
    onCloseAlg: () -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onForward: () -> Unit,
    onSpeedChange: (PlaybackSpeed) -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (state.isSolved) "Khối đã giải" else "Khối đang bị xáo",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        state.scramble?.let {
            Text("Xáo: $it", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }

        // ---- Phát công thức ----
        OutlinedTextField(
            value = state.algInput,
            onValueChange = onAlgInputChange,
            label = { Text("Công thức, vd. R U R' U'") },
            singleLine = true,
            isError = state.algError != null,
            supportingText = state.algError?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onLoadAlg() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onLoadAlg) { Text("Dựng tình huống") }
            if (state.playback != null) TextButton(onClick = onCloseAlg) { Text("Đóng") }
        }
        state.playback?.let { pb ->
            AlgorithmPlayer(pb, state.isPlaying, state.speed, onRestart, onBack, onTogglePlay, onForward, onSpeedChange)
        }

        HorizontalDivider()

        // ---- Xoay tay ----
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onScramble) { Text("Xáo trộn") }
            OutlinedButton(onClick = onReset) { Text("Về khối đã giải") }
        }
        for (notation in listOf(1, -1, 2)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (base in MOVE_BUTTONS) {
                    val mv = Move.of(base, notation)
                    OutlinedButton(onClick = { onTurn(mv) }) { Text(mv.name, fontFamily = FontFamily.Monospace) }
                }
            }
        }
        Text(
            "R L U D F B: Phải, Trái, Trên, Dưới, Trước, Sau, xoay 90° theo chiều kim đồng hồ khi nhìn thẳng vào mặt. " +
                "Dấu ' là ngược chiều, số 2 là 180°. Chữ thường (r, f…) xoay 2 lớp; M E S là lớp giữa; x y z xoay cả khối.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val MOVE_BUTTONS = MoveBase.FACES + listOf(MoveBase.M, MoveBase.X, MoveBase.Y)

/** Thời gian quay một lượt: 300 ms cho 90° ở tốc độ Vừa, lượt 180° lâu hơn một chút. */
internal fun turnDurationMs(move: Move, speed: PlaybackSpeed): Int {
    val base = if (abs(move.turns) == 2) 450f else 300f
    return (base / speed.factor).toInt()
}
