package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.model.JarSize

/**
 * 밤에 병 곁에 켠 등 (2026-12-28). 벽과 콘솔은 따로 그리므로 같은 등을 저마다의 자리에서 본다:
 * [tableTop] 은 그 상자에서 상판이 시작하는 높이다 (벽은 아래 끝, 콘솔은 위 끝).
 */
internal fun DrawScope.jarLamp(metrics: ConsoleMetrics, jarSize: JarSize, tableTop: Float): Lamp {
    val foot = tableTop + metrics.at(ConsoleArt.TABLE_FLOOR).toPx()
    return Lamp(
        center = Offset(
            x = metrics.at(metrics.kind.spots.jarX - LAMP_LEFT).toPx(),
            y = foot - metrics.jarHeight(jarSize).toPx() * LAMP_HEIGHT,
        ),
        radius = metrics.at(LAMP_REACH).toPx(),
    )
}

/**
 * 등의 높이 (병 높이에 대한 비율), 병 가운데에서 왼쪽으로 물러난 거리와 빛이 닿는 거리 (그림 dp).
 * 병 그림자가 오른쪽으로 지므로 등은 왼쪽에 있다. 오른쪽의 "34번째 구슬" 글줄은 빛이 옅어진 벽에 놓여야 읽힌다.
 */
private const val LAMP_HEIGHT = 0.5f
private const val LAMP_LEFT = 44f
private const val LAMP_REACH = 215f
