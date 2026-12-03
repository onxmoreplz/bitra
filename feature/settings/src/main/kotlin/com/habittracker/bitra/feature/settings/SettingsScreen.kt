package com.habittracker.bitra.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraSwitch
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.Account

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnOpenSignIn by rememberUpdatedState(onOpenSignIn)
    val currentOnOpenDeleteAccount by rememberUpdatedState(onOpenDeleteAccount)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                SettingsSideEffect.OpenSignIn -> currentOnOpenSignIn()
                SettingsSideEffect.OpenDeleteAccount -> currentOnOpenDeleteAccount()
            }
        }
    }
    // 앱 버전은 화면에만 쓰는 값이라 상태에 넣지 않고 여기서 읽는다
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    SettingsScreen(state = state, version = version, onIntent = viewModel::onIntent, onBack = onBack)
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(56.dp)) {
            BitraRoundButton(
                symbol = stringResource(R.string.settings_back_symbol),
                contentDescription = stringResource(R.string.settings_back),
                onClick = onBack,
            )
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
        }
        SectionLabel(R.string.settings_section_account)
        AccountSection(account = state.account, onIntent = onIntent)
        SectionLabel(R.string.settings_section_feel)
        SwitchRow(
            title = R.string.settings_sounds,
            detail = R.string.settings_sounds_detail,
            checked = state.soundsEnabled,
            onCheckedChange = { onIntent(SettingsIntent.TurnSounds(it)) },
        )
        Divider()
        SwitchRow(
            title = R.string.settings_haptics,
            detail = R.string.settings_haptics_detail,
            checked = state.hapticsEnabled,
            onCheckedChange = { onIntent(SettingsIntent.TurnHaptics(it)) },
        )
        SectionLabel(R.string.settings_section_about)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(text = stringResource(R.string.settings_version), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = version,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.confirmingSignOut) SignOutDialog(onIntent = onIntent)
    }
}

/** 비로그인이면 로그인 줄 하나, 로그인했으면 계정 줄과 로그아웃·계정 삭제. */
@Composable
private fun AccountSection(
    account: Account,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        when (account) {
            Account.Guest -> ActionRow(
                title = stringResource(R.string.settings_sign_in),
                detail = stringResource(R.string.settings_sign_in_detail),
                onClick = { onIntent(SettingsIntent.SignIn) },
            )
            is Account.SignedIn -> {
                AccountRow(account = account)
                Divider()
                ActionRow(
                    title = stringResource(R.string.settings_sign_out),
                    onClick = { onIntent(SettingsIntent.SignOut) },
                )
                Divider()
                ActionRow(
                    title = stringResource(R.string.settings_delete_account),
                    onClick = { onIntent(SettingsIntent.DeleteAccount) },
                    destructive = true,
                )
            }
        }
    }
}

@Composable
private fun AccountRow(account: Account.SignedIn, modifier: Modifier = Modifier) {
    val name = account.displayName ?: account.email.orEmpty()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        // 이름 첫 글자를 원목색 동그라미에 (프로필 사진은 받지 않는다)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        ) {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Column {
            Text(text = name, style = MaterialTheme.typography.bodyLarge)
            account.email?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    destructive: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) Destructive else MaterialTheme.colorScheme.onBackground,
            )
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!destructive) {
            Text(
                text = stringResource(R.string.settings_chevron),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 로그아웃하면 이 기기의 기록을 지운다. 백업에 남아 있다는 것을 먼저 알려준다. */
@Composable
private fun SignOutDialog(onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    Dialog(onDismissRequest = { onIntent(SettingsIntent.CancelSignOut) }) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.settings_sign_out_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_sign_out_message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                BitraButton(
                    text = stringResource(R.string.settings_sign_out_confirm),
                    onClick = { onIntent(SettingsIntent.ConfirmSignOut) },
                    modifier = Modifier.padding(top = 24.dp),
                )
                BitraSecondaryButton(
                    text = stringResource(R.string.settings_sign_out_cancel),
                    onClick = { onIntent(SettingsIntent.CancelSignOut) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 28.dp, bottom = 8.dp),
    )
}

@Composable
private fun SwitchRow(
    @StringRes title: Int,
    @StringRes detail: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 작은 스위치만이 아니라 줄 전체를 누를 수 있게 하고, TalkBack 은 "소리, 스위치, 켜짐" 처럼 한 번에 읽는다
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BitraSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Divider(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
}

@Preview
@Composable
internal fun SettingsScreenPreview() {
    HabitTrackerTheme {
        SettingsScreen(state = SettingsState(hapticsEnabled = false), version = "1.0", onIntent = {}, onBack = {})
    }
}

@Preview
@Composable
internal fun SettingsSignedInPreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(account = Account.SignedIn("uid", "Ada Lovelace", "ada@gmail.com")),
            version = "1.0",
            onIntent = {},
            onBack = {},
        )
    }
}

private val Destructive = Color(0xFF9A4A3C)
