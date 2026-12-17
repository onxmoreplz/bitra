package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R

/** 벽에 단 선반 판자가 양옆 화면 가장자리에서 떨어진 거리. */
private val WallShelfInset = 24.dp
private val CastDrop = 34.dp
private val CastShift = 14.dp
private const val CAST_FADE = 0.11f
private const val CAST_MID = 0.045f
private const val CAST_MID_AT = 0.35f
private val ContactDrop = 4.dp
private const val CONTACT_FADE = 0.10f
private val WallTop = Color(0xFFFFFFFF)
private val WallBottom = Color(0xFFFFFFFF)
private val BrightWallTop = Color(0xFFFFFFFF)
private val BrightWallBottom = Color(0xFFFFFFFF)
private val LightBand = Color(0x2EFFFFFF)
private val ShadeBand = Color(0x066E503D)
// 위쪽 두 모서리는 벽에 닿는 쪽이라 각지게 두고, 앞쪽 아래 모서리만 살짝 둥글린다 (2026-12-15)
private val PlankShape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomEnd = 5.dp, bottomStart = 5.dp)

/** 판자 양끝의 마구리(잘린 면)가 보이는 폭. 끝으로 갈수록 그늘져 모서리가 둥글게 접혀 보인다 (2026-12-17). */
private val PlankEndWidth = 7.dp
private val PlankEndShade = Color(0x33000000)
private val PlankBackShade = Color(0x1F785A3C)
private val PlankTopWash = Color(0x59FFF8EC)
private val PlankFrontLight = Color(0x40FFFFFF)
private val PlankFrontFill = Color(0xFFCBB292)
private val PlankFrontEdgeLight = Color(0x66FFF4E0)
private const val PLANK_FRONT_GRAIN = 0.35f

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
 * [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다.
 */
@Composable
fun WallShelf(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val bracket = ImageBitmap.imageResource(R.drawable.shelf_bracket)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = WallShelfInset)
            .drawBehind {
                drawCastShadow()
                drawBrackets(bracket)
            },
    ) {
        WallPlank(modifier = Modifier.align(Alignment.BottomCenter))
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
 * 벽 선반 판자 (2026-12-15 시안): 위에서 비스듬히 본 두꺼운 밝은 오크 한 장.
 * 윗면은 뒤(위)가 살짝 어둡고 앞 모서리로 올수록 밝아지며, 그 앞 모서리에 가는 밝은 선이 있다.
 * 앞면은 윗면보다 한 단계 짙고 평평하다 (아래 가장자리의 어두운 선은 2026-12-15 에 없앴다).
 * 높이는 [PlankHeight] 라 병·화분 자리는 그대로다.
 */
@Composable
private fun WallPlank(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(PlankHeight).clip(PlankShape)) {
        OakShelfTopImage(modifier = Modifier.fillMaxWidth().height(PlankFace))
        Box(modifier = Modifier.fillMaxWidth().height(PlankFace).background(PlankTopWash))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankFace)
                .background(Brush.verticalGradient(listOf(PlankBackShade, Color.Transparent, PlankFrontLight))),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(PlankFront)
                .background(PlankFrontFill),
        ) {
            OakShelfFrontImage(modifier = Modifier.matchParentSize().alpha(PLANK_FRONT_GRAIN))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PlankFrontEdgeLight))
        }
        // 양끝 마구리: 왼쪽은 빛이 닿는 쪽이라 옅게, 오른쪽은 그늘져 조금 더 짙게. 판자를 네모로 잘라 낸 느낌을 줄인다
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(PlankEndWidth)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(PlankEndShade.copy(alpha = 0.14f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(PlankEndWidth)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color.Transparent, PlankEndShade))),
        )
    }
}

/**
 * 판자 아래 벽에 지는 그림자 (2026-12-16 시안): 판자 바로 아래의 짙고 좁은 그늘과, 오른쪽 아래로 조금 밀려
 * 부드럽게 사라지는 넓은 그늘. 중립 검정 알파만 쓴다 (갈색은 흰 벽 위에서 붉게 보였다, 2026-12-15).
 */
private fun DrawScope.drawCastShadow() {
    val top = size.height
    val drop = CastDrop.toPx()
    val shift = CastShift.toPx()
    val inset = ShadowStart.toPx()
    val path = Path().apply {
        moveTo(inset, top)
        lineTo(size.width - inset, top)
        lineTo(size.width + shift, top + drop)
        lineTo(inset + shift * 2, top + drop)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Black.copy(alpha = CAST_FADE),
                CAST_MID_AT to Color.Black.copy(alpha = CAST_MID),
                1f to Color.Transparent,
            ),
            startY = top,
            endY = top + drop,
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = CONTACT_FADE), Color.Transparent),
            startY = top,
            endY = top + ContactDrop.toPx(),
        ),
        topLeft = Offset(inset / 2, top),
        size = androidx.compose.ui.geometry.Size(size.width - inset, ContactDrop.toPx()),
    )
}

private val ShadowStart = 10.dp

/**
 * 판자 아래에 붙은 작은 놋쇠 브래킷 둘 (2026-12-16 시안): 헤어라인 무광 놋쇠 판에 접시머리 나사 하나,
 * 오른쪽 아래 벽 그림자까지 한 장의 그림(`shelf_bracket.webp`, `scripts/main/make_main_props.py`, 1dp = 8px)이다.
 * 판자 아래(상자 밖)에 그리므로 판자 그림자 위에 얹는다.
 */
private fun DrawScope.drawBrackets(image: ImageBitmap) {
    val width = image.width / BRACKET_PX * density
    val height = image.height / BRACKET_PX * density
    BRACKET_AT.forEach { at ->
        // 그림 왼쪽 1.5dp 뒤에서 판(5.5dp)이 시작하므로, 판 가운데가 at 에 오게 놓는다
        val left = size.width * at - (BRACKET_PLATE_LEFT + BRACKET_PLATE_WIDTH / 2f) * density
        drawImage(
            image = image,
            dstOffset = IntOffset(left.roundToInt(), (size.height - 1.dp.toPx()).roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
    }
}

private val BRACKET_AT = listOf(0.085f, 0.915f)
private const val BRACKET_PX = 8f
private const val BRACKET_PLATE_LEFT = 1.5f
private const val BRACKET_PLATE_WIDTH = 5.5f
