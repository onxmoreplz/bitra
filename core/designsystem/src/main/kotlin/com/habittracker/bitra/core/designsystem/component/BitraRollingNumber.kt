package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.habittracker.bitra.core.designsystem.motion.BitraMotion

/**
 * 숫자가 바뀌면 옛 숫자가 위로 밀려 나가고 새 숫자가 아래서 올라온다 (줄어들 때는 반대).
 * 처음 그려질 때는 움직이지 않는다. 읽어 주는 말은 부르는 쪽이 정한다 (구슬 수는 "100알 중 86알" 처럼 문장으로).
 */
@Composable
fun BitraRollingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            val up = targetState > initialState
            val enter = slideInVertically(BitraMotion.roll()) { if (up) it else -it } +
                fadeIn(tween(BitraMotion.ROLL_FADE_MILLIS))
            val exit = slideOutVertically(BitraMotion.roll()) { if (up) -it else it } +
                fadeOut(tween(BitraMotion.ROLL_FADE_MILLIS))
            enter togetherWith exit
        },
        label = "rollingNumber",
    ) { number ->
        Text(text = number.toString(), style = style, color = color)
    }
}

/** 글자가 다른 글자로 바뀔 때 갑자기 바뀌지 않고 옛 글자가 흐려진 뒤 새 글자가 나타난다. */
@Composable
fun BitraTextSwap(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            fadeIn(tween(BitraMotion.TEXT_SWAP_IN_MILLIS, delayMillis = BitraMotion.TEXT_SWAP_OUT_MILLIS)) togetherWith
                fadeOut(tween(BitraMotion.TEXT_SWAP_OUT_MILLIS))
        },
        label = "textSwap",
    ) { shown ->
        Text(text = shown, style = style, color = color)
    }
}
