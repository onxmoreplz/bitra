package com.habittracker.bitra.feature.paywall

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.SubscriptionOffer
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.buttonWidth

@Composable
internal fun SubscribedBody(onIntent: (PaywallIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.paywall_subscribed_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.paywall_subscribed_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        BitraButton(
            text = stringResource(R.string.paywall_manage),
            onClick = { onIntent(PaywallIntent.ManageSubscription) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp),
        )
        BitraTextButton(
            text = stringResource(R.string.paywall_close),
            onClick = { onIntent(PaywallIntent.Dismiss) },
            modifier = Modifier.padding(top = 4.dp).buttonWidth(),
        )
    }
}

@Composable
internal fun OfferBody(state: PaywallState, onIntent: (PaywallIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.paywall_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.paywall_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 20.dp)) {
            Benefit(R.string.paywall_benefit_jars)
            Benefit(R.string.paywall_benefit_shared)
        }
        Text(
            text = stringResource(R.string.paywall_free_plan),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        when (state.phase) {
            PaywallPhase.LOADING -> Loading()
            PaywallPhase.UNAVAILABLE -> Unavailable(onIntent)
            PaywallPhase.READY -> Offers(state, onIntent)
        }
        state.notice?.let { Notice(it) }
        BitraTextButton(
            text = stringResource(R.string.paywall_restore),
            onClick = { onIntent(PaywallIntent.RestorePurchase) },
            enabled = !state.isWorking,
            modifier = Modifier.padding(top = 4.dp).buttonWidth(),
        )
        LegalText(onIntent = onIntent, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().padding(vertical = 32.dp)) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun Unavailable(onIntent: (PaywallIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(top = 24.dp)) {
        // 요금제와 가격은 Google Play 가 주는 값이라 앱이 대신 적을 수 없다. 왜 비었는지와 지금 할 수 있는 일을 알린다
        Text(
            text = stringResource(R.string.paywall_unavailable_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(R.string.paywall_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        BitraSecondaryButton(
            text = stringResource(R.string.paywall_retry),
            onClick = { onIntent(PaywallIntent.Retry) },
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun Offers(state: PaywallState, onIntent: (PaywallIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 24.dp)) {
            state.offers.forEach { offer ->
                OfferRow(
                    offer = offer,
                    selected = offer.id == state.selectedOfferId,
                    onSelect = { onIntent(PaywallIntent.SelectOffer(offer.id)) },
                )
            }
        }
        BitraButton(
            text = stringResource(R.string.paywall_subscribe),
            onClick = { onIntent(PaywallIntent.Subscribe) },
            enabled = !state.isWorking && state.selectedOfferId != null,
            loading = state.isWorking,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        )
    }
}

@Composable
private fun OfferRow(
    offer: SubscriptionOffer,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Handle.now, shape)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(text = stringResource(offer.periodLabel()), style = MaterialTheme.typography.titleMedium)
        Text(text = offer.priceLine(), style = MaterialTheme.typography.bodyLarge)
    }
}

@StringRes
private fun SubscriptionOffer.periodLabel(): Int = when (period) {
    BillingPeriod.MONTH -> R.string.paywall_plan_monthly
    BillingPeriod.YEAR -> R.string.paywall_plan_yearly
    BillingPeriod.OTHER -> R.string.paywall_plan_other
}

@Composable
private fun SubscriptionOffer.priceLine(): String = when (period) {
    BillingPeriod.MONTH -> stringResource(R.string.paywall_price_per_month, formattedPrice)
    BillingPeriod.YEAR -> stringResource(R.string.paywall_price_per_year, formattedPrice)
    BillingPeriod.OTHER -> formattedPrice
}
