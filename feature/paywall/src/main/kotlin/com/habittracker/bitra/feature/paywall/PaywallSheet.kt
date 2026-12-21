package com.habittracker.bitra.feature.paywall

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.SubscriptionOffer
import com.habittracker.bitra.core.designsystem.component.BitraDialogSystemBars
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import kotlinx.coroutines.delay

@Composable
internal fun PaywallRoute(
    onClose: () -> Unit,
    onRequireSignIn: () -> Unit,
    viewModel: PaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    // 시트는 밑에서 올라오고, 닫을 때도 내려간 뒤에 화면을 걷는다
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is PaywallSideEffect.LaunchPurchase ->
                    context.findActivity()?.let { viewModel.launchPurchase(it, effect.offerId, effect.accountId) }
                PaywallSideEffect.RequireSignIn -> currentOnRequireSignIn()
                PaywallSideEffect.Close -> {
                    visible = false
                    delay(BitraMotion.SHEET_MILLIS.toLong())
                    currentOnClose()
                }
                is PaywallSideEffect.OpenLink -> runCatching { uriHandler.openUri(effect.url) }
            }
        }
    }
    PaywallSheet(state = state, onIntent = viewModel::onIntent, visible = visible)
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** 결제 시트: 무엇이 풀리는지 두 줄, 요금제 고르기, 구독 버튼. 바깥을 누르면 닫힌다. */
@Composable
internal fun PaywallSheet(
    state: PaywallState,
    onIntent: (PaywallIntent) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    BitraDialogSystemBars()
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onIntent(PaywallIntent.Dismiss) },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background),
        )
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = BitraMotion.sheet()) { it },
            exit = slideOutVertically(animationSpec = BitraMotion.sheet()) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding(),
        ) {
            SheetContent(state = state, onIntent = onIntent)
        }
    }
}

@Composable
internal fun SheetContent(
    state: PaywallState,
    onIntent: (PaywallIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            // 태블릿·폴드 펼침에서는 시트도 폰 폭으로 가운데에 둔다 (2026-12-21)
            .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            // 시트 안을 눌러도 닫히지 않게 바깥 클릭을 막는다
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 32.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .background(Handle, RoundedCornerShape(2.dp)),
        )
        if (state.isSubscribed) SubscribedBody(onIntent) else OfferBody(state, onIntent)
    }
}

private val PreviewOffers = listOf(
    SubscriptionOffer("monthly", "$2.99", BillingPeriod.MONTH),
    SubscriptionOffer("yearly", "$19.99", BillingPeriod.YEAR),
)

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun PaywallSheetPreview() {
    HabitTrackerTheme {
        PaywallSheet(
            state = PaywallState(phase = PaywallPhase.READY, offers = PreviewOffers, selectedOfferId = "yearly"),
            onIntent = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun PaywallSubscribedPreview() {
    HabitTrackerTheme { PaywallSheet(state = PaywallState(isSubscribed = true), onIntent = {}) }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun PaywallUnavailablePreview() {
    HabitTrackerTheme { PaywallSheet(state = PaywallState(phase = PaywallPhase.UNAVAILABLE), onIntent = {}) }
}

