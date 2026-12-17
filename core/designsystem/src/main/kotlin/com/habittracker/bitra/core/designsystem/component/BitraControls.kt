package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(보라색 선택 칩, 라디오, 드롭다운) 대신 쓰는 앱 전용 선택·메뉴 부품들.
private val ControlCorner = 14.dp
private val ControlBorder = 1.5.dp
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

/** 폭을 꽉 채우는 라디오 한 줄. 동그라미 테두리와 원목색 점으로 고른 상태를 보여준다. */
@Composable
fun BitraRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        val ring = if (selected) WoodDeep else MaterialTheme.colorScheme.onSurfaceVariant
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(RADIO_SIZE)
                .border(BorderStroke(ControlBorder, ring), CircleShape),
        ) {
            if (selected) Box(modifier = Modifier.size(RADIO_DOT).background(WoodDeep, CircleShape))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

/**
 * 버튼 아래에 뜨는 앱 전용 메뉴 (드롭다운 대신). 종이색 판에 얇은 테두리, 항목 사이는 가는 선.
 * 부모 상자의 오른쪽 위에 맞춰 [anchorHeight] 만큼 아래로 내려 띄운다.
 */
@Composable
fun BitraMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchorHeight: Dp = 44.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 닫힐 때 사라지는 애니메이션이 끝날 때까지 팝업을 유지한다
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded
    if (!expanded && visibleState.isIdle && !visibleState.currentState) return
    // 카드 둘레의 그림자 여백(MENU_SHADOW_ROOM)만큼 올려, 카드가 버튼 바로 밑에서 시작하게 한다 (2026-12-11)
    val offsetY = with(LocalDensity.current) { (anchorHeight - MENU_SHADOW_ROOM - MENU_TUCK).roundToPx() }
    // 카드는 그림자 여백만큼 안쪽에 있으므로, 그만큼 오른쪽으로 밀어 카드 오른쪽 끝이 버튼 오른쪽 끝에 맞게 한다
    val offsetX = with(LocalDensity.current) { MENU_SHADOW_ROOM.roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(offsetX, offsetY),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        val shape = RoundedCornerShape(MENU_CORNER)
        AnimatedVisibility(
            visibleState = visibleState,
            enter = scaleIn(initialScale = MENU_START_SCALE, transformOrigin = MenuOrigin) + fadeIn(tween(MENU_MILLIS)),
            exit = scaleOut(targetScale = MENU_START_SCALE, transformOrigin = MenuOrigin) + fadeOut(tween(MENU_MILLIS)),
        ) {
            Column(
                modifier = modifier
                    .padding(MENU_SHADOW_ROOM)
                    .width(MENU_WIDTH)
                    .shadow(MENU_SHADOW, shape, ambientColor = MenuShadow, spotColor = MenuShadow)
                    .clip(shape)
                    .background(MenuPaper)
                    .border(BorderStroke(1.dp, MenuEdge), shape),
                content = content,
            )
        }
    }
}

@Composable
fun BitraMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    icon: BitraIcon? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    val tint = if (destructive) MenuDestructive else MenuInk
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MENU_ICON_GAP),
        modifier = modifier
            .fillMaxWidth()
            .height(MENU_ITEM_HEIGHT)
            .pressFeedback(feedback)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = MENU_PADDING),
    ) {
        icon?.let { BitraIconImage(icon = it, tint = tint) }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = MENU_TEXT_SIZE),
            color = tint,
        )
    }
}

/** [BitraMenuItem] 사이를 가르는 가는 선. */
@Composable
fun BitraMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = MENU_PADDING)
            .background(MenuDivider),
    )
}

private val BUTTON_HEIGHT = 56.dp
private val CHIP_HEIGHT = 40.dp
private val CHIP_PADDING = 14.dp
private val CHIP_CORNER = 20.dp
private val RADIO_SIZE = 22.dp
private val RADIO_DOT = 12.dp
private val MenuPaper = Color.White
private val MenuEdge = Color(0xFFE6DEC8)
private val MenuDivider = Color(0xFFEFECE6)
private val MenuInk = Color(0xFF2D2926)
private val MenuDestructive = Color(0xFFB85442)
private val MenuShadow = Color(0x1A2D2926)
private val MenuOrigin = TransformOrigin(1f, 0f)
private val MENU_SHADOW_ROOM = 8.dp
private val MENU_TUCK = 4.dp
private val MENU_PADDING = 16.dp
private val MENU_ICON_GAP = 10.dp
private const val MENU_START_SCALE = 0.9f
private const val MENU_MILLIS = 180
private val MENU_WIDTH = 176.dp
private val MENU_CORNER = 16.dp
private val MENU_SHADOW = 6.dp
private val MENU_ITEM_HEIGHT = 46.dp
private val MENU_TEXT_SIZE = 14.sp

@Preview(showBackground = true)
@Composable
internal fun BitraControlsPreview() {
    HabitTrackerTheme {
        Column(modifier = Modifier.padding(24.dp)) {
            BitraRadioRow(label = "Large · 100 beads", selected = true, onClick = {})
            BitraRadioRow(label = "Small · 30 beads", selected = false, onClick = {})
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
