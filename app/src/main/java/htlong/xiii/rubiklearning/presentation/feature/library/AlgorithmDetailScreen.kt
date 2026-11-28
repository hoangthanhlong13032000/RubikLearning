package htlong.xiii.rubiklearning.presentation.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.presentation.components.CubeScaffold
import htlong.xiii.rubiklearning.presentation.components.SetupCard
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import htlong.xiii.rubiklearning.presentation.components.player.AnimatedCube

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlgorithmDetailScreen(
    onBack: () -> Unit,
    viewModel: AlgorithmDetailViewModel = viewModel(factory = AppViewModelFactory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player = viewModel.player
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.item?.algorithm?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại") }
                },
                actions = {
                    state.item?.let { PinButton(it.pinned, viewModel::togglePinned) }
                },
                // Scaffold ngoài (RubikApp) đã chừa chỗ cho thanh trạng thái; không chừa lần nữa.
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            )
        },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { inner ->
        val item = state.item
        when {
            state.notFound -> Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy trường hợp này.")
            }
            item == null -> Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            else -> CubeScaffold(
                modifier = Modifier.padding(inner),
                cube = { m -> AnimatedCube(state.player, state.speed, player::onTurnFinished, m) },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.group.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    state.showingSetup?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Đang xem setup", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = viewModel::showAlgorithm) { Text("Quay lại công thức") }
                        }
                    }
                    state.player.playback?.let { pb ->
                        AlgorithmPlayer(
                            pb, state.player.isPlaying, state.speed,
                            onRestart = player::restart, onBack = player::stepBack, onTogglePlay = player::togglePlay,
                            onForward = player::stepForward, onSpeedChange = viewModel::setSpeed,
                            title = if (state.showingSetup != null) "Setup" else "Công thức",
                        )
                    }
                    item.algorithm.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

                    SetupCard(
                        prefix = item.algorithm.prefix,
                        chosenSetup = item.chosenSetup,
                        shortSetup = item.shortSetup,
                        onPreview = viewModel::previewSetup,
                    )

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Đã thuộc", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Switch(checked = item.learned, onCheckedChange = viewModel::toggleLearned)
                    }

                    if (item.algorithm.algs.size > 1) {
                        Text("${item.algorithm.algs.size} cách xoay · chọn cách hợp tay, app sẽ nhớ và dùng nó ở mọi nơi", style = MaterialTheme.typography.titleSmall)
                        Column(Modifier.selectableGroup()) {
                            item.algorithm.algs.forEach { alg ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .selectable(selected = alg == item.chosenAlg, onClick = { viewModel.choose(alg) }, role = Role.RadioButton)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = alg == item.chosenAlg, onClick = null)
                                    Text(alg, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
