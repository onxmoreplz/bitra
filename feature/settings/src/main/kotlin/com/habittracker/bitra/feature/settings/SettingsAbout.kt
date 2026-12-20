package com.habittracker.bitra.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * 설정 맨 아래의 정보 꼬리말: 개인정보처리방침·이용약관(브라우저), 오픈소스 라이선스, 문의 메일, 버전.
 * 두 묶음(문의하기 | 버전 / 개인정보처리방침 | 이용약관 | 오픈소스 라이선스)을 가는 구분선으로 나누고 묶음 안은 세로선으로 나눈다 (2026-12-20).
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
        // 묶음 1: 문의하기 | 버전
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            FooterLink(R.string.settings_contact, onClick = { onIntent(SettingsIntent.ContactUs) })
            FooterSeparator()
            Text(
                text = stringResource(R.string.settings_version_footer, version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Divider()
        // 묶음 2: 개인정보처리방침 | 이용약관 | 오픈소스 라이선스
        FlowRow(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            FooterLink(R.string.settings_privacy, onClick = { onIntent(SettingsIntent.OpenPrivacyPolicy) })
            FooterSeparator()
            FooterLink(R.string.settings_terms, onClick = { onIntent(SettingsIntent.OpenTerms) })
            FooterSeparator()
            FooterLink(R.string.settings_licenses, onClick = { onIntent(SettingsIntent.OpenLicenses) })
        }
    }
}

/** 같은 묶음 안의 항목을 나누는 가는 세로선. */
@Composable
private fun FooterSeparator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .height(10.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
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

