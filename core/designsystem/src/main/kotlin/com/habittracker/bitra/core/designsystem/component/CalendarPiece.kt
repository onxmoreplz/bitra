package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.ScheduleKind

/** 달력의 날짜에 붙는 작은 도자기 조각 (`scripts/calendar/render_calendar_pieces.py`). */
enum class CalendarPiece(@DrawableRes val image: Int) {
    CAKE(R.drawable.piece_cake),
    RINGS(R.drawable.piece_rings),
    BOTTLE(R.drawable.piece_bottle),
    DOG(R.drawable.piece_dog),
    CAT(R.drawable.piece_cat),
    STAR(R.drawable.piece_star),
    HEART(R.drawable.piece_heart),
    CANDY(R.drawable.piece_candy),
    TREE(R.drawable.piece_tree),
    POUCH(R.drawable.piece_pouch),
    MOON(R.drawable.piece_moon),
    PINWHEEL(R.drawable.piece_pinwheel),
    PUMPKIN(R.drawable.piece_pumpkin),
    STETHOSCOPE(R.drawable.piece_stethoscope),
    GIFT(R.drawable.piece_gift),
    LUNCH(R.drawable.piece_lunch),
    DINNER(R.drawable.piece_dinner),
    COFFEE(R.drawable.piece_coffee),
    DRINK(R.drawable.piece_drink),
    PLANE(R.drawable.piece_plane),
    DUMBBELL(R.drawable.piece_dumbbell),
    COINS(R.drawable.piece_coins),
    BOOK(R.drawable.piece_book),
    SCISSORS(R.drawable.piece_scissors),
    MOVIE(R.drawable.piece_movie),
    FLOWER(R.drawable.piece_flower),
    HOUSE(R.drawable.piece_house),
    ;

    companion object {
        /** 일정에 붙일 수 있는 조각, 고르는 순서대로. */
        val kinds: Map<ScheduleKind, CalendarPiece> = mapOf(
            // 기념하는 날
            ScheduleKind.BIRTHDAY to CAKE,
            ScheduleKind.WEDDING to RINGS,
            ScheduleKind.DATE to HEART,
            ScheduleKind.BABY to BOTTLE,
            ScheduleKind.DOG to DOG,
            ScheduleKind.CAT to CAT,
            ScheduleKind.SPECIAL to STAR,
            // 마음과 만남
            ScheduleKind.GIFT to GIFT,
            ScheduleKind.FLOWER to FLOWER,
            ScheduleKind.LUNCH to LUNCH,
            ScheduleKind.DINNER to DINNER,
            ScheduleKind.COFFEE to COFFEE,
            ScheduleKind.DRINK to DRINK,
            ScheduleKind.MOVIE to MOVIE,
            // 챙길 일
            ScheduleKind.HOSPITAL to STETHOSCOPE,
            ScheduleKind.HAIR to SCISSORS,
            ScheduleKind.WORKOUT to DUMBBELL,
            ScheduleKind.STUDY to BOOK,
            ScheduleKind.TRIP to PLANE,
            ScheduleKind.HOME to HOUSE,
            ScheduleKind.PAYDAY to COINS,
        )
        private val HOLIDAYS = mapOf(
            HolidayName.SEOLLAL to POUCH,
            HolidayName.CHUSEOK to MOON,
            HolidayName.CHILDREN to PINWHEEL,
            HolidayName.CHRISTMAS to TREE,
            HolidayName.THANKSGIVING to PUMPKIN,
            HolidayName.VALENTINE to HEART,
            HolidayName.WHITE_DAY to CANDY,
        )

        /** 보통 일정에는 조각이 없다. */
        fun of(kind: ScheduleKind): CalendarPiece? = kinds[kind]

        /** 조각이 없는 공휴일은 빨간 숫자만 보인다. */
        fun of(holiday: HolidayName): CalendarPiece? = HOLIDAYS[holiday]
    }
}

/** 명절·기념일의 조각 (연휴·대체공휴일 말고 당일). 내 아이콘과 나란히 놓인다. */
val DayMarks.holidayPiece: CalendarPiece?
    get() = holidays.filter { it.type != HolidayType.SUBSTITUTE }.firstNotNullOfOrNull { CalendarPiece.of(it.name) }
