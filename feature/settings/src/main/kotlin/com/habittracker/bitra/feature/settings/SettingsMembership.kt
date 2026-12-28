package com.habittracker.bitra.feature.settings

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.alignTextButtonEnd
import com.habittracker.bitra.core.designsystem.component.bitraCard
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AvatarFill = Color(0xFFE9E2D6)
private val AvatarText = Color(0xFF6B5A48)
private val BadgeFill = Color(0xFFDDB99B)
private val BadgeText = Color(0xFF2D2926)
private val RuleColor = DayNight(Color(0xFFE6DCCB), Color(0xFF7C756D))

/** 문구 묶음: 상태마다 배지·설명·날짜 줄·눌렀을 때 글자·감사 줄이 달라진다. */
private class MembershipTexts(
    val badge: String,
    val description: String,
    val dateLine: String?,
    val action: String?,
    val thanks: String?,
)

/**
 * 설정 맨 위 계정·멤버십 카드 (2026-12-10 시안). 이름·메일, 상태 배지, 갱신일, 구독 관리.
 * 만료일은 서버가 알려 준 시각이고 화면에는 기기 시간대의 날짜로만 바꿔 보인다. 가격은 Play 가 준 목록에만 있어 여기서는 쓰지 않는다.
 */
@Composable
internal fun MembershipCard(
    account: Account.SignedIn,
    status: SubscriptionStatus,
    offline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = membershipTexts(status)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .bitraCard()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        MembershipHeader(account = account, badge = texts.badge)
        Rule()
        Text(
            text = texts.description,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.textDp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (offline) {
            Text(
                text = stringResource(R.string.settings_offline),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.textDp),
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        if (texts.dateLine != null || texts.action != null) {
            MembershipDateRow(dateLine = texts.dateLine, action = texts.action, onClick = onClick)
        }
        texts.thanks?.let {
            Rule()
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MembershipHeader(account: Account.SignedIn, badge: String, modifier: Modifier = Modifier) {
    val name = account.displayName ?: account.email.orEmpty()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier,
    ) {
        Avatar(letter = name.take(1).uppercase())
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            account.email?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize, lineHeight = DetailLine),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Badge(text = badge)
    }
}

@Composable
private fun MembershipDateRow(dateLine: String?, action: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(top = 14.dp),
    ) {
        Text(
            text = dateLine.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        action?.let {
            BitraTextButton(text = it, onClick = onClick, modifier = Modifier.alignTextButtonEnd())
        }
    }
}

@Composable
private fun Avatar(letter: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(52.dp).background(AvatarFill, CircleShape),
    ) {
        Text(
            text = letter,
            fontFamily = MaruBuri,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.textDp,
            color = AvatarText,
        )
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = BadgeText,
        maxLines = 1,
        modifier = modifier
            .background(BadgeFill, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun Rule() {
    Box(
        modifier = Modifier
            .padding(vertical = 14.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(RuleColor.now),
    )
}

@Composable
private fun membershipTexts(status: SubscriptionStatus): MembershipTexts {
    val locale = Locale.getDefault()
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
            .withZone(ZoneId.systemDefault())
    }
    fun Instant.label(): String = formatter.format(this)
    return when (status) {
        is SubscriptionStatus.Active -> MembershipTexts(
            badge = stringResource(R.string.membership_badge_active),
            description = stringResource(R.string.membership_description_active),
            dateLine = if (status.autoRenewing) {
                stringResource(R.string.membership_next_payment, status.expiresAt.label())
            } else {
                stringResource(R.string.settings_subscription_ends, status.expiresAt.label())
            },
            action = stringResource(R.string.membership_manage),
            thanks = stringResource(R.string.membership_thanks),
        )
        is SubscriptionStatus.Expired -> MembershipTexts(
            badge = stringResource(R.string.membership_badge_expired),
            description = stringResource(R.string.membership_description_expired),
            dateLine = stringResource(R.string.settings_subscription_expired, status.expiredAt.label()),
            action = stringResource(R.string.membership_see_plans),
            thanks = null,
        )
        SubscriptionStatus.Unverified -> MembershipTexts(
            badge = stringResource(R.string.membership_badge_checking),
            description = stringResource(R.string.membership_description_checking),
            dateLine = null,
            action = null,
            thanks = null,
        )
        SubscriptionStatus.NotSubscribed -> MembershipTexts(
            badge = stringResource(R.string.membership_badge_free),
            description = stringResource(R.string.membership_description_free),
            dateLine = null,
            action = stringResource(R.string.membership_see_plans),
            thanks = null,
        )
    }
}
