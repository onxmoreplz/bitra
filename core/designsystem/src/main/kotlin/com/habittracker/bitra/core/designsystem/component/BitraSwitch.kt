package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones

private val TRACK_WIDTH = 44.dp
private val TRACK_HEIGHT = 26.dp
private val KNOB = 22.dp
private val KNOB_INSET = 2.dp
private val KNOB_SHADOW = 1.5.dp
private val TrackOn = DayNight(BitraWalnut, Color(0xFFB58A64))
private val Knob = DayNight(Color.White, NightTones.Ink)

/**
 * 원목 스위치: 켜면 주 버튼과 같은 호두색 트랙, 끄면 옅은 선 색. 손잡이는 흰색. 밤에는 호두색이 묻혀 밝은 나무색을 쓴다.
 * [onCheckedChange] 가 null 이면 그림만 그린다. 줄 전체를 누르게 할 때(설정 화면) 부모가 toggleable 을 맡는다.
 */
@Composable
fun BitraSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val track by animateColorAsState(if (checked) TrackOn.now else MaterialTheme.colorScheme.outline, label = "track")
    val knobX by animateDpAsState(if (checked) TRACK_WIDTH - KNOB - KNOB_INSET else KNOB_INSET, label = "knob")
    Box(
        modifier = modifier
            .size(TRACK_WIDTH, TRACK_HEIGHT)
            .background(track, RoundedCornerShape(TRACK_HEIGHT / 2))
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobX)
                .padding(top = KNOB_INSET)
                .size(KNOB)
                .shadow(KNOB_SHADOW, CircleShape)
                .background(Knob.now, CircleShape),
        )
    }
}
