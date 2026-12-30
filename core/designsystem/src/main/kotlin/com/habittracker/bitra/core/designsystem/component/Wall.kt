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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import kotlin.math.roundToInt

/** 벽 선반의 좌우 여백. 바닥의 러그와 버튼도 이 선에 맞춘다. */
val WallShelfInset = 24.dp

/** 서로 다른 나무에서 켠 판자 셋. */
private val PlankImages = listOf(R.drawable.wall_shelf_1, R.drawable.wall_shelf_2, R.drawable.wall_shelf_3)

// 판자 그림(wall_shelf_*.webp)의 기준: 판자 폭 363dp, 양옆 그림자 여백 12dp
private val PlankNativeWidth = 363.dp
private val PlankMargin = 12.dp

// 볕이 만든 선반 그림자(shelf_cast.webp): 양옆 여백 60dp, 판자 윗면에서 시작해 아래로 진다
private val CastMargin = 60.dp

/** 판자 앞면 아래를 무는 황동 받침(shelf_clip.webp, 12dp)의 자리: 판자 양 끝에서 안쪽으로, 윗면에서 아래로. */
private val ClipInset = 39.dp
private val ClipTop = 15.dp
private val ClipSize = 12.dp

/** 아침 햇살이 든 메인 화면의 벽. 올리브나무 팝업의 장면이 쓴다. */
@Composable
fun WallBackdrop(modifier: Modifier = Modifier) = SunlitWall(RoomLook.Morning, modifier)

/**
 * 메인 화면의 벽 (2026-12-26): 그늘진 벽색 위에 빛이 드는 모양을 빛 색으로 얹는다. 시간대가 바뀌면 서서히 넘어간다.
 * 회벽의 결도 빛 그림에 들어 있다 (2026-12-30, `scripts/main/make_daylight.py`).
 */
@Composable
fun RoomWall(light: RoomLight, modifier: Modifier = Modifier) {
    Crossfade(
        targetState = light.look,
        animationSpec = tween(LIGHT_TURN_MILLIS),
        label = "wall",
        modifier = modifier,
    ) { look -> SunlitWall(look, Modifier.fillMaxSize()) }
}

@Composable
private fun SunlitWall(look: RoomLook, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(look.wall)) {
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

/**
 * 벽에 달린 선반 한 줄: 기둥 없이 판자만 떠 있고, 판자 아래 오른쪽 벽에 비스듬한 그림자가 진다.
 * [light] 는 판자만 받는다. 메인 화면(빛이 있는 방)의 선반에는 볕이 만든 긴 그림자와 황동 받침이 더해진다 (2026-12-30 시안).
 * [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다. [grain] 은 몇 번째 줄인지: 줄마다 결이 다른 판자를 돌려 쓴다.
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
        light?.let { ShelfCast(it, modifier = Modifier.align(Alignment.BottomCenter)) }
        WallPlank(grain = grain, clips = light != null, modifier = Modifier.align(Alignment.BottomCenter).litBy(light))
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
private fun WallPlank(grain: Int, clips: Boolean, modifier: Modifier = Modifier) {
    val plank = ImageBitmap.imageResource(PlankImages[grain % PlankImages.size])
    val clip = if (clips) ImageBitmap.imageResource(R.drawable.shelf_clip) else null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PlankHeight)
            .drawBehind {
                drawPlankImage(plank, PlankNativeWidth, PlankMargin, size.width)
                clip?.let {
                    drawClip(it, ClipInset.toPx())
                    drawClip(it, size.width - (ClipInset + ClipSize).toPx())
                }
            },
    )
}

private fun DrawScope.drawClip(clip: ImageBitmap, left: Float) = drawImage(
    image = clip,
    dstOffset = IntOffset(left.roundToInt(), ClipTop.roundToPx()),
    dstSize = IntSize(ClipSize.roundToPx(), ClipSize.roundToPx()),
    filterQuality = FilterQuality.High,
)

/** 왼쪽 위의 해가 판자를 벽에 길게 드리운 그림자. 볕이 약해지면 함께 옅어진다. */
@Composable
private fun ShelfCast(light: RoomLight, modifier: Modifier = Modifier) {
    val cast = ImageBitmap.imageResource(R.drawable.shelf_cast)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PlankHeight)
            .drawBehind { drawPlankImage(cast, PlankNativeWidth, CastMargin, size.width, alpha = light.sun) },
    )
}
