package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(보라색 선택 칩, 라디오, 드롭다운) 대신 쓰는 앱 전용 선택·메뉴 부품들.

/**
 * 이름 칸을 채워 주는 추천 (안내 화면). 고르면 원목색으로 차고, 아니면 얇은 테두리만 남는다.
 * 여럿 가운데 하나를 고르는 자리에는 쓰지 않는다: 거기에는 [PickedDot] 을 둔다 (2026-12-27).
 */
@Composable
fun BitraChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = CHIP_PADDING,
) {
    val shape = RoundedCornerShape(CHIP_CORNER)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            // 보이는 칩은 40dp 그대로, 누르는 영역은 48dp (접근성 최소 터치 크기)
            .minimumInteractiveComponentSize()
            .height(CHIP_HEIGHT)
            .defaultMinSize(minWidth = CHIP_HEIGHT)
            .then(
                if (selected) {
                    Modifier.background(WoodFill, shape)
                } else {
                    Modifier.border(BorderStroke(1.dp, WoodLine), shape)
                },
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = horizontalPadding),
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnWood else MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val CHIP_HEIGHT = 40.dp
private val CHIP_PADDING = 14.dp
private val CHIP_CORNER = 20.dp

@Preview(showBackground = true)
@Composable
internal fun BitraControlsPreview() {
    HabitTrackerTheme {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.padding(vertical = 12.dp)) {
                BitraChip(text = "No limit", selected = true, onClick = {})
                BitraChip(text = "3", selected = false, onClick = {}, modifier = Modifier.padding(start = 8.dp))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(1, 3, 5).forEach {
                    BitraNumberChoice(value = it, selected = it == 3, onClick = {}, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
