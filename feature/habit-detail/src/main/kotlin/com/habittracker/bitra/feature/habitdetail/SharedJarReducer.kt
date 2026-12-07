package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.model.BeadDrop

/** 함께 채우는 병의 상태 전이: 멤버·초대 시트·상대 구슬 도착 안내. 서버 일은 ViewModel 이 맡는다. */
internal object SharedJarReducer {

    fun reduce(state: HabitDetailState, intent: HabitDetailSharedIntent): HabitDetailState = when (intent) {
        // 병을 막 만들고 열 때는 멤버를 아직 못 읽었을 수 있어 shared 를 따지지 않는다 (메뉴는 함께 채우는 병에만 보인다)
        HabitDetailSharedIntent.OpenInvite ->
            if (state.invite is InviteSheet.Loading) state else state.copy(invite = InviteSheet.Loading)
        HabitDetailSharedIntent.CloseInvite -> state.copy(invite = null)
        HabitDetailSharedIntent.ShareInvite -> state
        HabitDetailSharedIntent.DismissArrival -> state.copy(arrival = null)
        HabitDetailSharedIntent.AskLeave -> state.copy(leave = LeaveDialog.Asking)
        HabitDetailSharedIntent.ConfirmLeave -> when (state.leave) {
            null, LeaveDialog.Leaving -> state
            else -> state.copy(leave = LeaveDialog.Leaving)
        }
        // 떠나는 중에는 닫지 않는다: 서버에서는 이미 떠났을 수 있다
        HabitDetailSharedIntent.CancelLeave ->
            if (state.leave == LeaveDialog.Leaving) state else state.copy(leave = null)
    }

    /** 떠나지 못했다: 창에 다시 해 보라고 알린다. */
    fun withLeaveFailed(state: HabitDetailState): HabitDetailState =
        if (state.leave == LeaveDialog.Leaving) state.copy(leave = LeaveDialog.Failed) else state

    /** 멤버나 로그인 계정이 바뀌었다. 하루 한도는 사람마다 세므로 오늘 담은 수도 다시 센다. */
    fun withShared(state: HabitDetailState, shared: SharedJarInfo?): HabitDetailState {
        val today = state.today ?: return state.copy(shared = shared)
        return state.copy(
            shared = shared,
            todayBeads = BeadDropRule.countOn(state.drops, today, state.zone, ownerUid = shared?.myUid),
        )
    }

    fun withInviteCode(state: HabitDetailState, code: String): HabitDetailState =
        if (state.invite == null) state else state.copy(invite = InviteSheet.Ready(code, AppLinks.invite(code)))

    fun withInviteProblem(state: HabitDetailState, problem: InviteSheet): HabitDetailState =
        if (state.invite == null) state else state.copy(invite = problem)

    /**
     * 화면을 보는 동안 새로 들어온 상대 구슬. 처음 불러올 때는 알리지 않는다 (이미 병에 있던 구슬이다).
     * 한 번에 여러 알이 오면 마지막 사람 기준으로 센다 (두 사람이라 상대는 한 명이다).
     */
    fun arrivalAfter(state: HabitDetailState, active: List<BeadDrop>): PartnerArrival? {
        val shared = state.shared
        val known = state.drops.map { it.id }.toSet()
        val arrived = if (shared == null || state.isLoading) {
            emptyList()
        } else {
            active.filter { it.id !in known && it.ownerUid != null && !shared.isMine(it) }
        }
        val member = arrived.lastOrNull()?.let { shared?.member(it.ownerUid) }
        return when {
            state.isLoading -> null
            member == null -> state.arrival
            else -> {
                // 안내가 떠 있는 동안 더 오면 수를 더한다
                val earlier = state.arrival?.takeIf { it.member.uid == member.uid }?.count ?: 0
                PartnerArrival(member, earlier + arrived.count { it.ownerUid == member.uid })
            }
        }
    }
}
