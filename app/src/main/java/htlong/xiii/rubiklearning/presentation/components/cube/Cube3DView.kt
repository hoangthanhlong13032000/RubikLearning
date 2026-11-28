package htlong.xiii.rubiklearning.presentation.components.cube

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.presentation.theme.StickerColors

private val PLASTIC = Color(0xFF141414)
private val DIMMED = Color(0xFF6B6B6B)

/**
 * Khối rubik 3D vẽ bằng Canvas. Kéo để đổi góc nhìn.
 *
 * [turn] là lượt đang quay dở (do người gọi điều khiển tiến độ), để khung này chỉ lo vẽ, không giữ logic xoay.
 */
@Composable
fun Cube3DView(
    state: CubeState,
    modifier: Modifier = Modifier,
    turn: TurnAnimation? = null,
    mask: StickerMask = StickerMask.ALL,
    description: String = "Khối rubik 3D. Kéo để xoay góc nhìn.",
) {
    var view by rememberSaveable(stateSaver = ViewAnglesSaver) { mutableStateOf(ViewAngles()) }
    val quads = remember(state, view, turn, mask) { CubeProjection.project(state, view, turn, mask) }
    val path = remember { Path() }

    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    view = view.dragBy(drag.x / density, drag.y / density)
                }
            },
    ) {
        val unit = size.minDimension / 5.4f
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
}

private val ViewAnglesSaver = Saver<ViewAngles, FloatArray>(
    save = { floatArrayOf(it.yaw, it.pitch) },
    restore = { ViewAngles(it[0], it[1]) },
)
