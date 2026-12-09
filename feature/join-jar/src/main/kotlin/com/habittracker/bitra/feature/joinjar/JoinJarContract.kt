package com.habittracker.bitra.feature.joinjar

import com.habittracker.bitra.core.model.InviteCode
import com.habittracker.bitra.core.model.InvitePreview

/**
 * 함께 채우는 병에 참여하는 화면 (시안 27·28·29). 링크로 열리면 코드가 이미 있어 바로 확인하고,
 * 목록의 "Join with a code" 로 열리면 코드부터 받는다.
 */
data class JoinJarState(
    val code: String = "",
    val step: JoinStep = JoinStep.EnterCode,
) {
    val canSubmitCode: Boolean get() = step == JoinStep.EnterCode && InviteCode.isValid(code)
}

sealed interface JoinStep {
    data object EnterCode : JoinStep

    /** 서버에 코드를 묻는 중. */
    data object Checking : JoinStep

    /** 참여하려면 로그인해야 한다. 로그인하고 돌아오면 다시 확인한다. */
    data object NeedsSignIn : JoinStep

    data class Ready(val preview: InvitePreview) : JoinStep

    data class Joining(val preview: InvitePreview) : JoinStep

    /** 초대가 안 될 때 (시안 28). 무엇이 일어났고 다음에 무엇을 할지 한 카드로 알린다. */
    data class Problem(val kind: JoinProblem, val jarId: String? = null) : JoinStep
}

enum class JoinProblem {
    NOT_FOUND,
    EXPIRED,
    USED,

    /** 이미 두 사람이 채우고 있다 (참여하는 순간 서버 규칙이 거절). */
    FULL,

    /** 무료 회원이 참여할 수 있는 병 수(1개)를 다 썼다 (2026-12-09). */
    LIMIT,

    /** 내가 만든 초대이거나 이미 채우고 있는 병. */
    ALREADY_MINE,

    /** 서버에 닿지 못했다. 다시 해 볼 수 있다. */
    OFFLINE,
}

sealed interface JoinJarIntent {
    data class TypeCode(val text: String) : JoinJarIntent

    data object SubmitCode : JoinJarIntent

    data object SignIn : JoinJarIntent

    data object Join : JoinJarIntent

    data object NotNow : JoinJarIntent

    /** 문제 카드의 버튼. 문제마다 하는 일이 다르다 (다른 코드 넣기, 다시 해 보기, 병 열기, 닫기). */
    data object ResolveProblem : JoinJarIntent
}

sealed interface JoinJarSideEffect {
    data class OpenJar(val jarId: String) : JoinJarSideEffect

    data object RequireSignIn : JoinJarSideEffect

    data object Close : JoinJarSideEffect
}
