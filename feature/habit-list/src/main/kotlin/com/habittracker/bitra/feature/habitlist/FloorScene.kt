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
 * 목록 맨 아래의 방 바닥 (2026-12-17 시안): 벽 아래 걸레받이, 앞으로 뻗은 오크 마루, 그 위에 놓인 러그.
 * 보관함·새 습관 버튼·(선반에 못 올라간) 올리브나무는 모두 이 마루 위에 선다. 바닥은 목록과 함께 스크롤한다.
 * [floorTop] 은 걸레받이 아래 끝(= 마루가 시작하는 줄)의 위치다. 보관함이 있으면 보관함 다리 중간에 맞춘다.
 * 마루·러그 그림은 `scripts/main/render_room.py` 가 3D 로 렌더링한다 (마루 412×560dp, 러그 330×105dp).
 */
@Composable
internal fun FloorScene(
    floorTop: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val floor = ImageBitmap.imageResource(R.drawable.floor_oak)
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize().clipToBounds()) { drawRoom(floor, floorTop.toPx()) }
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

private fun DrawScope.drawRoom(floor: ImageBitmap, floorTopPx: Float) {
    val baseboard = BASEBOARD_HEIGHT.toPx()
    val boardTop = floorTopPx - baseboard
    drawBaseboard(boardTop, baseboard)
    drawFloor(floor, floorTopPx)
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
 * 앞으로 뻗은 오크 마루 (2026-12-22): 원근·햇살·판자 이음새까지 담긴 렌더링 한 장을 위 끝(벽 모서리)에 맞춰 깐다.
 * 화면 폭과 마루 높이를 모두 덮도록 키우고 남는 쪽은 자른다. 러그 그림과 카메라가 같아 폰 폭에서 원근이 맞는다.
 */
private fun DrawScope.drawFloor(floor: ImageBitmap, top: Float) {
    val height = size.height - top
    if (height <= 0f) return
    val scale = maxOf(size.width / floor.width, height / floor.height)
    val shown = IntSize((size.width / scale).roundToInt(), (height / scale).roundToInt())
    drawImage(
        image = floor,
        srcOffset = IntOffset((floor.width - shown.width) / 2, 0),
        srcSize = shown,
        dstOffset = IntOffset(0, top.roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), ceil(height).toInt()),
        filterQuality = FilterQuality.Medium,
    )
}

/** 걸레받이 높이와, 윗단(캡)이 차지하는 비율. */
internal val BASEBOARD_HEIGHT = 24.dp
private const val CAP_RATIO = 0.22f
private const val BASE_LIGHT_FROM = 0.12f
private const val BASE_LIGHT_TO = 0.34f
private const val BASE_LIGHT_ALPHA = 0.22f
private const val BASE_LIGHT_SLANT = 0.6f

private val FLOOR_BOTTOM = 36.dp
private val RUG_WIDTH = 330.dp
private const val RUG_ASPECT = 1320f / 420f

private val WallCapShade = Color(0x14000000)
private val CapLight = Color(0xFFFBF9F4)
private val GrooveShade = Color(0xFFD9D3C6)
private val FaceTop = Color(0xFFF6F3EC)
private val FaceBottom = Color(0xFFE9E3D6)
private val EdgeShade = Color(0xFFCFC8B9)
private val CapTopLight = Color(0x14FFFFFF)
private val CapBottomShade = Color(0x10000000)
