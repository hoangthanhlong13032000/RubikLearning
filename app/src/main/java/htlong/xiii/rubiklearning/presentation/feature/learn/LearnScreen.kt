package htlong.xiii.rubiklearning.presentation.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.presentation.components.CubeScaffold
import htlong.xiii.rubiklearning.presentation.components.player.AlgorithmPlayer
import htlong.xiii.rubiklearning.presentation.components.player.AnimatedCube

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(viewModel: LearnViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lesson = state.lesson
    if (state.loading || lesson == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val player = viewModel.player
    val lessons = state.track?.lessons.orEmpty()

    Column(Modifier.fillMaxSize()) {
        // Lộ trình chỉ hiện khi có nhiều hơn một.
        if (state.tracks.size > 1) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.tracks.forEachIndexed { i, t ->
                    FilterChip(selected = i == state.trackIndex, onClick = { viewModel.selectTrack(i) }, label = { Text(t.name) })
                }
            }
        }
        PrimaryScrollableTabRow(selectedTabIndex = state.lessonIndex, edgePadding = 16.dp) {
            lessons.forEachIndexed { i, l ->
                Tab(
                    selected = i == state.lessonIndex,
                    onClick = { viewModel.selectLesson(i) },
                    text = { Text(l.title.substringBefore('.').trim().let { n -> "Bước $n" }) },
                )
            }
        }

        CubeScaffold(
            cube = { m -> AnimatedCube(state.player, state.speed, player::onTurnFinished, m) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
                    Text(
                        "Mục tiêu: ${lesson.goal}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Text("Tình huống mẫu", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lesson.cases.forEachIndexed { i, c ->
                        FilterChip(selected = i == state.caseIndex, onClick = { viewModel.selectCase(i) }, label = { Text(c.name) })
                    }
                }
                state.player.playback?.let { pb ->
                    AlgorithmPlayer(
                        pb, state.player.isPlaying, state.speed,
                        onRestart = player::restart, onBack = player::stepBack, onTogglePlay = player::togglePlay,
                        onForward = player::stepForward, onSpeedChange = viewModel::setSpeed,
                    )
                }

                lesson.body.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { viewModel.selectLesson(state.lessonIndex - 1) }, enabled = state.hasPrevLesson) {
                        Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null)
                        Text("Bài trước")
                    }
                    OutlinedButton(onClick = { viewModel.selectLesson(state.lessonIndex + 1) }, enabled = state.hasNextLesson) {
                        Text("Bài sau")
                        Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
                    }
                }
            }
        }
    }
}
