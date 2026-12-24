package com.habittracker.bitra.core.data.repository

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.habittracker.bitra.core.data.sync.FirestoreDocuments
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toDocument
import com.habittracker.bitra.core.data.sync.InviteDocuments
import com.habittracker.bitra.core.data.sync.InviteDocuments.toInvitePreview
import com.habittracker.bitra.core.data.sync.JarDocuments
import com.habittracker.bitra.core.data.sync.JarDocuments.toMemberMap
import com.habittracker.bitra.core.data.sync.JarDocuments.toRemoteJar
import com.habittracker.bitra.core.data.sync.attempt
import com.habittracker.bitra.core.data.sync.isRefusal
import com.habittracker.bitra.core.data.sync.writeNow
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.InviteCode
import com.habittracker.bitra.core.model.InvitePreview
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.SharedJar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Firestore 로 하는 함께 채우는 병 만들기·초대·참여. 서버 경로와 보안 규칙은 firebase/firestore.rules.
 *
 * - 만들기: `jars/{jarId}` 에 병 정보 + 멤버(나 혼자)를 쓰고, 성공하면 이 기기에 같은 id 의 습관으로 저장한다.
 * - 초대: `invites/{code}` 에 병 이름·초대한 사람·색·구슬 수를 적는다. 참여 전에는 병을 읽을 수 없어서다.
 * - 참여: 초대를 "썼음"으로 바꾸는 쓰기와 병에 나를 더하는 쓰기를 한 묶음(batch)으로 보낸다. 규칙이 두 쓰기를 함께 본다.
 */
