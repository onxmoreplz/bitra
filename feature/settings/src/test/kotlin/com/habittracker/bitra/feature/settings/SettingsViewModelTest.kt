package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import java.time.Instant
import java.time.LocalTime
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.data.repository.SignOutResult
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestAnalyticsTracker
import com.habittracker.bitra.core.testing.repository.TestSubscriptionStore
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = TestSettingsRepository()
    private val account = TestAccountRepository(Account.SignedIn("uid", "Ada", "ada@example.com"))
    private lateinit var viewModel: SettingsViewModel

    private val subscriptions = TestSubscriptionStore()
    private val analytics = TestAnalyticsTracker()

    @Before
    fun setUp() {
        viewModel = SettingsViewModel(settings, account, subscriptions, analytics)
    }

    @Test
    fun turnSoundsOffIsShownAndSaved() {
        viewModel.onIntent(SettingsIntent.TurnSounds(false))
        assertFalse(viewModel.state.value.soundsEnabled)
        assertFalse(settings.feedback.value.soundsEnabled)
        assertTrue(viewModel.state.value.hapticsEnabled)
    }

    @Test
    fun turnHapticsOffIsShownAndSaved() {
        viewModel.onIntent(SettingsIntent.TurnHaptics(false))
        assertFalse(viewModel.state.value.hapticsEnabled)
        assertFalse(settings.feedback.value.hapticsEnabled)
    }

    @Test
    fun theLightOfTheDayStartsOnAndTurningItOffIsShownAndSaved() {
        assertTrue(viewModel.state.value.daylightEnabled)
        viewModel.onIntent(SettingsIntent.TurnDaylight(false))
        assertFalse(viewModel.state.value.daylightEnabled)
        assertFalse(settings.daylight.value)
    }

    @Test
    fun analyticsStartsOnAndTurningItOffIsShownAndApplied() {
        assertTrue(viewModel.state.value.analyticsEnabled)
        viewModel.onIntent(SettingsIntent.TurnAnalytics(false))
        assertFalse(viewModel.state.value.analyticsEnabled)
        assertFalse(analytics.enabled.value)
    }

    @Test
    fun turningAnalyticsBackOnIsApplied() {
        viewModel.onIntent(SettingsIntent.TurnAnalytics(false))
        viewModel.onIntent(SettingsIntent.TurnAnalytics(true))
        assertTrue(viewModel.state.value.analyticsEnabled)
        assertTrue(analytics.enabled.value)
    }

    @Test
    fun theDiaryLockChangesOnlyAfterTheOwnerIsConfirmed() = runTest {
        viewModel.onIntent(SettingsIntent.ToggleDiaryLock)
        assertEquals(SettingsSideEffect.ConfirmOwner, viewModel.sideEffect.first())
        assertFalse(viewModel.state.value.diaryLockEnabled)
        viewModel.onIntent(SettingsIntent.TurnDiaryLock(true))
        assertTrue(viewModel.state.value.diaryLockEnabled)
        assertTrue(settings.diaryLock.value)
    }

    @Test
    fun theDiaryReminderKeepsItsTimeWhenTurnedOffAndOn() {
        viewModel.onIntent(SettingsIntent.TurnDiaryReminder(true))
        viewModel.onIntent(SettingsIntent.ChangeDiaryReminderTime(LocalTime.of(23, 10)))
        assertEquals(LocalTime.of(23, 10), settings.diaryReminder.value.time)
        assertTrue(settings.diaryReminder.value.enabled)
        viewModel.onIntent(SettingsIntent.TurnDiaryReminder(false))
        assertFalse(settings.diaryReminder.value.enabled)
        assertEquals(LocalTime.of(23, 10), viewModel.state.value.diaryReminder.time)
    }

    @Test
    fun showsTheSignedInAccount() {
        assertEquals("ada@example.com", (viewModel.state.value.account as Account.SignedIn).email)
    }

    @Test
    fun signOutAsksFirstAndThenSignsOut() {
        viewModel.onIntent(SettingsIntent.SignOut)
        assertTrue(viewModel.state.value.confirmingSignOut)
        assertEquals(0, account.signOutCount)
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        assertFalse(viewModel.state.value.confirmingSignOut)
        assertEquals(1, account.signOutCount)
        assertEquals(Account.Guest, viewModel.state.value.account)
    }

    @Test
    fun signOutThatCannotBackUpKeepsTheAccountAndOffersAWayOut() {
        account.nextSignOut = SignOutResult.NOT_BACKED_UP
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        assertTrue(viewModel.state.value.signOutBlocked)
        assertFalse(viewModel.state.value.signingOut)
        assertTrue(viewModel.state.value.account is Account.SignedIn)
    }

    @Test
    fun forceSignOutSignsOutEvenWhenRecordsCannotBeBackedUp() {
        account.nextSignOut = SignOutResult.NOT_BACKED_UP
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        viewModel.onIntent(SettingsIntent.ForceSignOut)
        assertTrue(account.lastSignOutForced)
        assertFalse(viewModel.state.value.signOutBlocked)
        assertEquals(Account.Guest, viewModel.state.value.account)
    }

    @Test
    fun dismissingTheBlockedNoticeKeepsTheAccount() {
        account.nextSignOut = SignOutResult.NOT_BACKED_UP
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        viewModel.onIntent(SettingsIntent.DismissSignOutBlocked)
        assertFalse(viewModel.state.value.signOutBlocked)
        assertTrue(viewModel.state.value.account is Account.SignedIn)
    }

    @Test
    fun cancelSignOutKeepsTheAccount() {
        viewModel.onIntent(SettingsIntent.SignOut)
        viewModel.onIntent(SettingsIntent.CancelSignOut)
        assertFalse(viewModel.state.value.confirmingSignOut)
        assertEquals(0, account.signOutCount)
    }

    @Test
    fun signInOpensTheSheet() = runTest {
        viewModel.onIntent(SettingsIntent.SignIn)
        assertEquals(SettingsSideEffect.OpenSignIn, viewModel.sideEffect.first())
    }

    @Test
    fun deleteAccountOpensTheDeleteScreen() = runTest {
        viewModel.onIntent(SettingsIntent.DeleteAccount)
        assertEquals(SettingsSideEffect.OpenDeleteAccount, viewModel.sideEffect.first())
    }

    @Test
    fun aboutRowsOpenTheirLinks() = runTest {
        viewModel.onIntent(SettingsIntent.OpenPrivacyPolicy)
        assertEquals(SettingsSideEffect.OpenLink(AppLinks.PRIVACY_POLICY), viewModel.sideEffect.first())
        viewModel.onIntent(SettingsIntent.OpenTerms)
        assertEquals(SettingsSideEffect.OpenLink(AppLinks.TERMS), viewModel.sideEffect.first())
        viewModel.onIntent(SettingsIntent.OpenLicenses)
        assertEquals(SettingsSideEffect.OpenLicenses, viewModel.sideEffect.first())
        viewModel.onIntent(SettingsIntent.ContactUs)
        assertEquals(SettingsSideEffect.WriteEmail(AppLinks.CONTACT_EMAIL), viewModel.sideEffect.first())
    }

    @Test
    fun signingOutShowsProgressUntilItFinishes() = runTest {
        val gate = CompletableDeferred<Unit>()
        account.signOutGate = gate
        viewModel.onIntent(SettingsIntent.SignOut)
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        assertTrue(viewModel.state.value.signingOut)
        assertFalse(viewModel.state.value.confirmingSignOut)

        gate.complete(Unit)
        assertFalse(viewModel.state.value.signingOut)
    }

    @Test
    fun signOutIsNotStartedTwiceWhileItRuns() = runTest {
        account.signOutGate = CompletableDeferred()
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        assertEquals(1, account.signOutCount)
    }

    @Test
    fun rowsAreLockedWhileSigningOut() = runTest {
        val effects = mutableListOf<SettingsSideEffect>()
        backgroundScope.launch { viewModel.sideEffect.collect { effects += it } }
        account.signOutGate = CompletableDeferred()
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)

        viewModel.onIntent(SettingsIntent.SignOut)
        assertFalse(viewModel.state.value.confirmingSignOut)

        viewModel.onIntent(SettingsIntent.DeleteAccount)
        assertEquals(emptyList<SettingsSideEffect>(), effects)
    }

    @Test
    fun aBlockedSignOutReopensTheRow() {
        account.nextSignOut = SignOutResult.NOT_BACKED_UP
        viewModel.onIntent(SettingsIntent.ConfirmSignOut)
        assertFalse(viewModel.state.value.signingOut)
    }

    @Test
    fun showsTheServerVerifiedSubscription() {
        val active = SubscriptionStatus.Active(Instant.parse("2027-01-10T00:00:00Z"), autoRenewing = true)
        subscriptions.status.value = active
        assertEquals(active, viewModel.state.value.subscription)
    }

    @Test
    fun subscriptionRowOpensThePaywallWhenNotSubscribed() = runTest {
        viewModel.onIntent(SettingsIntent.OpenSubscription)
        assertEquals(SettingsSideEffect.OpenPaywall, viewModel.sideEffect.first())
    }

    @Test
    fun subscriptionRowOpensPlayManagementWhenSubscribed() = runTest {
        subscriptions.status.value = SubscriptionStatus.Active(Instant.MAX, autoRenewing = true)
        viewModel.onIntent(SettingsIntent.OpenSubscription)
        assertEquals(SettingsSideEffect.OpenLink(AppLinks.MANAGE_SUBSCRIPTIONS), viewModel.sideEffect.first())
    }

    @Test
    fun subscriptionRowAsksAGuestToSignIn() = runTest {
        account.account.value = Account.Guest
        viewModel.onIntent(SettingsIntent.OpenSubscription)
        assertEquals(SettingsSideEffect.OpenSignIn, viewModel.sideEffect.first())
    }
}
