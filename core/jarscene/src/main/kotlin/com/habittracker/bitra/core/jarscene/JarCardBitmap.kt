package com.habittracker.bitra.core.jarscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.roundToInt

/** 이름표를 건 병 그림의 가로÷세로. 병 오른쪽으로 나온 이름표가 잘리지 않고 병은 가운데에 남는 너비다. */
private const val TAGGED_ASPECT = 1.3f

/** 이름표의 기준([drawJarTag])인 병 칸 너비 ÷ 병 그림 높이. 메인 선반의 병 칸과 같은 비율이다. */
private const val TAG_BOX_WIDTH = 1.3095f

/** 그 칸의 높이 ÷ 너비, 그리고 병 바닥 위로 올라온 높이 ÷ 너비. */
private const val TAG_BOX_HEIGHT = 0.802f
private const val TAG_BOX_RISE = 0.7636f

/** 병 그림에서 바닥에 닿는 줄(980px)이 그림 높이에서 차지하는 자리와 같게 둔 [JAR_BITMAP_FLOOR] 기준의 병 그림 높이. */
private const val GLASS_HEIGHT = 0.93f

@Volatile
private var cachedTag: ImageBitmap? = null

/**
 * 홈 화면 위젯의 병 한 장 (2026-12-28): 메인 선반처럼 병 크기마다 높이가 다르고([JarSceneLayout.jarScale]),
 * 오늘 담은 병([tagged])은 병목에 끈과 이름표를 건다. [beads] 는 담은 순서대로의 구슬 색이다.
 */
fun jarCardBitmap(
    context: Context,
    beads: List<BeadColor>,
    capacity: Int,
    heightPx: Int,
    tagged: Boolean = false,
): Bitmap {
    val jarWidth = (heightPx * JAR_BITMAP_ASPECT).roundToInt()
    val jar = jarStillBitmap(context, beads.size, beads, capacity, jarWidth).asImageBitmap()
    val width = if (tagged) (heightPx * TAGGED_ASPECT).roundToInt() else jarWidth
    val image = ImageBitmap(width, heightPx)
    val scale = JarSceneLayout.jarScale(capacity)
    val size = Size(width.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        drawOnFloor(jar, scale)
        if (tagged) hangTag(tag(context), scale)
    }
    return image.asAndroidBitmap()
}

/** 바닥선은 그대로 두고 병만 [scale] 로 줄인다. */
private fun DrawScope.drawOnFloor(jar: ImageBitmap, scale: Float) {
    val dst = IntSize((jar.width * scale).roundToInt(), (jar.height * scale).roundToInt())
    drawImage(
        image = jar,
        dstOffset = IntOffset(
            x = ((size.width - dst.width) / 2f).roundToInt(),
            y = ((size.height - dst.height) * JAR_BITMAP_FLOOR).roundToInt(),
        ),
        dstSize = dst,
        filterQuality = FilterQuality.High,
    )
}

private fun DrawScope.hangTag(tag: ImageBitmap, scale: Float) {
    val box = size.height * GLASS_HEIGHT * scale * TAG_BOX_WIDTH
    val left = (size.width - box) / 2f
    val top = size.height * JAR_BITMAP_FLOOR - box * TAG_BOX_RISE
    inset(left = left, top = top, right = left, bottom = size.height - top - box * TAG_BOX_HEIGHT) { drawJarTag(tag) }
}

private fun tag(context: Context): ImageBitmap =
    cachedTag ?: BitmapFactory.decodeResource(context.resources, R.drawable.jar_tag).asImageBitmap()
        .also { cachedTag = it }
