package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.domain.DropBlock
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.EventDay
import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.ReminderSettings
import com.habittracker.bitra.core.model.SharedJar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class HabitDetailState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val habitId: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    val jarSize: JarSize = JarSize.LARGE,
    /** 하루 최대 구슬 수. null이면 제한 없음. */
    val dailyLimit: Int = DailyLimits.FALLBACK,
    val startDate: LocalDate? = null,
    val today: LocalDate? = null,
    /** 되돌리지 않은 구슬, 담은 순서대로. */
    val drops: List<BeadDrop> = emptyList(),
    val totalBeads: Int = 0,
    val todayBeads: Int = 0,
    /** 마지막으로 병을 봉인한 시점의 구슬 수 ([com.habittracker.bitra.core.model.Habit.sealedAtBeads]). */
    val acknowledgedFullAt: Int? = null,
    /** 방금 담은 구슬을 되돌리거나 메모할 수 있다. 날짜 아래 안내에 보이고 다시 담거나 화면을 떠날 때까지 남는다. */
    val showUndo: Boolean = false,
    /** 날짜별 담은 구슬 수. */
    val beadsByDay: Map<LocalDate, Int> = emptyMap(),
    /** 기록 화면에 보여주는 해. null이면 화면이 닫혀 있다. */
    val boardYear: Int? = null,
    /** 기록 화면에서 연 날. 그날 담은 구슬을 시트로 보여준다. null이면 시트가 닫혀 있다. */
    val selectedBoardDay: LocalDate? = null,
    val zone: ZoneId = ZoneId.systemDefault(),
    /** 구슬 소리·진동 (기기 설정). */
    val feedback: FeedbackSettings = FeedbackSettings(),
    /** 뚜껑을 닫은 병이 벽감에서 들려 나가는 연출 중. 연출이 끝나면 새 병이 시작된다. */
    val isSealing: Boolean = false,
    /** 삭제 확인 얼럿이 떠 있다. */
    val confirmingDelete: Boolean = false,
    /** 삭제하기로 했고 곧 화면을 떠난다. 그 사이 병이 없어져도 "사라진 병" 창을 띄우지 않는다. */
    val isDeleting: Boolean = false,
    /** 수정 창이 열려 있으면 편집 중인 값. null이면 닫혀 있다. */
    val edit: HabitEditForm? = null,
    /** 이 습관의 알림 설정 (이 기기). 수정 창을 열 때 쓴다. */
    val reminder: ReminderSettings = ReminderSettings(),
    /** 메모 입력 창이 열려 있으면 쓰는 중인 메모. null이면 닫혀 있다. */
    val noteEditor: BeadNoteForm? = null,
    /** 함께 채우는 병이면 멤버와 내 계정. 개인 병이면 null. */
    val shared: SharedJarInfo? = null,
    val invite: InviteSheet? = null,
    val arrival: PartnerArrival? = null,
    val leave: LeaveDialog? = null,
    /** 메모를 읽으려고 연 완성 병의 순서(0부터). null이면 닫혀 있다. */
    val openShelfJar: Int? = null,
    /** 구독이 끝나 한도를 넘는 습관이다. 기록은 그대로 보고 고칠 수 있지만 구슬은 담지 못한다 (2026-12-23). */
    val isLocked: Boolean = false,
    /** [drops] 에서 기념일 구슬의 자리와 모양. */
    val eventBeads: Map<Int, EventBead> = emptyMap(),
    /** 어느 습관에서든 기념일 구슬을 받은 날들 (장식장의 등이 켜진 칸). */
    val earnedEventDays: Set<LocalDate> = emptySet(),
    /** 방금 장식장에 새로 넣은 구슬. 크게 보여 주고 나면 null (2026-12-29). */
    val gained: EventDay? = null,
) {
    /** 기록을 다 불러왔고 병이 있다. */
    val isReady: Boolean get() = !isLoading && !isMissing

    val progress: JarProgress get() = JarProgress(totalBeads, jarSize.beads)

    /** 병이 막 찼고 아직 봉인하지 않았다. 이때는 담기 대신 "Seal the jar" 를 보여준다. */
    val isJarFullPending: Boolean get() = progress.isJarJustFilled && acknowledgedFullAt != totalBeads

    val beadsInJar: Int get() = if (progress.isJarJustFilled && !isJarFullPending) 0 else progress.beadsInCurrentJar

    /** 지금 병에 들어 있는 구슬 (담은 순서). 장면의 구슬 순서와 같다. */
    val jarDrops: List<BeadDrop> get() = drops.takeLast(beadsInJar)

    /** 지금 병의 구슬마다 색 (장면 입력). 개인 병은 색 구성을, 함께 채우는 병은 구슬 주인의 색을 따른다. */
    val jarBeadColors: List<BeadColor>
        get() = shared?.let { SharedJar.beadColors(jarDrops, it.members, fallback = beadStyle.colorAt(0)) }
            ?: beadStyle.colorsFor(beadsInJar)

    /** 지금 병에 든 기념일 구슬. 자리는 병 안의 차례다. */
    val jarEventBeads: Map<Int, EventBead>
        get() = EventBeads.inJar(eventBeads, first = drops.size - beadsInJar, count = beadsInJar)

    /** 지금 병에서 멤버마다 담은 수 ("You 41 · Mina 35"). 개인 병이면 빈 값. */
    val jarBeadsPerMember: Map<String, Int>
        get() = shared?.let { SharedJar.beadsPerMember(jarDrops, it.members) }.orEmpty()

    /** 오늘 멤버마다 담은 수 ("today: you 1 · Mina 2"). 하루 한도처럼 담은 날로 센다. 개인 병이면 빈 값. */
    val todayBeadsPerMember: Map<String, Int>
        get() {
            val members = shared?.members ?: return emptyMap()
            val day = today ?: return emptyMap()
            val todays = drops.filter { it.isActive && it.droppedAt.atZone(zone).toLocalDate() == day }
            return SharedJar.beadsPerMember(todays, members)
        }

    /** 오늘 담을 수 있는 만큼 다 담았다. 되돌리면 다시 풀린다. */
    val isDailyLimitReached: Boolean
        get() = BeadDropRule.blockReason(totalBeads, todayBeads, jarSize.beads, dailyLimit, fullAcknowledged = true) ==
            DropBlock.DAILY_LIMIT

    /**
     * 오늘 더 담을 구슬의 색: 병 옆 돌에 놓인다. 다음에 담을 구슬이 맨 뒤라, 담으면 맨 뒤 한 알만 빠지고 나머지는 그대로다.
     * 함께 채우는 병이면 내 색이다 (하루 한도는 사람마다).
     */
    val seatColors: List<BeadColor>
        get() {
            val left = (dailyLimit - todayBeads).coerceIn(0, DailyLimits.FALLBACK)
            val mine = shared?.let { it.member(it.myUid)?.color }
            return List(left) { mine ?: beadStyle.colorAt(beadsInJar + left - 1 - it) }
        }

    /** 오늘이 기념일이고 아직 한 알도 담지 않았으면, 돌에 놓인 다음 구슬(맨 뒤)이 그날의 구슬이다. */
    val seatEventBeads: Map<Int, EventBead>
        get() {
            val bead = today?.let(EventBeads::on)?.takeIf { todayBeads == 0 } ?: return emptyMap()
            return mapOf(seatColors.lastIndex to bead)
        }

    /** 지금 한 알을 담으면 장식장에 새로 들어올 구슬. 다른 습관에서 이미 받았으면 null. */
    val nextGain: EventDay?
        get() = today?.takeIf { it !in earnedEventDays }?.let { day -> EventBeads.on(day)?.let { EventDay(day, it) } }

    /** 숫자 아래에 보이는 연속 일수. */
    val streakDays: Int get() = currentStreak(beadsByDay.keys, today)

    /** 완성해 보관함에 넣은 병 수: 다 찼지만 아직 봉인하지 않은 병은 빼고 센다. */
    val shelfJars: Int get() = progress.completedJars - if (isJarFullPending) 1 else 0

    /** 연 완성 병에 담겼던 구슬 (담은 순서). 병이 다 찬 것만 연다. */
    val openShelfJarDrops: List<BeadDrop>
        get() = openShelfJar?.let { drops.chunked(jarSize.beads).getOrNull(it) }
            ?.takeIf { it.size == jarSize.beads }
            .orEmpty()

    val canDropBead: Boolean
        get() = isReady && !isLocked && BeadDropRule.blockReason(
            totalBeads = totalBeads,
            todayBeads = todayBeads,
            capacity = jarSize.beads,
            dailyLimit = dailyLimit,
            fullAcknowledged = acknowledgedFullAt == totalBeads,
        ) == null

    /** 아래 버튼을 누를 수 있는가. 잠긴 습관에서도 눌러 구독 화면을 열고, 다 찬 병은 봉인할 수 있다. */
    val isMainActionEnabled: Boolean
        get() = if (isJarFullPending) !isSealing else canDropBead || isLocked

    /** 기록 화면에서 넘겨볼 수 있는 가장 이른 해: 시작한 해와 첫 구슬의 해 중 이른 쪽. */
    val firstBoardYear: Int?
        get() = listOfNotNull(startDate?.year, beadsByDay.keys.minOrNull()?.year).minOrNull()

    /** 고른 날의 앞뒤로, 같은 해에 구슬을 담은 가장 가까운 날. 없으면 null. */
    val earlierBoardDay: LocalDate?
        get() = selectedBoardDay?.let { day -> beadsByDay.keys.filter { it.year == day.year && it < day }.maxOrNull() }

    val laterBoardDay: LocalDate?
        get() = selectedBoardDay?.let { day -> beadsByDay.keys.filter { it.year == day.year && it > day }.minOrNull() }

    /** 고른 날에 담은 구슬(시각·메모), 이른 것부터. */
    val selectedDayBeads: List<BeadDrop>
        get() {
            val day = selectedBoardDay ?: return emptyList()
            return drops.filter { it.droppedAt.atZone(zone).toLocalDate() == day }
        }

    /** 시작한 날을 1일째로 센다. */
    val dayCount: Long?
        get() = if (startDate != null && today != null) ChronoUnit.DAYS.between(startDate, today) + 1 else null
}

