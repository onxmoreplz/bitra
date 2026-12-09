package com.habittracker.bitra.feature.joinjar

import com.habittracker.bitra.core.data.repository.InviteLookup
import com.habittracker.bitra.core.data.repository.JoinResult
import com.habittracker.bitra.core.model.InviteCode

internal object JoinJarReducer {

    fun reduce(state: JoinJarState, intent: JoinJarIntent): JoinJarState = when (intent) {
        is JoinJarIntent.TypeCode ->
            if (state.step == JoinStep.EnterCode) state.copy(code = InviteCode.normalize(intent.text)) else state
        JoinJarIntent.SubmitCode -> if (state.canSubmitCode) state.copy(step = JoinStep.Checking) else state
        JoinJarIntent.Join -> (state.step as? JoinStep.Ready)?.let { state.copy(step = JoinStep.Joining(it.preview)) }
            ?: state
        JoinJarIntent.ResolveProblem -> resolve(state)
        JoinJarIntent.SignIn,
        JoinJarIntent.NotNow,
        -> state
    }

    /** 링크로 열렸을 때: 코드를 넣고 바로 확인한다. 코드 모양이 아니면 입력 화면에 그대로 둔다. */
    fun openedWith(state: JoinJarState, code: String?): JoinJarState {
        val normalized = code?.let(InviteCode::normalize).orEmpty()
        val step = if (InviteCode.isValid(normalized)) JoinStep.Checking else JoinStep.EnterCode
        return state.copy(code = normalized, step = step)
    }

    /** 로그인하고 돌아왔다: 기다리던 확인을 이어 간다. */
    fun signedIn(state: JoinJarState): JoinJarState =
        if (state.step == JoinStep.NeedsSignIn) state.copy(step = JoinStep.Checking) else state

    fun withLookup(state: JoinJarState, lookup: InviteLookup): JoinJarState = state.copy(
        step = when (lookup) {
            is InviteLookup.Found -> JoinStep.Ready(lookup.preview)
            InviteLookup.NotFound -> JoinStep.Problem(JoinProblem.NOT_FOUND)
            InviteLookup.Expired -> JoinStep.Problem(JoinProblem.EXPIRED)
            InviteLookup.Used -> JoinStep.Problem(JoinProblem.USED)
            is InviteLookup.AlreadyMine -> JoinStep.Problem(JoinProblem.ALREADY_MINE, lookup.jarId)
            InviteLookup.NeedsSignIn -> JoinStep.NeedsSignIn
            InviteLookup.NeedsUpgrade -> JoinStep.Problem(JoinProblem.LIMIT)
            InviteLookup.Failed -> JoinStep.Problem(JoinProblem.OFFLINE)
        },
    )

    fun withJoinResult(state: JoinJarState, result: JoinResult): JoinJarState = when (result) {
        // 화면은 곧 병으로 넘어간다. 그 사이 다시 누르지 않게 참여 중으로 둔다
        is JoinResult.Joined -> state
        JoinResult.Refused -> state.copy(step = JoinStep.Problem(JoinProblem.FULL))
        JoinResult.NeedsUpgrade -> state.copy(step = JoinStep.Problem(JoinProblem.LIMIT))
        JoinResult.Failed -> state.copy(step = JoinStep.Problem(JoinProblem.OFFLINE))
    }

    private fun resolve(state: JoinJarState): JoinJarState {
        val problem = state.step as? JoinStep.Problem ?: return state
        return when (problem.kind) {
            JoinProblem.NOT_FOUND, JoinProblem.EXPIRED, JoinProblem.USED -> JoinJarState()
            JoinProblem.OFFLINE -> state.copy(step = JoinStep.Checking)
            // 병 열기·닫기는 화면 밖의 일이라 ViewModel 이 알린다
            JoinProblem.FULL, JoinProblem.LIMIT, JoinProblem.ALREADY_MINE -> state
        }
    }
}
