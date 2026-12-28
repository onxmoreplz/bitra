package com.habittracker.bitra.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.BitraConfirmCard
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant

@Preview
@Composable
internal fun SettingsScreenPreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(
                hapticsEnabled = false,
                diaryReminder = SettingsRepository.DEFAULT_DIARY_REMINDER.copy(enabled = true),
            ),
            version = "1.0 (1)",
            onIntent = {},
            onBack = {},
        )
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

@Preview
@Composable
internal fun SettingsOfflinePreview() {
    HabitTrackerTheme {
        SettingsScreen(
            state = SettingsState(account = Account.SignedIn("uid", "Ada Lovelace", "ada@gmail.com"), offline = true),
            version = "1.0 (1)",
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun SignOutOfflinePreview() {
    HabitTrackerTheme {
        BitraConfirmCard(
            title = stringResource(R.string.settings_sign_out_title),
            message = stringResource(R.string.settings_sign_out_offline_message),
            confirmText = stringResource(R.string.settings_sign_out_confirm),
            dismissText = stringResource(R.string.settings_sign_out_cancel),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
