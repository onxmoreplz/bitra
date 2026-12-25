package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/** 달력을 옆으로 밀면 달을 넘긴다. 왼쪽으로 밀면 다음 달. 화살표도 같은 일을 하므로 읽어 주기에는 따로 알리지 않는다. */
internal fun Modifier.turnMonths(onTurn: (CalendarIntent) -> Unit): Modifier = pointerInput(Unit) {
    var moved = 0f
    detectHorizontalDragGestures(
        onDragStart = { moved = 0f },
        onDragEnd = {
            if (moved <= -TURN_DISTANCE.toPx()) onTurn(CalendarIntent.ShowNextMonth)
            if (moved >= TURN_DISTANCE.toPx()) onTurn(CalendarIntent.ShowPreviousMonth)
        },
    ) { change, amount ->
        change.consume()
        moved += amount
    }
}

internal fun turnTo(forward: Boolean): ContentTransform {
    val side = if (forward) 1 else -1
    val enter = slideInHorizontally(tween(TURN_MILLIS)) { side * it / TURN_SHIFT } + fadeIn(tween(TURN_MILLIS))
    val exit = slideOutHorizontally(tween(TURN_MILLIS)) { -side * it / TURN_SHIFT } + fadeOut(tween(TURN_MILLIS / 2))
    return enter togetherWith exit
}

/** 달을 넘기려면 밀어야 하는 거리, 넘어가는 시간, 날짜가 밀리는 거리(달력 폭의 몇 분의 1). */
private val TURN_DISTANCE = 48.dp
private const val TURN_MILLIS = 240
private const val TURN_SHIFT = 8
