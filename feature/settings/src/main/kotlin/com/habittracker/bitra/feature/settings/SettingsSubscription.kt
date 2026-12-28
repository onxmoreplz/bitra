package com.habittracker.bitra.feature.settings

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 내 구독 상태 줄 (2026-12-10). 만료일은 서버가 알려 준 시각이고, 화면에는 기기 시간대의 날짜로만 바꿔 보인다.
 * 누르면 구독 중이면 Play 의 구독 관리, 아니면 결제 시트(비로그인이면 로그인)가 열린다.
 */
@Composable
internal fun SubscriptionRow(
    account: Account,
    status: SubscriptionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val detail = subscriptionDetail(account, status)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.settings_subscription_name), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize, lineHeight = DetailLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BitraIconImage(icon = BitraIcon.Chevron, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun subscriptionDetail(account: Account, status: SubscriptionStatus): String {
    val locale = Locale.getDefault()
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
            .withZone(ZoneId.systemDefault())
    }
    fun Instant.label(): String = formatter.format(this)
    return when {
        account !is Account.SignedIn -> stringResource(R.string.settings_subscription_sign_in)
        status is SubscriptionStatus.Active -> if (status.autoRenewing) {
            stringResource(R.string.settings_subscription_renews, status.expiresAt.label())
        } else {
            stringResource(R.string.settings_subscription_ends, status.expiresAt.label())
        }
        status is SubscriptionStatus.Expired ->
            stringResource(R.string.settings_subscription_expired, status.expiredAt.label())
        status == SubscriptionStatus.Unverified -> stringResource(R.string.settings_subscription_checking)
        else -> stringResource(R.string.settings_subscription_none)
    }
}
