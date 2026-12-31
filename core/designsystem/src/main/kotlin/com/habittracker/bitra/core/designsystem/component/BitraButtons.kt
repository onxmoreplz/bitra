package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.Typography
import com.habittracker.bitra.core.designsystem.theme.isNight
import com.habittracker.bitra.core.designsystem.theme.textDp

// 앱의 버튼은 이 파일의 세 가지뿐이고 예외는 없다 (CMP-05, 2026-12-25). 메인의 가죽 버튼과 모래시계의 새긴 글자는 2026-12-31 에 없앴다.
// 색·글꼴·모서리·높이를 부르는 쪽이 정할 수 없어 화면마다 달라지지 않는다.

/** 모든 버튼 글자. 화면의 글꼴 테마(다이어리의 고운돋움)를 따르지 않고 어디서나 같다. */
val BitraButtonText: TextStyle = Typography.labelLarge

/** 주 버튼: 화면이나 창에서 가장 중요한 행동 하나 (구슬 담기, 저장, 삭제 확인). 에스프레소색 알약에 흰 글자. */
@Composable
fun BitraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    /** 처리 중이면 글자 앞에 작은 스피너를 보이고 다시 눌리지 않게 한다. 흐려지지는 않는다. */
    loading: Boolean = false,
) {
    ButtonFrame(
        onClick = onClick,
        enabled = enabled,
        clickable = enabled && !loading,
        filled = true,
        modifier = modifier,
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
                        modifier = Modifier.size(SpinnerSize),
                        strokeWidth = SpinnerStroke,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(LeadingGap))
                }
            }
            leading?.let {
                it()
                Spacer(Modifier.width(LeadingGap))
            }
            Text(text = text, style = BitraButtonText, color = Color.White, textAlign = TextAlign.Center)
        }
    }
}

/**
 * 보조 버튼: 외곽선만 있는 알약. 주 버튼과 나란할 때 왼쪽에 두거나(취소), 주 버튼 없이 홀로 쓴다(다시 시도, 멈추기).
 * 주 버튼 아래에 다른 길을 둘 때는 [BitraTextButton] 을 쓴다 (2026-12-31).
 */
@Composable
fun BitraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ButtonFrame(
        onClick = onClick,
        enabled = enabled,
        clickable = enabled,
        filled = false,
        modifier = modifier,
    ) {
        Text(text = text, style = BitraButtonText, color = PlainInk.now, textAlign = TextAlign.Center)
    }
}

/**
 * 글자 버튼: 바탕도 테두리도 없는 가벼운 행동 (수정, 모아보기)과 주 버튼 아래의 다른 길(나중에, 닫기). 눌리는 높이는 48dp.
 * [compact] 는 한 줄에 여러 개가 들어가야 하는 스낵바에서만 쓴다 (글자 13dp).
 */
@Composable
fun BitraTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState(), enabled = enabled)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(TextButtonHeight)
            .pressFeedback(feedback)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (compact) CompactPadding else TextButtonPadding),
    ) {
        Text(
            text = text,
            style = if (compact) BitraButtonText.copy(fontSize = CompactText) else BitraButtonText,
            color = PlainInk.now,
            maxLines = 1,
        )
    }
}

/** 글자 버튼을 글줄의 왼쪽 끝에 맞춘다: 눌리는 자리는 그대로 두고 안쪽 여백만큼 당긴다. */
fun Modifier.alignTextButtonStart(): Modifier = offset(x = -TextButtonPadding)

/** 글자 버튼을 오른쪽 끝에 맞춘다. */
fun Modifier.alignTextButtonEnd(): Modifier = offset(x = TextButtonPadding)

/**
 * 버튼이 놓이는 폭 (2026-12-26): 받은 자리를 채우되 [ButtonMaxWidth] 를 넘지 않고 가운데에 선다. 폰에서는 늘 꽉 차고,
 * 펼친 폴드·태블릿에서는 어느 화면이든 같은 폭이다 (Google 적응형 앱 품질 지침: 큰 화면에서 버튼을 전체 폭으로 늘이지 않는다).
 * 버튼에는 이미 들어 있다. 나란한 두 버튼은 줄에 이것을 걸어, 한 쌍이 버튼 하나와 같은 폭을 쓰게 한다.
 */
fun Modifier.buttonWidth(): Modifier = this
    .fillMaxWidth()
    .wrapContentWidth()
    .widthIn(max = ButtonMaxWidth)
    .fillMaxWidth()

/** 채운 버튼과 외곽선 버튼이 같이 쓰는 틀: 높이 54dp, 양 끝이 둥근 알약, 폭은 [buttonWidth], 눌리면 살짝 옅어진다. */
@Composable
private fun ButtonFrame(
    onClick: () -> Unit,
    enabled: Boolean,
    clickable: Boolean,
    filled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState(), enabled = enabled)
    // 밤에는 짙은 버튼이 어두운 바탕에 묻히지 않게 채운 버튼에도 가는 밝은 테를 두른다 (2026-12-27)
    val night = MaterialTheme.colorScheme.isNight
    val outline = PlainInk.now.copy(alpha = OUTLINE_ALPHA)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .buttonWidth()
            .height(ButtonHeight)
            .pressFeedback(feedback)
            .then(if (filled) Modifier.background(BitraWalnut, ButtonShape) else Modifier)
            .then(if (filled && !night) Modifier else Modifier.border(OutlineWidth, outline, ButtonShape))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = clickable,
                role = Role.Button,
                onClick = onClick,
            )
            // 나란히 놓인 좁은 버튼에서도 글자가 가장자리에 붙지 않게 한다
            .padding(horizontal = ButtonPadding),
    ) {
        content()
    }
}

/** 화면 맨 아래에 붙는 버튼과 내비게이션 바 사이. 어느 화면이든 같다 (2026-12-31). */
val ButtonBottomGap = 16.dp

/** 구슬처럼 둥근 알약. */
private val ButtonShape = CircleShape
private val ButtonHeight = 54.dp
private val ButtonMaxWidth = 400.dp
private val ButtonPadding = 12.dp
private val LeadingGap = 10.dp
private val SpinnerSize = 18.dp
private val SpinnerStroke = 2.dp
private val OutlineWidth = 1.dp
private const val OUTLINE_ALPHA = 0.45f

/** 바탕을 채우지 않은 버튼의 글자와 테. */
private val PlainInk = DayNight(BitraButtonInk, NightTones.Ink)
private val TextButtonHeight = 48.dp
private val TextButtonPadding = 12.dp
private val CompactPadding = 8.dp
private val CompactText = 13.textDp

@Preview(showBackground = true)
@Composable
internal fun BitraButtonsPreview() {
    HabitTrackerTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
            BitraButton(text = "Add a bead", onClick = {}, modifier = Modifier.fillMaxWidth())
            BitraButton(text = "Add a bead", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
            BitraButton(text = "Saving…", onClick = {}, loading = true, modifier = Modifier.fillMaxWidth())
            BitraSecondaryButton(text = "Cancel", onClick = {})
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.buttonWidth(),
            ) {
                BitraSecondaryButton(text = "Cancel", onClick = {}, modifier = Modifier.weight(1f))
                BitraButton(text = "Delete", onClick = {}, modifier = Modifier.weight(1f))
            }
            Row {
                BitraTextButton(text = "See all", onClick = {})
                BitraTextButton(text = "Undo", onClick = {}, compact = true)
            }
        }
    }
}
