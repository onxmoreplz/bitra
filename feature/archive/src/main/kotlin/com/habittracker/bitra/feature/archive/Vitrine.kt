package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 진열장의 상판. */
@Composable
internal fun VitrineTop(images: VitrineImages, light: RoomLight, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.fillMaxWidth().height(TopHeight).litBy(light).drawBehind {
            drawSliced(images.top, TopArt, vitrinePlace(size.height), 1.dp.toPx())
        },
    )
}

/** 병이 서는 한 층의 바탕: 위의 [opening] 이 칸이고 그 아래 [VitrineRail] 이 이름표를 붙이는 앞판이다. 칸 속은 밤에도 등이 켜져 있다. */
internal fun Modifier.vitrineBay(image: ImageBitmap, opening: Dp, light: RoomLight): Modifier = drawBehind {
    val unit = 1.dp.toPx()
    val place = vitrinePlace(size.height)
    val outside = light.filter()
    drawSliced(image, BayArt, place, unit, outside)
    if (outside != null) {
        val side = (VitrineSide + VitrinePost).toPx()
        clipRect(side, 0f, size.width - side, opening.toPx()) {
            drawSliced(image, BayArt, place, unit, light.filter(near = true))
        }
    }
}

/** 해가 바뀌는 층 위에 두는 앞판. 왼쪽에 해를 새긴다. 상판 바로 아래([first])에서는 벽 그림자를 그리지 않아 이음매가 없다. */
@Composable
internal fun YearRail(
    year: Int,
    image: ImageBitmap,
    light: RoomLight,
    first: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(YearHeight)
            .drawBehind {
                clipRect(right = if (first) size.width - VitrineSide.toPx() else size.width) {
                    drawSliced(image, RailArt, vitrinePlace(size.height), 1.dp.toPx(), light.filter())
                }
            },
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = YearText, lineHeight = YearLine),
            color = Engraved.now,
            modifier = Modifier
                .padding(start = VitrineSide + VitrinePost + 14.dp)
                .semantics { heading() },
        )
    }
}

/** 진열장의 다리와 마루. 목록이 짧으면 마루가 화면 끝까지 이어지고, 내비게이션 바 뒤까지 깔린다. */
@Composable
internal fun VitrineFoot(images: VitrineImages, light: RoomLight, bottomBar: Dp, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(FootHeight + bottomBar)
            .drawBehind {
                val unit = 1.dp.toPx()
                // 마루가 이 칸을 넘쳐 그려지므로 층을 만드는 litBy 대신 그림마다 빛을 입힌다
                val filter = light.filter()
                drawFloor(images.floor, unit, filter)
                drawSliced(images.foot, FootArt, vitrinePlace(FOOT_ART * unit), unit, filter)
            },
    )
}

/** 걸레받이는 높이를 지키고 마루는 화면 폭을 덮게 키운다. 이 칸보다 아래로 넘쳐도 목록의 끝이라 보기 좋게 이어진다. */
private fun DrawScope.drawFloor(image: ImageBitmap, unit: Float, filter: ColorFilter?) {
    val line = FLOOR_LINE * unit
    drawSliced(image, SkirtingArt, Rect(0f, 0f, size.width, line), unit, filter)
    val scale = maxOf(size.width, FLOOR_ART_WIDTH * unit) / FLOOR_ART_WIDTH
    val left = (size.width - FLOOR_ART_WIDTH * scale) / 2f
    drawSliced(
        image = image,
        art = PlanksArt,
        place = Rect(Offset(left, line), Offset(left + FLOOR_ART_WIDTH * scale, line + PLANKS * scale)),
        unit = unit,
        filter = filter,
    )
}

/** 그림의 둘레(그림자)까지 놓는 자리. 진열장은 화면 양옆에서 [VitrineSide] 만큼 떨어져 선다. */
private fun DrawScope.vitrinePlace(height: Float): Rect = Rect(
    left = (VitrineSide - ArtLeft).toPx(),
    top = 0f,
    right = size.width - (VitrineSide - ArtRight).toPx(),
    bottom = height,
)

/** 화면 옆에서 진열장까지, 진열장 옆 기둥의 폭. */
internal val VitrineSide = 24.dp
internal val VitrinePost = 14.dp

/** 이름표를 붙이는 앞판의 높이. */
internal val VitrineRail = 46.dp

/** 병 밑면은 선반 앞 모서리보다 이만큼 안쪽(위)에 있다. */
internal val VitrineLift = 5.dp

private val ArtLeft = 14.dp
private val ArtRight = 30.dp
private const val ART_WIDTH = 564f

/** 늘이지 않는 양 끝: 그림자와 상판의 튀어나온 끝, 기둥. */
private const val KEEP_LEFT = 32f
private const val KEEP_RIGHT = 50f

private const val OPENING = 150f
private const val RAIL = 46f
private const val FOOT_ART = 76f
private val TopHeight = 40.dp
private val YearHeight = 36.dp
private val TopArt = SlicedArt(ART_WIDTH, Rect(0f, 0f, ART_WIDTH, 40f), Rect(KEEP_LEFT, 20f, KEEP_RIGHT, 20f))

/** 칸은 위의 그늘과 아래의 선반·앞판을 두고 뒤판의 가운데만 늘이고 줄인다. */
private val BayArt =
    SlicedArt(ART_WIDTH, Rect(0f, 0f, ART_WIDTH, OPENING + RAIL), Rect(KEEP_LEFT, 40f, KEEP_RIGHT, RAIL + 30f))
private val RailArt =
    SlicedArt(ART_WIDTH, Rect(0f, OPENING, ART_WIDTH, OPENING + RAIL), Rect(KEEP_LEFT, 8f, KEEP_RIGHT, 6f))
private val FootArt = SlicedArt(ART_WIDTH, Rect(0f, 0f, ART_WIDTH, FOOT_ART), Rect(KEEP_LEFT, 38f, KEEP_RIGHT, 38f))

// 마루 그림 (412×430dp): 위 30dp 는 걸레받이, 그 아래 400dp 가 마루
private const val FLOOR_ART_WIDTH = 412f
private const val SKIRTING = 30f
private const val PLANKS = 400f

/** 앞판 아래에서 벽과 마루가 만나는 줄까지. */
private const val FLOOR_LINE = 26.5f

/** 걸레받이 위의 옅은 그늘. 앞판을 덮지 않게 이 칸 안에서만 그린다. */
private const val SKIRTING_HIDDEN = SKIRTING - FLOOR_LINE
private val SkirtingArt =
    SlicedArt(FLOOR_ART_WIDTH, Rect(0f, SKIRTING_HIDDEN, FLOOR_ART_WIDTH, SKIRTING), Rect(0f, 12f, 0f, 12f))
private val PlanksArt =
    SlicedArt(FLOOR_ART_WIDTH, Rect(0f, SKIRTING, FLOOR_ART_WIDTH, SKIRTING + PLANKS), Rect.Zero)

/** 다리와 그 앞에 보이는 마루. */
private val FootHeight = 124.dp

/** 나무에 새긴 글자. 밤에는 앞판이 어두워져 밝은 글자다. */
private val Engraved = DayNight(day = Color(0xFF432B1B), night = NightTones.Soft)
private val YearText = 16.textDp
private val YearLine = 21.textDp
