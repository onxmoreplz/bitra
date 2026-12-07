package com.habittracker.bitra.feature.joinjar

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.data.repository.InviteLookup
import com.habittracker.bitra.core.data.repository.JoinResult
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.InvitePreview
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestSharedJarRepository
import com.habittracker.bitra.feature.joinjar.navigation.INVITE_CODE_ARG
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class JoinJarViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sharedJars = TestSharedJarRepository()
    private val account = TestAccountRepository().apply { account.value = Account.SignedIn("me", "Doyoung") }
    private val preview = InvitePreview("4KQ7PZ", "jar-9", "Run", "Mina", BeadColor.WHITE, 41, Instant.EPOCH)

    private fun viewModel(code: String? = null) =
        JoinJarViewModel(SavedStateHandle(mapOf(INVITE_CODE_ARG to code)), sharedJars, account)

    @Test
    fun aLinkChecksTheCodeStraightAway() = runTest {
        sharedJars.lookup = InviteLookup.Found(preview)
        val viewModel = viewModel(code = "4kq7pz")
        assertEquals(JoinStep.Ready(preview), viewModel.state.value.step)
    }

    @Test
    fun joiningOpensTheJar() = runTest {
        sharedJars.lookup = InviteLookup.Found(preview)
        val viewModel = viewModel(code = "4KQ7PZ")
        viewModel.onIntent(JoinJarIntent.Join)
        assertEquals(JoinJarSideEffect.OpenJar("jar-9"), viewModel.sideEffect.first())
        assertEquals(listOf(preview), sharedJars.joined)
    }

    @Test
    fun aRefusedJoinMeansTheJarIsFull() = runTest {
        sharedJars.lookup = InviteLookup.Found(preview)
        sharedJars.joinResult = JoinResult.Refused
        val viewModel = viewModel(code = "4KQ7PZ")
        viewModel.onIntent(JoinJarIntent.Join)
        assertEquals(JoinStep.Problem(JoinProblem.FULL), viewModel.state.value.step)
    }

    @Test
    fun aTypedCodeIsCheckedOnlyWhenItIsComplete() = runTest {
        sharedJars.lookup = InviteLookup.Expired
        val viewModel = viewModel()
        viewModel.onIntent(JoinJarIntent.TypeCode("4kq"))
        viewModel.onIntent(JoinJarIntent.SubmitCode)
        assertEquals(JoinStep.EnterCode, viewModel.state.value.step)

        viewModel.onIntent(JoinJarIntent.TypeCode("4kq-7pz"))
        viewModel.onIntent(JoinJarIntent.SubmitCode)
        assertEquals(JoinStep.Problem(JoinProblem.EXPIRED), viewModel.state.value.step)

        viewModel.onIntent(JoinJarIntent.ResolveProblem)
        assertEquals("다른 코드를 넣도록 처음으로", JoinJarState(), viewModel.state.value)
    }

    @Test
    fun aGuestIsSentToSignInAndTheCheckResumesAfterwards() = runTest {
        account.account.value = Account.Guest
        sharedJars.lookup = InviteLookup.NeedsSignIn
        val viewModel = viewModel(code = "4KQ7PZ")
        assertEquals(JoinJarSideEffect.RequireSignIn, viewModel.sideEffect.first())
        assertEquals(JoinStep.NeedsSignIn, viewModel.state.value.step)

        sharedJars.lookup = InviteLookup.Found(preview)
        account.account.value = Account.SignedIn("me", "Doyoung")
        assertEquals(JoinStep.Ready(preview), viewModel.state.value.step)
    }

    @Test
    fun myOwnInviteOpensMyJarInstead() = runTest {
        sharedJars.lookup = InviteLookup.AlreadyMine("jar-9")
        val viewModel = viewModel(code = "4KQ7PZ")
        viewModel.onIntent(JoinJarIntent.ResolveProblem)
        assertEquals(JoinJarSideEffect.OpenJar("jar-9"), viewModel.sideEffect.first())
    }

    @Test
    fun offlineCanBeRetried() = runTest {
        sharedJars.lookup = InviteLookup.Failed
        val viewModel = viewModel(code = "4KQ7PZ")
        assertEquals(JoinStep.Problem(JoinProblem.OFFLINE), viewModel.state.value.step)
        sharedJars.lookup = InviteLookup.Found(preview)
        viewModel.onIntent(JoinJarIntent.ResolveProblem)
        assertTrue(viewModel.state.value.step is JoinStep.Ready)
    }
}
