package htlong.xiii.rubiklearning.presentation.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import htlong.xiii.rubiklearning.di.AppViewModelFactory
import htlong.xiii.rubiklearning.presentation.components.cube.LastLayerDiagram

@Composable
fun LibraryScreen(
    onOpen: (String) -> Unit,
    viewModel: LibraryViewModel = viewModel(factory = AppViewModelFactory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.sets) { set ->
                FilterChip(selected = set == state.selected, onClick = { viewModel.select(set) }, label = { Text(set.title) })
            }
        }
        Text(
            "Đã thuộc ${state.learnedCount}/${state.totalCount} · Bấm vào một thẻ để xem trên khối 3D và chọn cách xoay hợp tay.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (state.pinned.isNotEmpty()) {
                item(key = "h-pinned", contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
                    Text("Đang ghim (${state.pinned.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                // Key riêng: cùng một thẻ vẫn còn ở nhóm gốc, mà key trong lưới không được trùng.
                items(state.pinned, key = { "pin-" + it.id }, contentType = { "card" }) { card ->
                    AlgorithmCard(
                        card, onClick = { onOpen(card.id) },
                        onLearned = { viewModel.toggleLearned(card.id, it) },
                        onPinned = { viewModel.togglePinned(card.id, it) },
                    )
                }
            }
            for (section in state.sections) {
                item(key = "h-" + section.title, contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
                    Text(section.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                }
                items(section.cards, key = { it.id }, contentType = { "card" }) { card ->
                    AlgorithmCard(
                        card, onClick = { onOpen(card.id) },
                        onLearned = { viewModel.toggleLearned(card.id, it) },
                        onPinned = { viewModel.togglePinned(card.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlgorithmCard(card: LibraryCard, onClick: () -> Unit, onLearned: (Boolean) -> Unit, onPinned: (Boolean) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LastLayerDiagram(card.diagram, Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (card.algCount > 1) {
                    Text(
                        "${card.algCount} cách",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                card.alg,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = card.learned, onCheckedChange = onLearned, modifier = Modifier.size(32.dp))
                Text("Đã thuộc", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                PinButton(card.pinned, onPinned, Modifier.size(32.dp))
            }
        }
    }
}
