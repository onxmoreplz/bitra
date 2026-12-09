package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(보라색 선택 칩, 라디오, 드롭다운) 대신 쓰는 앱 전용 선택·메뉴 부품들.
private val ControlCorner = 14.dp
private val ControlBorder = 1.5.dp
private val DestructiveFill = Color(0xFF9A4A3C)
private val OnDestructive = Color(0xFFFFFFFF)

/** 보조 행동 (1년 기록 보기, 취소). 원목색 테두리만 있는 둥근 사각형이고 폭을 꽉 채워 쓴다. */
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
            .border(BorderStroke(ControlBorder, WoodDeep), RoundedCornerShape(ControlCorner))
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

/** 되돌릴 수 없는 행동 (삭제 확인). 붉은 갈색으로 채운 폭 꽉 찬 버튼. */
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
            .background(DestructiveFill, RoundedCornerShape(ControlCorner))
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
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = text,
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
    if (!expanded) return
    val offsetY = with(LocalDensity.current) { anchorHeight.roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, offsetY),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        val shape = RoundedCornerShape(MENU_CORNER)
        Column(
            modifier = modifier
                .width(MENU_WIDTH)
                .shadow(MENU_SHADOW, shape, ambientColor = MenuShadow, spotColor = MenuShadow)
                .clip(shape)
                .background(MenuPaper)
                .border(BorderStroke(1.dp, MenuEdge), shape),
        ) {
            // 윗단은 선반과 같은 오크 사진 띠 (원목 질감)
            Image(
                painter = painterResource(R.drawable.oak_shelf_front),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(MENU_WOOD_HEIGHT),
            )
            content()
        }
    }
}

@Composable
fun BitraMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(MENU_ITEM_HEIGHT)
            .pressFeedback(feedback)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = MENU_TEXT_SIZE),
            color = if (destructive) DestructiveFill else MaterialTheme.colorScheme.onBackground,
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
            .padding(horizontal = 20.dp)
            .background(MenuEdge),
    )
}

private val BUTTON_HEIGHT = 56.dp
private val CHIP_HEIGHT = 40.dp
private val CHIP_CORNER = 20.dp
private val RADIO_SIZE = 22.dp
private val RADIO_DOT = 12.dp
private val MenuPaper = Color(0xFFF7F4EE)
private val MenuEdge = Color(0xFFE3DACB)
private val MenuShadow = Color(0x33000000)
private val MENU_WOOD_HEIGHT = 7.dp
private val MENU_WIDTH = 200.dp
private val MENU_CORNER = 16.dp
private val MENU_SHADOW = 8.dp
private val MENU_ITEM_HEIGHT = 50.dp
private val MENU_TEXT_SIZE = 16.sp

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
