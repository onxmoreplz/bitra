package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

// Material 기본 부품(리플, 그림자, 톤 표면, 테두리 상자 입력칸) 대신 쓰는 작은 부품들.
// 눌림은 리플 대신 살짝 옅어지는 것으로만 보여준다: 화면이 조용해야 구슬이 돋보인다.
private const val PLACEHOLDER_ALPHA = 0.6f
// 원목색 (2026-12-03): 고른 칩·요일 채움, 원목 구슬 가운데 톤. 버튼 바탕으로는 쓰지 않는다 (2026-12-25, CMP-05)
internal val WoodFill = Color(0xFFE2D3BF)

// 원목 채움 위 글자: 검정 대신 같은 나무의 진한 결 색 (5.5:1)
internal val OnWood = Color(0xFF4A3828)

/** 바탕을 채우지 않은 버튼(보조·글자)과 알약의 글자색. 호두색으로 채운 주 버튼만 흰 글자다. */
val BitraButtonInk = OnWood

// 선택되지 않은 칩 테두리, 옅은 원목 선 (구슬 가운데 톤)
internal val WoodLine = Color(0xFFD3BEA0)
private val SYMBOL_SIZE = 26.textDp
private val FIELD_TEXT_SIZE = 18.textDp
private val HEADER_HEIGHT = 56.dp
// 아이콘(20dp)이 44dp 누름 자리 가운데 있으므로, 화면 여백 24dp 에서 20dp 당기면 아이콘이 가장자리에서 16dp 에 온다
private val HEADER_PULL = 20.dp
private val HEADER_TITLE = 22.textDp
private val HEADER_LINE = 28.textDp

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
            BitraRoundButton(symbol = "+", contentDescription = "New jar", onClick = {})
            BitraNotice(message = "Sign in to keep more than one jar.", modifier = Modifier.padding(top = 16.dp))
        }
    }
}
