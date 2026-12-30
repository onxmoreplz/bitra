package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * 어두워진 벽 위에 적는 글과 아이콘 (2026-12-28): 이 안의 글자색이 [light] 에 맞게 바뀐다. 밤에는 앱의 테마가 이미 밝은 글자를 쓰므로,
 * 벽만 가라앉는 땅거미에 흐린 글자를 한 단계 짙게 하는 일이 남는다. 시트와 창은 땅거미에도 희므로 이 밖에 둔다.
 * 낮에도 희지 않은 벽(보관함의 회벽)에서는 [daySoft] 로 흐린 글자의 색을 정한다.
 */
@Composable
fun RoomInk(light: RoomLight, daySoft: Color? = null, content: @Composable () -> Unit) {
    val day = MaterialTheme.colorScheme
    val ink = light.look.ink
    val soft = light.look.inkSoft ?: daySoft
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
