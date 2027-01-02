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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.drawBead
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.rememberBeadSprites
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.min

/**
 * 오늘의 습관을 실에 꿴 구슬로 보여 준다 (2027-01-02 사용자 시안). 습관 하나가 구슬 한 알이다.
 * 주판처럼 **한 것은 호두색으로 물들어 왼쪽으로** 건너가고, 남은 것은 흰 구슬로 오른쪽 황동 마개 앞에 모여 있다.
 * 줄의 길이는 습관 수와 상관없이 화면 폭의 절반을 조금 넘고, 바로 뒤에 "7 / 15" 를 작게 적는다.
 * 돌아왔을 때 늘어난 만큼 구슬이 왼쪽으로 미끄러진다. [description] 은 화면 읽기가 읽는 글줄.
 */
@Composable
internal fun TodayBeadString(
    done: Int,
    total: Int,
    light: RoomLight,
    description: String,
    modifier: Modifier = Modifier,
) {
    val sprites = rememberBeadSprites()
    // 다른 화면에 다녀와도 앞서 보인 자리를 기억해, 그 자리에서부터 미끄러진다
    var shown by rememberSaveable { mutableIntStateOf(done) }
    val slid = remember { Animatable(shown.toFloat()) }
    LaunchedEffect(done) {
        slid.animateTo(done.toFloat(), tween(SLIDE_MILLIS, SLIDE_DELAY_MILLIS, FastOutSlowInEasing))
        shown = done
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth(STRING_FRACTION)
                .height(StringHeight)
                .litBy(light, near = true)
                .drawBehind { drawString(sprites, total, slid.value, light.darkness) },
        )
        Text(
            text = stringResource(R.string.habit_list_today_count, done, total),
            fontSize = 10.textDp,
            lineHeight = 14.textDp,
            color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(start = 6.dp)
                .background(Color.White.copy(alpha = mix(PILL_DAY, PILL_NIGHT, light.darkness)), CircleShape)
                .padding(horizontal = 6.dp, vertical = 1.dp)
                .clearAndSetSemantics {},
        )
    }
}

/** 실, 구슬 [total] 알, 오른쪽 끝의 마개. [slid] 알이 왼쪽으로 건너가 있고 소수점은 건너가는 중인 한 알이다. */
private fun DrawScope.drawString(sprites: BeadSprites, total: Int, slid: Float, darkness: Float) {
    val knob = KnobSize.toPx()
    val end = size.width - knob
    val middle = size.height / 2f
    drawLine(
        color = if (darkness > HALF) NightCord else Cord,
        start = Offset(0f, middle),
        end = Offset(end + knob / 2f, middle),
        strokeWidth = CordWidth.toPx(),
    )
    // 알이 많으면 줄 안에 다 들어가게 작아지고, 한 칸 남짓은 늘 비워 두어 한 것과 남은 것이 갈린다
    val diameter = min(BeadMax.toPx(), end / (total + GAP_BEADS))
    val walnut = walnutFilter(darkness)
    repeat(total) { index ->
        val crossed = (slid - index).coerceIn(0f, 1f)
        val left = index * diameter
        val right = end - (total - index) * diameter
        val done = crossed >= HALF
        drawBead(
            sprites = sprites,
            color = if (done) BeadColor.WOOD else BeadColor.WHITE,
            center = Offset(mix(right, left, crossed) + diameter / 2f, middle),
            diameter = diameter * BEAD_FILL,
            colorFilter = walnut.takeIf { done },
        )
    }
    val center = Offset(end + knob / 2f, middle)
    drawCircle(color = Brass, radius = knob / 2f, center = center)
    drawCircle(color = BrassShine, radius = knob * SHINE_SIZE, center = center - Offset(knob, knob) * SHINE_SHIFT)
}

/** 나무 구슬을 호두색으로 물들인다. 밤의 어두운 벽에서는 묻히지 않게 덜 물들인다. */
private fun walnutFilter(darkness: Float): ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToScale(
            redScale = mix(WALNUT_RED, NIGHT_RED, darkness),
            greenScale = mix(WALNUT_GREEN, NIGHT_GREEN, darkness),
            blueScale = mix(WALNUT_BLUE, NIGHT_BLUE, darkness),
            alphaScale = 1f,
        )
    },
)

private fun mix(from: Float, to: Float, amount: Float): Float = from + (to - from) * amount

/** 날짜 아래 여백을 뺀 폭에서 줄이 차지하는 몫: 화면 폭으로는 절반을 조금 넘는다. */
private const val STRING_FRACTION = 0.62f
private const val SLIDE_MILLIS = 700
private const val SLIDE_DELAY_MILLIS = 350
private const val GAP_BEADS = 1.5f

/** 구슬 그림 사이에 아주 가는 틈을 남기는 지름의 몫. */
private const val BEAD_FILL = 0.94f
private const val WALNUT_RED = 0.58f
private const val WALNUT_GREEN = 0.43f
private const val WALNUT_BLUE = 0.33f
private const val NIGHT_RED = 0.88f
private const val NIGHT_GREEN = 0.70f
private const val NIGHT_BLUE = 0.52f
private const val PILL_DAY = 0.6f
private const val HALF = 0.5f
private const val SHINE_SIZE = 0.15f
private const val SHINE_SHIFT = 0.13f
private const val PILL_NIGHT = 0.12f
private val StringHeight = 18.dp
private val BeadMax = 14.dp
private val KnobSize = 6.dp
private val CordWidth = 1.2.dp
private val Cord = Color(0xFF7A6248)
private val NightCord = Color(0xFFB7A489)
private val Brass = Color(0xFF96703E)
private val BrassShine = Color(0xFFE0BE80)
