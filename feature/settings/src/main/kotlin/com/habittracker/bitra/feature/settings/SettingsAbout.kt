package com.habittracker.bitra.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.model.AppLinks

/** 정보: 개인정보처리방침·이용약관(브라우저), 오픈소스 라이선스, 문의 메일, 버전. */
@Composable
internal fun AboutSection(
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ActionRow(
            title = stringResource(R.string.settings_privacy),
            onClick = { onIntent(SettingsIntent.OpenPrivacyPolicy) },
            trailing = BitraIcon.External,
        )
        Divider()
        ActionRow(
            title = stringResource(R.string.settings_terms),
            onClick = { onIntent(SettingsIntent.OpenTerms) },
            trailing = BitraIcon.External,
        )
        Divider()
        ActionRow(
            title = stringResource(R.string.settings_licenses),
            onClick = { onIntent(SettingsIntent.OpenLicenses) },
            trailing = BitraIcon.Chevron,
        )
        Divider()
        ActionRow(
            title = stringResource(R.string.settings_contact),
            detail = AppLinks.CONTACT_EMAIL,
            onClick = { onIntent(SettingsIntent.ContactUs) },
            trailing = BitraIcon.Chevron,
        )
        Divider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = stringResource(R.string.settings_version),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = version,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
