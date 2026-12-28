package com.habittracker.bitra.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraConfirmDialog
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.domain.Account

/** 비로그인이면 "Google로 로그인" 카드, 로그인했으면 계정 줄과 로그아웃·계정 삭제. */
@Composable
internal fun AccountSection(
    account: Account,
    signingOut: Boolean,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        when (account) {
            Account.Guest -> SignInCard(onClick = { onIntent(SettingsIntent.SignIn) })
            is Account.SignedIn -> {
                if (signingOut) {
                    SigningOutRow()
                } else {
                    ActionRow(
                        title = stringResource(R.string.settings_sign_out),
                        onClick = { onIntent(SettingsIntent.SignOut) },
                    )
                }
                Divider()
                ActionRow(
                    title = stringResource(R.string.settings_delete_account),
                    onClick = { onIntent(SettingsIntent.DeleteAccount) },
                    color = Destructive.now,
                    trailing = BitraIcon.Chevron,
                    enabled = !signingOut,
                )
            }
        }
    }
}

/** 원목 테두리 카드: 사람 아이콘, 로그인 문구, 꺾쇠. */
@Composable
private fun SignInCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        ) {
            BitraIconImage(icon = BitraIcon.Person, tint = MaterialTheme.colorScheme.onPrimary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_sign_in),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 22.textDp),
            )
            Text(
                text = stringResource(R.string.settings_sign_in_detail),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize, lineHeight = DetailLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BitraIconImage(icon = BitraIcon.Chevron, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * 로그아웃하는 동안 "Sign out" 줄 자리에 놓는다. 남은 기록을 서버에 올리는 데 시간이 걸릴 수 있어서,
 * 눌렀는데 아무 일도 없는 것처럼 보이지 않게 진행을 보인다. TalkBack 은 바뀐 문구를 바로 읽어 준다.
 */
@Composable
private fun SigningOutRow(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = stringResource(R.string.settings_signing_out),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            // 기본색(원목 베이지)은 흰 바탕에서 거의 안 보인다
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 설정의 한 줄. [trailing] 아이콘이 있으면 오른쪽에 둔다 (꺾쇠: 다른 화면, 화살표: 브라우저).
 * [enabled] 가 꺼지면 눌리지 않고 흐리게 보인다.
 */
@Composable
internal fun ActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    color: Color = Color.Unspecified,
    trailing: BitraIcon? = null,
    enabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = color)
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = DetailSize, lineHeight = DetailLine),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.let { BitraIconImage(icon = it, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** 로그아웃하면 이 기기의 기록을 지운다. 백업에 남아 있다는 것과, 오프라인이면 당장 되돌릴 수 없다는 것을 먼저 알려준다. */
@Composable
internal fun SignOutDialog(offline: Boolean, onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    BitraConfirmDialog(
        title = stringResource(R.string.settings_sign_out_title),
        message = stringResource(
            if (offline) R.string.settings_sign_out_offline_message else R.string.settings_sign_out_message,
        ),
        confirmText = stringResource(R.string.settings_sign_out_confirm),
        dismissText = stringResource(R.string.settings_sign_out_cancel),
        onConfirm = { onIntent(SettingsIntent.ConfirmSignOut) },
        onDismiss = { onIntent(SettingsIntent.CancelSignOut) },
        modifier = modifier,
    )
}

private val Destructive = DayNight(Color(0xFF9A4A3C), NightTones.Red)
private const val DISABLED_ALPHA = 0.38f
