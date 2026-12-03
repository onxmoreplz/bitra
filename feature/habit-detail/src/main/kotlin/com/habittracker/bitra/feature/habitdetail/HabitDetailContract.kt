package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.JarSize
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class HabitDetailState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val title: String = "",
    val subtitle: String? = null,
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    val jarSize: JarSize = JarSize.LARGE,
    /** 하루 최대 구슬 수. null이면 제한 없음. */
    val dailyLimit: Int? = null,
    val startDate: LocalDate? = null,
    val today: LocalDate? = null,
    /** 되돌리지 않은 구슬, 담은 순서대로. */
    val drops: List<BeadDrop> = emptyList(),
    val totalBeads: Int = 0,
    val todayBeads: Int = 0,
    /** 꽉 찬 병에서 "새 병 시작하기"를 누른 시점의 구슬 수. 저장하지 않는 화면 상태다. */
    val acknowledgedFullAt: Int? = null,
    val showUndo: Boolean = false,
    /** 날짜별 담은 구슬 수 (연간 기록판). */
    val beadsByDay: Map<LocalDate, Int> = emptyMap(),
    /** 연간 기록판에 보여주는 해. null이면 판이 닫혀 있다. */
    val boardYear: Int? = null,
    /** 기록판 아래 담은 내역 목록의 쪽 (0부터). */
    val historyPage: Int = 0,
    val zone: ZoneId = ZoneId.systemDefault(),
    /** 구슬 소리·진동 (기기 설정). */
    val feedback: FeedbackSettings = FeedbackSettings(),
    /** 삭제 확인 얼럿이 떠 있다. */
    val confirmingDelete: Boolean = false,
    /** 수정 창이 열려 있으면 편집 중인 값. null이면 닫혀 있다. */
    val edit: HabitEditForm? = null,
) {
    val progress: JarProgress get() = JarProgress(totalBeads, jarSize.beads)

    /** 병이 막 찼고 아직 "새 병 시작하기"를 누르지 않았다. 이때는 담기 대신 새 병 버튼을 보여준다. */
    val isJarFullPending: Boolean get() = progress.isJarJustFilled && acknowledgedFullAt != totalBeads

    val beadsInJar: Int get() = if (progress.isJarJustFilled && !isJarFullPending) 0 else progress.beadsInCurrentJar

    /** 지금 병에 들어 있는 구슬 (담은 순서). 장면의 구슬 순서와 같다. */
    val jarDrops: List<BeadDrop> get() = drops.takeLast(beadsInJar)

    /** 오늘 담을 수 있는 만큼 다 담았다. 되돌리면 다시 풀린다. */
    val isDailyLimitReached: Boolean get() = dailyLimit != null && todayBeads >= dailyLimit

    val canDropBead: Boolean get() = !isLoading && !isMissing && !isJarFullPending && !isDailyLimitReached

    /** 시작한 날을 1일째로 센다. */
    /** 기록판에서 넘겨볼 수 있는 가장 이른 해: 시작한 해와 첫 구슬의 해 중 이른 쪽. */
    val firstBoardYear: Int?
        get() = listOfNotNull(startDate?.year, beadsByDay.keys.minOrNull()?.year).minOrNull()

    /** 기록판의 해에 담은 구슬, 최근 것부터. 번호는 전체에서 몇 번째로 담았는지. */
    val boardHistory: List<BeadHistoryEntry>
        get() {
            val year = boardYear ?: return emptyList()
            return drops.mapIndexed { index, drop -> BeadHistoryEntry(index + 1, drop.droppedAt) }
                .filter { it.droppedAt.atZone(zone).year == year }
                .asReversed()
        }

    val historyPageCount: Int get() = maxOf(1, (boardHistory.size + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE)

    val historyPageItems: List<BeadHistoryEntry>
        get() = boardHistory.drop(historyPage * HISTORY_PAGE_SIZE).take(HISTORY_PAGE_SIZE)

    val dayCount: Long?
        get() = if (startDate != null && today != null) ChronoUnit.DAYS.between(startDate, today) + 1 else null

    companion object {
        const val HISTORY_PAGE_SIZE = 6
    }
}

/** 담은 내역 한 줄: [number]번째 구슬을 [droppedAt]에 담았다. */
data class BeadHistoryEntry(val number: Int, val droppedAt: Instant)

/** 수정 창의 입력값. 병은 키울 수만 있어서 [originalJarSize]보다 작은 크기는 고를 수 없다. */
data class HabitEditForm(
    val title: String,
    val jarSize: JarSize,
    val dailyLimit: Int?,
    val originalJarSize: JarSize,
) {
    val canSave: Boolean get() = title.isNotBlank()

    companion object {
        const val TITLE_MAX_LENGTH = 30
    }
}

sealed interface HabitDetailIntent {
    data object DropBead : HabitDetailIntent

    data object UndoLastBead : HabitDetailIntent

    data object StartNewJar : HabitDetailIntent

    data object DismissUndo : HabitDetailIntent

    data object OpenYearBoard : HabitDetailBoardIntent

    data object CloseYearBoard : HabitDetailBoardIntent

    data object ShowPreviousYear : HabitDetailBoardIntent

    data object ShowNextYear : HabitDetailBoardIntent

    data object ShowPreviousHistoryPage : HabitDetailBoardIntent

    data object ShowNextHistoryPage : HabitDetailBoardIntent

    /** "습관 삭제"를 눌렀다. 바로 지우지 않고 확인을 묻는다. */
    data object AskDeleteHabit : HabitDetailDialogIntent

    data object ConfirmDeleteHabit : HabitDetailDialogIntent

    /** 메뉴에서 "수정"을 눌렀다. */
    data object StartEditHabit : HabitDetailDialogIntent

    data class EditHabitTitle(val text: String) : HabitDetailDialogIntent

    data class ChooseEditJarSize(val size: JarSize) : HabitDetailDialogIntent

    data class ChooseEditDailyLimit(val limit: Int?) : HabitDetailDialogIntent

    data object SaveEditHabit : HabitDetailDialogIntent

    data object CancelEditHabit : HabitDetailDialogIntent

    data object CancelDeleteHabit : HabitDetailDialogIntent

    /**
     * 장면의 무더기가 멈췄다 (사용자 행동이 아니라 장면이 알려주는 사실). 위치는 병의 구슬 순서와 같다.
     * 아직 위치가 없는 구슬만 저장한다 (ARCH-05).
     */
    data class PileSettled(val positions: List<BeadPosition>) : HabitDetailIntent
}

/** 연간 기록판의 해 넘기기·내역 쪽 넘기기. Reducer에서 따로 처리한다. */
sealed interface HabitDetailBoardIntent : HabitDetailIntent

/** 삭제 확인·수정 창처럼 대화상자 상태만 바꾸는 Intent. Reducer에서 따로 처리한다. */
sealed interface HabitDetailDialogIntent : HabitDetailIntent

sealed interface HabitDetailSideEffect {
    /** 습관을 지웠다. 목록으로 돌아간다. */
    data object HabitDeleted : HabitDetailSideEffect
}
