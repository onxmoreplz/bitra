package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp

/**
 * 고른 것 아래에 찍는 흙 구슬 한 알 (2026-12-27 사용자 결정: 채운 동그라미·고리·상자 대신). 달력의 일정 창과 같은 표시다.
 * 고르지 않아도 같은 자리를 차지해, 고를 때 둘레가 움직이지 않는다. 글자는 [pickedInk] 로 함께 짙어진다.
 */
@Composable
fun PickedDot(selected: Boolean, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(BitraMotion.STATE_MILLIS),
        label = "pickedDot",
    )
    val color = ClayDot.now
    Canvas(modifier = modifier.size(DotSize)) {
        drawCircle(color, radius = size.minDimension / 2 * shown)
    }
}

/** 고른 글자는 본문색, 나머지는 옅은 글자색. */
@Composable
fun pickedInk(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant

/** 숫자 하나를 고르는 칸 (하루 최대 구슬). 새 병 화면과 병 수정 화면이 같이 쓴다. */
@Composable
internal fun BitraNumberChoice(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(ChoiceShape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = NumberSize, lineHeight = NumberLine),
            color = pickedInk(selected),
        )
        PickedDot(selected = selected, modifier = Modifier.padding(top = DotGap))
    }
}

/** 글자와 점 사이. */
val DotGap = 6.dp
private val DotSize = 5.dp
private val ClayDot = DayNight(Color(0xFFA9553A), NightTones.Clay)
private val ChoiceShape = RoundedCornerShape(12.dp)
private val NumberSize = 20.textDp
private val NumberLine = 26.textDp
