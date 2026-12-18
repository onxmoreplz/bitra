package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(리플, 그림자, 톤 표면, 테두리 상자 입력칸) 대신 쓰는 작은 부품들.
// 눌림은 리플 대신 살짝 옅어지는 것으로만 보여준다: 화면이 조용해야 구슬이 돋보인다.
private const val PRESSED_ALPHA = 0.72f
private const val PLACEHOLDER_ALPHA = 0.6f
// 주색 (primary, 2026-12-03 확정): 밝은 너도밤나무. 버튼·선택된 칩 채움, 원목 구슬 가운데 톤
internal val WoodFill = Color(0xFFE2D3BF)

// 원목 채움 위 글자: 검정 대신 같은 나무의 진한 결 색 (5.5:1)
internal val OnWood = Color(0xFF4A3828)

/** 버튼·알약 글자색: 원목색 바탕·외곽선·알약 모두 같은 진한 결 색을 쓴다 (호두색 바탕만 흰색, 2026-12-18). */
val BitraButtonInk = OnWood

// 흰 바탕 위 원목색 글자·테두리 (보조 버튼, 라디오). OnWood 와 같은 색으로 버튼끼리 맞춘다 (7.3:1)
internal val WoodDeep = OnWood

// 선택되지 않은 칩 테두리, 옅은 원목 선 (구슬 가운데 톤)
internal val WoodLine = Color(0xFFD3BEA0)
private val PRIMARY_CORNER = 14.dp
private val SYMBOL_SIZE = 26.sp
private val FIELD_TEXT_SIZE = 18.sp
private val BUTTON_PADDING = 24.dp
private val LEADING_GAP = 10.dp
private val SPINNER_SIZE = 18.dp
private val SPINNER_STROKE = 2.dp
private val HEADER_HEIGHT = 56.dp
// 아이콘(20dp)이 44dp 누름 자리 가운데 있으므로, 화면 여백 24dp 에서 20dp 당기면 아이콘이 가장자리에서 16dp 에 온다
private val HEADER_PULL = 20.dp
private val HEADER_TITLE = 22.sp
private val HEADER_LINE = 28.sp

/** 화면의 주 행동 하나 (한 알 담기, 유리병 만들기). 원목색으로 채운 둥근 사각형, 그림자 없음. */
@Composable
fun BitraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    /** 처리 중이면 글자 앞에 작은 스피너를 보인다. 누를 수 없게 하는 것(enabled)은 부르는 쪽이 정한다. */
    loading: Boolean = false,
    /** 버튼 바탕색. 기본은 앱의 주색(WoodFill). */
    containerColor: Color = WoodFill,
    /** 글자(와 스피너) 색. 바탕이 짙어지면 함께 짙게 한다. */
    contentColor: Color = OnWood,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState(), enabled = enabled)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(56.dp)
            .pressFeedback(feedback)
            .background(containerColor, RoundedCornerShape(PRIMARY_CORNER))
            .clickable(
                interactionSource = interaction,
                indication = null,
                // 처리 중에는 흐려지지 않지만(스피너가 보이도록) 다시 눌리지는 않는다
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            // 폭을 정하지 않고 쓰여도 글자가 가장자리에 붙지 않게 안쪽 여백을 둔다
            .padding(horizontal = BUTTON_PADDING),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 스피너는 간격까지 한 덩어리로 넣고 빼서, 나타날 때 글자가 갑자기 밀리지 않고 부드럽게 비켜난다
            AnimatedVisibility(
                visible = loading,
                enter = fadeIn(tween(BitraMotion.STATE_MILLIS)) + expandHorizontally(tween(BitraMotion.STATE_MILLIS)),
                exit = fadeOut(tween(BitraMotion.STATE_MILLIS)) + shrinkHorizontally(tween(BitraMotion.STATE_MILLIS)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(SPINNER_SIZE),
                        strokeWidth = SPINNER_STROKE,
                        color = contentColor,
                    )
                    Spacer(Modifier.width(LEADING_GAP))
                }
            }
            leading?.let {
                it()
                Spacer(Modifier.width(LEADING_GAP))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

/** 밑줄 친 작은 글자 링크 (되돌리기, 1년 기록 보기). 손가락 크기만큼 누를 자리를 둔다. */
@Composable
fun BitraTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .alpha(if (pressed) PRESSED_ALPHA else 1f)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            textDecoration = TextDecoration.Underline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 배경 없는 기호 버튼 (뒤로, +). 눈에 보이는 건 기호뿐이고 누를 자리는 44dp 로 둔다.
 * 화면 가장자리에 놓는 버튼은 [contentAlignment] 로 기호를 가장자리 쪽에 붙여 여백이 겹쳐 커지지 않게 한다.
 */
@Composable
fun BitraRoundButton(
    symbol: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState(), enabled = enabled)
    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .size(44.dp)
            .pressFeedback(feedback)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
    ) {
        Text(text = symbol, fontSize = SYMBOL_SIZE, color = MaterialTheme.colorScheme.onBackground)
    }
}

