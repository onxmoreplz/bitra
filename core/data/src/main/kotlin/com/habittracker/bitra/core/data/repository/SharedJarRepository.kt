package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.InvitePreview
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * 함께 채우는 병 만들기·초대·참여 (2026-12-07).
 *
 * 구슬 담기·병 정보 고치기는 개인 병과 같은 저장소(오프라인 우선, 나중에 동기화)로 하지만,
 * 여기의 일은 서버에서 바로 확인해야 하므로 온라인일 때만 된다: 병 id·멤버 자리·초대 코드는 서버가 정본이다.
 * 실패하면 화면이 이유를 보여줄 수 있게 결과 타입으로 돌려준다 (예외를 던지지 않는다).
 */
interface SharedJarRepository {
    /** 병의 멤버 (떠난 사람 포함), 참여한 순서. 이 기기 DB 에서 읽는다. */
    fun observeMembers(jarId: String): Flow<List<JarMember>>

    /** 새 병을 함께 채우는 병으로 만든다. 로그인해야 한다. 내 구슬 색은 [color]. */
    suspend fun createJar(draft: HabitDraft, color: BeadColor): CreateSharedJarResult

    /** 초대 코드를 새로 만든다 (48시간, 한 번). 병에 빈자리가 있어야 한다. */
    suspend fun createInvite(jarId: String): CreateInviteResult

    /** 코드로 초대 내용을 확인한다. 참여 화면을 열기 전에 부른다. */
    suspend fun lookUpInvite(code: String): InviteLookup

    /** 확인한 초대로 병에 참여한다. 성공하면 병과 멤버가 이 기기에 저장되고, 구슬은 이어지는 동기화가 받는다. */
    suspend fun join(preview: InvitePreview): JoinResult

    /**
     * 병을 떠난다 (2026-12-07 결정). 내 구슬은 병에 남아 상대가 계속 채우고, 나에게는 내 구슬만 담긴 개인 병이 새로 생긴다.
     * 마지막 사람이면 서버의 병과 구슬을 지운다. 서버에서 떠나기를 마친 뒤에만 이 기기를 바꾼다.
     */
    suspend fun leave(jarId: String): LeaveResult
}

sealed interface CreateSharedJarResult {
    data class Created(val habit: Habit) : CreateSharedJarResult

    data object NeedsSignIn : CreateSharedJarResult

    /** 무료 회원이 직접 만들 수 있는 수를 다 썼다 (2026-12-09). */
    data object NeedsUpgrade : CreateSharedJarResult

    /** 오프라인 등. 아무것도 만들지 않았다. */
    data object Failed : CreateSharedJarResult
}

sealed interface CreateInviteResult {
    data class Created(val code: String, val expiresAt: Instant) : CreateInviteResult

    /** 이미 두 사람이 채우고 있다. */
    data object JarFull : CreateInviteResult

    data object Failed : CreateInviteResult
}

sealed interface InviteLookup {
    data class Found(val preview: InvitePreview) : InviteLookup

    data object NotFound : InviteLookup

    data object Expired : InviteLookup

    /** 다른 사람이 이미 썼다. */
    data object Used : InviteLookup

    /** 내가 만든 초대이거나, 이미 내가 채우고 있는 병이다. */
    data class AlreadyMine(val jarId: String) : InviteLookup

    data object NeedsSignIn : InviteLookup

    /** 무료 회원이 참여할 수 있는 다른 사람의 병 수를 다 썼다 (2026-12-09). */
    data object NeedsUpgrade : InviteLookup

    /** 서버에 닿지 못했다 (오프라인). */
    data object Failed : InviteLookup
}

sealed interface JoinResult {
    data class Joined(val jarId: String) : JoinResult

    /** 그 사이 다른 사람이 들어와 자리가 없거나, 초대가 막 쓰였거나 만료됐다. 서버 규칙이 거절한 경우다. */
    data object Refused : JoinResult

    /** 무료 회원이 참여할 수 있는 병 수를 다 썼다. 서버에 쓰기 전에 이 기기에서 막는다. */
    data object NeedsUpgrade : JoinResult

    data object Failed : JoinResult
}

sealed interface LeaveResult {
    /** [personalHabitId]: 새로 생긴 개인 병. 내가 담은 구슬이 없었으면 만들지 않아 null. */
    data class Left(val personalHabitId: String?) : LeaveResult

    /** 서버에 닿지 못했거나, 떠나기 전에 내 구슬을 다 올리지 못했다. 아무것도 바꾸지 않았다. */
    data object Failed : LeaveResult
}
