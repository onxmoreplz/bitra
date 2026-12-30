package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp

/**
 * 벽을 옆으로 길게 판 벽감 (2026-12-30 사용자 요청 "심플하게, 고급스럽게"). 보관함의 책·구슬·병은 모두 여기에 놓이고 가구는 없다.
 * 낮과 밤을 따로 찍었다: 밤에는 해가 지고 벽감 천장에 숨은 등만 남는다. 그림은 `scripts/main/render_alcove.py` 가 만든다.
 */
@Immutable
internal class AlcovePictures(val art: SlicedArt, val day: ImageBitmap, val night: ImageBitmap?)

/** 책과 병이 놓이는 벽감. */
@Composable
internal fun rememberAlcove(light: RoomLight): AlcovePictures =
    rememberPictures(light, PlainArt, R.drawable.archive_alcove, R.drawable.archive_alcove_night)

/** 구슬이 앉는 얕은 자리 다섯이 돌에 파인 벽감. */
@Composable
internal fun rememberSeats(light: RoomLight): AlcovePictures =
    rememberPictures(light, SeatsArt, R.drawable.archive_seats, R.drawable.archive_seats_night)

@Composable
private fun rememberPictures(
    light: RoomLight,
    art: SlicedArt,
    @DrawableRes day: Int,
    @DrawableRes night: Int,
): AlcovePictures {
    val dayImage = ImageBitmap.imageResource(day)
    val nightImage = nightImage(light, night)
    return remember(art, dayImage, nightImage) { AlcovePictures(art, dayImage, nightImage) }
}

/** 밤 그림은 어두워지기 시작할 때에만 읽는다. */
@Composable
internal fun nightImage(light: RoomLight, @DrawableRes id: Int): ImageBitmap? {
    val isDark by remember(light) { derivedStateOf { light.darkness > 0f } }
    return if (isDark) ImageBitmap.imageResource(id) else null
}

/**
 * 이 칸을 벽감의 열린 자리로 삼아 그린다. 칸의 아래 끝이 돌의 앞 모서리이고, 돌 앞면과 둘레의 벽은 칸 밖으로 넘친다.
 * [unit] 은 그림 1dp 를 화면 몇 dp 로 그리는지다.
 */
internal fun Modifier.alcove(pictures: AlcovePictures, light: RoomLight, unit: Float = 1f): Modifier = drawBehind {
    val px = unit * 1.dp.toPx()
    val place = Rect(-EDGE * px, -EDGE * px, size.width + EDGE * px, size.height + BELOW * px)
    drawDayAndNight(light, pictures.night) { image, tone ->
        drawSliced(image ?: pictures.day, pictures.art, place, px, tone)
    }
}

/** 낮 그림은 방의 빛을 받고, 밤 그림은 그 위에 어두워진 만큼 겹친다. [draw] 의 그림이 null 이면 낮 그림을 그린다. */
internal inline fun DrawScope.drawDayAndNight(
    light: RoomLight,
    night: ImageBitmap?,
    draw: DrawScope.(ImageBitmap?, SliceTone) -> Unit,
) {
    draw(null, SliceTone(filter = light.filter()))
    if (night != null) draw(night, SliceTone(alpha = light.darkness))
}

/** 아직 비어 있는 벽감: 무엇이 놓일 자리인지 안쪽 벽에 작게 적는다. */
@Composable
internal fun EmptyAlcove(
    text: String,
    pictures: AlcovePictures,
    light: RoomLight,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    AlcoveBox(pictures = pictures, light = light, height = height, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = HintText, lineHeight = HintLine),
            color = InsideInk.now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 280.dp),
        )
    }
}

@Composable
private fun AlcoveBox(
    pictures: AlcovePictures,
    light: RoomLight,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth().height(height).alcove(pictures, light),
        content = content,
    )
}

/** 그림이 열린 자리보다 넓게 담은 둘레와, 돌 앞 모서리 아래로 담은 높이 (그림 dp). */
private const val EDGE = 14f
private const val BELOW = 26f

// 벽감 그림 (392×216dp, 구슬의 벽감은 392×144dp). 둥근 귀와 돌은 늘이지 않는다
private val PlainArt = SlicedArt(width = 392f, part = Rect(0f, 0f, 392f, 216f), keep = Rect(64f, 40f, 64f, 52f))
private val SeatsArt = SlicedArt(width = 392f, part = Rect(0f, 0f, 392f, 144f), keep = Rect(64f, 40f, 64f, 52f))

/** 돌 앞면의 높이. 글은 이 아래의 벽에 적는다. */
internal val StoneFace = 9.dp

/** 벽감 안쪽 벽의 글자. 밤에도 등이 비추는 밝은 벽이라 짙은 글자다. */
private val InsideInk = DayNight(day = Color(0xFF6B6056), night = Color(0xFF2B2520))
private val HintText = 13.textDp
private val HintLine = 20.textDp
