package htlong.xiii.rubiklearning.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Hướng dẫn tạo tình huống trên khối thật: cách cầm khối, setup khớp với cách đang chọn và setup ngắn (nếu có).
 * [onPreview] (nếu có) phát setup trên khối 3D để người học xem từng bước.
 */
@Composable
fun SetupCard(
    prefix: String,
    chosenSetup: String,
    shortSetup: String?,
    modifier: Modifier = Modifier,
    onPreview: ((String) -> Unit)? = null,
) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tạo tình huống để luyện", style = MaterialTheme.typography.titleSmall)
            Text(
                "Bắt đầu từ khối đã giải, cầm ${holding(prefix)}, rồi xoay:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SetupLine("Khớp với cách đang chọn", chosenSetup, "Làm xong là đúng tình huống, rồi làm công thức là khối về đã giải.", onPreview)
            if (shortSetup != null) {
                SetupLine("Ngắn hơn", shortSetup, "Có thể cần xoay U một lượt trước khi làm công thức.", onPreview)
            }
        }
    }
}

@Composable
private fun SetupLine(label: String, setup: String, hint: String, onPreview: ((String) -> Unit)?) {
    val clipboard = LocalClipboardManager.current
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(setup, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { clipboard.setText(AnnotatedString(setup)) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Sao chép setup")
            }
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onPreview != null) {
            TextButton(onClick = { onPreview(setup) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("Xem setup trên khối")
            }
        }
    }
}

/** Cách cầm khối ứng với prefix của trường hợp (khối chuẩn: trắng trên, xanh lá trước). */
private fun holding(prefix: String): String = when (prefix.trim()) {
    "z2" -> "trắng ở dưới, xanh lá ở trước (vàng ở trên)"
    "" -> "trắng ở trên, xanh lá ở trước"
    else -> "theo lượt xoay \"$prefix\" từ hướng trắng trên, xanh lá trước"
}
