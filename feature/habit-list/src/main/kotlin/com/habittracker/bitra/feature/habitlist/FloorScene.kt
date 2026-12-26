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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.WallShelfInset
import com.habittracker.bitra.core.designsystem.component.litBy
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 목록 맨 아래의 방 바닥 (2026-12-17 시안): 벽 아래 걸레받이, 앞으로 뻗은 오크 마루, 그 위에 놓인 러그.
 * 보관함·새 습관 버튼·올리브나무는 모두 이 마루 위에 선다. 바닥은 목록과 함께 스크롤한다.
 * [floorTop] 은 걸레받이 아래 끝(= 마루가 시작하는 줄)의 위치다. 보관함이 있으면 보관함 다리 중간에 맞춘다.
 * 마루·러그 그림은 `scripts/main/render_room.py` 가 3D 로 렌더링한다 (마루 412×560dp, 러그 330×105dp).
 */
@Composable
internal fun FloorScene(
    floorTop: Dp,
    light: RoomLight,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val floor = ImageBitmap.imageResource(R.drawable.floor_oak)
    val board = ImageBitmap.imageResource(R.drawable.baseboard)
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize().clipToBounds().litBy(light)) {
            drawRoom(floor, board, floorTop.toPx())
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            content()
            // 마루는 내비게이션 바 뒤까지 이어진다
            Spacer(modifier = Modifier.height(FLOOR_BOTTOM))
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

/**
 * 러그: 보관함 아래(다리 앞)에 놓이고 새 습관 버튼이 그 앞에 선다.
 * [wide] 면 펼친 화면의 폭에 맞춘 긴 러그다 (2026-12-26). 짧은 러그를 늘이면 실과 줄무늬가 뭉개져 따로 렌더링했다.
 */
@Composable
internal fun FloorRug(modifier: Modifier = Modifier, wide: Boolean = false) {
    Image(
        painter = painterResource(if (wide) R.drawable.floor_rug_wide else R.drawable.floor_rug),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = if (wide) {
            modifier
                .padding(horizontal = WallShelfInset)
                .widthIn(max = WIDE_RUG_MAX)
                .fillMaxWidth()
                .aspectRatio(WIDE_RUG_ASPECT)
        } else {
            modifier.width(RUG_WIDTH).aspectRatio(RUG_ASPECT)
        },
    )
}

/** 걸레받이와 마루. 올리브나무 팝업의 장면도 같은 바닥을 쓴다. */
internal fun DrawScope.drawRoom(floor: ImageBitmap, board: ImageBitmap, floorTopPx: Float) {
    drawBaseboard(board, floorTopPx)
    drawFloor(floor, floorTopPx)
}

/**
 * 걸레받이 (2026-12-22): 몰딩 단면을 3D 로 렌더링한 좁은 그림(위 6dp 는 벽에 지는 그늘)을 가로로 늘인다.
 * [bottom] 은 마루와 만나는 줄이다.
 */
private fun DrawScope.drawBaseboard(board: ImageBitmap, bottom: Float) {
    val height = BASEBOARD_HEIGHT.toPx()
    val shown = height + BASEBOARD_SHADE.toPx()
    drawImage(
        image = board,
        dstOffset = IntOffset(0, (bottom - shown).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), shown.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
    // 창에서 들어온 빛이 면 위를 비스듬히 지난다
    val light = size.width * BASE_LIGHT_FROM to size.width * BASE_LIGHT_TO
    drawLightBand(bottom - height, height, light.first, light.second, alpha = BASE_LIGHT_ALPHA)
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

internal val BASEBOARD_HEIGHT = 24.dp

/** 걸레받이 그림 위쪽, 벽에 지는 그늘의 높이. */
private val BASEBOARD_SHADE = 6.dp
private const val BASE_LIGHT_FROM = 0.12f
private const val BASE_LIGHT_TO = 0.34f
private const val BASE_LIGHT_ALPHA = 0.22f
private const val BASE_LIGHT_SLANT = 0.6f

private val FLOOR_BOTTOM = 36.dp
private val RUG_WIDTH = 330.dp
private const val RUG_ASPECT = 330f / 105f

/** 긴 러그 그림(590×105dp)을 이보다 크게 늘이지 않는다. */
private val WIDE_RUG_MAX = 760.dp
private const val WIDE_RUG_ASPECT = 590f / 105f
