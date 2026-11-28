package htlong.xiii.rubiklearning.presentation.components.cube

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import htlong.xiii.rubiklearning.domain.cube.CubeState
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.StickerMask
import htlong.xiii.rubiklearning.domain.cube.Vec3
import htlong.xiii.rubiklearning.presentation.theme.StickerColors

private val DIM = Color(0xFF8A8A8A)
private val OUTLINE = Color(0x55000000)

/**
 * Sơ đồ tầng trên nhìn từ trên xuống, kiểu thẻ công thức quen thuộc: 3x3 ô mặt trên ở giữa,
 * thêm một dải 3 ô của mỗi mặt bên (sau ở trên, trước ở dưới, trái, phải).
 *
 * Ô nằm ngoài nhóm đang học (theo [StickerMask], giống khối 3D) được tô xám: vd. OLL chỉ hiện ô vàng, F2L chỉ hiện cặp cần ghép.
 */
@Composable
fun LastLayerDiagram(diagram: Diagram, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = "Sơ đồ tầng trên" }) {
        // Lưới 5x5 ô ảo; dải bên mỏng bằng nửa ô.
        val unit = size.minDimension / 4f
        val gap = unit * 0.06f
        for (c in diagram.cells) {
            drawRoundRect(
                color = c.color,
                topLeft = Offset(c.x * unit + gap, c.y * unit + gap),
                size = Size(c.w * unit - 2 * gap, c.h * unit - 2 * gap),
                cornerRadius = CornerRadius(unit * 0.08f),
            )
            // Viền mảnh để ô trắng / vàng nhạt vẫn rõ trên nền thẻ sáng.
            drawRoundRect(
                color = OUTLINE,
                topLeft = Offset(c.x * unit + gap, c.y * unit + gap),
                size = Size(c.w * unit - 2 * gap, c.h * unit - 2 * gap),
                cornerRadius = CornerRadius(unit * 0.08f),
                style = Stroke(width = unit * 0.03f),
            )
        }
    }
}

/**
 * Các ô đã tính sẵn của một sơ đồ. Tính bằng [diagramOf] **ngoài lúc vẽ** (trong ViewModel, luồng nền),
 * để khi cuộn danh sách, mỗi thẻ mới chỉ còn việc vẽ.
 */
@Immutable
class Diagram(val cells: List<Cell>)

class Cell(val x: Float, val y: Float, val w: Float, val h: Float, val color: Color)

fun diagramOf(state: CubeState, mask: StickerMask): Diagram {
    val up = Face.U.normal
    val byPos = state.cubies.associateBy { it.pos }
    // Dùng đúng quy tắc tô xám của khối 3D (StickerMask), để sơ đồ và khối luôn khớp nhau.
    fun sticker(pos: Vec3, dir: Vec3): Color {
        val face = state.stickerAt(pos, dir) ?: return DIM
        val c = byPos[pos] ?: return DIM
        return if (mask.shows(c.home, c.rot.transpose() * dir)) StickerColors.of(face) else DIM
    }
    val out = ArrayList<Cell>(21)
    // Mặt trên: hàng trên là phía sau (z = -1), cột trái là x = -1.
    for (row in -1..1) for (col in -1..1) {
        out += Cell(0.5f + (col + 1), 0.5f + (row + 1), 1f, 1f, sticker(Vec3(col, -1, row), up))
    }
    for (i in -1..1) {
        out += Cell(0.5f + (i + 1), 0f, 1f, 0.5f, sticker(Vec3(i, -1, -1), Face.B.normal))
        out += Cell(0.5f + (i + 1), 3.5f, 1f, 0.5f, sticker(Vec3(i, -1, 1), Face.F.normal))
        out += Cell(0f, 0.5f + (i + 1), 0.5f, 1f, sticker(Vec3(-1, -1, i), Face.L.normal))
        out += Cell(3.5f, 0.5f + (i + 1), 0.5f, 1f, sticker(Vec3(1, -1, i), Face.R.normal))
    }
    return Diagram(out)
}
