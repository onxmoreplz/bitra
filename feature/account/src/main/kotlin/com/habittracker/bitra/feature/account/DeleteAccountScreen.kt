package com.habittracker.bitra.feature.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraEmptyJar
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.AppLinks
import kotlin.coroutines.cancellation.CancellationException

@Composable
internal fun DeleteAccountRoute(
    onClose: () -> Unit,
    onStartNewJar: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnStartNewJar by rememberUpdatedState(onStartNewJar)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                DeleteAccountSideEffect.OpenGoogleAccountPicker -> {
                    val picked = runCatching { viewModel.googleAccountPicker.request(context) }
                        .onFailure { if (it is CancellationException) throw it }
                    val intent = picked.fold(
                        onSuccess = { credential ->
                            credential?.let { DeleteAccountIntent.PickGoogleAccount(it) }
                                ?: DeleteAccountIntent.CloseGoogleAccountPicker
                        },
                        onFailure = { DeleteAccountIntent.FailGoogleAccountPicker },
                    )
                    viewModel.onIntent(intent)
                }
                DeleteAccountSideEffect.Close -> currentOnClose()
                DeleteAccountSideEffect.OpenNewJar -> currentOnStartNewJar()
                is DeleteAccountSideEffect.OpenLink -> runCatching { uriHandler.openUri(effect.url) }
            }
        }
    }
    // 지우는 중에는 뒤로 가기를 막는다 (반쯤 지운 상태로 화면을 떠나지 않게)
    BackHandler(enabled = state.isDeleting) {}
    DeleteAccountScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
internal fun DeleteAccountScreen(
    state: DeleteAccountState,
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(bottom = 24.dp),
    ) {
        if (state.deleted) {
            AccountDeletedContent(onIntent = onIntent, modifier = Modifier.padding(horizontal = 24.dp))
        } else {
            ConfirmContent(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun ConfirmContent(
    state: DeleteAccountState,
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        BitraScreenHeader(
            title = stringResource(R.string.account_delete_header),
            backDescription = stringResource(R.string.account_back),
            onBack = { onIntent(DeleteAccountIntent.Cancel) },
            backEnabled = !state.isDeleting,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.account_delete_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = state.email?.let { stringResource(R.string.account_delete_body, it) }
                    ?: stringResource(R.string.account_delete_body_no_email),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 28.dp)) {
                Bullet(R.string.account_delete_item_beads)
                Bullet(R.string.account_delete_item_shelf)
                Bullet(R.string.account_delete_item_sign_in)
            }
            Text(
                text = stringResource(R.string.account_delete_warning),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(top = 28.dp)
                    .fillMaxWidth()
                    .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
        DeleteActions(state = state, onIntent = onIntent, modifier = Modifier.padding(horizontal = 24.dp))
    }
}

/** 실패 문구, 삭제·취소 버튼, 앱을 못 여는 사람을 위한 웹 삭제 링크. 지우는 중에는 취소를 막는다. */
@Composable
private fun DeleteActions(
    state: DeleteAccountState,
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        state.error?.let { error ->
            Text(
                text = stringResource(
                    when (error) {
                        DeleteAccountError.WRONG_ACCOUNT -> R.string.account_delete_error_wrong_account
                        DeleteAccountError.FAILED -> R.string.account_delete_error_failed
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.buttonWidth()) {
            BitraSecondaryButton(
                text = stringResource(R.string.account_delete_cancel),
                onClick = { onIntent(DeleteAccountIntent.Cancel) },
                enabled = !state.isDeleting,
                modifier = Modifier.weight(1f),
            )
            BitraButton(
                text = stringResource(
                    if (state.isDeleting) R.string.account_delete_progress else R.string.account_delete_confirm,
                ),
                onClick = { onIntent(DeleteAccountIntent.ConfirmDelete) },
                loading = state.isDeleting,
                modifier = Modifier.weight(1f),
            )
        }
        WebDeletionLink(onClick = { onIntent(DeleteAccountIntent.OpenWebDeletion) })
    }
}

@Composable
private fun WebDeletionLink(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = AppLinks.ACCOUNT_DELETION_LABEL
    val sentence = stringResource(R.string.account_delete_web, label)
    val linkStyle = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        append(sentence)
        val start = sentence.indexOf(label)
        if (start >= 0) {
            val link = LinkAnnotation.Clickable(tag = label, styles = linkStyle) { onClick() }
            addLink(link, start, start + label.length)
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(lineHeight = FooterLine, textAlign = TextAlign.Center),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    )
}

@Composable
private fun Bullet(@StringRes text: Int, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 9.dp)
                .size(6.dp)
                .background(Destructive.now, CircleShape),
        )
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}

/** 지운 뒤: 빈 병 그림과 안내를 가운데에, "새 병 시작하기" 는 아래에. */
@Composable
private fun AccountDeletedContent(
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            BitraEmptyJar()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.account_deleted_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.account_deleted_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        BitraButton(
            text = stringResource(R.string.account_deleted_start),
            onClick = { onIntent(DeleteAccountIntent.StartNewJar) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val Destructive = DayNight(Color(0xFF9A4A3C), NightTones.Red)
private val FooterLine = 18.textDp

@Preview
@Composable
internal fun DeleteAccountScreenPreview() {
    HabitTrackerTheme {
        DeleteAccountScreen(state = DeleteAccountState(email = "you@gmail.com"), onIntent = {})
    }
}

@Preview
@Composable
internal fun AccountDeletedScreenPreview() {
    HabitTrackerTheme {
        DeleteAccountScreen(state = DeleteAccountState(deleted = true), onIntent = {})
    }
}
