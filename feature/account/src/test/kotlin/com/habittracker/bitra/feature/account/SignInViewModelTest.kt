package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.repository.GoogleCredential
import com.habittracker.bitra.core.data.repository.SignInResult
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestGoogleCredentialRequester
import com.habittracker.bitra.core.testing.repository.TestNetworkStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SignInViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val account = TestAccountRepository()
    private val credential = GoogleCredential("token", "Ada", "ada@example.com")
    private val notices = AppNotices()
    private val network = TestNetworkStatus()
    private lateinit var viewModel: SignInViewModel

    @Before
    fun setUp() {
        viewModel = SignInViewModel(account, TestGoogleCredentialRequester(), notices, network)
    }

    @Test
    fun continueWithGoogleOpensThePickerOnce() = runTest {
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        assertTrue(viewModel.state.value.isSigningIn)
        assertEquals(SignInSideEffect.OpenGoogleAccountPicker, viewModel.sideEffect.first())
    }

    @Test
    fun pickingAnAccountSignsInAndCloses() = runTest {
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        viewModel.onIntent(SignInIntent.PickGoogleAccount(credential))
        assertEquals(Account.SignedIn("uid", "Ada", "ada@example.com"), account.account.value)
        assertFalse(viewModel.state.value.isSigningIn)
        viewModel.sideEffect.first() // 창 열기
        assertEquals(SignInSideEffect.Close, viewModel.sideEffect.first())
        assertEquals(AppNotice.SignedIn("Ada"), notices.posted.first())
    }

    @Test
    fun serverFailureShowsTheErrorAndStaysOpen() {
        account.nextSignIn = SignInResult.FAILED
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        viewModel.onIntent(SignInIntent.PickGoogleAccount(credential))
        assertTrue(viewModel.state.value.failed)
        assertFalse(viewModel.state.value.isSigningIn)
        assertEquals(Account.Guest, account.account.value)
    }

    @Test
    fun closingThePickerLetsTheUserTryAgain() {
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        viewModel.onIntent(SignInIntent.CloseGoogleAccountPicker)
        assertFalse(viewModel.state.value.isSigningIn)
        assertFalse(viewModel.state.value.failed)
    }

    @Test
    fun pickerFailureShowsTheError() {
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        viewModel.onIntent(SignInIntent.FailGoogleAccountPicker)
        assertTrue(viewModel.state.value.failed)
    }

    @Test
    fun offlineSaysWhyAndSigningInWorksOnceConnected() {
        viewModel.onIntent(SignInIntent.FailGoogleAccountPicker)
        network.offline.value = true
        assertTrue(viewModel.state.value.offline)
        assertFalse(viewModel.state.value.failed)
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        assertFalse(viewModel.state.value.isSigningIn)

        network.offline.value = false
        viewModel.onIntent(SignInIntent.ContinueWithGoogle)
        assertTrue(viewModel.state.value.isSigningIn)
    }

    @Test
    fun dismissCloses() = runTest {
        viewModel.onIntent(SignInIntent.Dismiss)
        assertEquals(SignInSideEffect.Close, viewModel.sideEffect.first())
    }

    @Test
    fun legalLinksOpenTheirPages() = runTest {
        viewModel.onIntent(SignInIntent.OpenTerms)
        assertEquals(SignInSideEffect.OpenLink(AppLinks.TERMS), viewModel.sideEffect.first())
        viewModel.onIntent(SignInIntent.OpenPrivacyPolicy)
        assertEquals(SignInSideEffect.OpenLink(AppLinks.PRIVACY_POLICY), viewModel.sideEffect.first())
    }
}
