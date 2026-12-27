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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import kotlin.math.roundToInt

/** 돌이 이어지는 쪽. [Right] 면 화면 오른쪽 끝에서 들어온 돌이고 병은 오른쪽, 글은 왼쪽이다. */
internal enum class StoneSide { Right, Left }

/** 보관함의 렌더링 그림 (`scripts/main/render_archive.py`). 목록에서 한 번만 읽어 나눠 쓴다. */
@Immutable
internal class StoneImages(
    val right: ImageBitmap,
    val left: ImageBitmap,
    private val largeShadow: ImageBitmap,
    private val smallShadow: ImageBitmap,
    private val tinyShadow: ImageBitmap,
) {
    /** 병 크기에 맞는 그림자. 병마다 크기를 [JarSceneLayout.jarScale] 로 줄이므로 같은 갈래로 고른다. */
    fun shadow(capacity: Int): ImageBitmap = when {
        capacity <= TINY_JAR -> tinyShadow
        capacity <= SMALL_JAR -> smallShadow
        else -> largeShadow
    }
}

@Composable
internal fun rememberStoneImages(): StoneImages {
    val right = ImageBitmap.imageResource(R.drawable.archive_stone_right)
    val left = ImageBitmap.imageResource(R.drawable.archive_stone_left)
    val large = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_100)
    val small = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_30)
    val tiny = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_14)
    return remember(right, left, large, small, tiny) { StoneImages(right, left, large, small, tiny) }
}

/** 모서리에만 옅은 그늘이 있는 흰 벽. 목록이 움직여도 제자리에 있다. */
@Composable
internal fun PlasterWall(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.archive_wall),
        contentDescription = null,
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/**
 * 벽에 박힌 돌을 그린다. [free] 는 화면 안쪽으로 나온 돌 끝의 x, [edge] 는 돌 앞 윗모서리의 y (dp).
 * 돌은 [side] 쪽 화면 밖으로 이어지고, 벽 그림자는 이 칸 아래로 넘쳐 다음 칸 뒤에 깔린다.
 */
internal fun Modifier.stone(images: StoneImages, side: StoneSide, free: Dp, edge: Dp): Modifier = drawBehind {
    val right = side == StoneSide.Right
    // 돌은 제 칸 안에서만 가로로 보인다 (넓은 화면에서는 두 칸이 나란하다)
    clipRect(top = -size.height, bottom = size.height * 2) {
        drawArt(
            image = if (right) images.right else images.left,
            topLeft = Offset((free - if (right) RIGHT_ORIGIN else LEFT_ORIGIN).toPx(), (edge - STONE_ABOVE).toPx()),
            width = (if (right) RIGHT_WIDTH else LEFT_WIDTH).toPx(),
        )
    }
}

/** [image] 를 가로세로 비율대로 [width] 폭으로 그린다. */
internal fun DrawScope.drawArt(image: ImageBitmap, topLeft: Offset, width: Float, alpha: Float = 1f) = drawImage(
    image = image,
    dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
    dstSize = IntSize(width.roundToInt(), (width * image.height / image.width).roundToInt()),
    alpha = alpha,
    filterQuality = FilterQuality.Medium,
)

/** 100알 병의 보이는 높이. 작은 병은 [JarSceneLayout.jarScale] 만큼 작다. */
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

// 돌 그림: 앞 윗모서리는 위에서 34dp. 오른쪽 돌(384dp)은 끝이 왼쪽에서 24dp, 왼쪽 돌(510dp)은 끝이 왼쪽에서 400dp
private val STONE_ABOVE = 34.dp
private val RIGHT_ORIGIN = 24.dp
private val RIGHT_WIDTH = 384.dp
private val LEFT_ORIGIN = 400.dp
private val LEFT_WIDTH = 510.dp

/** 돌 그림자가 칸 아래로 넘치는 길이보다 넉넉한 값. 목록을 화면보다 이만큼 위까지 두어 그림자가 먼저 사라지지 않게 한다. */
internal val ShadowOverflow = 170.dp

/** 돌에서 늘어진 실. 돌 그림자 속에서도 보이게 메모 시트의 실보다 짙다. */
internal val WallThread = Color(0xFFB5A593)
