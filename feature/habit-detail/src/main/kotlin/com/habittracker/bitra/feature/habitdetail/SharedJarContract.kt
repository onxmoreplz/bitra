package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.SharedJar

/**
 * 함께 채우는 병일 때만 있는 상세 화면 상태 (2026-12-07). 개인 병이면 [HabitDetailState.shared] 가 null 이다.
 * [myUid] 는 로그인한 계정 — 내 구슬과 상대 구슬을 가른다.
 */
data class SharedJarInfo(
    val members: List<JarMember> = emptyList(),
    val myUid: String? = null,
) {
    /** 함께 채우는 상대: 지금 함께하는 사람을 먼저, 없으면 떠난 사람. 아직 아무도 참여하지 않았으면 null. */
    val partner: JarMember?
        get() = members.filter { it.uid != myUid }
            .let { others -> others.firstOrNull { it.isActive } ?: others.lastOrNull() }

    /** 빈자리가 있어 초대할 수 있다. */
    val hasOpenSeat: Boolean get() = SharedJar.colorForNewMember(members) != null

    fun isMine(drop: BeadDrop): Boolean = drop.ownerUid == myUid

    fun member(uid: String?): JarMember? = members.firstOrNull { it.uid == uid }

    /** 구슬의 주인. 계정을 지운 사람의 구슬도 그 사람 자리로 찾는다 ("Deleted account"). */
    fun owner(drop: BeadDrop): JarMember? = SharedJar.ownerOf(drop, members)
}

/** 상대 구슬이 막 도착했다: 위쪽에 "Mina added 2 beads" 를 잠깐 띄운다. */
data class PartnerArrival(val member: JarMember, val count: Int)

/** 초대 시트 (시안 26). 열면 서버에서 코드를 새로 받는다. */
sealed interface InviteSheet {
    data object Loading : InviteSheet

    data class Ready(val code: String, val link: String) : InviteSheet

    /** 그 사이 다른 사람이 들어와 자리가 없다. */
    data object JarFull : InviteSheet

    /** 오프라인 등. 다시 해 볼 수 있다. */
    data object Failed : InviteSheet
}

/** "Leave this jar" 확인 창 (시안 31). */
sealed interface LeaveDialog {
    data object Asking : LeaveDialog

    /** 남은 구슬을 올리고 서버에서 떠나는 중. 이때는 닫을 수 없다. */
    data object Leaving : LeaveDialog

    /** 오프라인 등으로 떠나지 못했다. 아무것도 바뀌지 않았다. */
    data object Failed : LeaveDialog
}

/** 함께 채우는 병의 화면 Intent. Reducer 에서 따로 처리한다. */
sealed interface HabitDetailSharedIntent : HabitDetailIntent {
    /** ⋯ 메뉴나 "Invite" 를 눌렀다 (또는 병을 막 만들었다). */
    data object OpenInvite : HabitDetailSharedIntent

    data object CloseInvite : HabitDetailSharedIntent

    /** 초대 시트에서 "Share invite link" 를 눌렀다. 공유 창은 화면이 연다. */
    data object ShareInvite : HabitDetailSharedIntent

    data object DismissArrival : HabitDetailSharedIntent

    /** ⋯ 메뉴의 "Leave this jar". */
    data object AskLeave : HabitDetailSharedIntent

    data object ConfirmLeave : HabitDetailSharedIntent

    data object CancelLeave : HabitDetailSharedIntent
}
