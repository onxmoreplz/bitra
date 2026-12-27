package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp

// Material 기본 부품(리플, 그림자, 톤 표면, 테두리 상자 입력칸) 대신 쓰는 작은 부품들.
// 눌림은 리플 대신 살짝 옅어지는 것으로만 보여준다: 화면이 조용해야 구슬이 돋보인다.
private const val PLACEHOLDER_ALPHA = 0.6f
// 원목색 (2026-12-03): 안내 화면의 고른 추천, 원목 구슬 가운데 톤. 버튼 바탕으로는 쓰지 않는다 (2026-12-25, CMP-05)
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
private val HEADER_SIDE = 10.dp
private val HEADER_TITLE_ROOM = 56.dp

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
 * 모든 화면의 맨 위 줄 (2026-12-27 통일): 왼쪽에 뒤로, 한가운데에 작은 세리프 제목, 오른쪽에 그 화면의 행동([actions]).
 * 높이 56dp 에 화면 폭을 다 쓴다. 부르는 쪽은 여백을 주지 않고, 스크롤하는 내용 밖에 두어 늘 보이게 한다.
 * 제목 대신 다른 것을 두려면 [middle] 을 준다 (기록 화면의 해 넘기기). 둘 다 없으면 뒤로만 있다.
 */
@Composable
fun BitraScreenHeader(
    backDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    backEnabled: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    middle: @Composable () -> Unit = { title?.let { HeaderTitle(it) } },
) {
    Box(modifier = modifier.fillMaxWidth().height(HEADER_HEIGHT).padding(horizontal = HEADER_SIDE)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = backDescription,
            onClick = onBack,
            enabled = backEnabled,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Box(modifier = Modifier.align(Alignment.Center)) { middle() }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** 머리줄 한가운데의 제목. 길면 양쪽 버튼과 겹치지 않게 줄임표로 줄인다. */
@Composable
private fun HeaderTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = HEADER_TITLE_ROOM),
    )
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

/**
 * 모든 토스트가 같이 쓰는 바탕: 따뜻한 크림색 판 + 옅은 그림자 (2026-12-17, 흰색은 흰 벽에 겹쳐 따뜻한 색으로 바꿈).
 * 조금이라도 비치면 제 그림자가 판 안쪽에 네모로 드러나므로 비치지 않게 칠한다 (2026-12-28).
 */
@Composable
fun Modifier.toastSurface(shape: Shape): Modifier = this
    .shadow(TOAST_SHADOW, shape)
    .background(ToastFill.now, shape)
    .border(1.dp, ToastEdge.now, shape)

/** 토스트 바탕. 흰 벽·유리병과 겹쳐 보이지 않게 크림색으로 둔다. 밤에는 어두워진 벽보다 더 짙은 갈색에 가는 테를 두른다. */
private val ToastFill = DayNight(Color(0xFFF2E8D7), Color(0xFF35302C))
private val ToastEdge = DayNight(Color.Transparent, NightTones.Line)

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
