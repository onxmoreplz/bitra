package com.habittracker.bitra.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.roundToInt

/**
 * [JarThumbnail] 과 같은 병 그림을 비트맵으로 그린다. 홈 화면 위젯처럼 Compose 화면 밖(RemoteViews)에서 쓴다.
 * 위젯은 그림을 프로세스 밖으로 보내므로 크기를 필요한 만큼만 잡는다 (너비 수백 px).
 */
fun jarThumbnailBitmap(beadsInJar: Int, capacity: Int, beadStyle: BeadStyle, widthPx: Int): Bitmap {
    val heightPx = (widthPx * JarArt.VIEW_H / JarArt.VIEW_W).roundToInt()
    val image = ImageBitmap(widthPx, heightPx)
    val size = Size(widthPx.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        val scale = widthPx / JarArt.VIEW_W
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            drawJar(beadsInJar.coerceIn(0, capacity) / capacity.toFloat(), beadStyle)
        }
    }
    return image.asAndroidBitmap()
}
