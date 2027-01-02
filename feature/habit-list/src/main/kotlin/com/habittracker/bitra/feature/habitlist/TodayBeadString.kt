package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.textDp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 오늘의 습관을 황동 막대에 꿴 나무 구슬로 보여 준다 (2027-01-02 사용자 시안). 습관 하나가 구슬 한 알이다.
 * **한 것은 손때 오른 짙은 나무, 남은 것은 칠하지 않은 흰 나무**이고 왼쪽부터 채워진다.
 * 막대의 길이는 습관 수와 상관없이 화면 폭의 절반을 조금 넘고, 알이 많으면 작아진다.
 * 뒤에는 남은 수를 "7개 남음" 으로 작게 적는다: "8/15" 는 8월 15일로 읽혔다.
 * 그림은 `scripts/main/render_props.py day_string`. 수는 위의 글줄이 말하므로 화면 읽기는 이 줄을 건너뛴다.
 */
@Composable
internal fun TodayBeadString(done: Int, total: Int, light: RoomLight, modifier: Modifier = Modifier) {
    val rod = ImageBitmap.imageResource(R.drawable.day_rod)
    val filledBead = ImageBitmap.imageResource(R.drawable.day_bead_done)
    val emptyBead = ImageBitmap.imageResource(R.drawable.day_bead_left)
    val art = remember(rod, filledBead, emptyBead) { StringArt(rod, filledBead, emptyBead) }
    // 다른 화면에 다녀와도 앞서 보인 수를 기억해, 새로 채운 알이 그때부터 서서히 물든다
    var shown by rememberSaveable { mutableIntStateOf(done) }
    val filled = remember { Animatable(shown.toFloat()) }
    LaunchedEffect(done) {
        filled.animateTo(done.toFloat(), tween(FILL_MILLIS, FILL_DELAY_MILLIS, FastOutSlowInEasing))
        shown = done
    }
    val left = total - done
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().clearAndSetSemantics {},
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth(STRING_FRACTION)
                .height(StringHeight)
                .litBy(light, near = true)
                .drawBehind { drawString(art, total, filled.value) },
        )
        Text(
            text = if (left > 0) {
                pluralStringResource(R.plurals.habit_list_today_left, left, left)
            } else {
                stringResource(R.string.habit_list_today_full)
            },
            fontSize = 10.textDp,
            lineHeight = 14.textDp,
            color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(start = 8.dp)
                .background(Color.White.copy(alpha = PILL_DAY + (PILL_NIGHT - PILL_DAY) * light.darkness), CircleShape)
                .padding(horizontal = 7.dp, vertical = 1.dp),
        )
    }
}

private class StringArt(val rod: ImageBitmap, val filled: ImageBitmap, val empty: ImageBitmap)

/** 막대와 구슬 [total] 알. [filled] 알이 채워졌고 소수점은 물드는 중인 한 알이다. */
private fun DrawScope.drawString(art: StringArt, total: Int, filled: Float) {
    drawRod(art.rod)
    val start = KnobRoom.toPx()
    val slot = (size.width - start - start) / total
    val side = min(BeadMax.toPx(), slot * BEAD_FILL) * BEAD_SIDE
    repeat(total) { index ->
        val topLeft = Offset(start + slot * (index + HALF) - side / 2f, (size.height - side) / 2f)
        val share = (filled - index).coerceIn(0f, 1f)
        if (share < 1f) drawBeadArt(art.empty, topLeft, side, 1f)
        if (share > 0f) drawBeadArt(art.filled, topLeft, side, share)
    }
}

private fun DrawScope.drawBeadArt(image: ImageBitmap, topLeft: Offset, side: Float, alpha: Float) = drawImage(
    image = image,
    dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
    dstSize = IntSize(side.roundToInt(), side.roundToInt()),
    alpha = alpha,
    filterQuality = FilterQuality.High,
)

/** 막대 그림의 양 끝(알)은 제 크기로 두고 가운데만 늘인다. */
private fun DrawScope.drawRod(rod: ImageBitmap) {
    val end = RodEnd.toPx().roundToInt()
    val height = (RodEnd.toPx() * rod.height / ROD_END_PX).roundToInt()
    val top = ((size.height - height) / 2f).roundToInt()
    val width = size.width.roundToInt()
    val middle = rod.width - ROD_END_PX - ROD_END_PX
    listOf(
        Triple(0, ROD_END_PX, 0 to end),
        Triple(ROD_END_PX, middle, end to width - end - end),
        Triple(rod.width - ROD_END_PX, ROD_END_PX, width - end to end),
    ).forEach { (from, length, to) ->
        drawImage(
            image = rod,
            srcOffset = IntOffset(from, 0),
            srcSize = IntSize(length, rod.height),
            dstOffset = IntOffset(to.first, top),
            dstSize = IntSize(to.second, height),
            filterQuality = FilterQuality.High,
        )
    }
}

/** 날짜 아래 여백을 뺀 폭에서 막대가 차지하는 몫: 화면 폭으로는 절반을 조금 넘는다. */
private const val STRING_FRACTION = 0.64f
private const val FILL_MILLIS = 700
private const val FILL_DELAY_MILLIS = 350
private const val HALF = 0.5f

/** 한 알의 자리에서 구슬이 차지하는 몫. 남은 틈으로 막대가 보인다. */
private const val BEAD_FILL = 0.76f

/** 구슬 그림(그림자 자리 포함)의 한 변은 구슬 지름의 이만큼이다 (`BEAD_SIDE` ÷ 지름). */
private const val BEAD_SIDE = 2.2f / 1.4f

/** 막대 그림에서 끝 알이 든 조각의 폭(px). 그림은 1cm = 44px 이고 화면에서는 1cm = 10dp 다. */
private const val ROD_END_PX = 44
private val RodEnd = 10.dp
private val StringHeight = 20.dp
private val BeadMax = 12.dp
private val KnobRoom = 7.dp
private const val PILL_DAY = 0.6f
private const val PILL_NIGHT = 0.12f
