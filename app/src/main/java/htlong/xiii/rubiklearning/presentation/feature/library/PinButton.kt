package htlong.xiii.rubiklearning.presentation.feature.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Nút ghim / bỏ ghim một trường hợp. */
@Composable
fun PinButton(pinned: Boolean, onPinned: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = { onPinned(!pinned) }, modifier = modifier) {
        Icon(
            if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (pinned) "Bỏ ghim" else "Ghim lên đầu",
            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
