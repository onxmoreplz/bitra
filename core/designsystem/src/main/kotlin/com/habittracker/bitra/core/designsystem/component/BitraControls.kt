package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(보라색 선택 칩, 라디오, 드롭다운) 대신 쓰는 앱 전용 선택·메뉴 부품들.
private val ControlCorner = 14.dp
private val OnDestructive = Color(0xFFFFFFFF)

/** 보조 행동 (취소 등). 바탕 없이 외곽선만 있는 둥근 사각형이다 (2026-12-17). 두 버튼 얼럿에서는 왼쪽에 둔다. */
@Composable
fun BitraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState(), enabled = enabled)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(BUTTON_HEIGHT)
            .pressFeedback(feedback)
            .border(OUTLINE_WIDTH, WoodDeep.copy(alpha = OUTLINE_ALPHA), RoundedCornerShape(ControlCorner))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = WoodDeep)
    }
}

/** 되돌릴 수 없는 행동 (삭제 확인). 호두색으로 채운 폭 꽉 찬 버튼 (붉은색을 따로 두지 않기로 함, 2026-12-17). */
@Composable
fun BitraDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(BUTTON_HEIGHT)
            .pressFeedback(feedback)
            .background(BitraWalnut, RoundedCornerShape(ControlCorner))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = OnDestructive)
    }
}

/** 하나를 고르는 알약 모양 선택지. 고르면 원목색으로 차고, 아니면 얇은 테두리만 남는다. */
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

private val BUTTON_HEIGHT = 56.dp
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
            BitraSecondaryButton(text = "Cancel", onClick = {})
            BitraDestructiveButton(text = "Delete", onClick = {}, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

private val OUTLINE_WIDTH = 1.dp
private const val OUTLINE_ALPHA = 0.55f
