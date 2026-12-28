package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.Habit

/**
 * 로그인 뒤 이 계정의 첫 동기화에서, 계정에 옮기면 무료 한도를 넘는 이 기기의 습관을 센다 (2026-12-16).
 *
 * 지우지 않는다 (2026-12-28): 전에는 넘는 습관을 구슬과 함께 지웠는데, 로그인 창은 "지금 병도 함께 간다"고 말하고 있었다.
 * 이제 모두 옮기고, 넘는 만큼은 구독이 끝났을 때와 똑같이 기록만 보게 잠근다 ([HabitLimitPolicy.lockedHabits]).
 * 여기서 센 수는 화면이 한 번 안내하는 데만 쓴다.
 *
 * 막으려는 구멍: 앱 데이터를 지우거나 로그아웃(기기 기록이 지워진다)한 뒤 비회원으로 습관 1개를 만들고 다시 로그인하면,
 * 첫 동기화가 그 습관을 계정의 습관과 합쳐 한도를 하나씩 넘게 된다. 되풀이하면 무료로 끝없이 늘릴 수 있었다.
 * 로그인 직후 첫 동기화가 끝나기 전에 만든 습관도 같은 길로 들어온다.
 *
 * 세는 법: 계정(서버)에 이미 있는 습관이 먼저 자리를 차지하고, 서버에 없는 이 기기의 습관이 남은 자리를 오래된 순으로 채운다.
 * 자리가 없는 것이 한도를 넘는 습관이다.
 */
object GuestHabitOverflow {

    /**
     * 한도를 넘는 이 기기 습관의 id.
     *
     * @param local 이 기기의 개인 습관(함께 채우는 병 제외).
     * @param serverHabitIds 서버의 개인 습관 id. 지운 것도 포함한다 — 같은 id 면 서버의 기록이므로 고르지 않는다.
     * @param serverOwnedCount 서버에 살아 있는, 내가 만든 습관 수(개인 습관 + 내가 만든 함께 채우는 병).
     * @param limit 직접 만들 수 있는 최대 수. null 이면 제한 없음.
     */
    fun overflow(local: List<Habit>, serverHabitIds: Set<String>, serverOwnedCount: Int, limit: Int?): List<String> {
        if (limit == null) return emptyList()
        val deviceOnly = local
            .filter { it.deletedAt == null && !it.isShared && it.id !in serverHabitIds }
            .sortedWith(compareBy({ it.createdAt }, { it.id }))
        val room = (limit - serverOwnedCount).coerceAtLeast(0)
        return deviceOnly.drop(room).map { it.id }
    }
}
