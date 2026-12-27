package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.model.JarSize
import kotlin.math.roundToInt

/**
 * 콘솔 그림(`detail_console.webp`)의 자리. 그림 맨 위부터 잰 dp 다. 폰 그림과 펼친 폴드·태블릿 그림이 세로 치수를 함께 쓴다.
 * `scripts/main/render_console.py` 의 치수와 같아야 한다.
 */
internal object ConsoleArt {

    /** 병 바닥이 닿는 상판 위의 줄. */
    const val TABLE_FLOOR = 49f

    /** 서랍 앞판: 이름과 기록 보기. 글이 길면 아래로 늘어난다. */
    const val DRAWER_TOP = 88f
    const val DRAWER_HEIGHT = 120f
    const val KNOB_Y = 52f

    /** 완성한 병을 넣는 열린 칸. */
    const val CUBBY_HEIGHT = 137f
    const val CUBBY_FLOOR = 103f
    const val CUBBY_SIDE = 24f

    /** 서랍에서 세로로 늘일 줄과, 아래 판이 시작하는 줄·늘일 줄. */
    const val DRAWER_STRETCH = 193f
    const val PLINTH_TOP = 345f
    const val PLINTH_STRETCH = 380f
    const val STRETCH_ROWS = 4f

    /** 벽 그림은 상판 그림과 [WALL_OVERLAP] 만큼 겹친다. */
    const val WALL_HEIGHT = 602f
    const val WALL_OVERLAP = 2f

    /** 병 그림자 그림의 높이와, 그 그림에서 병 바닥줄 아래로 남는 높이. */
    const val SHADOW_HEIGHT = 660f
    const val SHADOW_BELOW = 11f
}

/** 상판에 놓인 것들의 가로 가운데 (그림 dp): 시작한 날 종이, 병, 접시. */
@Immutable
internal class TableSpots(val cardX: Float, val jarX: Float, val dishX: Float)

/** 폭에 따라 바뀌는 그림 한 벌과 그 안의 가로 자리 (그림 dp). */
@Immutable
internal class ConsoleKind(
    /** 그림이 뜻하는 화면 폭. */
    val width: Float,
    val spots: TableSpots,
    /** 벽의 숫자가 오른쪽 끝에서 떨어지는 거리. */
    val countEnd: Float,
    @DrawableRes val wall: Int,
    @DrawableRes val console: Int,
)

private val PhoneConsole = ConsoleKind(
    width = 412f,
    spots = TableSpots(cardX = 50f, jarX = 162f, dishX = 322f),
    countEnd = 22f,
    wall = R.drawable.detail_wall,
    console = R.drawable.detail_console,
)

/** 펼친 폴드·태블릿 (2026-12-23): 폰 그림을 늘리지 않고 상판·서랍·칸이 옆으로 긴 콘솔을 따로 그렸다. */
private val WideConsole = ConsoleKind(
    width = 700f,
    spots = TableSpots(cardX = 122f, jarX = 246f, dishX = 548f),
    countEnd = 62f,
    wall = R.drawable.detail_wall_wide,
    console = R.drawable.detail_console_wide,
)

/** 콘솔 그림을 화면 폭에 맞춰 통째로 늘이고 줄인 치수. */
@Immutable
internal data class ConsoleMetrics(val width: Dp) {
    val kind: ConsoleKind = if (width >= WideConsoleFrom) WideConsole else PhoneConsole
    private val scale: Float get() = width.value / kind.width

    /** 그림에서 [art] dp 인 길이가 이 화면에서 차지하는 길이. */
    fun at(art: Float): Dp = (art * scale).dp

    /** 상판에 선 병의 보이는 높이. 병이 작을수록 낮아 구슬이 지나치게 커 보이지 않는다 (2026-12-23 사용자 요청). */
    fun jarHeight(size: JarSize): Dp = at(TABLE_JAR * JarSceneLayout.jarScale(size.beads))

    /** 아래 칸에 넣은 완성 병의 보이는 높이. */
    fun shelvedJarHeight(size: JarSize): Dp = at(SHELVED_JAR * JarSceneLayout.jarScale(size.beads))

    private companion object {
        val WideConsoleFrom = 520.dp

        /**
         * 100알 병의 높이 (2026-12-27 사용자 요청으로 240 에서 줄임: 구슬이 커 보였다).
         * 상판의 병은 병 그림자 그림(`render_console.py` 의 `JARS`)과 맞춘 값이다.
         */
        const val TABLE_JAR = 200f
        const val SHELVED_JAR = 78f
    }
}

