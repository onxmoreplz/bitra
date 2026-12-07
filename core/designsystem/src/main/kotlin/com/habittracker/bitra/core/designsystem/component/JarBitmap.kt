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
 *
 * 구슬을 목록보다 작게 그려 한 알이 한 자리에 가깝게 보인다 (100알 병 ≈ 104자리).
 * 목록의 작은 병은 구슬이 굵어 35자리뿐이라, 위젯처럼 큰 그림에서는 몇 알을 담아도 변화가 잘 보이지 않는다.
 */
fun jarThumbnailBitmap(
    beadsInJar: Int,
    capacity: Int,
    beadStyle: BeadStyle,
    widthPx: Int,
    /** 함께 채우는 병의 원목색 비율 ([JarThumbnail] 과 같다). */
    woodShare: Float? = null,
): Bitmap {
    val heightPx = (widthPx * JarArt.VIEW_H / JarArt.VIEW_W).roundToInt()
    val image = ImageBitmap(widthPx, heightPx)
    val size = Size(widthPx.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        val scale = widthPx / JarArt.VIEW_W
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            // 작은 병(30알)은 원래 구슬 크기(35자리)가 이미 한 알에 가깝다
            val radius = if (capacity > FINE_BEADS_FROM) FINE_BEAD_RADIUS else THUMB_BEAD_RADIUS
            drawJar(beadsInJar.coerceIn(0, capacity) / capacity.toFloat(), beadStyle, radius, woodShare)
        }
    }
    return image.asAndroidBitmap()
}

private const val FINE_BEAD_RADIUS = 2.2f
private const val FINE_BEADS_FROM = 40
