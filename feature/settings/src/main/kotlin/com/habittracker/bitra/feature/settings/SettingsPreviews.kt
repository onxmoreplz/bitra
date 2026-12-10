package com.habittracker.bitra.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant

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
