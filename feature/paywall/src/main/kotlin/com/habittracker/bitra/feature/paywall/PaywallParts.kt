package com.habittracker.bitra.feature.paywall

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp

@Composable
internal fun Notice(notice: PaywallNotice, modifier: Modifier = Modifier) {
    val text = when (notice) {
        PaywallNotice.PENDING -> R.string.paywall_notice_pending
        PaywallNotice.FAILED -> R.string.paywall_notice_failed
        PaywallNotice.NOTHING_TO_RESTORE -> R.string.paywall_notice_nothing_to_restore
        PaywallNotice.UNCONFIRMED -> R.string.paywall_notice_unconfirmed
    }
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(top = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
internal fun Benefit(@StringRes text: Int, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = BenefitSize, lineHeight = BenefitLine),
        )
    }
}

/** 자동 갱신 안내와 약관 링크. Play 정책상 갱신·해지 방법을 구매 버튼 근처에 적어야 한다. */
@Composable
internal fun LegalText(onIntent: (PaywallIntent) -> Unit, modifier: Modifier = Modifier) {
    val terms = stringResource(R.string.paywall_terms)
    val privacy = stringResource(R.string.paywall_privacy)
    val sentence = stringResource(R.string.paywall_legal, terms, privacy)
    val linkStyle = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.onBackground, textDecoration = TextDecoration.Underline),
    )
    val text = buildAnnotatedString {
        append(sentence)
        val links = listOf(terms to PaywallIntent.OpenTerms, privacy to PaywallIntent.OpenPrivacyPolicy)
        links.forEach { (label, intent) ->
            val start = sentence.indexOf(label)
            if (start >= 0) {
                addLink(
                    LinkAnnotation.Clickable(tag = label, styles = linkStyle) { onIntent(intent) },
                    start,
                    start + label.length,
                )
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(lineHeight = LegalLine, textAlign = TextAlign.Center),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
    )
}

internal val Handle = DayNight(Color(0xFFDCDAD6), Color(0xFF8B847C))
internal val LegalLine = 18.textDp
internal val BenefitSize = 15.textDp
internal val BenefitLine = 22.textDp
