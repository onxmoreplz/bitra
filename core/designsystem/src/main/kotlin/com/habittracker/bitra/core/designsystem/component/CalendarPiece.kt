package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.ScheduleKind

/** 달력의 특별한 날에 붙는 작은 나무 조각 (`scripts/calendar/render_calendar_pieces.py`). */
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
    ;

    companion object {
        private val KINDS = mapOf(
            ScheduleKind.BIRTHDAY to CAKE,
            ScheduleKind.WEDDING to RINGS,
            ScheduleKind.BABY to BOTTLE,
            ScheduleKind.DOG to DOG,
            ScheduleKind.CAT to CAT,
            ScheduleKind.SPECIAL to STAR,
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
        fun of(kind: ScheduleKind): CalendarPiece? = KINDS[kind]

        /** 조각이 없는 공휴일은 빨간 숫자만 보인다. */
        fun of(holiday: HolidayName): CalendarPiece? = HOLIDAYS[holiday]
    }
}
