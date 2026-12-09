package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.CreateInviteResult
import com.habittracker.bitra.core.data.repository.CreateSharedJarResult
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.InviteLookup
import com.habittracker.bitra.core.data.repository.JoinResult
import com.habittracker.bitra.core.data.repository.LeaveResult
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.InvitePreview
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant

/** 서버 없이 결과를 정해 두는 함께 채우는 병 저장소. 만든 병은 [habits] 에도 넣어 목록·상세가 볼 수 있게 한다. */
class TestSharedJarRepository(
    private val habits: TestHabitRepository? = null,
) : SharedJarRepository {
    val members = MutableStateFlow<List<JarMember>>(emptyList())
    val createdDrafts = mutableListOf<Pair<HabitDraft, BeadColor>>()
    var createFails = false
    var inviteResult: CreateInviteResult = CreateInviteResult.Created("4KQ7PZ", Instant.parse("2026-12-09T00:00:00Z"))
    var lookup: InviteLookup = InviteLookup.NotFound
    var joinResult: JoinResult? = null
    val joined = mutableListOf<InvitePreview>()
    var leaveResult: LeaveResult = LeaveResult.Left("personal-1")
    val left = mutableListOf<String>()

    override fun observeMembers(jarId: String): Flow<List<JarMember>> =
        members.map { list -> list.filter { it.jarId == jarId } }

    override suspend fun createJar(draft: HabitDraft, color: BeadColor): CreateSharedJarResult {
        if (createFails) return CreateSharedJarResult.Failed
        createdDrafts += draft to color
        val id = "jar-${createdDrafts.size}"
        val habit = Habit(
            id = id,
            title = draft.title,
            subtitle = draft.subtitle,
            startDate = draft.startDate,
            beadStyle = draft.beadStyle,
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
            jarSize = draft.jarSize,
            dailyLimit = draft.dailyLimit,
            sharedJarId = id,
            sharedOwnerUid = "me",
        )
        habits?.habits?.let { it.value = it.value + habit }
        members.value = members.value + JarMember(id, "me", "Me", color, Instant.EPOCH)
        return CreateSharedJarResult.Created(habit)
    }

    override suspend fun createInvite(jarId: String): CreateInviteResult = inviteResult

    override suspend fun lookUpInvite(code: String): InviteLookup = lookup

    override suspend fun join(preview: InvitePreview): JoinResult {
        joined += preview
        return joinResult ?: JoinResult.Joined(preview.jarId)
    }

    override suspend fun leave(jarId: String): LeaveResult {
        left += jarId
        if (leaveResult is LeaveResult.Left) {
            habits?.habits?.let { flow -> flow.value = flow.value.filterNot { it.id == jarId } }
        }
        return leaveResult
    }
}