/** 오늘까지 하루도 빠지지 않고 담은 날 수. 오늘 아직 안 담았으면 어제까지 이어진 연속을 센다. */
internal fun currentStreak(days: Set<LocalDate>, today: LocalDate?): Int {
    if (today == null) return 0
    var day = if (today in days) today else today.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

/** 가장 길게 이어서 담은 날 수. */
internal fun bestStreak(days: Set<LocalDate>): Int {
    var best = 0
    for (day in days) {
        if (day.minusDays(1) in days) continue
        var length = 1
        while (day.plusDays(length.toLong()) in days) length++
        best = maxOf(best, length)
    }
    return best
}

/** 수정 창의 입력값. 병은 키울 수만 있어서 [originalJarSize]보다 작은 크기는 고를 수 없다. */
data class HabitEditForm(
    val title: String,
    val jarSize: JarSize,
    val dailyLimit: Int,
    val originalJarSize: JarSize,
    val reminder: ReminderSettings = ReminderSettings(),
    /** 메모 입력 창이 열려 있으면 쓰는 중인 메모. null이면 닫혀 있다. */
    val noteEditor: BeadNoteForm? = null,
    /** 함께 채우는 병이면 멤버와 내 계정. 개인 병이면 null. */
    val shared: SharedJarInfo? = null,
    val invite: InviteSheet? = null,
    val arrival: PartnerArrival? = null,
) {
    val canSave: Boolean get() = title.isNotBlank()

    companion object {
        const val TITLE_MAX_LENGTH = 30
    }
}

/** 구슬 한 알에 남기는 한 줄 메모를 쓰는 중. [text] 는 [BeadDrop.NOTE_MAX_LENGTH] 자까지. */
data class BeadNoteForm(
    val beadId: String,
    val text: String,
    /** 처음부터 메모가 있던 구슬인가. 제목을 "메모 고치기" 로 바꾼다. */
    val isEditing: Boolean,
)

sealed interface HabitDetailIntent {
    data object DropBead : HabitDetailIntent

    data object UndoLastBead : HabitDetailIntent

    /** 다 찬 병에서 "Seal the jar" 를 눌렀다. */
    data object SealJar : HabitDetailIntent

    /** 봉인 연출(뚜껑 → 병이 들려 나감)이 끝났다. 새 병이 시작된다. */
    data object SealingFinished : HabitDetailIntent

    data object DismissUndo : HabitDetailIntent

    /** 크게 보이던 기념일 구슬을 눌러 병으로 돌아간다. */
    data object DismissGained : HabitDetailIntent

    /** 크게 보이던 구슬에서 "장식장에서 보기". */
    data object OpenBeadCabinet : HabitDetailIntent

    data object OpenYearBoard : HabitDetailBoardIntent

    data object CloseYearBoard : HabitDetailBoardIntent

    data object ShowPreviousYear : HabitDetailBoardIntent

    data object ShowNextYear : HabitDetailBoardIntent

    /** 기록 화면에서 구슬을 눌렀다. 담은 날만 열린다. */
    data class SelectBoardDay(val date: LocalDate) : HabitDetailBoardIntent

    /** 그날의 시트를 내렸다. */
    data object CloseBoardDay : HabitDetailBoardIntent

    /** 그날의 시트에서 앞이나 뒤의 담은 날로 넘겼다. */
    data object ShowEarlierBoardDay : HabitDetailBoardIntent

    data object ShowLaterBoardDay : HabitDetailBoardIntent

    /** "습관 삭제"를 눌렀다. 바로 지우지 않고 확인을 묻는다. */
    data object AskDeleteHabit : HabitDetailDialogIntent

    data object ConfirmDeleteHabit : HabitDetailDialogIntent

    /** 메뉴에서 "수정"을 눌렀다. */
    data object StartEditHabit : HabitDetailDialogIntent

    data class EditHabitTitle(val text: String) : HabitDetailDialogIntent

    data class ChooseEditJarSize(val size: JarSize) : HabitDetailDialogIntent

    data class ChooseEditDailyLimit(val limit: Int) : HabitDetailDialogIntent

    /** 수정 창의 알림 켜기·끄기. 켤 때 필요한 알림 권한은 화면(Route)이 먼저 받는다. */
    data class TurnEditReminder(val on: Boolean) : HabitDetailDialogIntent

    data class ChooseEditReminderTime(val time: LocalTime) : HabitDetailDialogIntent

    data class ToggleEditReminderDay(val day: DayOfWeek) : HabitDetailDialogIntent

    data object SaveEditHabit : HabitDetailDialogIntent

    data object CancelEditHabit : HabitDetailDialogIntent

    data object CancelDeleteHabit : HabitDetailDialogIntent

    /**
     * 장면의 무더기가 멈췄다 (사용자 행동이 아니라 장면이 알려주는 사실). 위치는 병의 구슬 순서와 같다.
     * 아직 위치가 없는 구슬만 저장한다 (ARCH-05).
     */
    data class PileSettled(val positions: List<BeadPosition>) : HabitDetailIntent

    /**
     * 화면이 다시 보였다. 자정을 넘겨 앱을 켜 두거나 백그라운드에 두면 "오늘 담은 수"가 어제 기준으로 남으므로
     * 이때 오늘 날짜로 상태를 다시 계산한다.
     */
    data object AppResumed : HabitDetailIntent
}

/** 완성한 병을 열고 닫기 ("완성한 병 5"). 병에 남긴 메모를 포춘쿠키 속 종이 조각처럼 꺼내 본다 (2026-12-09). */
sealed interface HabitDetailShelfIntent : HabitDetailIntent {
    data class OpenShelfJar(val index: Int) : HabitDetailShelfIntent

    data object CloseShelfJar : HabitDetailShelfIntent
}

/** 구슬 메모 쓰기. Reducer에서 따로 처리한다. */
sealed interface HabitDetailNoteIntent : HabitDetailIntent {
    /** 담은 직후 뜨는 안내에서 "Add a note" 를 눌렀다. 방금 담은 구슬에 쓴다. */
    data object AddNoteToLastBead : HabitDetailNoteIntent

    /** 기록 화면의 날짜 카드에서 구슬 줄을 눌렀다. */
    data class EditBeadNote(val beadId: String) : HabitDetailNoteIntent

    data class TypeBeadNote(val text: String) : HabitDetailNoteIntent

    data object SaveBeadNote : HabitDetailNoteIntent

    data object CancelBeadNote : HabitDetailNoteIntent
}

/** 기록 화면의 열고 닫기·해 넘기기·날짜 고르기. Reducer에서 따로 처리한다. */
sealed interface HabitDetailBoardIntent : HabitDetailIntent

/** 삭제 확인·수정 창처럼 대화상자 상태만 바꾸는 Intent. Reducer에서 따로 처리한다. */
sealed interface HabitDetailDialogIntent : HabitDetailIntent

sealed interface HabitDetailSideEffect {
    /** 습관을 지웠다. 목록으로 돌아간다. */
    data object HabitDeleted : HabitDetailSideEffect

    /** 초대 링크를 Android 공유 창으로 보낸다 (카카오톡·문자 등). */
    data class ShareInvite(val jarTitle: String, val invite: InviteSheet.Ready) : HabitDetailSideEffect

    data object NavigateToBeadCabinet : HabitDetailSideEffect

    /** 잠긴 습관에 담으려 했다. 구독 화면을 연다. */
    data object RequireUpgrade : HabitDetailSideEffect

    /** 함께 채우던 병을 떠났다. 새로 생긴 개인 병을 연다 (내 구슬이 없었으면 null → 목록으로). */
    data class LeftJar(val personalHabitId: String?) : HabitDetailSideEffect
}
