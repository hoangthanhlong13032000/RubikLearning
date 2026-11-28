package htlong.xiii.rubiklearning.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import htlong.xiii.rubiklearning.presentation.navigation.Tab

/** Màn giữ chỗ cho các tab chưa làm, nói rõ tab sẽ có gì và ở giai đoạn nào. */
@Composable
fun ComingSoon(tab: Tab, description: String, phase: String) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(tab.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(tab.title, style = MaterialTheme.typography.headlineSmall)
        Text(description, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        AssistChip(onClick = {}, label = { Text("Sắp có · $phase") })
    }
}
