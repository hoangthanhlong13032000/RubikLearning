package htlong.xiii.rubiklearning.presentation.feature.timer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import htlong.xiii.rubiklearning.domain.timer.CompetitionTimer
import htlong.xiii.rubiklearning.domain.timer.CompetitionTimer.Phase
import androidx.compose.foundation.combinedClickable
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
    val phase = state.phase
    val running = phase == Phase.RUNNING
    val busy = state.busy

    // Giữ màn hình sáng khi đang quan sát, giữ tay hoặc đang giải.
    val view = LocalView.current
    DisposableEffect(busy) {
        view.keepScreenOn = busy
        onDispose { view.keepScreenOn = false }
    }

    // Mỗi khung hình khi đang bận: cập nhật số trên đồng hồ và cho đồng hồ biết thời gian trôi (để chuyển sang "sẵn sàng").
    var elapsed by remember { mutableLongStateOf(0L) }
    var inspection by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(busy) {
        while (busy) {
            withFrameMillis {
                viewModel.onFrame()
                elapsed = viewModel.elapsedMs()
                inspection = viewModel.inspectionElapsedMs()
            }
        }
    }
    val display = when {
        running -> formatTime(elapsed)
        state.inspecting -> inspectionLabel(inspection ?: 0)
        phase == Phase.HOLDING || phase == Phase.READY -> "0.00"
        phase == Phase.STOPPED -> state.last?.let { formatTime(it.resultMs) }
            ?: state.lastResult?.let { formatTime(if (it.penalty == Penalty.DNF) null else it.timeMs) } ?: "0.00"
        else -> "0.00"
    }
    val boxColor = when (phase) {
        Phase.READY -> Color(0xFF2E7D32)
        Phase.HOLDING -> MaterialTheme.colorScheme.errorContainer
        Phase.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        Phase.INSPECTING -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (phase == Phase.READY) Color.White else MaterialTheme.colorScheme.onSurface
    val hint = when (phase) {
        Phase.IDLE, Phase.STOPPED -> if (state.inspectionEnabled) "Chạm để bắt đầu 15 giây quan sát."
            else "Giữ tay trên đồng hồ tới khi chuyển xanh, rồi thả ra để bắt đầu."
        Phase.INSPECTING -> "Đang quan sát. Giữ tay tới khi chuyển xanh rồi thả ra để bắt đầu giải. Quá 15 giây bị +2, quá 17 giây là DNF."
        Phase.HOLDING -> "Giữ thêm chút nữa…"
        Phase.READY -> "Thả tay để bắt đầu!"
        Phase.RUNNING -> "Chạm để dừng."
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
                    .height(220.dp)
                    .background(boxColor, RoundedCornerShape(24.dp))
                    // Giữ – thả như đồng hồ thi đấu: chạm xuống và nhấc lên là hai sự kiện riêng.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            viewModel.pressDown()
                            waitForUpOrCancellation()
                            viewModel.pressUp()
                        }
                    }
                    .semantics {
                        role = Role.Button
                        contentDescription = if (running) "Dừng đồng hồ" else "Bắt đầu bấm giờ"
                        onClick { viewModel.toggleAccessible(); true }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(display, fontSize = 64.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = textColor)
            }
        }
        item {
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("15 giây quan sát (luật WCA)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = state.inspectionEnabled, onCheckedChange = viewModel::setInspectionEnabled, enabled = !busy)
            }
        }
        if (!busy) {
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

/** Nhãn đếm ngược quan sát: 15 → 1, rồi +2 (15–17 giây), rồi DNF. */
private fun inspectionLabel(elapsedMs: Long): String {
    val left = CompetitionTimer.INSPECTION_MS - elapsedMs
    return when {
        left > 0 -> ((left + 999) / 1000).toString()
        left > -2_000 -> "+2"
        else -> "DNF"
    }
}
