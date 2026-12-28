package com.habittracker.bitra.feature.joinjar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.InvitePreview
import java.time.Instant

@Composable
internal fun JoinJarRoute(
    onOpenJar: (jarId: String) -> Unit,
    onRequireSignIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JoinJarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenJar by rememberUpdatedState(onOpenJar)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is JoinJarSideEffect.OpenJar -> currentOnOpenJar(effect.jarId)
                JoinJarSideEffect.RequireSignIn -> currentOnRequireSignIn()
                JoinJarSideEffect.Close -> currentOnClose()
            }
        }
    }
    JoinJarScreen(state = state, onIntent = viewModel::onIntent, onBack = onClose, modifier = modifier)
}

@Composable
internal fun JoinJarScreen(
    state: JoinJarState,
    onIntent: (JoinJarIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .imePadding(),
        ) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.join_jar_back),
                onBack = onBack,
                // 초대를 확인한 뒤에는 병 이름이 본문의 제목이라 머리줄을 비운다
                title = stringResource(R.string.join_jar_code_title).takeIf { state.step == JoinStep.EnterCode },
            )
            // 단계가 바뀔 때 겹쳐 사라지고 나타난다. "참여하기" → "참여하는 중" 은 같은 카드라 다시 그리지 않는다
            AnimatedContent(
                targetState = state.step,
                transitionSpec = { fadeIn(tween(STEP_FADE_IN)) togetherWith fadeOut(tween(STEP_FADE_OUT)) },
                contentKey = { it.screenKey() },
                label = "joinStep",
                modifier = Modifier.weight(1f).padding(horizontal = 24.dp),
            ) { step ->
                when (step) {
                    JoinStep.EnterCode -> CodeEntry(state = state, onIntent = onIntent)
                    JoinStep.Checking -> Waiting(stringResource(R.string.join_jar_checking))
                    JoinStep.NeedsSignIn -> SignInNeeded(onIntent = onIntent)
                    is JoinStep.Ready ->
                        InvitePreviewView(preview = step.preview, joining = false, onIntent = onIntent)
                    is JoinStep.Joining ->
                        InvitePreviewView(preview = step.preview, joining = true, onIntent = onIntent)
                    is JoinStep.Problem -> Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        ProblemCard(kind = step.kind, onIntent = onIntent)
                    }
                }
            }
        }
    }
}

/** 같은 화면으로 치는 단계끼리 같은 값을 돌려준다 (참여 전/중은 하나의 카드). */
private fun JoinStep.screenKey(): JoinScreen = when (this) {
    JoinStep.EnterCode -> JoinScreen.CODE
    JoinStep.Checking -> JoinScreen.CHECKING
    JoinStep.NeedsSignIn -> JoinScreen.SIGN_IN
    is JoinStep.Ready, is JoinStep.Joining -> JoinScreen.INVITE
    is JoinStep.Problem -> JoinScreen.PROBLEM
}

private enum class JoinScreen { CODE, CHECKING, SIGN_IN, INVITE, PROBLEM }

private const val STEP_FADE_IN = 220
private const val STEP_FADE_OUT = 120

@Composable
private fun SignInNeeded(onIntent: (JoinJarIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Title(stringResource(R.string.join_jar_sign_in_title))
        Body(stringResource(R.string.join_jar_sign_in_body))
        BitraButton(
            text = stringResource(R.string.join_jar_sign_in),
            onClick = { onIntent(JoinJarIntent.SignIn) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
        )
    }
}

@Composable
private fun Waiting(label: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 120.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
internal fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        modifier = modifier.padding(top = 4.dp, bottom = 14.dp),
    )
}

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

internal const val JAR_CAPACITY = 100
internal val BoxLine = DayNight(Color(0xFFD6D3CF), Color(0xFF857E76))
internal val CardTint = DayNight(Color(0xFFF8F4EF), Color(0xFF5C5752))
internal val CardLine = DayNight(Color(0xFFEBE7E2), Color(0xFF78726B))

private val samplePreview = InvitePreview(
    code = "4KQ7PZ",
    jarId = "jar",
    jarTitle = "Run 3 times a week",
    inviterName = "Mina",
    inviterColor = BeadColor.WHITE,
    beadCount = 41,
    expiresAt = Instant.EPOCH,
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun JoinJarCodePreview() {
    HabitTrackerTheme { JoinJarScreen(state = JoinJarState(code = "4KQ"), onIntent = {}, onBack = {}) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun JoinJarReadyPreview() {
    HabitTrackerTheme {
        JoinJarScreen(state = JoinJarState(step = JoinStep.Ready(samplePreview)), onIntent = {}, onBack = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun JoinJarExpiredPreview() {
    HabitTrackerTheme {
        JoinJarScreen(state = JoinJarState(step = JoinStep.Problem(JoinProblem.EXPIRED)), onIntent = {}, onBack = {})
    }
}
