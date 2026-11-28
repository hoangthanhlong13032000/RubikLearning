package htlong.xiii.rubiklearning.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import htlong.xiii.rubiklearning.domain.cube.Face

private val Light = lightColorScheme(primary = Color(0xFF1E6B3A), secondary = Color(0xFF2B4FA3))
private val Dark = darkColorScheme(primary = Color(0xFF7ED69B), secondary = Color(0xFF9DB6FF))

@Composable
fun RubikTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/** Màu sticker theo bảng màu chuẩn phương Tây: trắng trên, vàng dưới, xanh lá trước, xanh dương sau, đỏ phải, cam trái. */
object StickerColors {
    fun of(face: Face): Color = when (face) {
        Face.U -> Color(0xFFF5F5F5)
        Face.D -> Color(0xFFFFD500)
        Face.F -> Color(0xFF009B48)
        Face.B -> Color(0xFF0046AD)
        Face.R -> Color(0xFFC8192D)
        Face.L -> Color(0xFFFF6E00)
    }
}