/**
 * 화면 맨 위 줄: 뒤로 아이콘과 세리프 제목. 뒤로 아이콘이 화면 왼쪽에서 16dp 에 오도록 왼쪽으로 당긴다.
 * [title] 이 없으면 뒤로 아이콘만 둔다 (온보딩).
 */
@Composable
fun BitraScreenHeader(
    backDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    backEnabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .height(HEADER_HEIGHT)
            .offset(x = -HEADER_PULL),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = backDescription,
            onClick = onBack,
            enabled = backEnabled,
        )
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = HEADER_TITLE, lineHeight = HEADER_LINE),
            )
        }
    }
}

/** 상자 없이 이름표와 밑줄만 있는 입력칸. */
@Composable
fun BitraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    /** 칸 위의 이름. null 이면 부르는 쪽이 칸 밖에 이름을 둔다. */
    label: String?,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    /** 글자 수 제한. 한도에 가까워지면 칸 아래에 "현재/한도" 를 보여, 말없이 잘리지 않게 한다. */
    maxLength: Int? = null,
) {
    val fieldLineHeight = with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.lineHeight.toDp() }
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = FIELD_TEXT_SIZE,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            decorationBox = { inner ->
                // 비었을 때(안내 글)와 글이 있을 때 높이가 1px 도 달라지지 않게 한 줄 높이를 바닥으로 둔다
                Box(modifier = Modifier.defaultMinSize(minHeight = fieldLineHeight)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = FIELD_TEXT_SIZE),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA),
                        )
                    }
                    inner()
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.onBackground),
        )
        if (maxLength != null) {
            FieldCounter(length = value.length, maxLength = maxLength, modifier = Modifier.align(Alignment.End))
        }
    }
}

/** 모든 토스트가 같이 쓰는 바탕: 따뜻한 크림색 판 + 옅은 그림자 (2026-12-17, 흰색은 흰 벽에 겹쳐 따뜻한 색으로 바꿈). */
fun Modifier.toastSurface(shape: Shape): Modifier =
    this.shadow(TOAST_SHADOW, shape).background(ToastFill, shape)

/** 토스트 바탕. 흰 벽·유리병과 겹쳐 보이지 않게 크림색으로 둔다. */
val ToastFill = Color(0xFFF2E8D7)

private val TOAST_SHADOW = 4.dp

/** 화면 아래에 잠깐 뜨는 안내 (스낵바 대신). 둥근 흰 판에 한 줄. */
@Composable
fun BitraNotice(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .toastSurface(RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun BitraComponentsPreview() {
    HabitTrackerTheme {
        Column(modifier = Modifier.padding(24.dp)) {
            BitraTextField(value = "", onValueChange = {}, label = "Habit", placeholder = "e.g. Morning stretch")
            BitraTextLink(text = "View the year", onClick = {})
            BitraRoundButton(symbol = "+", contentDescription = "New jar", onClick = {})
            BitraButton(text = "Add a bead", onClick = {}, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            BitraNotice(message = "Sign in to keep more than one jar.", modifier = Modifier.padding(top = 16.dp))
        }
    }
}
