package com.habittracker.bitra.core.data.repository

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.habittracker.bitra.core.data.sync.FirestoreDocuments
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toDocument
import com.habittracker.bitra.core.data.sync.JarDocuments
import com.habittracker.bitra.core.data.sync.JarDocuments.toMemberMap
import com.habittracker.bitra.core.data.sync.JarDocuments.toRemoteJar
import com.habittracker.bitra.core.data.sync.attempt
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
import java.time.Instant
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
        return attempt { jars.document(jarId).set(document).await() }.fold(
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
            JAR_ID to habit.id,
            JAR_TITLE to habit.title,
            INVITER_NAME to me.displayName.orEmpty(),
            INVITER_COLOR to (members.firstOrNull { it.uid == me.uid }?.color ?: BeadColor.WOOD).name,
            BEAD_COUNT to local.activeBeadCount(habit.id),
            CREATED_BY to me.uid,
            EXPIRES_AT to Timestamp(expiresAt.epochSecond, expiresAt.nano),
            USED_BY to null,
        )
        // 이미 있는 코드에 쓰면 규칙이 "고치기"로 보고 거절한다: 다른 코드로 몇 번 다시 해 본다
        val code = (1..CODE_ATTEMPTS).firstNotNullOfOrNull {
            val candidate = InviteCode.generate()
            attempt { invites.document(candidate).set(fields).await() }
                .onFailure { Log.w(TAG, "create invite failed", it) }
                .map { candidate }
                .getOrNull()
        }
        return code?.let { CreateInviteResult.Created(it, expiresAt) } ?: CreateInviteResult.Failed
    }

    override suspend fun lookUpInvite(code: String): InviteLookup {
        val me = creationRules.signedIn() ?: return InviteLookup.NeedsSignIn
        val snapshot = attempt { invites.document(code).get(Source.SERVER).await() }
            .onFailure { Log.w(TAG, "look up invite failed", it) }
            .getOrNull()
        val preview = snapshot?.toPreview(code)
        val usedBy = snapshot?.getString(USED_BY)
        val joinCheck = creationRules.checkJoin()
        return when {
            snapshot == null -> InviteLookup.Failed
            preview == null -> InviteLookup.NotFound
            snapshot.getString(CREATED_BY) == me.uid || usedBy == me.uid || local.isActiveJar(preview.jarId) ->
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
            firestore.batch()
                .update(invites.document(preview.code), USED_BY, me.uid, USED_AT, FieldValue.serverTimestamp())
                .update(
                    jar,
                    JarDocuments.MEMBER_UIDS, FieldValue.arrayUnion(me.uid),
                    FieldPath.of(JarDocuments.MEMBERS, me.uid), member.toMemberMap(),
                    JOIN_CODE, preview.code,
                    FirestoreDocuments.SYNCED_AT, FieldValue.serverTimestamp(),
                )
                .commit().await()
        }.exceptionOrNull()
        return if (error == null) {
            // 이제 멤버라 병을 읽을 수 있다. 바로 저장해 목록에 보이게 하고, 구슬은 이어지는 동기화가 받는다
            attempt { jar.get(Source.SERVER).await().toRemoteJar() }.getOrNull()
                ?.let { local.saveJar(it.habit, it.members) }
            JoinResult.Joined(preview.jarId)
        } else {
            Log.w(TAG, "join failed", error)
            // 규칙이 거절했다 = 자리가 찼거나 초대가 막 쓰였거나 만료됐다. 그 밖(오프라인 등)은 다시 해 볼 수 있다
            val code = (error as? FirebaseFirestoreException)?.code
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) JoinResult.Refused else JoinResult.Failed
        }
    }

    override suspend fun leave(jarId: String): LeaveResult {
        val me = creationRules.signedIn() ?: return LeaveResult.Failed
        return leaving.leave(jarId, me.uid)
    }

    private fun DocumentSnapshot.toPreview(code: String): InvitePreview? = if (!exists()) {
        null
    } else {
        runCatching {
            InvitePreview(
                code = code,
                jarId = requireNotNull(getString(JAR_ID)),
                jarTitle = getString(JAR_TITLE).orEmpty(),
                inviterName = getString(INVITER_NAME).orEmpty(),
                inviterColor = BeadColor.entries.firstOrNull { it.name == getString(INVITER_COLOR) } ?: BeadColor.WOOD,
                beadCount = getLong(BEAD_COUNT)?.toInt() ?: 0,
                expiresAt = requireNotNull(getTimestamp(EXPIRES_AT)).let {
                    Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong())
                },
            )
        }.getOrNull()
    }

    private val jars get() = firestore.collection(JarDocuments.JARS)

    private val invites get() = firestore.collection(INVITES)

    private companion object {
        const val TAG = "SharedJarRepository"
        const val CODE_ATTEMPTS = 3
        const val INVITES = "invites"
        const val JAR_ID = "jarId"
        const val JAR_TITLE = "jarTitle"
        const val INVITER_NAME = "inviterName"
        const val INVITER_COLOR = "inviterColor"
        const val BEAD_COUNT = "beadCount"
        const val CREATED_BY = "createdBy"
        const val EXPIRES_AT = "expiresAt"
        const val USED_BY = "usedBy"
        const val USED_AT = "usedAt"
        const val JOIN_CODE = "joinCode"
    }
}
