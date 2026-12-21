package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 목록 맨 아래의 방 바닥 (2026-12-17 시안): 벽 아래 걸레받이, 곧은 가로 판 밝은 오크 마루, 그 위에 놓인 러그.
 * 보관함·새 습관 버튼·(선반에 못 올라간) 올리브나무는 모두 이 마루 위에 선다. 바닥은 목록과 함께 스크롤한다.
 * [floorTop] 은 걸레받이 아래 끝(= 마루가 시작하는 줄)의 위치다. 보관함이 있으면 보관함 다리 중간에 맞춘다.
 * 그림은 `scripts/main/make_floor.py` 가 만든다 (마루 한 칸 120×80dp, 러그 330×105dp).
 */
@Composable
internal fun FloorScene(
    floorTop: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tile = ImageBitmap.imageResource(R.drawable.floor_oak)
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize().clipToBounds()) { drawRoom(tile, floorTop.toPx()) }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            content()
            // 마루는 내비게이션 바 뒤까지 이어진다
            Spacer(modifier = Modifier.height(FLOOR_BOTTOM))
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

/** 러그: 보관함 아래(다리 앞)에 놓이고 새 습관 버튼이 그 앞에 선다. */
@Composable
internal fun FloorRug(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.floor_rug),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .width(RUG_WIDTH)
            .aspectRatio(RUG_ASPECT),
    )
}

private fun DrawScope.drawRoom(tile: ImageBitmap, floorTopPx: Float) {
    val baseboard = BASEBOARD_HEIGHT.toPx()
    val boardTop = floorTopPx - baseboard
    drawBaseboard(boardTop, baseboard)
    drawFloor(tile, floorTopPx)
}

/** 걸레받이: 따뜻한 흰색 몰딩. 윗단(캡)이 빛을 받고, 그 아래 홈, 넓은 면, 아랫단의 어두운 선. */
private fun DrawScope.drawBaseboard(top: Float, height: Float) {
    val w = size.width
    // 벽에 드리운 아주 옅은 윗그늘
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, WallCapShade), startY = top - 6.dp.toPx(), endY = top),
        topLeft = Offset(0f, top - 6.dp.toPx()),
        size = androidx.compose.ui.geometry.Size(w, 6.dp.toPx()),
    )
    val cap = height * CAP_RATIO
    // 윗단(캡)
    drawRect(CapLight, Offset(0f, top), androidx.compose.ui.geometry.Size(w, cap))
    drawRect(
        Brush.verticalGradient(listOf(CapTopLight, CapBottomShade), startY = top, endY = top + cap),
        Offset(0f, top),
        androidx.compose.ui.geometry.Size(w, cap),
    )
    // 캡 아래 홈 (그늘 한 줄)
    drawRect(GrooveShade, Offset(0f, top + cap), androidx.compose.ui.geometry.Size(w, 1.5.dp.toPx()))
    // 넓은 면
    val faceTop = top + cap + 1.5.dp.toPx()
    drawRect(
        Brush.verticalGradient(listOf(FaceTop, FaceBottom), startY = faceTop, endY = top + height),
        Offset(0f, faceTop),
        androidx.compose.ui.geometry.Size(w, top + height - faceTop),
    )
    // 아랫단: 마루에 닿는 어두운 선
    drawRect(EdgeShade, Offset(0f, top + height - 1.5.dp.toPx()), androidx.compose.ui.geometry.Size(w, 1.5.dp.toPx()))
    // 창에서 들어온 빛이 면 위를 비스듬히 지난다
    drawLightBand(top, height, w * BASE_LIGHT_FROM, w * BASE_LIGHT_TO, alpha = BASE_LIGHT_ALPHA)
}

private fun DrawScope.drawLightBand(top: Float, height: Float, fromX: Float, toX: Float, alpha: Float) {
    val path = Path().apply {
        moveTo(fromX, top)
        lineTo(toX, top)
        lineTo(toX - height * BASE_LIGHT_SLANT, top + height)
        lineTo(fromX - height * BASE_LIGHT_SLANT, top + height)
        close()
    }
    drawPath(path, Color.White.copy(alpha = alpha))
}

/**
 * 곧은 오크 마루: 한 칸 그림(판자 [TILE_ROWS]줄)을 판자 한 줄씩 원근에 맞게 늘려 깐다 (2026-12-22, 한 칸씩 깔던 것을 줄 단위로 바꿔
 * 판자 폭이 줄마다 부드럽게 넓어지고 같은 판자 무늬가 반복돼 보이지 않는다). 걸레받이 아래 그늘과 창에서 비스듬히 들어온 빛을 얹는다.
 */
