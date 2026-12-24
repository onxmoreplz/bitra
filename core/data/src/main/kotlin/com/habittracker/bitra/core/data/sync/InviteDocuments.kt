package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.DocumentSnapshot
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.InvitePreview
import com.habittracker.bitra.core.model.nameWithoutId
import java.time.Instant

/** 서버의 초대 문서 `invites/{code}`. 칸 이름은 firebase/firestore.rules 와 같아야 한다. */
internal object InviteDocuments {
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

    fun DocumentSnapshot.toInvitePreview(code: String): InvitePreview? = if (!exists()) {
        null
    } else {
        runCatching {
            InvitePreview(
                code = code,
                jarId = requireNotNull(getString(JAR_ID)),
                jarTitle = getString(JAR_TITLE).orEmpty(),
                inviterName = nameWithoutId(getString(INVITER_NAME).orEmpty()),
                inviterColor = BeadColor.entries.firstOrNull { it.name == getString(INVITER_COLOR) } ?: BeadColor.WOOD,
                beadCount = getLong(BEAD_COUNT)?.toInt() ?: 0,
                expiresAt = requireNotNull(getTimestamp(EXPIRES_AT)).let {
                    Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong())
                },
            )
        }.getOrNull()
    }
}
