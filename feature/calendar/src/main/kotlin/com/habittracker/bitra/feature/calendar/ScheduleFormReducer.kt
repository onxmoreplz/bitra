package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/** 적는 중인 일정 하나를 고친다. 시작을 옮기면 길이를 지키고, 끝이 시작보다 앞설 수 없다. */
internal object ScheduleFormReducer {
    /** 시각을 처음 켰을 때 휠이 가리키는 시각. */
    val DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)

    /** 끝을 따로 정하지 않은 일정의 길이. */
    private val DEFAULT_LENGTH: Duration = Duration.ofHours(1)

    /** 끝을 정하지 않은 옛 일정은 한 시간짜리로 열어 끝을 보여 준다. 저장하기 전에는 바뀌지 않는다. */
    fun open(schedule: Schedule): ScheduleForm {
        val form = ScheduleForm(
            id = schedule.id,
            date = schedule.date,
            endDate = schedule.date.plusDays(schedule.moreDays),
            time = schedule.time,
            endTime = schedule.endTime,
            title = schedule.title,
            kind = schedule.kind,
            yearly = schedule.yearly,
            reminder = schedule.reminder,
        )
        return when {
            form.time == null || form.endTime != null -> form
            form.moreDays == 0L -> form.lasting(DEFAULT_LENGTH)
            else -> form.copy(endTime = form.time)
        }
    }

    fun reduce(form: ScheduleForm, intent: ScheduleFormIntent): ScheduleForm = when (intent) {
        is ScheduleFormIntent.TypeTitle -> form.copy(title = Schedule.clip(intent.text))
        is ScheduleFormIntent.ChooseStart ->
            form.copy(date = intent.date, endDate = intent.date.plusDays(form.moreDays))
        is ScheduleFormIntent.ChooseEnd -> form.endingOn(intent.date)
        is ScheduleFormIntent.TurnTime -> if (intent.on) form.timed() else form.copy(time = null, endTime = null)
        is ScheduleFormIntent.ChooseStartTime -> form.startingAt(intent.time)
        is ScheduleFormIntent.ChooseEndTime -> form.endingAt(intent.time)
        is ScheduleFormIntent.TurnYearly -> form.copy(yearly = intent.on)
        is ScheduleFormIntent.ChooseReminder -> form.copy(reminder = intent.reminder)
        is ScheduleFormIntent.ChooseKind -> form.withKind(intent.kind)
        else -> form
    }

    private fun ScheduleForm.endingOn(day: LocalDate): ScheduleForm {
        val moved = if (day < date) {
            copy(date = day, endDate = day)
        } else {
            copy(endDate = minOf(day, date.plusDays(Schedule.MAX_MORE_DAYS)))
        }
        // 밤을 넘기던 일정을 하루로 줄이면 끝이 시작보다 이를 수 있다
        return if (moved.endsBeforeStart()) moved.lasting(DEFAULT_LENGTH) else moved
    }

    private fun ScheduleForm.timed(): ScheduleForm = when {
        time != null -> this
        moreDays == 0L -> copy(time = DEFAULT_TIME).lasting(DEFAULT_LENGTH)
        else -> copy(time = DEFAULT_TIME, endTime = DEFAULT_TIME.plus(DEFAULT_LENGTH))
    }

    private fun ScheduleForm.startingAt(new: LocalTime): ScheduleForm {
        val length = if (time != null && endTime != null) {
            Duration.between(date.atTime(time), endDate.atTime(endTime))
        } else {
            DEFAULT_LENGTH
        }
        return copy(time = new).lasting(length)
    }

    /** 22시에 시작해 1시를 고르면 다음 날 1시다. 다시 23시를 고르면 그날로 돌아온다. */
    private fun ScheduleForm.endingAt(new: LocalTime): ScheduleForm {
        val start = time ?: return this
        val pastMidnight = moreDays == 1L && endTime != null && endTime <= start
        return when {
            moreDays == 0L && new <= start -> copy(endDate = date.plusDays(1), endTime = new)
            pastMidnight && new > start -> copy(endDate = date, endTime = new)
            else -> copy(endTime = new)
        }
    }

    private fun ScheduleForm.endsBeforeStart(): Boolean =
        time != null && endTime != null && !endDate.atTime(endTime).isAfter(date.atTime(time))

    private fun ScheduleForm.lasting(length: Duration): ScheduleForm {
        val end = date.atTime(time ?: DEFAULT_TIME).plus(length)
        return copy(endDate = end.toLocalDate(), endTime = end.toLocalTime())
    }

    /** 반복은 해마다 오는 종류와 아닌 종류를 오갈 때만 따라 바꾼다. 그 밖에는 직접 정한 값을 지킨다. */
    private fun ScheduleForm.withKind(new: ScheduleKind): ScheduleForm =
        copy(kind = new, yearly = if (new.comesYearly == kind.comesYearly) yearly else new.comesYearly)
}
