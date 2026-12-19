package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun TransparentBackground(
    modifier: Modifier = Modifier,
    tileSize: Dp = 10.dp,
    lightColor: Color = Color(0xFFC0C0C0),
    darkColor: Color = Color(0xFFE0E0E0),
) {
    val tileSizePx = with(LocalDensity.current) { tileSize.toPx() }

    Canvas(modifier = modifier) {
        // 先铺满底色，再仅绘制交错暗格，将 GPU drawRect 指令数量减半。
        drawRect(color = lightColor)
        val rows = (size.height / tileSizePx).toInt() + 1
        val cols = (size.width / tileSizePx).toInt() + 1
        val tileDrawSize = Size(tileSizePx, tileSizePx)

        for (row in 0 until rows) {
            val startCol = if (row % 2 == 0) 1 else 0
            for (col in startCol until cols step 2) {
                drawRect(
                    color = darkColor,
                    topLeft = Offset(x = col * tileSizePx, y = row * tileSizePx),
                    size = tileDrawSize
                )
            }
        }
    }
}
