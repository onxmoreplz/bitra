package com.habittracker.bitra.core.model

import java.time.Instant

/**
 * 함께 채우는 병의 멤버 한 사람 (2026-12-07). 소유자는 없다: 만든 사람과 참여한 사람은 참여 뒤 동등하다.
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
    fun beadColors(jarDrops: List<BeadDrop>, members: List<JarMember>, fallback: BeadColor): List<BeadColor> {
        val colorOf = members.associate { it.uid to it.color }
        return jarDrops.map { colorOf[it.ownerUid] ?: fallback }
    }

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

    /** 멤버별 활성 구슬 수 ("You 41 · Mina 33"). 구슬이 없는 멤버는 0. */
    fun beadsPerMember(drops: List<BeadDrop>, members: List<JarMember>): Map<String, Int> {
        val counts = drops.filter { it.isActive }.groupingBy { it.ownerUid }.eachCount()
        return members.associate { it.uid to (counts[it.uid] ?: 0) }
    }
}
