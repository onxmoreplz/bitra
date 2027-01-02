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
import com.habittracker.bitra.core.physics.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/** [jarStillBitmap] 이 그리는 병 그림의 가로÷세로. 위젯이 칸에 맞출 때 쓴다. */
const val JAR_BITMAP_ASPECT = 0.62f

/** 병이 그림을 꽉 채우도록 맞추는 값: 병 그림 높이가 그림 높이에서 차지하는 비율. */
private const val FIT_HEIGHT = 0.93f

/** 병 밑면이 닿는 높이: 그림 높이 중 위에서부터의 비율. */
const val JAR_BITMAP_FLOOR = 0.955f

/** 눈에 보이는 병 높이(입구부터 밑면까지) ÷ 그림 높이. */
const val JAR_BITMAP_VISIBLE = FIT_HEIGHT * (IMG_SILL_Y - IMG_RIM_Y) / IMG_HEIGHT

/** [JarPainter.drawStill] 이 병을 그림에 맞추는 값. */
internal class StillFit(val heightFraction: Float, val floorFraction: Float, val sealed: Boolean)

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
    beadColors: BeadColors,
    capacity: Int,
    widthPx: Int,
): Bitmap {
    val image = drawJar(context, beadCount.coerceIn(0, capacity), beadColors, JarFrame(capacity, widthPx))
    return image.asAndroidBitmap()
}

/** 그림의 크기와, 마개를 닫을지. */
private class JarFrame(val capacity: Int, val widthPx: Int, val sealed: Boolean = false)

private fun drawJar(context: Context, count: Int, beads: BeadColors, frame: JarFrame): ImageBitmap {
    val capacity = frame.capacity
    val full = piles.getOrPut(capacity) { settledWorldFor(capacity, capacity, emptyList()).positions() }
    val world = settledWorldFor(capacity, count, full.take(count))
    val heightPx = (frame.widthPx / JAR_BITMAP_ASPECT).roundToInt()
    val image = ImageBitmap(frame.widthPx, heightPx)
    val size = Size(frame.widthPx.toFloat(), heightPx.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        JarPainter(art(context), capacity).drawStill(
            scope = this,
            world = world,
            paint = BeadPaint(beads.colors, beads.events),
            fit = StillFit(FIT_HEIGHT, JAR_BITMAP_FLOOR, frame.sealed),
        )
    }
    return image
}

/** 다 채워 마개를 닫은 병 한 장. [SealedJarImages] 가 기억해 두고 나눠 쓴다. */
internal fun sealedJarImage(context: Context, jar: SealedJar): ImageBitmap =
    drawJar(
        context = context,
        count = jar.capacity,
        beads = BeadColors(jar.beadColors, jar.events),
        frame = JarFrame(jar.capacity, jar.widthPx, sealed = true),
    )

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
        corkHead = image(R.drawable.jar_cork_head),
        corkSeated = image(R.drawable.jar_cork_seated),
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
            brass = image(R.drawable.bead_brass),
            events = EventBeadArt(context.resources),
            shadow = image(R.drawable.bead_shadow),
        ),
    )
}