internal class FirestoreSharedJarRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val local: SharedJarDeviceStore,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val leaving: SharedJarLeaving,
    private val creationRules: HabitCreationRules,
) : SharedJarRepository {

    override fun observeMembers(jarId: String): Flow<List<JarMember>> = local.observeMembers(jarId)

    override suspend fun createJar(draft: HabitDraft, color: BeadColor): CreateSharedJarResult {
        val me = creationRules.signedIn()
        return when {
            me == null -> CreateSharedJarResult.NeedsSignIn
            creationRules.check() != HabitCreation.Allowed -> CreateSharedJarResult.NeedsUpgrade
            else -> writeJar(me, draft, color)
        }
    }

    private suspend fun writeJar(me: Account.SignedIn, draft: HabitDraft, color: BeadColor): CreateSharedJarResult {
        val now = timeSource.now()
        val jarId = idGenerator.newId()
        // 이 기기에서 함께 채우는 병의 습관 id 는 병 id 와 같다 (구슬이 jars/{habitId}/beads 로 간다)
        val habit = Habit(
            id = jarId,
            title = draft.title.trim(),
            subtitle = draft.subtitle?.trim()?.takeIf(String::isNotEmpty),
            startDate = draft.startDate,
            beadStyle = draft.beadStyle,
            createdAt = now,
            updatedAt = now,
            jarSize = draft.jarSize,
            dailyLimit = draft.dailyLimit,
            sharedJarId = jarId,
            sharedOwnerUid = me.uid,
        )
        val member = JarMember(jarId, me.uid, me.displayName.orEmpty(), color, now)
        val document = habit.toDocument() + mapOf(
            JarDocuments.OWNER_UID to me.uid,
            JarDocuments.MEMBER_UIDS to listOf(me.uid),
            JarDocuments.MEMBERS to mapOf(me.uid to member.toMemberMap()),
        )
        return attempt { firestore.writeNow { it.set(jars.document(jarId), document) } }.fold(
            onSuccess = {
                local.saveJar(habit, listOf(member))
                CreateSharedJarResult.Created(habit)
            },
            onFailure = {
                Log.w(TAG, "create jar failed", it)
                CreateSharedJarResult.Failed
            },
        )
    }

    override suspend fun createInvite(jarId: String): CreateInviteResult {
        val me = creationRules.signedIn()
        val habit = local.habit(jarId)
        val members = local.members(jarId)
        return when {
            me == null || habit == null -> CreateInviteResult.Failed
            SharedJar.colorForNewMember(members) == null -> CreateInviteResult.JarFull
            else -> writeInvite(me, habit, members)
        }
    }

    private suspend fun writeInvite(me: Account.SignedIn, habit: Habit, members: List<JarMember>): CreateInviteResult {
        val expiresAt = timeSource.now().plus(InviteCode.VALID_FOR)
        val fields = mapOf(
            InviteDocuments.JAR_ID to habit.id,
            InviteDocuments.JAR_TITLE to habit.title,
            InviteDocuments.INVITER_NAME to me.displayName.orEmpty(),
            InviteDocuments.INVITER_COLOR to (members.firstOrNull { it.uid == me.uid }?.color ?: BeadColor.WOOD).name,
            InviteDocuments.BEAD_COUNT to local.activeBeadCount(habit.id),
            InviteDocuments.CREATED_BY to me.uid,
            InviteDocuments.EXPIRES_AT to Timestamp(expiresAt.epochSecond, expiresAt.nano),
            InviteDocuments.USED_BY to null,
        )
        return reserveCode(fields, CODE_ATTEMPTS)?.let { CreateInviteResult.Created(it, expiresAt) }
            ?: CreateInviteResult.Failed
    }

    /** 이미 있는 코드에 쓰면 규칙이 "고치기"로 보고 거절한다: 그때만 다른 코드로 다시 해 본다. 오프라인이면 바로 그만둔다. */
    private suspend fun reserveCode(fields: Map<String, Any?>, attempts: Int): String? {
        val candidate = InviteCode.generate()
        val failure = attempt { firestore.writeNow { it.set(invites.document(candidate), fields) } }.exceptionOrNull()
        failure?.let { Log.w(TAG, "create invite failed", it) }
        return when {
            failure == null -> candidate
            failure.isRefusal() && attempts > 1 -> reserveCode(fields, attempts - 1)
            else -> null
        }
    }

    override suspend fun lookUpInvite(code: String): InviteLookup {
        val me = creationRules.signedIn() ?: return InviteLookup.NeedsSignIn
        val snapshot = attempt { invites.document(code).get(Source.SERVER).await() }
            .onFailure { Log.w(TAG, "look up invite failed", it) }
            .getOrNull()
        val preview = snapshot?.toInvitePreview(code)
        val createdBy = snapshot?.getString(InviteDocuments.CREATED_BY)
        val usedBy = snapshot?.getString(InviteDocuments.USED_BY)
        val joinCheck = creationRules.checkJoin()
        return when {
            snapshot == null -> InviteLookup.Failed
            preview == null -> InviteLookup.NotFound
            createdBy == me.uid || usedBy == me.uid || local.isActiveJar(preview.jarId) ->
                InviteLookup.AlreadyMine(preview.jarId)
            usedBy != null -> InviteLookup.Used
            preview.expiresAt <= timeSource.now() -> InviteLookup.Expired
            joinCheck != HabitCreation.Allowed -> InviteLookup.NeedsUpgrade
            else -> InviteLookup.Found(preview)
        }
    }

    override suspend fun join(preview: InvitePreview): JoinResult {
        val me = creationRules.signedIn()
        return when {
            me == null -> JoinResult.Failed
            creationRules.checkJoin() != HabitCreation.Allowed -> JoinResult.NeedsUpgrade
            else -> writeJoin(me, preview)
        }
    }

    private suspend fun writeJoin(me: Account.SignedIn, preview: InvitePreview): JoinResult {
        val member = JarMember(preview.jarId, me.uid, me.displayName.orEmpty(), preview.joinerColor, timeSource.now())
        val jar = jars.document(preview.jarId)
        val error = attempt {
            firestore.writeNow {
                it.update(
                    invites.document(preview.code),
                    InviteDocuments.USED_BY, me.uid,
                    InviteDocuments.USED_AT, FieldValue.serverTimestamp(),
                )
                    .update(
                        jar,
                        JarDocuments.MEMBER_UIDS, FieldValue.arrayUnion(me.uid),
                        FieldPath.of(JarDocuments.MEMBERS, me.uid), member.toMemberMap(),
                        InviteDocuments.JOIN_CODE, preview.code,
                        FirestoreDocuments.SYNCED_AT, FieldValue.serverTimestamp(),
                    )
            }
        }.exceptionOrNull()
        return if (error == null) {
            // 이제 멤버라 병을 읽을 수 있다. 바로 저장해 목록에 보이게 하고, 구슬은 이어지는 동기화가 받는다
            attempt { jar.get(Source.SERVER).await().toRemoteJar() }.getOrNull()
                ?.let { local.saveJar(it.habit, it.members) }
            JoinResult.Joined(preview.jarId)
        } else {
            Log.w(TAG, "join failed", error)
            // 규칙이 거절했다 = 자리가 찼거나 초대가 막 쓰였거나 만료됐다. 그 밖(오프라인 등)은 다시 해 볼 수 있다
            if (error.isRefusal()) JoinResult.Refused else JoinResult.Failed
        }
    }

    override suspend fun leave(jarId: String): LeaveResult {
        val me = creationRules.signedIn() ?: return LeaveResult.Failed
        return leaving.leave(jarId, me.uid)
    }

    private val jars get() = firestore.collection(JarDocuments.JARS)

    private val invites get() = firestore.collection(InviteDocuments.INVITES)

    private companion object {
        const val TAG = "SharedJarRepository"
        const val CODE_ATTEMPTS = 3
    }
}
