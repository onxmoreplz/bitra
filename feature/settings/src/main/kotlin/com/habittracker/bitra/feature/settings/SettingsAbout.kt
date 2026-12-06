package com.habittracker.bitra.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * 설정 맨 아래의 정보 꼬리말: 개인정보처리방침·이용약관(브라우저), 오픈소스 라이선스, 문의 메일, 버전.
 * 매일 만지는 설정(계정, 소리·진동)과 같은 무게로 보이지 않게, 구역 제목 없이 작은 회색 글자로 둔다.
 * 글자는 작아도 누르는 영역은 위아래 여백으로 넉넉히 잡는다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutFooter(
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 40.dp)) {
        Divider()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            FooterLink(R.string.settings_privacy, onClick = { onIntent(SettingsIntent.OpenPrivacyPolicy) })
            FooterLink(R.string.settings_terms, onClick = { onIntent(SettingsIntent.OpenTerms) })
            FooterLink(R.string.settings_licenses, onClick = { onIntent(SettingsIntent.OpenLicenses) })
            FooterLink(R.string.settings_contact, onClick = { onIntent(SettingsIntent.ContactUs) })
        }
        Text(
            text = stringResource(R.string.settings_version_footer, version),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = FADED),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun FooterLink(@StringRes text: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

private const val FADED = 0.7f
