package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.DocumentSnapshot
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toHabit
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.JarMember
import java.time.Instant

/**
 * 함께 채우는 병의 Firestore 문서 모양 (2026-12-07). 경로는 `jars/{jarId}`, `jars/{jarId}/beads/{beadId}`.
 *
 * 병 문서 = 개인 습관 문서와 같은 필드 + 멤버 두 가지:
 * - [MEMBER_UIDS]: 지금 함께 채우는 사람의 uid 목록. 보안 규칙과 "내가 멤버인 병" 조회가 이것을 본다.
 * - [MEMBERS]: uid → 이름·색·참여 시각·떠난 시각·계정 삭제. 떠난 사람도 남긴다 (구슬 색과 이름 자리).
 * 구슬 문서는 개인 구슬과 같고 ownerUid 가 채워져 있다. 보안 규칙(firebase/firestore.rules)도 이 이름을 쓴다.
 */
internal object JarDocuments {
    const val JARS = "jars"
    const val BEADS = "beads"
    const val MEMBER_UIDS = "memberUids"
    const val MEMBERS = "members"

    /** 병을 만든 사람의 uid (소유자, 2026-12-09). 만들 때 한 번 쓰고 바꾸지 않는다 (보안 규칙이 막는다). */
    const val OWNER_UID = "ownerUid"

    const val DISPLAY_NAME = "displayName"
    const val LEFT_AT = "leftAt"
    const val ACCOUNT_DELETED = "accountDeleted"
    private const val COLOR = "color"
    private const val JOINED_AT = "joinedAt"

    fun JarMember.toMemberMap(): Map<String, Any?> = mapOf(
        DISPLAY_NAME to displayName,
        COLOR to color.name,
        JOINED_AT to joinedAt.toEpochMilli(),
        LEFT_AT to leftAt?.toEpochMilli(),
        ACCOUNT_DELETED to accountDeleted,
    )

    /** 병 문서를 습관(이 기기에서는 습관 하나 = 병 하나)과 멤버로 바꾼다. 모양이 다르면 건너뛴다(null). */
    fun DocumentSnapshot.toRemoteJar(): RemoteJar? {
        val baseHabit = toHabit() ?: return null
        val members = (get(MEMBERS) as? Map<*, *>).orEmpty().mapNotNull { (uid, value) ->
            (value as? Map<*, *>)?.let { memberOf(id, uid as? String ?: return@mapNotNull null, it) }
        }
        // 소유자 필드가 없는 옛 병은 가장 먼저 참여한 사람(만든 사람)을 소유자로 본다
        val owner = getString(OWNER_UID) ?: members.minByOrNull { it.joinedAt }?.uid
        return RemoteJar(baseHabit.copy(sharedJarId = id, sharedOwnerUid = owner, deletedAt = null), members)
    }

    private fun memberOf(jarId: String, uid: String, fields: Map<*, *>): JarMember? = runCatching {
        JarMember(
            jarId = jarId,
            uid = uid,
            displayName = fields[DISPLAY_NAME] as? String ?: "",
            color = BeadColor.entries.firstOrNull { it.name == fields[COLOR] } ?: BeadColor.WHITE,
            joinedAt = Instant.ofEpochMilli(requireNotNull(fields[JOINED_AT] as? Long)),
            leftAt = (fields[LEFT_AT] as? Long)?.let(Instant::ofEpochMilli),
            accountDeleted = fields[ACCOUNT_DELETED] as? Boolean ?: false,
        )
    }.getOrNull()
}
