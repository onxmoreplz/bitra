package com.habittracker.bitra.feature.onboarding

import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.jarscene.JarStill
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraTextField

private val HEADER_COMPACT = 44.dp

private val Suggestions = listOf(
    R.string.onboarding_suggestion_walk,
    R.string.onboarding_suggestion_water,
    R.string.onboarding_suggestion_stretch,
)

/** 온보딩 마지막 장: 이름 하나로 첫 병을 만든다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FirstHabitPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // 머리 줄을 눌림 자리(44dp)까지 줄여 제목이 더 위에서 시작한다
        BitraScreenHeader(
            backDescription = stringResource(R.string.onboarding_back),
            onBack = { onIntent(OnboardingIntent.GoBack) },
            modifier = Modifier.height(HEADER_COMPACT),
        )
        // 스크롤 없이 한 화면에 담는다. 키보드가 올라오면 아래 안내 카드 둘을 접어 이름 칸과 추천이 가려지지 않게 한다
        val keyboardUp = WindowInsets.isImeVisible
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.onboarding_first_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.onboarding_first_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            BitraTextField(
                value = state.habitName,
                onValueChange = { onIntent(OnboardingIntent.EditHabitName(it)) },
                label = stringResource(R.string.onboarding_habit_label),
                placeholder = stringResource(R.string.onboarding_habit_placeholder),
                maxLength = OnboardingState.NAME_MAX_LENGTH,
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
            )
            Text(
                text = stringResource(R.string.onboarding_suggestions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Suggestions.forEach { res ->
                    val name = stringResource(res)
                    BitraChip(
                        text = name,
                        selected = state.habitName == name,
                        onClick = { onIntent(OnboardingIntent.PickSuggestion(name)) },
                    )
                }
            }
            // 남는 자리 가운데에 빈 병을 놓고, 적은 이름이 유리 위에 붙는다. 키보드가 올라오면 병은 접는다
            if (!keyboardUp) {
                FirstJar(name = state.habitName, modifier = Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/**
 * 첫 병: 남는 자리 한가운데에 빈 유리병을 크게 놓고, 위에서 적은 습관 이름을 병 유리 위 종이 이름표로 붙인다 (2026-12-10).
 * "이 병을 이제 당신이 채운다"는 느낌을 주려는 것이다. 이름이 비어 있으면 안내 글줄을 흐리게 둔다.
 */
@Composable
private fun FirstJar(name: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.padding(top = 8.dp), contentAlignment = Alignment.Center) {
        // 병 그림 상자의 비율(220:300)을 남는 높이에 맞춘다. 너비가 모자라면 너비에 맞춘다
        val jarWidth = minOf(maxWidth * JAR_WIDTH_SHARE, maxHeight * JAR_BOX_ASPECT)
        Box(contentAlignment = Alignment.TopCenter) {
            JarStill(
                beadCount = 0,
                beadStyle = BeadStyle.ALTERNATING,
                loading = {
                    BitraLoadingIndicator(
                        contentDescription = stringResource(R.string.onboarding_loading),
                        size = 72.dp,
                    )
                },
                modifier = Modifier.width(jarWidth),
            )
            JarLabel(
                text = name.ifBlank { stringResource(R.string.onboarding_habit_placeholder) },
                filled = name.isNotBlank(),
                modifier = Modifier
                    .padding(top = jarWidth / JAR_BOX_ASPECT * LABEL_CENTER_FRACTION)
                    .width(jarWidth * LABEL_WIDTH_SHARE),
            )
        }
    }
}

/** 병 유리에 붙인 종이 이름표. 글자는 마루부리(제목 글꼴)이고 길면 두 줄까지 보인다. */
@Composable
private fun JarLabel(text: String, filled: Boolean, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(LABEL_CORNER))
            .background(LabelPaper.copy(alpha = if (filled) LABEL_ALPHA else LABEL_ALPHA_EMPTY))
            .border(BorderStroke(1.dp, LabelEdge), RoundedCornerShape(LABEL_CORNER))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (filled) LabelInk else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HINT_ALPHA),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val LabelPaper = Color(0xFFFBF8F1)
private val LabelEdge = Color(0x26000000)
private val LabelInk = Color(0xFF2D2926)
private val LABEL_CORNER = 6.dp
/** 이름 칸 힌트(`BitraTextField` 의 PLACEHOLDER_ALPHA)와 같은 농도 */
private const val HINT_ALPHA = 0.6f
private const val LABEL_ALPHA = 0.94f
private const val LABEL_ALPHA_EMPTY = 0.7f
private const val JAR_BOX_ASPECT = 220f / 300f
private const val JAR_WIDTH_SHARE = 0.9f
private const val LABEL_WIDTH_SHARE = 0.5f

/** 병 그림 상자 높이에서 이름표 가운데까지의 비율 (병 몸통 한가운데쯤). */
private const val LABEL_CENTER_FRACTION = 0.38f
