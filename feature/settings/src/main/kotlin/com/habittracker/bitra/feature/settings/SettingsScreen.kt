package com.habittracker.bitra.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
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
internal fun Divider(modifier: Modifier = Modifier) {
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

