package com.habittracker.bitra.core.model

import java.time.Instant

/**
 * 함께 채우는 병의 멤버 한 사람 (2026-12-07).
 * 소유자는 병을 만든 사람이다 (`Habit.sharedOwnerUid`, 2026-12-09). 소유자와 참여한 사람은 참여 뒤 같은 멤버로
 * 담고 읽는다 — 소유자는 무료 회원의 한도를 세는 기준일 뿐 병에 대한 권한이 더 있지는 않다.
 *
 * 떠나거나 계정을 지워도 행은 남긴다. 그 사람이 담은 구슬이 병에 남아, 그 구슬을 칠할 색과
 * 한 해 보기에 쓸 이름 자리가 필요하기 때문이다. 계정을 지운 사람은 [displayName] 대신 "Deleted account" 로 보여준다.
 */
data class JarMember(
    val jarId: String,
    val uid: String,
    val displayName: String,
    val color: BeadColor,
    val joinedAt: Instant,
    val leftAt: Instant? = null,
    val accountDeleted: Boolean = false,
) {
    /** 지금 이 병을 같이 채우고 있는가. 떠났거나 계정을 지운 사람은 아니다. */
    val isActive: Boolean get() = leftAt == null && !accountDeleted

    companion object {
        /** 1차는 두 사람까지 (색 두 가지로 구분이 끝난다). */
        const val MAX_MEMBERS = 2
    }
}

/**
 * 함께 채우는 병의 색과 자리 계산. 저장하지 않고 멤버 목록에서 파생한다.
 */
object SharedJar {

    /**
     * 새로 들어오는 사람이 받을 색: 지금 함께 채우는 사람이 쓰지 않는 색. 자리가 없으면 null.
     * 떠난 사람의 색은 다시 쓸 수 있다 (색이 두 가지뿐이라, 떠난 사람의 구슬과 새 사람의 구슬은 같은 색이 된다).
     */
    fun colorForNewMember(members: List<JarMember>): BeadColor? {
        val active = members.filter { it.isActive }
        if (active.size >= JarMember.MAX_MEMBERS) return null
        return BeadColor.entries.firstOrNull { color -> active.none { it.color == color } }
    }

    /**
     * 병에 든 구슬마다 색 (장면 입력). 구슬 주인의 색을 따르고, 주인을 모르는 구슬(멤버 목록이 아직 안 왔거나
     * 함께 채우기 전에 담은 구슬)은 [fallback] 으로 칠한다.
     */
    fun beadColors(jarDrops: List<BeadDrop>, members: List<JarMember>, fallback: BeadColor): List<BeadColor> =
        jarDrops.map { ownerOf(it, members)?.color ?: fallback }

    /**
     * 구슬의 주인. 계정을 지운 사람의 구슬은 주인이 [DELETED_OWNER] 로 바뀌어 있어(서버에서 연결을 끊는다)
     * 계정을 지운 멤버 중 가장 늦게 지운 사람으로 본다. 그래야 색이 그대로 남고 "Deleted account" 로 보인다.
     * 계정을 지운 사람이 둘 이상이면 구분하지 못한다 — 두 사람까지라 드물고, 색은 두 가지뿐이다.
     */
    fun ownerOf(drop: BeadDrop, members: List<JarMember>): JarMember? =
        if (drop.ownerUid == DELETED_OWNER) {
            members.filter { it.accountDeleted }.maxByOrNull { it.leftAt ?: it.joinedAt }
        } else {
            members.firstOrNull { it.uid == drop.ownerUid }
        }

    /** 계정을 지운 사람의 구슬 주인 자리에 남는 값. 보안 규칙(firestore.rules)도 이 값만 허용한다. */
    const val DELETED_OWNER = "deleted"

    /**
     * 지금 병에 든 구슬 중 원목색의 비율 (목록·위젯의 2D 병이 두 색을 섞어 그릴 때). 병 순서([BeadDrop.JAR_ORDER])로
     * 마지막 [beadsInJar] 알을 센다. 병이 비었으면 null — 그때는 습관의 [BeadStyle] 로 그린다.
     */
    fun woodShare(drops: List<BeadDrop>, members: List<JarMember>, fallback: BeadColor, beadsInJar: Int): Float? {
        val jar = drops.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER).takeLast(beadsInJar)
        if (jar.isEmpty()) return null
        val wood = beadColors(jar, members, fallback).count { it == BeadColor.WOOD }
        return wood / jar.size.toFloat()
    }

    /**
     * 떠나는 사람이 가져가는 개인 병 (2026-12-07 결정). 함께 채우던 병의 이름·크기·한도를 이어받고,
     * 내 활성 구슬만 새 id 로 옮긴다. 메모와 담은 시각은 그대로, 정지 위치는 비운다 — 상대 구슬이 빠져
     * 무더기 모양이 달라지므로 처음 열 때 다시 쌓아 저장한다 (ARCH-05). 구슬 색은 내 색 하나로 정해진다.
     * 함께 채우던 병은 그대로 두고(상대가 계속 채운다) 이 사본만 새로 만든다.
     */
    fun personalCopy(
        jar: Habit,
        drops: List<BeadDrop>,
        me: JarMember,
        newId: () -> String,
        now: Instant,
    ): Pair<Habit, List<BeadDrop>> {
        val habit = jar.copy(
            id = newId(),
            beadStyle = if (me.color == BeadColor.WOOD) BeadStyle.WOOD else BeadStyle.WHITE,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            sealedAtBeads = null,
            sharedJarId = null,
            sharedOwnerUid = null,
        )
        val beads = drops
            .filter { it.isActive && it.ownerUid == me.uid }
            .sortedWith(compareBy<BeadDrop> { it.droppedAt }.thenBy { it.id })
            .map { drop ->
                drop.copy(
                    id = newId(),
                    habitId = habit.id,
                    restingPosition = null,
                    updatedAt = now,
                    ownerUid = null,
                    receivedAt = null,
                )
            }
        return habit to beads
    }

    /** 멤버별 활성 구슬 수 ("You 41 · Mina 33"). 구슬이 없는 멤버는 0. */
    fun beadsPerMember(drops: List<BeadDrop>, members: List<JarMember>): Map<String, Int> {
        val counts = drops.filter { it.isActive }.groupingBy { ownerOf(it, members)?.uid }.eachCount()
        return members.associate { it.uid to (counts[it.uid] ?: 0) }
    }
}
