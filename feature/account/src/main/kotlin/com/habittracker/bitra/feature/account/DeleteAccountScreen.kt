package com.habittracker.bitra.feature.account

import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraDestructiveButton
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Composable
internal fun DeleteAccountRoute(
    onClose: () -> Unit,
    onStartNewJar: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnStartNewJar by rememberUpdatedState(onStartNewJar)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                DeleteAccountSideEffect.Close -> currentOnClose()
                DeleteAccountSideEffect.OpenNewJar -> currentOnStartNewJar()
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
            .padding(horizontal = 24.dp),
    ) {
        if (state.deleted) {
            AccountDeletedContent(onIntent = onIntent, modifier = Modifier.align(Alignment.Center))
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(56.dp)) {
            BitraRoundButton(
                symbol = stringResource(R.string.account_back_symbol),
                contentDescription = stringResource(R.string.account_back),
                onClick = { onIntent(DeleteAccountIntent.Cancel) },
                enabled = !state.isDeleting,
            )
            Text(text = stringResource(R.string.account_delete_header), style = MaterialTheme.typography.titleSmall)
        }
        Text(
            text = stringResource(R.string.account_delete_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text(
            text = state.email?.let { stringResource(R.string.account_delete_body, it) }
                ?: stringResource(R.string.account_delete_body_no_email),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 20.dp)) {
            Bullet(R.string.account_delete_item_beads)
            Bullet(R.string.account_delete_item_shelf)
            Bullet(R.string.account_delete_item_sign_in)
        }
        Text(
            text = stringResource(R.string.account_delete_warning),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 20.dp),
        )
        Spacer(modifier = Modifier.weight(1f))
        DeleteActions(state = state, onIntent = onIntent)
    }
}

/** 실패 문구와 삭제·취소 버튼. 지우는 중에는 취소를 막는다. */
@Composable
private fun DeleteActions(
    state: DeleteAccountState,
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        state.error?.let { error ->
            Text(
                text = stringResource(
                    when (error) {
                        DeleteAccountError.NEEDS_RECENT_SIGN_IN -> R.string.account_delete_error_sign_in_again
                        DeleteAccountError.FAILED -> R.string.account_delete_error_failed
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        BitraDestructiveButton(
            text = stringResource(
                if (state.isDeleting) R.string.account_delete_progress else R.string.account_delete_confirm,
            ),
            onClick = { onIntent(DeleteAccountIntent.ConfirmDelete) },
        )
        BitraSecondaryButton(
            text = stringResource(R.string.account_delete_cancel),
            onClick = { onIntent(DeleteAccountIntent.Cancel) },
            enabled = !state.isDeleting,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
        )
    }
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
                .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
        )
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AccountDeletedContent(
    onIntent: (DeleteAccountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = stringResource(R.string.account_deleted_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.account_deleted_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        BitraButton(
            text = stringResource(R.string.account_deleted_start),
            onClick = { onIntent(DeleteAccountIntent.StartNewJar) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp),
        )
    }
}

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
