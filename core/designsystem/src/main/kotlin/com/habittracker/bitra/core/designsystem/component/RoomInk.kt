package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 어두워진 벽 위에 적는 글과 아이콘 (2026-12-28): 이 안의 글자색이 [light] 에 맞게 바뀐다.
 * 흰 바탕을 따로 가진 창·시트·알림은 이 밖에 둔다. 글자가 밝아져 보이지 않게 된다.
 */
@Composable
fun RoomInk(light: RoomLight, content: @Composable () -> Unit) {
    val day = MaterialTheme.colorScheme
    val ink = light.look.ink
    val soft = light.look.inkSoft
    val textStyle = LocalTextStyle.current
    val contentColor = LocalContentColor.current
    val indication = LocalIndication.current
    MaterialTheme(
        colorScheme = day.copy(
            onBackground = ink ?: day.onBackground,
            onSurface = ink ?: day.onSurface,
            onSurfaceVariant = soft ?: day.onSurfaceVariant,
        ),
    ) {
        // MaterialTheme 이 되돌려 놓는 앱의 글꼴과 눌림 표시를 그대로 잇는다
        CompositionLocalProvider(
            LocalTextStyle provides textStyle,
            LocalContentColor provides (ink ?: contentColor),
            LocalIndication provides indication,
            content = content,
        )
    }
}

/** 낮에는 [day], 어두운 벽 위에서는 밝은 글자색. */
fun RoomLight.ink(day: Color): Color = look.ink ?: day

/** 낮에는 [day], 어두운 벽 위에서는 한 단계 흐린 밝은 글자색. */
fun RoomLight.inkSoft(day: Color): Color = look.inkSoft ?: day

/** 밤에는 짙은 버튼이 어두운 바탕에 묻히지 않게 가는 밝은 테를 두른다 (2026-12-27). 버튼의 모양은 그대로다 (CMP-05). */
fun Modifier.nightEdge(light: RoomLight): Modifier = drawWithContent {
    drawContent()
    if (light.darkness == 0f) return@drawWithContent
    drawRoundRect(
        color = NightEdge.copy(alpha = NIGHT_EDGE_ALPHA * light.darkness),
        cornerRadius = CornerRadius(ButtonCorner.toPx()),
        style = Stroke(NightEdgeWidth.toPx()),
    )
}

private val NightEdge = Color(0xFFF4ECDE)
private const val NIGHT_EDGE_ALPHA = 0.55f
private val NightEdgeWidth = 1.dp
