package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.DeleteAccountResult
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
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
    private lateinit var viewModel: DeleteAccountViewModel

    @Before
    fun setUp() {
        viewModel = DeleteAccountViewModel(account)
    }

    @Test
    fun showsTheEmailBeingDeleted() {
        assertEquals("ada@example.com", viewModel.state.value.email)
    }

    @Test
    fun confirmDeletesAndShowsTheDoneScreen() {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertTrue(viewModel.state.value.deleted)
        assertFalse(viewModel.state.value.isDeleting)
        assertEquals(Account.Guest, account.account.value)
        // 지운 뒤에도 화면의 이메일 문구는 처음 값 그대로
        assertEquals("ada@example.com", viewModel.state.value.email)
    }

    @Test
    fun recentSignInRequirementIsShown() {
        account.nextDelete = DeleteAccountResult.NEEDS_RECENT_SIGN_IN
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertEquals(DeleteAccountError.NEEDS_RECENT_SIGN_IN, viewModel.state.value.error)
        assertFalse(viewModel.state.value.deleted)
    }

    @Test
    fun failureCanBeRetried() {
        account.nextDelete = DeleteAccountResult.FAILED
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertEquals(DeleteAccountError.FAILED, viewModel.state.value.error)
        account.nextDelete = DeleteAccountResult.DELETED
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        assertTrue(viewModel.state.value.deleted)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun cancelCloses() = runTest {
        viewModel.onIntent(DeleteAccountIntent.Cancel)
        assertEquals(DeleteAccountSideEffect.Close, viewModel.sideEffect.first())
    }

    @Test
    fun startNewJarOpensCreate() = runTest {
        viewModel.onIntent(DeleteAccountIntent.ConfirmDelete)
        viewModel.onIntent(DeleteAccountIntent.StartNewJar)
        assertEquals(DeleteAccountSideEffect.OpenNewJar, viewModel.sideEffect.first())
    }

    @Test
    fun webDeletionLinkOpensThePage() = runTest {
        viewModel.onIntent(DeleteAccountIntent.OpenWebDeletion)
        assertEquals(DeleteAccountSideEffect.OpenLink(AppLinks.ACCOUNT_DELETION), viewModel.sideEffect.first())
    }
}
