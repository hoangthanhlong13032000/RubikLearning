package htlong.xiii.rubiklearning.presentation.components.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import htlong.xiii.rubiklearning.domain.player.Playback
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed

/**
 * Thanh phát công thức: dãy lượt (lượt kế tiếp được tô đậm), các nút ⏮ ◀ ▶/⏸ ▶ và chọn tốc độ.
 * Chỉ hiển thị và phát sự kiện; trạng thái thật nằm trong ViewModel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlgorithmPlayer(
    playback: Playback,
    isPlaying: Boolean,
    speed: PlaybackSpeed,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onForward: () -> Unit,
    onSpeedChange: (PlaybackSpeed) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Công thức",
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text("${playback.index} / ${playback.moves.size}", style = MaterialTheme.typography.labelLarge)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            playback.moves.forEachIndexed { i, mv ->
                val done = i < playback.index
                val next = i == playback.index
                Text(
                    mv.name,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (next) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        next -> MaterialTheme.colorScheme.onPrimary
                        done -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .background(
                            if (next) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onRestart, enabled = playback.canBack) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Về đầu")
            }
            IconButton(onClick = onBack, enabled = playback.canBack && !isPlaying) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Lùi một lượt")
            }
            FilledIconButton(onClick = onTogglePlay) {
                Icon(
                    when {
                        isPlaying -> Icons.Filled.Pause
                        playback.isFinished -> Icons.Filled.Replay
                        else -> Icons.Filled.PlayArrow
                    },
                    contentDescription = if (isPlaying) "Tạm dừng" else "Phát",
                )
            }
            IconButton(onClick = onForward, enabled = playback.canForward && !isPlaying) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Tiến một lượt")
            }
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PlaybackSpeed.entries.forEachIndexed { i, s ->
                SegmentedButton(
                    selected = s == speed,
                    onClick = { onSpeedChange(s) },
                    shape = SegmentedButtonDefaults.itemShape(i, PlaybackSpeed.entries.size),
                ) { Text(s.label) }
            }
        }
    }
}
