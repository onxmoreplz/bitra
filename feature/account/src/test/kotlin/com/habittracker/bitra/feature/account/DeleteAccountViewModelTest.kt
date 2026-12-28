package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.DeleteAccountResult
import com.habittracker.bitra.core.data.repository.GoogleCredential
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

class DeleteAccountViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val account = TestAccountRepository(Account.SignedIn("uid", "Ada", "ada@example.com"))
    private val network = TestNetworkStatus()
    private lateinit var viewModel: DeleteAccountViewModel

    private val credential = GoogleCredential("token", "Ada", "ada@example.com")

    @Before
    fun setUp() {
        viewModel = DeleteAccountViewModel(account, TestGoogleCredentialRequester(), network)
    }

    /** 버튼을 누르고 본인 확인 창에서 계정을 고르기까지. */
    private fun confirmWithGoogle() {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        viewModel.onIntent(DeleteAccountIntent.PickGoogleAccount(credential))
    }

    @Test
    fun showsTheEmailBeingDeleted() {
        assertEquals("ada@example.com", viewModel.state.value.email)
    }

    @Test
    fun confirmAsksForTheGoogleAccountFirst() = runTest {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertEquals(DeleteAccountSideEffect.OpenGoogleAccountPicker, viewModel.sideEffect.first())
        assertTrue(viewModel.state.value.isDeleting)
        assertEquals(null, account.deleteCredential)
    }

    @Test
    fun closingTheAccountPickerKeepsTheAccount() {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        viewModel.onIntent(DeleteAccountIntent.CloseGoogleAccountPicker)
        assertFalse(viewModel.state.value.isDeleting)
        assertEquals(null, viewModel.state.value.error)
        assertTrue(account.account.value is Account.SignedIn)
    }

    @Test
    fun pickerThatFailsToOpenShowsAnError() {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        viewModel.onIntent(DeleteAccountIntent.FailGoogleAccountPicker)
        assertEquals(DeleteAccountError.FAILED, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isDeleting)
    }

    @Test
    fun confirmDeletesAndShowsTheDoneScreen() {
        confirmWithGoogle()
        assertEquals(credential, account.deleteCredential)
        assertTrue(viewModel.state.value.deleted)
        assertFalse(viewModel.state.value.isDeleting)
        assertEquals(Account.Guest, account.account.value)
        // 지운 뒤에도 화면의 이메일 문구는 처음 값 그대로
        assertEquals("ada@example.com", viewModel.state.value.email)
    }

    @Test
    fun choosingAnotherGoogleAccountIsShown() {
        account.nextDelete = DeleteAccountResult.WRONG_ACCOUNT
        confirmWithGoogle()
        assertEquals(DeleteAccountError.WRONG_ACCOUNT, viewModel.state.value.error)
        assertFalse(viewModel.state.value.deleted)
    }

    @Test
    fun failureCanBeRetried() {
        account.nextDelete = DeleteAccountResult.FAILED
        confirmWithGoogle()
        assertEquals(DeleteAccountError.FAILED, viewModel.state.value.error)
        account.nextDelete = DeleteAccountResult.DELETED
        confirmWithGoogle()
        assertTrue(viewModel.state.value.deleted)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun deletingWaitsForAConnection() {
        network.offline.value = true
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertFalse(viewModel.state.value.isDeleting)
        assertEquals(R.string.account_delete_offline, viewModel.state.value.problem())

        network.offline.value = false
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertTrue(viewModel.state.value.isDeleting)
        assertEquals(null, viewModel.state.value.problem())
    }

    @Test
    fun cancelCloses() = runTest {
        viewModel.onIntent(DeleteAccountIntent.Cancel)
        assertEquals(DeleteAccountSideEffect.Close, viewModel.sideEffect.first())
    }

    @Test
    fun startNewJarOpensCreate() = runTest {
        confirmWithGoogle()
        viewModel.onIntent(DeleteAccountIntent.StartNewJar)
        // 앞의 본인 확인 창 요청 다음에 온다
        assertEquals(DeleteAccountSideEffect.OpenGoogleAccountPicker, viewModel.sideEffect.first())
        assertEquals(DeleteAccountSideEffect.OpenNewJar, viewModel.sideEffect.first())
    }

    @Test
    fun webDeletionLinkOpensThePage() = runTest {
        viewModel.onIntent(DeleteAccountIntent.OpenWebDeletion)
        assertEquals(DeleteAccountSideEffect.OpenLink(AppLinks.ACCOUNT_DELETION), viewModel.sideEffect.first())
    }
}
