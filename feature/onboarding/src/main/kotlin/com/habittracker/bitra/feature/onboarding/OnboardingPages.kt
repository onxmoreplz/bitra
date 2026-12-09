package com.habittracker.bitra.feature.onboarding

import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.jarscene.JarStill
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraTextField

private val HEADER_COMPACT = 44.dp
private val BeadWood = Color(0xFFD9B58C)
private val BeadWhite = Color(0xFFF1EEE8)
private val BeadEdge = Color(0x33000000)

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
            if (!keyboardUp) {
                TogetherNote()
                FirstJarCard(name = state.habitName)
            }
        }
    }
}

/**
 * "여기에 구슬이 쌓인다"를 보여 주는 첫 병 카드. 빈 병 그림 대신, 이름을 치면 그 이름이 붙은 작은 병과
 * 병이 차는 규칙(한 번에 한 알, 100알)을 함께 보여 의미를 갖게 했다 (2026-12-09).
 */
@Composable
private fun FirstJarCard(name: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(modifier = Modifier.size(width = CARD_JAR_WIDTH, height = CARD_JAR_HEIGHT)) {
            JarStill(
                beadCount = CARD_BEADS,
                beadStyle = BeadStyle.ALTERNATING,
                loading = {
                    BitraLoadingIndicator(
                        contentDescription = stringResource(R.string.onboarding_loading),
                        size = 32.dp,
                    )
                },
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(CARD_JAR_WIDTH)
                    .offset(y = -CARD_JAR_RISE),
            )
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = name.ifBlank { stringResource(R.string.onboarding_first_jar_placeholder) },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.onboarding_first_jar_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(R.string.onboarding_local_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private val CARD_JAR_WIDTH = 96.dp
private val CARD_JAR_HEIGHT = 84.dp
private val CARD_JAR_RISE = 24.dp
private const val CARD_BEADS = 14

/**
 * 함께 채우는 병 소개: 두 사람이 한 병에 서로 다른 색 구슬을 담는다는 것을 겹친 구슬 둘과 두 줄로 알린다.
 * 지금 습관 하나를 만드는 장이라, 눌러 가는 버튼 없이 안내 글줄만 둔다.
 */
@Composable
private fun TogetherNote(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(16.dp),
    ) {
        Box(modifier = Modifier.size(width = 44.dp, height = 28.dp)) {
            TogetherBead(color = BeadWood)
            TogetherBead(color = BeadWhite, modifier = Modifier.offset(x = 16.dp))
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = stringResource(R.string.onboarding_together_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.onboarding_together_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun TogetherBead(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .background(color, CircleShape)
            .border(BorderStroke(1.dp, BeadEdge), CircleShape),
    )
}
