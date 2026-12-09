package com.habittracker.bitra.feature.onboarding

import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraTextField

private val Suggestions = listOf(
    R.string.onboarding_suggestion_walk,
    R.string.onboarding_suggestion_water,
    R.string.onboarding_suggestion_stretch,
    R.string.onboarding_suggestion_journal,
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
        BitraScreenHeader(
            backDescription = stringResource(R.string.onboarding_back),
            onBack = { onIntent(OnboardingIntent.GoBack) },
        )
        // 키보드가 올라오거나 글씨가 크면 이름 칸과 추천 목록이 스크롤된다 (머리 줄과 아래 버튼은 그대로)
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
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
            JarHint()
        }
    }
}

/** 이름을 치기 전에도 "여기에 구슬이 쌓인다"가 보이도록 빈 병과 안내 글줄을 둔다. */
@Composable
private fun ColumnScope.JarHint() {
    JarScene(
        state = JarSceneState(beadCount = 0, beadColors = emptyList(), soundsEnabled = false, hapticsEnabled = false),
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(top = 16.dp)
            .size(width = 220.dp, height = 300.dp),
    )
    Text(
        text = stringResource(R.string.onboarding_local_note),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
    )
}
