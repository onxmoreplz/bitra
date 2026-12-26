package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DayPart

/**
 * 맨 위 선반의 모래시계 (2026-12-26 사용자 결정). 하루가 지날수록 위의 모래가 아래로 내려간다.
 * 시간대 배경을 껐으면([part] 가 null) 모래가 반쯤 남은 채로 서 있다.
 * 타이머가 흐르는 동안에는 남은 시간에 가장 가까운 그림을 [part] 로 받는다 (2026-12-27).
 * 그림은 `scripts/main/render_hourglass.py` 가 3D 로 만든다: 유리 뒤의 벽이 비치도록 투명하다.
 */
@Composable
fun Hourglass(part: DayPart?, contentDescription: String?, modifier: Modifier = Modifier) {
    Crossfade(
        targetState = hourglassArt(part),
        animationSpec = tween(LIGHT_TURN_MILLIS),
        label = "hourglass",
        modifier = modifier,
    ) { art ->
        Image(
            painter = painterResource(art),
            contentDescription = contentDescription,
            // 선반 칸보다 키가 크다: 줄이지 않고 바닥을 맞춘 채 위로 넘치게 둔다
            modifier = Modifier
                .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                .size(HourglassWidth, HourglassHeight),
        )
    }
}

@DrawableRes
private fun hourglassArt(part: DayPart?): Int = when (part) {
    DayPart.MORNING -> R.drawable.hourglass_morning
    DayPart.NOON, null -> R.drawable.hourglass_noon
    DayPart.EVENING -> R.drawable.hourglass_evening
    DayPart.DUSK -> R.drawable.hourglass_dusk
    DayPart.NIGHT -> R.drawable.hourglass_night
}

/** 둘레의 그림자까지 담은 그림 크기. */
private val HourglassWidth = 60.dp
private val HourglassHeight = 75.dp

/** 유리 바닥이 판자 윗면 가운데에 닿게 내리는 길이. */
val HourglassSink = 5.dp
