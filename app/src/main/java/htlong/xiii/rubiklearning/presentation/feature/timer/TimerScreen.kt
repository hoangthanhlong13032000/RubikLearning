package htlong.xiii.rubiklearning.presentation.feature.timer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.domain.timer.Penalty
import htlong.xiii.rubiklearning.domain.timer.Result
import htlong.xiii.rubiklearning.domain.timer.Solve
import htlong.xiii.rubiklearning.domain.timer.formatTime

@Composable
fun TimerScreen(viewModel: TimerViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val running = state.phase == TimerPhase.RUNNING

    // Giữ màn hình sáng khi đang bấm giờ.
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    // Đồng hồ chạy: cập nhật mỗi khung hình từ ViewModel (nguồn thời gian thật nằm ở đó).
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        while (running) {
            withFrameMillis { elapsed = viewModel.elapsedMs() }
        }
    }
    val display = when (state.phase) {
        TimerPhase.RUNNING -> formatTime(elapsed)
        TimerPhase.STOPPED -> state.last?.let { formatTime(it.resultMs) } ?: formatTime(state.lastElapsedMs)
        TimerPhase.IDLE -> "0.00"
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                if (running) "Đang giải…" else state.scramble,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 600.dp),
            )
        }
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        if (running) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(24.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = viewModel::toggle,
                    )
                    .semantics { contentDescription = if (running) "Dừng đồng hồ" else "Bắt đầu bấm giờ" },
                contentAlignment = Alignment.Center,
            ) {
                Text(display, fontSize = 64.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
            }
        }
        item {
            Text(
                if (running) "Chạm để dừng" else "Chạm vào đồng hồ để bắt đầu, chạm lần nữa để dừng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!running) {
            state.last?.let { last ->
                item { PenaltyRow(last, onPenalty = { viewModel.setPenalty(last.id, it) }, onDelete = { viewModel.delete(last.id) }) }
            }
            item { StatsGrid(state) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = viewModel::newScrambleNow) { Text("Đổi cách xáo") }
                    OutlinedButton(onClick = { confirmClear = true }, enabled = state.solves.isNotEmpty()) { Text("Xoá lịch sử") }
                }
            }
            item { HorizontalDivider() }
            itemsIndexed(state.solves, key = { _, s -> s.id }) { i, solve ->
                SolveRow(number = state.solves.size - i, solve = solve, onPenalty = { viewModel.setPenalty(solve.id, it) }, onDelete = { viewModel.delete(solve.id) })
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Xoá lịch sử bấm giờ?") },
            text = { Text("Toàn bộ ${state.solves.size} lần giải sẽ bị xoá và không khôi phục được.") },
            confirmButton = { TextButton(onClick = { viewModel.clearAll(); confirmClear = false }) { Text("Xoá") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun PenaltyRow(last: Solve, onPenalty: (Penalty) -> Unit, onDelete: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(selected = last.penalty == Penalty.NONE, onClick = { onPenalty(Penalty.NONE) }, label = { Text("OK") })
        FilterChip(selected = last.penalty == Penalty.PLUS_TWO, onClick = { onPenalty(Penalty.PLUS_TWO) }, label = { Text("+2") })
        FilterChip(selected = last.penalty == Penalty.DNF, onClick = { onPenalty(Penalty.DNF) }, label = { Text("DNF") })
        TextButton(onClick = onDelete) { Text("Xoá lần này") }
    }
}

@Composable
private fun StatsGrid(state: TimerUiState) {
    val s = state.stats
    fun r(x: Result?) = x?.let { formatTime(it.ms) } ?: "–"
    val rows = listOf(
        listOf("Số lần" to s.count.toString(), "Tốt nhất" to r(s.best), "Trung bình" to r(s.mean)),
        listOf("ao5" to r(s.ao5), "ao12" to r(s.ao12), "ao5 tốt nhất" to r(s.bestAo5)),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (label, value) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SolveRow(number: Int, solve: Solve, onPenalty: (Penalty) -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { menu = true }, onLongClick = { menu = true })
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("$number.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                formatTime(solve.resultMs) + if (solve.penalty == Penalty.PLUS_TWO) "+" else "",
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                solve.scramble,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Không phạt") }, onClick = { onPenalty(Penalty.NONE); menu = false })
            DropdownMenuItem(text = { Text("+2 giây") }, onClick = { onPenalty(Penalty.PLUS_TWO); menu = false })
            DropdownMenuItem(text = { Text("DNF") }, onClick = { onPenalty(Penalty.DNF); menu = false })
            DropdownMenuItem(text = { Text("Xoá") }, onClick = { onDelete(); menu = false })
        }
    }
}
