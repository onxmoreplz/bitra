package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R

/** 벽에 단 선반 판자가 양옆 화면 가장자리에서 떨어진 거리. */
/** 벽 선반의 좌우 여백. 바닥의 러그와 버튼도 이 선에 맞춘다. */
val WallShelfInset = 24.dp
private val WallTop = Color(0xFFFFFFFF)
private val WallBottom = Color(0xFFFFFFFF)
private val BrightWallTop = Color(0xFFFFFFFF)
private val BrightWallBottom = Color(0xFFFFFFFF)
private val LightBand = Color(0x2EFFFFFF)
private val ShadeBand = Color(0x066E503D)

/** 서로 다른 나무에서 켠 판자 셋. */
private val PlankImages = listOf(R.drawable.wall_shelf_1, R.drawable.wall_shelf_2, R.drawable.wall_shelf_3)

// 판자 그림(wall_shelf_*.webp)의 기준: 판자 폭 363dp, 양옆 그림자 여백 12dp
private val PlankNativeWidth = 363.dp
private val PlankMargin = 12.dp

/**
 * 흰 벽. 비스듬히 들어오는 빛줄기가 옅게 지나간다 (2026-12-10 시안).
 * [bright] 는 메인 화면용이다: 왼쪽 위 창으로 들어온 아침 햇살과 창살 그림자(`wall_sunlight.webp`,
 * `scripts/main/make_main_props.py`)를 벽에 얹는다 (2026-12-16 시안). 빛이 닿은 곳은 흰색 그대로이고 그늘만 옅은 회색이다.
 * 상세 화면은 옅은 띠 그대로다.
 */
@Composable
fun WallBackdrop(modifier: Modifier = Modifier, bright: Boolean = false) {
    val colors = if (bright) listOf(BrightWallTop, BrightWallBottom) else listOf(WallTop, WallBottom)
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(colors))
            .drawBehind { if (!bright) drawLightBands() },
    ) {
        if (bright) {
            Image(
                painter = painterResource(R.drawable.wall_sunlight),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/**
 * 메인 화면의 벽 (2026-12-26): 그늘진 벽색 위에 빛이 드는 모양을 빛 색으로 얹는다. 시간대가 바뀌면 서서히 넘어간다.
 * 시간대 배경을 껐으면 [WallBackdrop] 의 밝은 벽과 같다.
 */
@Composable
fun RoomWall(light: RoomLight, modifier: Modifier = Modifier) {
    Crossfade(
        targetState = light.look,
        animationSpec = tween(LIGHT_TURN_MILLIS),
        label = "wall",
        modifier = modifier,
    ) { look ->
        if (look == RoomLook.Steady) {
            WallBackdrop(modifier = Modifier.fillMaxSize(), bright = true)
        } else {
            Box(modifier = Modifier.fillMaxSize().background(look.wall)) {
                look.pattern?.let { pattern ->
                    Image(
                        painter = painterResource(pattern),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        colorFilter = ColorFilter.tint(look.lit),
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLightBands() {
    val slope = size.height * BAND_SLOPE
    BANDS.forEach { (start, width, light) ->
        val x = size.width * start
        val w = size.width * width
        val path = Path().apply {
            moveTo(x, 0f)
            lineTo(x + w, 0f)
            lineTo(x + w + slope, size.height)
            lineTo(x + slope, size.height)
            close()
        }
        drawPath(path, if (light) LightBand else ShadeBand)
    }
}

/** (시작 위치 비율, 폭 비율, 밝은 줄이면 true). */
private val BANDS = listOf(
    Triple(0.10f, 0.22f, false),
    Triple(0.52f, 0.30f, false),
)
private const val BAND_SLOPE = 0.35f

/**
 * 벽에 달린 선반 한 줄: 기둥 없이 판자만 떠 있고, 판자 아래 오른쪽 벽에 비스듬한 그림자가 진다.
 * [light] 는 판자만 받는다. [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다. [grain] 은 몇 번째 줄인지: 줄마다 결이 다른 판자를 돌려 쓴다.
 */
@Composable
fun WallShelf(
    modifier: Modifier = Modifier,
    grain: Int = 0,
    light: RoomLight? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = WallShelfInset),
    ) {
        WallPlank(grain = grain, modifier = Modifier.align(Alignment.BottomCenter).litBy(light))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = PlankFace - 2.dp),
            verticalAlignment = Alignment.Bottom,
            content = content,
        )
    }
}

/**
 * 벽 선반 판자 (2026-12-22): 위에서 비스듬히 본 두꺼운 오크 한 장을 3D 로 렌더링한 그림.
 * 윗면·앞면의 결이 한 덩어리로 이어지고, 모따기한 모서리와 벽에 지는 그림자가 같은 빛에서 나온다.
 * 높이는 [PlankHeight] 라 병·화분 자리는 그대로다. 그림자는 상자 아래로 넘쳐 그린다.
 */
@Composable
private fun WallPlank(grain: Int, modifier: Modifier = Modifier) {
    val plank = ImageBitmap.imageResource(PlankImages[grain % PlankImages.size])
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PlankHeight)
            .drawBehind { drawPlankImage(plank, PlankNativeWidth, PlankMargin, size.width) },
    )
}
