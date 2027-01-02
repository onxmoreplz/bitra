package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBead
import java.time.LocalDate

data class HabitListState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    val habits: List<HabitCardUi> = emptyList(),
    /** 날짜 아래 글줄에서 부를 이름(Google 표시 이름). 로그인하지 않았거나 이름이 비었으면 null (2026-12-24). */
    val userName: String? = null,
    /** 구독이 끝나 구슬을 담을 수 없는 습관. 선반에는 그대로 두고 오늘의 완료 수에서만 뺀다 (2026-12-23). */
    val lockedIds: Set<String> = emptySet(),
    /** 앱을 연 횟수. 올리브나무가 [OliveGrowth] 로 아주 조금씩 자라는 데만 쓴다. */
    val activeHours: Int = 0,
    /** 로그인하며 옮겨 왔지만 무료 한도를 넘은 비회원 습관 수. 0 보다 크면 안내 창을 한 번 띄운다 (2026-12-28). */
    val guestsOverLimit: Int = 0,
    /** 이번에 앱을 열었더니 올리브나무가 이 단계로 자랐다. 알림을 보일 때만 값이 있다 (2026-12-17). */
    val oliveGrewTo: Int? = null,
    /** 올리브나무를 눌러 성장 현황 창을 열어 두었다. */
    val oliveStatusOpen: Boolean = false,
    /** 방에 드는 빛의 시간대. 설정에서 밤낮 테마를 껐으면 null (2026-12-26). */
    val dayPart: DayPart? = null,
    /** 선반의 모래시계 위 칸에 남은 모래 (4분의 몇). 타이머가 흐르지 않으면 0, 모두 아래에 내려와 있다 (2026-12-27). */
    val sandQuarters: Int = 0,
    /** 맨 위 선반에 놓인 다이어리 권. 반기마다 새 권이다 (2026-12-31). */
    val book: DiaryHalf = DiaryHalf.of(today ?: DiaryEntry.FIRST_DATE),
    /** 보관함에 꽂힌 지난 다이어리의 수. */
    val shelvedDiaries: Int = 0,
    /** 메인 바닥의 보관함 왼쪽 칸에 보이는 것: 받은 기념일 구슬과 최근의 지난 다이어리. */
    val cabinet: CabinetContents = CabinetContents(),
    /** 오늘이 기념일이면 그날의 구슬. 맨 위 선반에 "오늘의 구슬"로 놓인다 (2026-12-29). 받은 뒤에도 그날은 남는다 (2027-01-02). */
    val todayEvent: EventBead? = null,
    /** 오늘의 구슬을 이미 받았다. */
    val todayEventEarned: Boolean = false,
    /** 반기가 바뀌어 방금 보관함에 꽂은 다이어리. 안내를 읽을 때까지 값이 있다. */
    val justShelved: DiaryVolume? = null,
) {
    private val openHabits: List<HabitCardUi> get() = habits.filter { it.id !in lockedIds }

    /** 날짜 아래 글줄 "오늘의 습관 m개 중 n개" 의 m. 담을 수 없는 습관까지 세면 하루를 다 채워도 완료가 되지 않는다. */
    val habitsToDoToday: Int get() = openHabits.size

    /** 그 가운데 오늘 한 알이라도 담은 습관 수(n). */
    val habitsDoneToday: Int get() = openHabits.count { it.todayBeads > 0 }

    /** 완성해 봉인한 병의 총수. 목록 맨 아래 보관함에 쓴다 (2026-12-17). 가득 찼지만 봉인 전인 병은 세지 않는다. */
    val sealedJarCount: Int get() = habits.sumOf { it.sealedJars }

    /** 다른 축하 창이 떠 있지 않을 때만 보일 새 다이어리 안내. 창이 겹쳐 뜨지 않게 한다. */
    val shelvedNotice: DiaryVolume? get() = justShelved.takeIf { oliveGrewTo == null && guestsOverLimit == 0 }

    /** 보관함 유리 안에 보이는 병의 구슬 모양. 완성한 병이 있는 습관 순서대로 최대 [ARCHIVE_VISIBLE_JARS] 개. */
    val archiveJarStyles: List<BeadStyle>
        get() = habits.filter { it.sealedJars > 0 }.take(ARCHIVE_VISIBLE_JARS).map { it.beadStyle }
}

