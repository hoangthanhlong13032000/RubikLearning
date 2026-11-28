package htlong.xiii.rubiklearning.ui.free

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import htlong.xiii.rubiklearning.core.Alg
import htlong.xiii.rubiklearning.core.CubeState
import htlong.xiii.rubiklearning.core.Face
import htlong.xiii.rubiklearning.core.Move
import htlong.xiii.rubiklearning.core.MoveBase
import htlong.xiii.rubiklearning.ui.theme.StickerColors

/**
 * Xoay tự do (bản tạm của giai đoạn 0–1): hình trải 2D + nút xoay. Khối 3D sẽ thay hình trải ở giai đoạn 2.
 * Trạng thái được lưu dưới dạng chuỗi các lượt đã xoay, nên sống sót qua xoay màn hình.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeTurnScreen() {
    var history by rememberSaveable { mutableStateOf("") }
    var scramble by rememberSaveable { mutableStateOf("") }
    val state = CubeState.SOLVED.apply(history)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CubeNet(state, Modifier.widthIn(max = 420.dp).fillMaxWidth())
        Text(
            if (state.isSolved()) "Khối đã giải" else "Đã xoay ${Alg.parse(history).size} lượt",
            style = MaterialTheme.typography.titleMedium,
        )
        if (scramble.isNotEmpty()) Text("Xáo: $scramble", style = MaterialTheme.typography.bodyMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                scramble = Alg.toString(Alg.randomScramble())
                history = scramble
            }) { Text("Xáo trộn") }
            OutlinedButton(onClick = { history = ""; scramble = "" }) { Text("Về khối đã giải") }
        }

        for (notation in listOf(1, -1, 2)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (base in MoveBase.FACES + listOf(MoveBase.M, MoveBase.X, MoveBase.Y)) {
                    val mv = Move.of(base, notation)
                    OutlinedButton(onClick = {
                        history = Alg.toString(Alg.simplify(Alg.parse(history) + mv))
                    }) { Text(mv.name) }
                }
            }
        }
    }
}

/** Hình trải chữ thập: U ở trên, hàng giữa L F R B, D ở dưới. */
@Composable
fun CubeNet(state: CubeState, modifier: Modifier = Modifier) {
    val layout = listOf(Face.U to (1 to 0), Face.L to (0 to 1), Face.F to (1 to 1), Face.R to (2 to 1), Face.B to (3 to 1), Face.D to (1 to 2))
    val colors = layout.associate { (f, _) -> f to state.faceColors(f) }
    Canvas(modifier.aspectRatio(4f / 3f).semantics { contentDescription = "Hình trải 6 mặt của khối" }) {
        val cell = size.width / 12f
        val gap = cell * 0.08f
        for ((face, at) in layout) {
            val (fx, fy) = at
            colors.getValue(face).forEachIndexed { i, color ->
                val x = (fx * 3 + i % 3) * cell
                val y = (fy * 3 + i / 3) * cell
                drawRoundRect(
                    color = StickerColors.of(color),
                    topLeft = Offset(x + gap, y + gap),
                    size = Size(cell - 2 * gap, cell - 2 * gap),
                    cornerRadius = CornerRadius(cell * 0.15f),
                )
            }
        }
    }
}
