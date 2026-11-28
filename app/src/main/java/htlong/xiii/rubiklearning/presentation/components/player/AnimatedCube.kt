package htlong.xiii.rubiklearning.presentation.components.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import htlong.xiii.rubiklearning.domain.cube.Move
import htlong.xiii.rubiklearning.domain.settings.PlaybackSpeed
import htlong.xiii.rubiklearning.presentation.components.cube.Cube3DView
import htlong.xiii.rubiklearning.presentation.components.cube.TurnAnimation
import kotlin.math.abs

/**
 * Khối 3D gắn với [PlayerState]: tự chạy animation cho lượt đang quay rồi báo [onTurnFinished].
 * Mọi màn có khối dùng composable này, nên cách quay và tốc độ giống nhau khắp app.
 */
@Composable
fun AnimatedCube(
    state: PlayerState,
    speed: PlaybackSpeed,
    onTurnFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Mỗi lượt có Animatable riêng (theo turnId) nên lượt mới luôn bắt đầu từ 0, không loé hình.
    val progress = remember(state.turnId) { Animatable(0f) }
    LaunchedEffect(state.turnId) {
        val move = state.turn ?: return@LaunchedEffect
        progress.animateTo(1f, tween(turnDurationMs(move, speed), easing = FastOutSlowInEasing))
        onTurnFinished(state.turnId)
    }
    Cube3DView(
        state = state.cube,
        modifier = modifier,
        turn = state.turn?.let { TurnAnimation(it, progress.value) },
        mask = state.mask,
    )
}

/** Thời gian quay một lượt: 300 ms cho 90° ở tốc độ Vừa, lượt 180° lâu hơn một chút. */
internal fun turnDurationMs(move: Move, speed: PlaybackSpeed): Int {
    val base = if (abs(move.turns) == 2) 450f else 300f
    return (base / speed.factor).toInt()
}
