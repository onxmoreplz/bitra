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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import com.habittracker.bitra.core.designsystem.component.WallShelfInset
import com.habittracker.bitra.core.designsystem.component.litBy
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 목록 맨 아래의 방 바닥 (2026-12-17 시안): 벽 아래쪽 몰딩과 걸레받이, 앞으로 뻗은 오크 마루, 그 위에 놓인 러그.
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
    val art = rememberRoomArt()
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize().clipToBounds().litBy(light)) {
            drawRoom(art, floorTop.toPx())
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

/** 벽 아래쪽 몰딩과 마루의 그림 (2026-12-30). 올리브나무 팝업의 장면도 같은 방이다. */
@Immutable
internal class RoomArt(val floor: ImageBitmap, val molding: ImageBitmap, val panel: ImageBitmap)

@Composable
internal fun rememberRoomArt(): RoomArt {
    val floor = ImageBitmap.imageResource(R.drawable.floor_oak)
    val molding = ImageBitmap.imageResource(R.drawable.wall_molding)
    val panel = ImageBitmap.imageResource(R.drawable.wall_panel)
    return remember(floor, molding, panel) { RoomArt(floor, molding, panel) }
}

/** 벽 몰딩과 마루. [floorTopPx] 는 벽과 마루가 만나는 줄이다. */
internal fun DrawScope.drawRoom(art: RoomArt, floorTopPx: Float) {
    drawWainscot(art, floorTopPx)
    drawFloor(art.floor, floorTopPx)
}

/**
 * 허리 몰딩·액자 몰딩·걸레받이 (2026-12-30 시안): 명암만 담은 그림(`scripts/main/make_wall_relief.py`)이라 벽에 든 볕이 그대로 비친다.
 * 세로 띠는 가로로 한결같아 늘여 깔고, 액자는 [PANEL_PITCH] 마다 되풀이한다.
 */
private fun DrawScope.drawWainscot(art: RoomArt, bottom: Float) {
    val height = MOLDING_HEIGHT.toPx()
    drawImage(
        image = art.molding,
        dstOffset = IntOffset(0, (bottom - height).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
    var left = PANEL_START.toPx()
    while (left < size.width) {
        drawImage(
            image = art.panel,
            dstOffset = IntOffset(left.roundToInt(), (bottom - PANEL_TOP.toPx()).roundToInt()),
            dstSize = IntSize(PANEL_WIDTH.roundToPx(), PANEL_HEIGHT.roundToPx()),
            filterQuality = FilterQuality.High,
        )
        left += PANEL_PITCH.toPx()
    }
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

/** 몰딩 띠 그림: 마루에서 허리 몰딩까지 134dp 와 그 위 여백 10dp. */
private val MOLDING_HEIGHT = 144.dp

/** 액자 몰딩 그림(둘레 그늘 8dp 포함)의 크기와 자리. 나무와 장 사이에 하나가 온전히 보이게 놓는다. */
private val PANEL_WIDTH = 100.dp
private val PANEL_HEIGHT = 82.dp
private val PANEL_TOP = 118.dp
private val PANEL_START = (-14).dp
private val PANEL_PITCH = 98.dp

private val FLOOR_BOTTOM = 36.dp
private val RUG_WIDTH = 330.dp
private const val RUG_ASPECT = 330f / 105f

/** 긴 러그 그림(590×105dp)을 이보다 크게 늘이지 않는다. */
private val WIDE_RUG_MAX = 760.dp
private const val WIDE_RUG_ASPECT = 590f / 105f
