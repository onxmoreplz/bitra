package com.habittracker.bitra.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraSwitch
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPaywall: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val currentOnOpenSignIn by rememberUpdatedState(onOpenSignIn)
    val currentOnOpenDeleteAccount by rememberUpdatedState(onOpenDeleteAccount)
    val currentOnOpenLicenses by rememberUpdatedState(onOpenLicenses)
    val currentOnOpenPaywall by rememberUpdatedState(onOpenPaywall)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                SettingsSideEffect.OpenSignIn -> currentOnOpenSignIn()
                SettingsSideEffect.OpenDeleteAccount -> currentOnOpenDeleteAccount()
                SettingsSideEffect.OpenLicenses -> currentOnOpenLicenses()
                SettingsSideEffect.OpenPaywall -> currentOnOpenPaywall()
                is SettingsSideEffect.OpenLink -> runCatching { uriHandler.openUri(effect.url) }
                is SettingsSideEffect.WriteEmail -> context.writeEmail(effect.address)
                SettingsSideEffect.SignOutBlockedNotBackedUp ->
                    Toast.makeText(context, R.string.settings_sign_out_not_backed_up, Toast.LENGTH_LONG).show()
            }
        }
    }
    // 앱 버전은 화면에만 쓰는 값이라 상태에 넣지 않고 여기서 읽는다: "1.0 (1)"
    val version = remember(context) { context.versionLabel() }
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
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
    ) {
        BitraScreenHeader(
            title = stringResource(R.string.settings_title),
            backDescription = stringResource(R.string.settings_back),
            onBack = onBack,
        )
        if (state.account is Account.SignedIn) {
            MembershipCard(
                account = state.account,
                status = state.subscription,
                onClick = { onIntent(SettingsIntent.OpenSubscription) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        SectionLabel(R.string.settings_section_account, top = 28.dp)
        AccountSection(account = state.account, signingOut = state.signingOut, onIntent = onIntent)
        if (state.account !is Account.SignedIn) {
            SectionLabel(R.string.settings_section_subscription)
            SubscriptionRow(
                account = state.account,
                status = state.subscription,
                onClick = { onIntent(SettingsIntent.OpenSubscription) },
            )
        }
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
        AboutFooter(version = version, onIntent = onIntent)
        if (state.confirmingSignOut) SignOutDialog(onIntent = onIntent)
    }
}

@Composable
private fun SectionLabel(@StringRes text: Int, modifier: Modifier = Modifier, top: Dp = 28.dp) {
    Text(
        text = stringResource(text).uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = SectionWeight, letterSpacing = SectionSpacing),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = top, bottom = 8.dp),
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
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(detail),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize, lineHeight = DetailLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BitraSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun Divider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(RowLine),
    )
}

/** 메일 앱이 없으면 주소를 알려 준다 (화면에는 주소를 적어 두지 않았다). */
private fun Context.writeEmail(address: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address"))
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, getString(R.string.settings_contact_no_mail_app, address), Toast.LENGTH_LONG).show()
    }
}

private fun Context.versionLabel(): String {
    val info = packageManager.getPackageInfo(packageName, 0)
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION") // reason: API 28 미만에서는 longVersionCode 가 없다
        info.versionCode.toLong()
    }
    return getString(R.string.settings_version_value, info.versionName.orEmpty(), code)
}

internal val RowLine = Color(0xFFEBE7E2)
private val SectionWeight = FontWeight.Medium
private val SectionSpacing = 0.6.sp
internal val DetailSize = 13.sp
internal val DetailLine = 18.sp

@Preview
@Composable
internal fun SettingsScreenPreview() {
    HabitTrackerTheme {
        SettingsScreen(state = SettingsState(hapticsEnabled = false), version = "1.0 (1)", onIntent = {}, onBack = {})
    }
}

@Preview
@Composable
internal fun SettingsSigningOutPreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(
                account = Account.SignedIn("uid", "Ada Lovelace", "ada@gmail.com"),
                signingOut = true,
            ),
            version = "1.0 (1)",
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun SettingsSignedInPreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(account = Account.SignedIn("uid", "Ada Lovelace", "ada@gmail.com")),
            version = "1.0 (1)",
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun SettingsMemberPreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(
                account = Account.SignedIn("uid", "Minwoo", "minwoo@example.com"),
                subscription = SubscriptionStatus.Active(Instant.parse("2026-12-24T00:00:00Z"), autoRenewing = true),
            ),
            version = "1.0 (1)",
            onIntent = {},
            onBack = {},
        )
    }
}
