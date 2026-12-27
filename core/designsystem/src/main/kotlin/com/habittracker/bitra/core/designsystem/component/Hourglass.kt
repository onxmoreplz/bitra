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

/**
 * 맨 위 선반의 모래시계. 평소에는 모래가 모두 아래에 내려와 있다 (2026-12-27 사용자 결정, 시간대마다 내려가던 것을 바꿈).
 * 타이머가 흐르는 동안에는 위 칸에 남은 모래를 [quarters] 로 받아 4분의 1씩 줄어든다.
 * 그림은 `scripts/main/render_hourglass.py` 가 3D 로 만든다: 유리 뒤의 벽이 비치도록 투명하다.
 */
@Composable
fun Hourglass(quarters: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    Crossfade(
        targetState = hourglassArt(quarters),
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
private fun hourglassArt(quarters: Int): Int = when (quarters) {
    0 -> R.drawable.hourglass_empty
    1 -> R.drawable.hourglass_quarter
    2 -> R.drawable.hourglass_half
    3 -> R.drawable.hourglass_three_quarters
    else -> R.drawable.hourglass_full
}

/** 둘레의 그림자까지 담은 그림 크기. */
private val HourglassWidth = 60.dp
private val HourglassHeight = 75.dp

/** 유리 바닥이 판자 윗면 가운데에 닿게 내리는 길이. */
val HourglassSink = 5.dp
