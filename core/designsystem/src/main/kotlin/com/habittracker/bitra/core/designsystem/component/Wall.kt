package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
private val PlankShape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 4.dp, bottomStart = 4.dp)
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = WallShelfInset)
            .drawBehind {
                drawCastShadow()
                drawBrackets()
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
 * 판자 아래에 붙은 작은 놋쇠 브래킷 둘 (2026-12-16 시안): 위는 판자에 붙어 각지고 아래는 둥근 납작한 판에,
 * 아래쪽에 나사 하나. 왼쪽에서 빛을 받아 왼쪽이 밝고, 오른쪽 벽에 작은 그림자가 진다.
 * 판자 아래(상자 밖)에 그리므로 판자 그림자 위에 얹는다.
 */
private fun DrawScope.drawBrackets() {
    val width = BracketWidth.toPx()
    val height = BracketHeight.toPx()
    val radius = width / 2
    BRACKET_AT.forEach { at ->
        val left = size.width * at - width / 2
        val top = size.height - 1.dp.toPx()
        // 벽 그림자
        drawRoundRect(
            color = BracketShadow,
            topLeft = Offset(left + BracketShadowShift.toPx(), top + BracketShadowShift.toPx()),
            size = androidx.compose.ui.geometry.Size(width, height),
            cornerRadius = CornerRadius(radius),
        )
        val plate = Path().apply {
            moveTo(left, top)
            lineTo(left + width, top)
            lineTo(left + width, top + height - radius)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(left, top + height - width, left + width, top + height),
                startAngleDegrees = 0f,
                sweepAngleDegrees = HALF_TURN,
                forceMoveTo = false,
            )
            close()
        }
        drawPath(
            path = plate,
            brush = Brush.horizontalGradient(
                colors = listOf(BrassLight, BrassMid, BrassDark),
                startX = left,
                endX = left + width,
            ),
        )
        // 위쪽 판자에 닿는 곳의 가는 그늘
        drawRect(
            color = BracketSeam,
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(width, 1.dp.toPx()),
        )
        val center = Offset(left + width / 2, top + height - radius)
        drawCircle(color = ScrewRim, radius = SCREW_RADIUS.toPx(), center = center)
        drawCircle(color = ScrewFace, radius = SCREW_RADIUS.toPx() * SCREW_FACE, center = center)
        drawLine(
            color = ScrewSlot,
            start = center - Offset(SCREW_RADIUS.toPx() * SCREW_FACE, 0f),
            end = center + Offset(SCREW_RADIUS.toPx() * SCREW_FACE, 0f),
            strokeWidth = ScrewSlotWidth.toPx(),
        )
    }
}

private val BRACKET_AT = listOf(0.085f, 0.915f)
private val BracketWidth = 7.dp
private val BracketHeight = 15.dp
private val BracketShadowShift = 1.5.dp
private val BracketShadow = Color(0x1F000000)
private val BrassLight = Color(0xFFDCC292)
private val BrassMid = Color(0xFFC6A66E)
private val BrassDark = Color(0xFFA4834F)
private val BracketSeam = Color(0x33000000)
private val ScrewRim = Color(0xFF8E7142)
private val ScrewFace = Color(0xFFCDB383)
private val ScrewSlot = Color(0x99705530)
private val SCREW_RADIUS = 1.9.dp
private const val SCREW_FACE = 0.68f
private val ScrewSlotWidth = 0.6.dp
private const val HALF_TURN = 180f
