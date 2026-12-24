package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** 되살려 보여줄 옛 메모 한 장. [daysAgo] 는 메모를 남긴 날부터 오늘까지의 일수다. */
data class ResurfacedNote(
    val beadId: String,
    val date: LocalDate,
    val note: String,
    val daysAgo: Long,
)

/**
 * 구슬을 담을 때 가끔 내가 옛날에 남긴 메모 한 조각을 되살려 보여준다 (2026-12-15).
 *
 * "가끔"을 저장하지 않고 정한다: (병, 오늘 날짜)로 시드를 만들어 오늘이 되살리는 날인지, 어느 메모인지를 정한다.
 * 같은 날 다시 계산해도 같은 답이라서 "하루 한 번"을 기억할 곳이 필요 없고, 테스트도 시계 없이 된다.
 * 호출하는 쪽은 그날 첫 구슬을 담을 때만, 지금 채우는 병의 구슬을 주고 부른다.
 *
 * - 남긴 지 [MIN_AGE_DAYS]일 이상 지난 메모만 쓴다. 방금 쓴 메모가 되돌아오면 보상이 아니라 되풀이다.
 * - 함께 채우는 병에서는 내가 쓴 메모만 쓴다. 상대 메모는 상대의 것이다 ([myUid] 가 null 이면 개인 병).
 */
object NoteResurfacing {
    const val MIN_AGE_DAYS = 7L

    /** 되살리는 날의 비율: 이 수의 날 중 하루꼴. */
    const val ONE_IN_DAYS = 3

    fun pick(
        habitId: String,
        drops: List<BeadDrop>,
        today: LocalDate,
        zone: ZoneId,
        myUid: String? = null,
    ): ResurfacedNote? {
        val candidates = drops
            .filter { it.isActive && !it.note.isNullOrBlank() && it.isMineOrPersonal(myUid) }
            .map { it to it.droppedAt.atZone(zone).toLocalDate() }
            .filter { (_, date) -> ChronoUnit.DAYS.between(date, today) >= MIN_AGE_DAYS }
            .sortedWith(compareBy({ it.second }, { it.first.id }))
        val random = Random(habitId.hashCode().toLong() * SEED_MULTIPLIER + today.toEpochDay())
        val chosen = if (candidates.isNotEmpty() && random.nextInt(ONE_IN_DAYS) == 0) {
            candidates[random.nextInt(candidates.size)]
        } else {
            null
        }
        return chosen?.let { (drop, date) ->
            ResurfacedNote(drop.id, date, checkNotNull(drop.note), ChronoUnit.DAYS.between(date, today))
        }
    }

    private fun BeadDrop.isMineOrPersonal(myUid: String?): Boolean = ownerUid == null || ownerUid == myUid

    private const val SEED_MULTIPLIER = 1_000_003L
}