/** 보관함 유리 안에 서는 병 수 (그림에 자리가 둘이다). */
internal const val ARCHIVE_VISIBLE_JARS = 2

data class HabitCardUi(
    val id: String,
    val title: String,
    val subtitle: String?,
    val beadStyle: BeadStyle,
    val beadsInCurrentJar: Int,
    val completedJars: Int,
    val todayBeads: Int = 0,
    /** 이 습관의 병 하나에 들어가는 구슬 수. */
    val jarCapacity: Int = 100,
    /** 함께 채우는 병이면 두 색 비율과 몫 줄. 개인 병이면 null. */
    val shared: SharedCardUi? = null,
    /** 봉인해 선반에 올린 병 수. [completedJars] 에서 가득 찼지만 아직 봉인 전인 병은 뺀다. */
    val sealedJars: Int = completedJars,
    /** 지금 병에 든 기념일 구슬의 자리(담은 순서, 0부터)와 모양. */
    val eventBeads: Map<Int, EventBead> = emptyMap(),
) {
    /** 지금 병의 원목색 구슬 비율. 개인 병이나 빈 병은 null ([beadStyle] 로 그린다). */
    val woodShare: Float? get() = shared?.woodShare
}

/** 함께 채우는 병 카드의 몫 줄 "● 41 · ● 35 · with Mina" (시안 31). [counts] 는 나부터. */
data class SharedCardUi(
    val woodShare: Float?,
    val counts: List<MemberBeads>,
    /** 지금 함께 채우는 상대의 이름. 아직 없거나 떠났거나 이름이 비었으면 null. */
    val partnerName: String?,
)

/** 한 사람이 지금 병에 담은 수와 그 사람의 구슬 색, 얼굴 원에 쓸 이름([name], 비었을 수 있다). */
data class MemberBeads(val color: BeadColor, val count: Int, val name: String = "")

sealed interface HabitListIntent {
    data class OpenHabit(val habitId: String) : HabitListIntent

    data object CreateHabit : HabitListIntent

    data object OpenSettings : HabitListIntent

    /** 책장 위의 다이어리를 눌렀다. */
    data object OpenDiary : HabitListIntent

    /** 맨 위 선반의 모래시계를 눌렀다. */
    data object OpenHourglass : HabitListIntent

    /** 벽의 "보관함" 글자나 그 아래 장(완성한 병 보관함)를 눌렀다 (2026-12-17). */
    data object OpenArchive : HabitListIntent

    /** 맨 위 선반에 놓인 기념일 구슬을 눌렀다: 구슬 장식장을 연다. */
    data object OpenBeadCabinet : HabitListIntent

    /** "Join with a code": 받은 초대 코드로 함께 채우는 병에 참여한다. */
    data object JoinWithCode : HabitListIntent

    /** 올리브나무나 "자랐어요" 알림을 눌러 성장 현황을 열었다. */
    data object OpenOliveStatus : HabitListIntent

    data object DismissOliveStatus : HabitListIntent

    /** "자랐어요" 알림이 저절로 사라졌다. */
    data object DismissOliveGrowthNotice : HabitListIntent

    /** 새 권 안내를 읽고 닫았다. */
    data object DismissShelvedDiary : HabitListIntent

    /** 새 권 안내에서 "보관함 보기". */
    data object OpenShelvedDiary : HabitListIntent

    /** 한도를 넘은 비회원 습관 안내를 읽고 닫았다. */
    data object DismissGuestOverLimit : HabitListIntent
}

sealed interface HabitListSideEffect {
    data class NavigateToDetail(val habitId: String) : HabitListSideEffect

    data object NavigateToCreate : HabitListSideEffect

    data object NavigateToSettings : HabitListSideEffect

    data object NavigateToDiary : HabitListSideEffect

    data object NavigateToHourglass : HabitListSideEffect

    data object NavigateToArchive : HabitListSideEffect

    data object NavigateToBeadCabinet : HabitListSideEffect

    data object NavigateToJoin : HabitListSideEffect

    /** 비로그인 사용자가 두 번째 습관을 만들려 함. 로그인이 붙기 전까지는 안내만 띄운다. */
    data object ShowSignInRequired : HabitListSideEffect

    data object ShowUpgradeRequired : HabitListSideEffect
}
