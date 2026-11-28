package htlong.xiii.rubiklearning.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

/**
 * Bố cục chung cho màn có khối 3D: điện thoại xếp khối trên, nội dung dưới (cuộn chung);
 * màn hình rộng đặt khối bên trái, nội dung cuộn riêng bên phải.
 */
@Composable
fun CubeScaffold(
    cube: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (LocalConfiguration.current.screenWidthDp >= 720) {
        Row(modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f).align(Alignment.CenterVertically)) {
                header?.invoke()
                cube(Modifier.fillMaxWidth())
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { content() }
        }
    } else {
        Column(
            modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            header?.invoke()
            cube(Modifier.widthIn(max = 380.dp).fillMaxWidth())
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}
