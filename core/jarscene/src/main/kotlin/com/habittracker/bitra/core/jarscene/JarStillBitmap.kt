package com.habittracker.bitra.core.jarscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.physics.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/** [jarStillBitmap] 이 그리는 병 그림의 가로÷세로. 위젯이 칸에 맞출 때 쓴다. */
const val JAR_BITMAP_ASPECT = 0.62f

/** 병이 그림을 꽉 채우도록 맞추는 값: 병 그림 높이와 바닥선이 그림 높이에서 차지하는 비율. */
private const val FIT_HEIGHT = 0.93f
private const val FIT_FLOOR = 0.955f

private val piles = ConcurrentHashMap<Int, List<Vec3>>()

@Volatile
private var cachedArt: JarArt? = null

/**
 * 상세 화면과 같은 유리병·구슬 그림을 비트맵 한 장으로 그린다 (2026-12-10). 홈 화면 위젯처럼 Compose 화면 밖(RemoteViews)에서 쓴다.
 * 구슬은 병에 가득 쌓은 더미([preparePile])의 앞쪽 [beadCount]알을 쓰므로 같은 수면 늘 같은 모양이다.
 * 더미가 아직 없으면 여기서 쌓는다(수백 ms) — 호출하기 전에 [preparePile] 을 불러 두는 것이 좋다.
 */
fun jarStillBitmap(
    context: Context,
    beadCount: Int,
    beadColors: List<BeadColor>,
    capacity: Int,
    widthPx: Int,
): Bitmap {
    val count = beadCount.coerceIn(0, capacity)
    val full = piles.getOrPut(capacity) { settledWorldFor(capacity, capacity, emptyList()).positions() }
    val world = settledWorldFor(capacity, count, full.take(count))
    val heightPx = (widthPx / JAR_BITMAP_ASPECT).roundToInt()
    val image = ImageBitmap(widthPx, heightPx)
    val size = Size(widthPx.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        JarPainter(art(context), capacity).drawStill(this, world, BeadPaint(beadColors), FIT_HEIGHT, FIT_FLOOR)
    }
    return image.asAndroidBitmap()
}

/** [capacity] 병의 가득 찬 더미를 미리 쌓아 둔다 (백그라운드 스레드). 이후 [jarStillBitmap] 이 바로 그려진다. */
suspend fun preparePile(capacity: Int) {
    withContext(Dispatchers.Default) {
        piles.getOrPut(capacity) { settledWorldFor(capacity, capacity, emptyList()).positions() }
    }
}

private fun art(context: Context): JarArt = cachedArt ?: loadArt(context).also { cachedArt = it }

private fun loadArt(context: Context): JarArt {
    fun image(id: Int): ImageBitmap = BitmapFactory.decodeResource(context.resources, id).asImageBitmap()
    return JarArt(
        glass = image(R.drawable.jar_glass),
        glassBack = image(R.drawable.jar_glass_back),
        glassFront = image(R.drawable.jar_glass_front),
        cork = image(R.drawable.jar_cork),
        beads = BeadArt(
            wood = arrayOf(
                image(R.drawable.bead_wood_1),
                image(R.drawable.bead_wood_2),
                image(R.drawable.bead_wood_3),
                image(R.drawable.bead_wood_4),
                image(R.drawable.bead_wood_5),
                image(R.drawable.bead_wood_6),
            ),
            white = arrayOf(
                image(R.drawable.bead_white_1),
                image(R.drawable.bead_white_2),
                image(R.drawable.bead_white_3),
            ),
            shadow = image(R.drawable.bead_shadow),
        ),
    )
}
