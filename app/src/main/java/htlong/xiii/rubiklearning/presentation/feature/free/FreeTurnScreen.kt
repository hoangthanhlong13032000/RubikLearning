package htlong.xiii.rubiklearning.presentation.feature.free

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.cube.MoveBase
import htlong.xiii.rubiklearning.presentation.components.CubeScaffold
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import htlong.xiii.rubiklearning.presentation.components.player.AnimatedCube

/** Màn có trạng thái: lấy ViewModel và nối sự kiện. */
@Composable
fun FreeTurnScreen(viewModel: FreeTurnViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player = viewModel.player
    CubeScaffold(
        cube = { m -> AnimatedCube(state.player, state.speed, player::onTurnFinished, m) },
    ) {
        FreeTurnControls(state, viewModel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreeTurnControls(state: FreeTurnUiState, vm: FreeTurnViewModel) {
    val player = vm.player
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (state.player.isSolved) "Khối đã giải" else "Khối đang bị xáo",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        state.scramble?.let {
            Text("Xáo: $it", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }

        // ---- Phát công thức ----
        OutlinedTextField(
            value = state.algInput,
            onValueChange = vm::onAlgInputChange,
            label = { Text("Công thức, vd. R U R' U'") },
            singleLine = true,
            isError = state.algError != null,
            supportingText = state.algError?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { vm.loadAlgorithm() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::loadAlgorithm) { Text("Dựng tình huống") }
            if (state.player.playback != null) TextButton(onClick = vm::closeAlgorithm) { Text("Đóng") }
        }
        state.player.playback?.let { pb ->
            AlgorithmPlayer(
                pb, state.player.isPlaying, state.speed,
                onRestart = player::restart, onBack = player::stepBack, onTogglePlay = player::togglePlay,
                onForward = player::stepForward, onSpeedChange = vm::setSpeed,
            )
        }

        HorizontalDivider()

        // ---- Xoay tay ----
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::scramble) { Text("Xáo trộn") }
            OutlinedButton(onClick = vm::resetCube) { Text("Về khối đã giải") }
        }
        for (notation in listOf(1, -1, 2)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (base in MOVE_BUTTONS) {
                    val mv = Move.of(base, notation)
                    OutlinedButton(onClick = { vm.turn(mv) }) { Text(mv.name, fontFamily = FontFamily.Monospace) }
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
