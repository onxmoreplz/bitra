package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.restAtNight
import kotlin.math.roundToInt

/** 보관함의 렌더링 그림 (`scripts/main/render_archive.py`). 한 번만 읽어 나눠 쓴다. */
@Immutable
internal class StoneImages(
    val stone: ImageBitmap,
    val floorShadow: ImageBitmap,
    /** 목록 끝의 정물 ([ArchiveStill]). */
    val still: ImageBitmap,
    private val largeShadow: ImageBitmap,
    private val smallShadow: ImageBitmap,
    private val tinyShadow: ImageBitmap,
) {
    /** 돌 위의 병이 돌과 벽에 드리우는 그림자. 병마다 크기를 [JarSceneLayout.jarScale] 로 줄이므로 같은 갈래로 고른다. */
    fun shadow(capacity: Int): ImageBitmap = when {
        capacity <= TINY_JAR -> tinyShadow
        capacity <= SMALL_JAR -> smallShadow
        else -> largeShadow
    }
}

@Composable
internal fun rememberStoneImages(): StoneImages {
    val stone = ImageBitmap.imageResource(R.drawable.archive_stone_right)
    val floor = ImageBitmap.imageResource(R.drawable.archive_floor_shadow)
    val still = ImageBitmap.imageResource(R.drawable.archive_still)
    val large = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_100)
    val small = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_30)
    val tiny = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_14)
    return remember(stone, floor, still, large, small, tiny) { StoneImages(stone, floor, still, large, small, tiny) }
}

/** 모서리에만 옅은 그늘이 있는 흰 벽. 목록이 움직여도 제자리에 있다. */
@Composable
internal fun PlasterWall(light: RoomLight, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.archive_wall),
        contentDescription = null,
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop,
        modifier = modifier.restAtNight(light).litBy(light),
    )
}

/** 오른쪽 벽에 박힌 돌. [free] 는 화면 안쪽으로 나온 돌 끝의 x, [edge] 는 돌 앞 윗모서리의 y 다. 벽 그림자까지 그린다. */
internal fun Modifier.stone(image: ImageBitmap, free: Dp, edge: Dp): Modifier = drawBehind {
    drawArt(
        image = image,
        topLeft = Offset((free - StoneOrigin).toPx(), (edge - StoneAbove).toPx()),
        width = StoneWidth.toPx(),
    )
}

/** 흰 바닥에 선 병의 그림자. [jarHeight] 는 보이는 병 높이고, 병은 이 칸의 가운데 아래 끝에 선다. */
internal fun Modifier.floorShadow(image: ImageBitmap, jarHeight: Dp, shown: () -> Float): Modifier = drawBehind {
    val scale = jarHeight / LargeJarHeight
    drawArt(
        image = image,
        topLeft = Offset(size.width / 2 - (FloorCentre * scale).toPx(), size.height - (FloorEdge * scale).toPx()),
        width = (FloorWidth * scale).toPx(),
        alpha = shown(),
    )
}

/** [image] 를 가로세로 비율대로 [width] 폭으로 그린다. */
internal fun DrawScope.drawArt(image: ImageBitmap, topLeft: Offset, width: Float, alpha: Float = 1f) = drawImage(
    image = image,
    dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
    dstSize = IntSize(width.roundToInt(), (width * image.height / image.width).roundToInt()),
    alpha = alpha,
    filterQuality = FilterQuality.Medium,
)

/** 그림자를 렌더링할 때의 100알 병 높이. 작은 병은 [JarSceneLayout.jarScale] 만큼 작다. */
internal val LargeJarHeight = 196.dp

/** 병 밑면의 앞쪽 끝은 돌 앞 모서리보다 이만큼 위다. 작은 병은 밑면이 좁아 그만큼 더 안쪽에 있다. */
internal fun footLift(capacity: Int): Dp = when {
    capacity <= TINY_JAR -> 5.dp
    capacity <= SMALL_JAR -> 4.dp
    else -> 2.5.dp
}

private const val TINY_JAR = 14
private const val SMALL_JAR = 30

// 병 그림자 그림 (260×220dp): 병 가운데는 왼쪽에서 90dp, 돌 앞 모서리는 위에서 190dp
internal val ShadowWidth = 260.dp
internal val ShadowHeight = 220.dp
internal val ShadowCentre = 90.dp
internal val ShadowEdge = 190.dp

// 바닥 그림자 그림 (300×94dp): 병 가운데는 왼쪽에서 90dp, 병 밑면의 앞 끝은 위에서 70dp
private val FloorWidth = 300.dp
private val FloorCentre = 90.dp
private val FloorEdge = 70.dp

/** 렌더링한 돌(384dp)을 이만큼 줄여 쓴다. 책보다 돌이 무거워 보이지 않게 한다. */
private const val STONE_SCALE = 0.75f

// 돌 그림: 앞 윗모서리는 위에서 34dp, 끝은 왼쪽에서 24dp
private val StoneAbove = 34.dp * STONE_SCALE
private val StoneOrigin = 24.dp * STONE_SCALE
private val StoneWidth = 384.dp * STONE_SCALE

/** 돌 그림이 화면 끝까지 닿는 가장 긴 길이. */
internal val LongestStone = 265.dp

/** 돌에서 늘어진 실. 돌 그림자 속에서도 보이게 메모 시트의 실보다 짙고, 밤에는 어두운 벽 위에서 밝다. */
internal fun wallThread(light: RoomLight): Color = if (light.look.ink == null) DayThread else NightThread

private val DayThread = Color(0xFFB5A593)
private val NightThread = Color(0xFFA79C8E)