private fun DrawScope.drawFloor(tile: ImageBitmap, top: Float) {
    val tileW = TILE_WIDTH.toPx()
    val columns = ceil(size.width / tileW).toInt()
    val w = tileW.roundToInt()
    val srcRowH = tile.height / TILE_ROWS
    val plank = PLANK_HEIGHT.toPx()
    // 정면에서 본 원근: 걸레받이 쪽(먼 곳)은 판자 줄이 촘촘하고 앞으로 올수록 넓어진다
    var y = top
    var row = 0
    while (y < size.height) {
        val scale = minOf(PERSPECTIVE_NEAR, PERSPECTIVE_FAR + PERSPECTIVE_STEP * row)
        val nextY = y + plank * scale
        val dstTop = y.roundToInt()
        val dstH = (nextY.roundToInt() - dstTop).coerceAtLeast(1)
        // 3 은 8 과 서로소라 8줄을 모두 거치되 이웃한 줄이 같은 무늬가 되지 않는다
        val srcRow = (row * SOURCE_ROW_STRIDE) % TILE_ROWS
        for (col in 0 until columns) {
            drawImage(
                image = tile,
                srcOffset = IntOffset(0, srcRow * srcRowH),
                srcSize = IntSize(tile.width, srcRowH),
                dstOffset = IntOffset((col * tileW).roundToInt(), dstTop),
                dstSize = IntSize(w, dstH),
                filterQuality = FilterQuality.Medium,
            )
        }
        y = nextY
        row++
    }
    val bottom = size.height
    // 마루 위로 가장 먼 곳(걸레받이 아래)의 그늘
    drawRect(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to ContactShade,
                CONTACT_MID_AT to ContactShade.copy(alpha = CONTACT_MID_ALPHA),
                1f to Color.Transparent,
            ),
            startY = top,
            endY = top + CONTACT_DEPTH.toPx(),
        ),
        Offset(0f, top),
        androidx.compose.ui.geometry.Size(size.width, CONTACT_DEPTH.toPx()),
    )
    // 창에서 들어온 빛 두 줄 (왼쪽 위에서 오른쪽 아래로)
    val reach = (bottom - top)
    drawFloorLight(top, reach, size.width * LIGHT_A_FROM, size.width * LIGHT_A_TO, LIGHT_A_ALPHA)
    drawFloorLight(top, reach, size.width * LIGHT_B_FROM, size.width * LIGHT_B_TO, LIGHT_B_ALPHA)
    // 가까울수록(아래) 아주 조금 어두워 방의 깊이를 만든다
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, DepthShade), startY = top, endY = bottom),
        Offset(0f, top),
        androidx.compose.ui.geometry.Size(size.width, bottom - top),
    )
}

private fun DrawScope.drawFloorLight(top: Float, reach: Float, fromX: Float, toX: Float, alpha: Float) {
    val slant = reach * FLOOR_LIGHT_SLANT
    val path = Path().apply {
        moveTo(fromX, top)
        lineTo(toX, top)
        lineTo(toX + slant, top + reach)
        lineTo(fromX + slant, top + reach)
        close()
    }
    drawPath(
        path,
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = alpha), Color.White.copy(alpha = alpha * LIGHT_TAIL)),
            startY = top,
            endY = top + reach,
        ),
    )
}

/** 마루 그림 한 칸의 가로 (dp). 360 × 128 (판자 8줄, 줄당 [PLANK_HEIGHT]). */
private val TILE_WIDTH = 360.dp
private val PLANK_HEIGHT = 16.dp
private const val TILE_ROWS = 8
private const val SOURCE_ROW_STRIDE = 3
private const val PERSPECTIVE_FAR = 0.55f
private const val PERSPECTIVE_STEP = 0.025f
private const val PERSPECTIVE_NEAR = 1.5f

/** 걸레받이 높이와, 윗단(캡)이 차지하는 비율. */
internal val BASEBOARD_HEIGHT = 24.dp
private const val CAP_RATIO = 0.22f
private const val BASE_LIGHT_FROM = 0.12f
private const val BASE_LIGHT_TO = 0.34f
private const val BASE_LIGHT_ALPHA = 0.22f
private const val BASE_LIGHT_SLANT = 0.6f
private const val CONTACT_MID_AT = 0.5f
private const val CONTACT_MID_ALPHA = 0.10f
private const val LIGHT_A_FROM = 0.05f
private const val LIGHT_A_TO = 0.32f
private const val LIGHT_A_ALPHA = 0.13f
private const val LIGHT_B_FROM = 0.52f
private const val LIGHT_B_TO = 0.70f
private const val LIGHT_B_ALPHA = 0.08f
private const val FLOOR_LIGHT_SLANT = 0.45f
private const val LIGHT_TAIL = 0.2f

private val CONTACT_DEPTH = 26.dp
private val FLOOR_BOTTOM = 36.dp
private val RUG_WIDTH = 330.dp
private const val RUG_ASPECT = 1320f / 420f

private val WallCapShade = Color(0x14000000)
private val CapLight = Color(0xFFFBF9F4)
private val GrooveShade = Color(0xFFD9D3C6)
private val FaceTop = Color(0xFFF6F3EC)
private val FaceBottom = Color(0xFFE9E3D6)
private val EdgeShade = Color(0xFFCFC8B9)
private val ContactShade = Color(0x40000000)
private val CapTopLight = Color(0x14FFFFFF)
private val CapBottomShade = Color(0x10000000)
private val DepthShade = Color(0x14000000)
