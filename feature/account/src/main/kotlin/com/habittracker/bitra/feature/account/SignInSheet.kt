package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.designsystem.component.BitraDialogSystemBars
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.layout.WindowInsets
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.theme.textDp
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.shape.CircleShape
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import kotlin.coroutines.cancellation.CancellationException

@Composable
internal fun SignInRoute(
    onClose: () -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val currentOnClose by rememberUpdatedState(onClose)
    // 시트는 밑에서 올라오고, 닫을 때도 내려간 뒤에 화면을 걷는다 (2026-12-07)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                SignInSideEffect.OpenGoogleAccountPicker -> {
                    val picked = runCatching { viewModel.googleAccountPicker.request(context) }
                        .onFailure { if (it is CancellationException) throw it }
                    val intent = picked.fold(
                        onSuccess = { credential ->
                            credential?.let { SignInIntent.PickGoogleAccount(it) }
                                ?: SignInIntent.CloseGoogleAccountPicker
                        },
                        onFailure = { SignInIntent.FailGoogleAccountPicker },
                    )
                    viewModel.onIntent(intent)
                }
                SignInSideEffect.Close -> {
                    visible = false
                    delay(BitraMotion.SHEET_MILLIS.toLong())
                    currentOnClose()
                }
                is SignInSideEffect.OpenLink -> runCatching { uriHandler.openUri(effect.url) }
            }
        }
    }
    SignInSheet(state = state, onIntent = viewModel::onIntent, visible = visible)
}

/**
 * 로그인 시트: 무엇이 좋아지는지 세 줄로 보여주고 Google 로그인 하나만 둔다.
 * 시트 바깥(어두운 곳)을 누르면 닫힌다. 바깥의 어두움은 대화상자 창이 그린다.
 */
@Composable
internal fun SignInSheet(
    state: SignInState,
    onIntent: (SignInIntent) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    BitraDialogSystemBars()
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onIntent(SignInIntent.Dismiss) },
            ),
    ) {
        // 상태 바 자리는 흰색 (모든 화면의 상태 바를 흰색으로)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background),
        )
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = BitraMotion.sheet()) { it },
            exit = slideOutVertically(animationSpec = BitraMotion.sheet()) { it },
            // 글씨가 아주 크면 시트가 상태 바 밑까지 올라가지 못하게 하고, 넘치는 만큼은 시트 안에서 스크롤한다
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding(),
        ) {
            SheetContent(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun SheetContent(
    state: SignInState,
    onIntent: (SignInIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            // 태블릿·폴드 펼침에서는 시트도 폰 폭으로 가운데에 둔다 (2026-12-21)
            .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            // 시트 안을 눌러도 닫히지 않게 바깥 클릭을 막는다
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            // 시트 흰 바탕이 내비게이션 바 뒤까지 이어진다
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 32.dp),
    ) {
        SheetHeader()
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 24.dp)) {
            Benefit(R.string.account_sign_in_benefit_jars)
            Benefit(R.string.account_sign_in_benefit_backup)
            Benefit(R.string.account_sign_in_benefit_new_phone)
        }
        BitraButton(
            text = stringResource(
                if (state.isSigningIn) R.string.account_sign_in_progress else R.string.account_sign_in_google,
            ),
            onClick = { onIntent(SignInIntent.ContinueWithGoogle) },
            enabled = !state.isSigningIn,
            leading = { if (state.isSigningIn) SigningInSpinner() else GoogleBadge() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp),
        )
        if (state.failed) {
            Text(
                text = stringResource(R.string.account_sign_in_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                // 실패하면 바로 읽어 준다 (화면만 보지 않는 사람도 알 수 있게)
                modifier = Modifier
                    .padding(top = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        BitraSecondaryButton(
            text = stringResource(R.string.account_sign_in_not_now),
            onClick = { onIntent(SignInIntent.Dismiss) },
            modifier = Modifier.padding(top = 12.dp),
        )
        LegalText(onIntent = onIntent, modifier = Modifier.padding(top = 16.dp))
    }
}

/** 손잡이, 제목, 설명. */
@Composable
private fun SheetHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .background(Handle, RoundedCornerShape(2.dp)),
        )
        Text(
            text = stringResource(R.string.account_sign_in_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.account_sign_in_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** "계속하면 이용약관과 개인정보처리방침에 동의…" — 두 이름에 밑줄 링크. */
@Composable
private fun LegalText(onIntent: (SignInIntent) -> Unit, modifier: Modifier = Modifier) {
    val terms = stringResource(R.string.account_sign_in_terms)
    val privacy = stringResource(R.string.account_sign_in_privacy)
    val sentence = stringResource(R.string.account_sign_in_legal, terms, privacy)
    val linkStyle = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.onBackground, textDecoration = TextDecoration.Underline),
    )
    val text = buildAnnotatedString {
        append(sentence)
        listOf(terms to SignInIntent.OpenTerms, privacy to SignInIntent.OpenPrivacyPolicy).forEach { (label, intent) ->
            val start = sentence.indexOf(label)
            if (start >= 0) {
                addLink(
                    LinkAnnotation.Clickable(tag = label, styles = linkStyle) { onIntent(intent) },
                    start,
                    start + label.length,
                )
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(lineHeight = LegalLine, textAlign = TextAlign.Center),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
    )
}

/** 로그인하는 동안 G 자리에 놓는 작은 진행 표시. 버튼 글씨 색을 따른다. */
@Composable
private fun SigningInSpinner(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(20.dp),
        strokeWidth = 2.dp,
        color = LocalContentColor.current,
    )
}

/** Google 로 계속하기 버튼 안의 흰 동그라미 G. */
@Composable
private fun GoogleBadge(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(24.dp)
            .background(Color.White, CircleShape),
    ) {
        Text(
            text = stringResource(R.string.account_google_letter),
            fontSize = BadgeLetter,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun Benefit(@StringRes text: Int, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        CheckBadge()
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = BenefitSize, lineHeight = BenefitLine),
        )
    }
}

/** 원목색 동그라미 안의 체크 표시 (시안과 같은 20×20 좌표). */
@Composable
private fun CheckBadge(modifier: Modifier = Modifier) {
    val fill = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier = modifier.size(20.dp)) {
        val unit = size.width / BADGE_UNITS
        drawCircle(fill, radius = BADGE_RADIUS * unit)
        val path = Path().apply {
            moveTo(CheckStart.x * unit, CheckStart.y * unit)
            lineTo(CheckMid.x * unit, CheckMid.y * unit)
            lineTo(CheckEnd.x * unit, CheckEnd.y * unit)
        }
        drawPath(path, mark, style = Stroke(width = CHECK_WIDTH * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private val Handle = Color(0xFFDCDAD6)
private val LegalLine = 18.textDp
private val BadgeLetter = 13.textDp
private val BenefitSize = 15.textDp
private val BenefitLine = 22.textDp
private const val BADGE_UNITS = 20f
private const val BADGE_RADIUS = 9f
private const val CHECK_WIDTH = 1.8f
private val CheckStart = Offset(6f, 10.2f)
private val CheckMid = Offset(8.6f, 12.8f)
private val CheckEnd = Offset(14f, 7.4f)

@Preview(heightDp = 844)
@Composable
internal fun SignInSheetPreview() {
    HabitTrackerTheme {
        Box(modifier = Modifier.background(PreviewScrim)) {
            SignInSheet(state = SignInState(), onIntent = {})
        }
    }
}

private val PreviewScrim = Color(0x732F2C28)
