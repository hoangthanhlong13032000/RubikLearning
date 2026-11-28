package htlong.xiii.rubiklearning.presentation.feature.solve

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import htlong.xiii.rubiklearning.domain.cube.Face
import htlong.xiii.rubiklearning.domain.cube.Facelets
import htlong.xiii.rubiklearning.presentation.theme.StickerColors

/** Vị trí từng mặt trên hình trải chữ thập (cột, hàng tính theo khối 3x3). */
private val NET = mapOf(Face.U to (1 to 0), Face.L to (0 to 1), Face.F to (1 to 1), Face.R to (2 to 1), Face.B to (3 to 1), Face.D to (1 to 2))

private val FACE_LABEL = mapOf(Face.U to "Trên", Face.D to "Dưới", Face.F to "Trước", Face.B to "Sau", Face.R to "Phải", Face.L to "Trái")

/**
 * Hình trải 6 mặt để tô màu: trên ở trên cùng, hàng giữa trái – trước – phải – sau, dưới ở dưới cùng.
 * Mặt trên nhìn từ trên xuống với mặt trước ở cạnh dưới; mặt dưới nhìn từ dưới lên với mặt trước ở cạnh trên.
 */
@Composable
fun CubeNetEditor(
    colors: Map<Face, List<Face?>>,
    onTap: (Face, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val cell = min(maxWidth / 12, 34.dp)
        Column {
            for (row in 0 until 9) {
                Row {
                    for (col in 0 until 12) {
                        val face = NET.entries.firstOrNull { (_, at) -> at.first == col / 3 && at.second == row / 3 }?.key
                        if (face == null) {
                            Spacer(Modifier.size(cell))
                        } else {
                            val index = (row % 3) * 3 + col % 3
                            Cell(face, index, colors.getValue(face)[index], cell, onTap)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cell(face: Face, index: Int, color: Face?, size: androidx.compose.ui.unit.Dp, onTap: (Face, Int) -> Unit) {
    val center = index == 4
    val name = color?.let { Facelets.COLOR_NAME[it] } ?: "chưa tô"
    Box(
        Modifier
            .size(size)
            .padding(1.5.dp)
            .background(color?.let(StickerColors::of) ?: MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
            .border(1.dp, Color(0x40000000), RoundedCornerShape(4.dp))
            .then(if (center) Modifier else Modifier.clickable { onTap(face, index) })
            .semantics { contentDescription = "Mặt ${FACE_LABEL[face]}, ô ${index + 1}: $name" + if (center) " (tâm)" else "" },
        contentAlignment = Alignment.Center,
    ) {
        // Ký hiệu mặt U F R B L D, khớp với cách ghi lượt xoay trong app.
        if (center) Text(face.name, style = MaterialTheme.typography.labelSmall, color = Color(0x99000000))
    }
}
