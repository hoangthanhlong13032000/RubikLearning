package htlong.xiii.rubiklearning.presentation.feature.solve

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.domain.cube.Alg
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Facelets
import htlong.xiii.rubiklearning.presentation.components.CubeScaffold
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import htlong.xiii.rubiklearning.presentation.components.player.AnimatedCube
import htlong.xiii.rubiklearning.presentation.theme.StickerColors

@Composable
fun SolveScreen(viewModel: SolveViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.solution == null) Editor(state, viewModel) else SolutionView(state, viewModel)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Editor(state: SolveUiState, vm: SolveViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Giải khối của bạn", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Cầm khối với tâm trắng ở trên và tâm xanh lá hướng về phía mình. Chọn một màu rồi chạm vào các ô để tô giống khối thật. " +
                "Mặt trên tô khi nhìn từ trên xuống (mặt trước ở phía dưới hình); mặt dưới tô khi lật khối nhìn từ dưới lên (mặt trước ở phía trên hình).",
            style = MaterialTheme.typography.bodyMedium,
        )

        // Bảng màu
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Face.entries.forEach { f ->
                val selected = f == state.brush
                Surface(
                    color = StickerColors.of(f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(if (selected) 44.dp else 36.dp)
                        .clip(CircleShape)
                        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color(0x40000000), CircleShape)
                        .clickable { vm.pickBrush(f) }
                        .semantics {
                            contentDescription = "Màu ${Facelets.COLOR_NAME[f]}"
                            this.selected = selected
                        },
                ) {}
            }
        }

        CubeNetEditor(state.colors, vm::paint, Modifier.fillMaxWidth())
        Text("Đã tô ${state.filled}/54 ô", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        state.errors.forEach { err ->
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::solve, enabled = !state.solving) {
                if (state.solving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Giải")
            }
            OutlinedButton(onClick = vm::randomize) { Text("Thử với khối xáo ngẫu nhiên") }
            TextButton(onClick = vm::clear) { Text("Xoá hết") }
        }
    }
}

@Composable
private fun SolutionView(state: SolveUiState, vm: SolveViewModel) {
    val solution = state.solution ?: return
    val player = vm.player
    CubeScaffold(
        cube = { m -> AnimatedCube(state.player, state.speed, player::onTurnFinished, m) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Lời giải · ${solution.length} lượt", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = vm::edit) { Text("Sửa màu") }
            }
            state.player.playback?.let { pb ->
                AlgorithmPlayer(
                    pb, state.player.isPlaying, state.speed,
                    onRestart = player::restart, onBack = player::stepBack, onTogglePlay = player::togglePlay,
                    onForward = player::stepForward, onSpeedChange = vm::setSpeed,
                )
            }
            Text("Các bước (chạm để nhảy tới)", style = MaterialTheme.typography.titleSmall)
            solution.steps.forEachIndexed { i, step ->
                val current = i == state.currentStep
                Surface(
                    color = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { vm.jumpToStep(i) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${i + 1}. ${step.title}", style = MaterialTheme.typography.titleSmall)
                        Text(Alg.toString(step.moves), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                        step.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}
