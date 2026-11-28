package htlong.xiii.rubiklearning.presentation.feature.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.presentation.components.CubeScaffold
import htlong.xiii.rubiklearning.presentation.components.SetupCard
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import htlong.xiii.rubiklearning.presentation.components.player.AnimatedCube

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(viewModel: PracticeViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val player = viewModel.player
    val card = state.card

    CubeScaffold(
        header = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                state.sets.forEach { set ->
                    FilterChip(selected = set == state.selected, onClick = { viewModel.select(set) }, label = { Text(set.title) })
                }
            }
            Text(
                "Mới ${state.stats.new} · Đang học ${state.stats.learning} · Đã vững ${state.stats.solid}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        cube = { m -> AnimatedCube(state.player, state.speed, player::onTurnFinished, m) },
    ) {
        if (card == null) {
            Text("Bộ này chưa có công thức nào.", style = MaterialTheme.typography.bodyLarge)
            return@CubeScaffold
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(card.item.group.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("Công thức cho tình huống này là gì?", style = MaterialTheme.typography.titleLarge)

            if (!state.revealed) {
                Text(
                    "Nhìn khối, thử nhớ lại hoặc xoay trên khối thật, rồi bấm để xem đáp án.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = viewModel::reveal, modifier = Modifier.fillMaxWidth()) { Text("Hiện công thức") }
                TextButton(onClick = viewModel::skip, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Bỏ qua") }
            } else {
                Text(card.item.algorithm.name, style = MaterialTheme.typography.titleMedium)
                Text(card.item.chosenAlg, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.headlineSmall)
                card.item.algorithm.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                SetupCard(prefix = card.item.algorithm.prefix, chosenSetup = card.item.chosenSetup, shortSetup = card.item.shortSetup)
                state.player.playback?.let { pb ->
                    AlgorithmPlayer(
                        pb, state.player.isPlaying, state.speed,
                        onRestart = player::restart, onBack = player::stepBack, onTogglePlay = player::togglePlay,
                        onForward = player::stepForward, onSpeedChange = viewModel::setSpeed,
                    )
                }
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = { viewModel.grade(knew = false) }, modifier = Modifier.weight(1f)) { Text("Chưa nhớ") }
                    FilledTonalButton(onClick = { viewModel.grade(knew = true) }, modifier = Modifier.weight(1f)) { Text("Đã nhớ") }
                }
            }
            Text(
                "Công thức trả lời \"Chưa nhớ\" sẽ được hỏi lại thường xuyên hơn; trả lời \"Đã nhớ\" nhiều lần thì thưa dần.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
