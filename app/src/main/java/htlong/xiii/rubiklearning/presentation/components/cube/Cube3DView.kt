package htlong.xiii.rubiklearning.presentation.components.cube

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.presentation.theme.StickerColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private val PLASTIC = Color(0xFF141414)
private val DIMMED = Color(0xFF6B6B6B)

/**
 * Bề rộng vùng vẽ tính theo cạnh một viên. Khối (kể cả phối cảnh) rộng khoảng 4 đơn vị,
 * nên 6,6 chừa khoảng trống quanh khối để nhìn thoáng và không bị cắt khi xoay.
 */
private const val VIEW_UNITS = 6.6f

/**
 * Khối rubik 3D vẽ bằng Canvas. Kéo để đổi góc nhìn; chạm hai lần hoặc bấm nút ở góc để về góc nhìn mặc định.
 *
 * [turn] là lượt đang quay dở (do người gọi điều khiển tiến độ), để khung này chỉ lo vẽ, không giữ logic xoay.
 */
@Composable
fun Cube3DView(
    state: CubeState,
    modifier: Modifier = Modifier,
    turn: TurnAnimation? = null,
    mask: StickerMask = StickerMask.ALL,
    description: String = "Khối rubik 3D. Kéo để xoay góc nhìn, chạm hai lần để về góc nhìn mặc định.",
) {
    var view by rememberSaveable(stateSaver = ViewAnglesSaver) { mutableStateOf(ViewAngles()) }
    val quads = remember(state, view, turn, mask) { CubeProjection.project(state, view, turn, mask) }
    val path = remember { Path() }

    val scope = rememberCoroutineScope()
    var resetJob by remember { mutableStateOf<Job?>(null) }
    fun resetView() {
        resetJob?.cancel()
        val from = view
        val to = ViewAngles()
        resetJob = scope.launch {
            animate(0f, 1f, animationSpec = tween(350, easing = FastOutSlowInEasing)) { t, _ ->
                view = ViewAngles(from.yaw + (to.yaw - from.yaw) * t, from.pitch + (to.pitch - from.pitch) * t)
            }
        }
    }
    val moved = view.isAwayFromDefault()

    Box(modifier.aspectRatio(1f)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .pointerInput(Unit) {
                    detectDragGestures(onDragStart = { resetJob?.cancel() }) { change, drag ->
                        change.consume()
                        view = view.dragBy(drag.x / density, drag.y / density)
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { resetView() }) },
        ) {
            val unit = size.minDimension / VIEW_UNITS
            val cx = size.width / 2
            val cy = size.height / 2
            for (q in quads) {
                val p = q.points
                path.reset()
                path.moveTo(cx + p[0] * unit, cy + p[1] * unit)
                for (i in 1 until 4) path.lineTo(cx + p[i * 2] * unit, cy + p[i * 2 + 1] * unit)
                path.close()
                val color = when {
                    q.color == null -> PLASTIC
                    q.dimmed -> DIMMED
                    else -> StickerColors.of(q.color)
                }
                drawPath(path, color)
                if (q.color == null) drawPath(path, PLASTIC, style = Stroke(width = unit * 0.02f))
            }
        }
        AnimatedVisibility(
            visible = moved,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        ) {
            FilledTonalIconButton(onClick = ::resetView) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Về góc nhìn mặc định")
            }
        }
    }
}

/** Đã xoay lệch khỏi góc nhìn mặc định đủ nhiều để cần hiện nút trả về. */
internal fun ViewAngles.isAwayFromDefault(): Boolean {
    val d = ViewAngles()
    return abs(yaw - d.yaw) > 2f || abs(pitch - d.pitch) > 2f
}

private val ViewAnglesSaver = Saver<ViewAngles, FloatArray>(
    save = { floatArrayOf(it.yaw, it.pitch) },
    restore = { ViewAngles(it[0], it[1]) },
)
