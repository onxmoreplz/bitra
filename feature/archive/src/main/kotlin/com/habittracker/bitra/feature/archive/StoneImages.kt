package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight

/** 보관함의 렌더링 그림 (`scripts/main/render_archive.py`): 병 그림자. 한 번만 읽어 나눠 쓴다. */
@Immutable
internal class StoneImages(
    val floorShadow: ImageBitmap,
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
    val floor = ImageBitmap.imageResource(R.drawable.archive_floor_shadow)
    val large = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_100)
    val small = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_30)
    val tiny = ImageBitmap.imageResource(R.drawable.archive_jar_shadow_14)
    return remember(floor, large, small, tiny) { StoneImages(floor, large, small, tiny) }
}

/** 습관 상세 화면과 같은 흰 회벽. 목록이 움직여도 제자리에 있고, 밤에는 해가 진 벽이 겹쳐 나타난다. */
@Composable
internal fun PlasterWall(light: RoomLight, modifier: Modifier = Modifier) {
    val day = ImageBitmap.imageResource(R.drawable.archive_wall)
    val night = nightImage(light, R.drawable.archive_wall_night)
    Canvas(modifier = modifier) {
        val width = maxOf(size.width, size.height * day.width / day.height)
        drawDayAndNight(light, night) { image, tone ->
            drawArt(image ?: day, Offset((size.width - width) / 2, 0f), width, tone)
        }
    }
}

/** 벽감에 선 병이 돌과 안쪽 벽에 드리우는 그림자. [jarHeight] 는 보이는 병 높이고, 병은 이 칸의 가운데 아래 끝에 선다. */
internal fun Modifier.floorShadow(image: ImageBitmap, jarHeight: Dp, shown: () -> Float): Modifier = drawBehind {
    val scale = jarHeight / FloorJar
    drawArt(
        image = image,
        topLeft = Offset(size.width / 2 - (FloorCentre * scale).toPx(), size.height - (FloorFoot * scale).toPx()),
        width = (FloorWidth * scale).toPx(),
        tone = SliceTone(alpha = shown()),
    )
}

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

// 벽감의 병 그림자 그림 (200×144dp): 120dp 병의 가운데는 왼쪽에서 70dp, 병 밑면의 앞 끝은 위에서 137dp
private val FloorJar = 120.dp
private val FloorWidth = 200.dp
private val FloorCentre = 70.dp
private val FloorFoot = 137.dp

/** 돌에서 늘어진 실. 돌 그림자 속에서도 보이게 메모 시트의 실보다 짙고, 밤에는 어두운 벽 위에서 밝다. */
internal fun wallThread(light: RoomLight): Color = if (light.look.ink == null) DayThread else NightThread

private val DayThread = Color(0xFF93826F)
private val NightThread = Color(0xFFA79C8E)

/** 낮의 회벽 위에 적는 흐린 글자. 흰 벽의 흐린 글자는 여기서 읽히지 않는다. */
internal val PlasterSoft = Color(0xFF55504A)