/** 병이 벽과 상판에 드리우는 그림자. 빛과 벽까지의 거리가 같아 병 크기마다 그림이 따로 있다. */
@DrawableRes
internal fun ConsoleKind.jarShadow(size: JarSize): Int {
    val wide = this === WideConsole
    return when (size) {
        JarSize.TINY -> if (wide) R.drawable.detail_jar_shadow_14_wide else R.drawable.detail_jar_shadow_14
        JarSize.SMALL -> if (wide) R.drawable.detail_jar_shadow_30_wide else R.drawable.detail_jar_shadow_30
        JarSize.LARGE -> if (wide) R.drawable.detail_jar_shadow_100_wide else R.drawable.detail_jar_shadow_100
    }
}

/** 창 햇살이 드는 벽. 아래 끝을 맞추고, 벽이 그림보다 높으면 맨 윗줄을 늘인다. */
internal fun Modifier.consoleWall(image: ImageBitmap, kind: ConsoleKind): Modifier = drawBehind {
    val unit = size.width / kind.width
    val top = size.height - (ConsoleArt.WALL_HEIGHT - ConsoleArt.WALL_OVERLAP) * unit
    if (top > 0f) drawRows(image, kind, 0f..ConsoleArt.STRETCH_ROWS, 0f, top + 1f)
    drawRows(image, kind, 0f..ConsoleArt.WALL_HEIGHT, top, top + ConsoleArt.WALL_HEIGHT * unit)
}

/** 상판부터 열린 칸까지. 서랍 아래쪽 한 줄만 늘여 높이를 맞춘다. */
internal fun Modifier.consoleFront(image: ImageBitmap, kind: ConsoleKind): Modifier = drawBehind {
    val unit = size.width / kind.width
    val stretchEnd = ConsoleArt.DRAWER_STRETCH + ConsoleArt.STRETCH_ROWS
    val upper = ConsoleArt.DRAWER_STRETCH * unit
    val lower = size.height - (ConsoleArt.PLINTH_TOP - stretchEnd) * unit
    drawRows(image, kind, 0f..ConsoleArt.DRAWER_STRETCH, 0f, upper)
    drawRows(image, kind, ConsoleArt.DRAWER_STRETCH..stretchEnd, upper, lower)
    drawRows(image, kind, stretchEnd..ConsoleArt.PLINTH_TOP, lower, size.height)
}

/** 칸 아래의 판. 화면 끝(시스템 바 뒤)까지 늘인다. */
internal fun Modifier.consolePlinth(image: ImageBitmap, kind: ConsoleKind): Modifier = drawBehind {
    val unit = size.width / kind.width
    val upper = (ConsoleArt.PLINTH_STRETCH - ConsoleArt.PLINTH_TOP) * unit
    drawRows(image, kind, ConsoleArt.PLINTH_TOP..ConsoleArt.PLINTH_STRETCH, 0f, upper)
    val stretchEnd = ConsoleArt.PLINTH_STRETCH + ConsoleArt.STRETCH_ROWS
    drawRows(image, kind, ConsoleArt.PLINTH_STRETCH..stretchEnd, upper, size.height)
}

/** 병 그림자. 이 상자의 아래 끝이 병 바닥줄이다. */
internal fun Modifier.jarShadow(image: ImageBitmap, kind: ConsoleKind): Modifier = drawBehind {
    val unit = size.width / kind.width
    val bottom = size.height + ConsoleArt.SHADOW_BELOW * unit
    drawRows(image, kind, 0f..ConsoleArt.SHADOW_HEIGHT, bottom - ConsoleArt.SHADOW_HEIGHT * unit, bottom)
}

/** 그림의 [rows] 줄(그림 dp)을 화면 폭 가득, [top]~[bottom] 높이에 그린다. */
private fun DrawScope.drawRows(
    image: ImageBitmap,
    kind: ConsoleKind,
    rows: ClosedFloatingPointRange<Float>,
    top: Float,
    bottom: Float,
) {
    val perDp = image.width / kind.width
    val first = (rows.start * perDp).roundToInt()
    val last = (rows.endInclusive * perDp).roundToInt().coerceAtMost(image.height)
    val y = top.roundToInt()
    drawImage(
        image = image,
        srcOffset = IntOffset(0, first),
        srcSize = IntSize(image.width, last - first),
        dstOffset = IntOffset(0, y),
        dstSize = IntSize(size.width.roundToInt(), bottom.roundToInt() - y),
        filterQuality = FilterQuality.Medium,
    )
}
