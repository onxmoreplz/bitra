package com.habittracker.bitra.core.jarscene

import androidx.annotation.StringRes
import com.habittracker.bitra.core.model.EventBead

/** 기념일의 이름 ("크리스마스"). */
@get:StringRes
val EventBead.dayName: Int get() = Names.getValue(this).first

/** 장식장 칸에 적는 짧은 기념일 이름 ("고양이의 날"). */
@get:StringRes
val EventBead.shortDayName: Int get() = ShortNames.getValue(this)

/** 그날 받는 구슬의 이름 ("오너먼트"). */
@get:StringRes
val EventBead.beadName: Int get() = Names.getValue(this).second

private val Names: Map<EventBead, Pair<Int, Int>> = mapOf(
    EventBead.NEW_YEAR_SUN to (R.string.event_day_new_year_sun to R.string.event_bead_name_new_year_sun),
    EventBead.SNOWMAN to (R.string.event_day_snowman to R.string.event_bead_name_snowman),
    EventBead.LUCKY_POUCH to (R.string.event_day_lucky_pouch to R.string.event_bead_name_lucky_pouch),
    EventBead.LOVE_LETTER to (R.string.event_day_love_letter to R.string.event_bead_name_love_letter),
    EventBead.FULL_MOON to (R.string.event_day_full_moon to R.string.event_bead_name_full_moon),
    EventBead.POLAR_BEAR to (R.string.event_day_polar_bear to R.string.event_bead_name_polar_bear),
    EventBead.TAEGEUK to (R.string.event_day_taegeuk to R.string.event_bead_name_taegeuk),
    EventBead.RIBBON to (R.string.event_day_ribbon to R.string.event_bead_name_ribbon),
    EventBead.SMILE to (R.string.event_day_smile to R.string.event_bead_name_smile),
    EventBead.ASTRONAUT to (R.string.event_day_astronaut to R.string.event_bead_name_astronaut),
    EventBead.EARTH to (R.string.event_day_earth to R.string.event_bead_name_earth),
    EventBead.PENGUIN to (R.string.event_day_penguin to R.string.event_bead_name_penguin),
    EventBead.HARD_HAT to (R.string.event_day_hard_hat to R.string.event_bead_name_hard_hat),
    EventBead.PINWHEEL to (R.string.event_day_pinwheel to R.string.event_bead_name_pinwheel),
    EventBead.CARNATION to (R.string.event_day_carnation to R.string.event_bead_name_carnation),
    EventBead.ROSE to (R.string.event_day_rose to R.string.event_bead_name_rose),
    EventBead.DONUT to (R.string.event_day_donut to R.string.event_bead_name_donut),
    EventBead.SPROUT to (R.string.event_day_sprout to R.string.event_bead_name_sprout),
    EventBead.ALIEN to (R.string.event_day_alien to R.string.event_bead_name_alien),
    EventBead.CHECKERBOARD to (R.string.event_day_checkerboard to R.string.event_bead_name_checkerboard),
    EventBead.CAT to (R.string.event_day_cat to R.string.event_bead_name_cat),
    EventBead.HIBISCUS to (R.string.event_day_hibiscus to R.string.event_bead_name_hibiscus),
    EventBead.PUPPY to (R.string.event_day_puppy to R.string.event_bead_name_puppy),
    EventBead.PERSIMMON to (R.string.event_day_persimmon to R.string.event_bead_name_persimmon),
    EventBead.OLIVE to (R.string.event_day_olive to R.string.event_bead_name_olive),
    EventBead.HANGEUL to (R.string.event_day_hangeul to R.string.event_bead_name_hangeul),
    EventBead.PUMPKIN to (R.string.event_day_pumpkin to R.string.event_bead_name_pumpkin),
    EventBead.CHOCO_STICKS to (R.string.event_day_choco_sticks to R.string.event_bead_name_choco_sticks),
    EventBead.SANTA to (R.string.event_day_santa to R.string.event_bead_name_santa),
    EventBead.ORNAMENT to (R.string.event_day_ornament to R.string.event_bead_name_ornament),
    EventBead.BIRTHDAY to (R.string.event_day_birthday to R.string.event_bead_name_birthday),
)

private val ShortNames: Map<EventBead, Int> = mapOf(
    EventBead.NEW_YEAR_SUN to R.string.event_short_new_year_sun,
    EventBead.SNOWMAN to R.string.event_short_snowman,
    EventBead.LUCKY_POUCH to R.string.event_short_lucky_pouch,
    EventBead.LOVE_LETTER to R.string.event_short_love_letter,
    EventBead.FULL_MOON to R.string.event_short_full_moon,
    EventBead.POLAR_BEAR to R.string.event_short_polar_bear,
    EventBead.TAEGEUK to R.string.event_short_taegeuk,
    EventBead.RIBBON to R.string.event_short_ribbon,
    EventBead.SMILE to R.string.event_short_smile,
    EventBead.ASTRONAUT to R.string.event_short_astronaut,
    EventBead.EARTH to R.string.event_short_earth,
    EventBead.PENGUIN to R.string.event_short_penguin,
    EventBead.HARD_HAT to R.string.event_short_hard_hat,
    EventBead.PINWHEEL to R.string.event_short_pinwheel,
    EventBead.CARNATION to R.string.event_short_carnation,
    EventBead.ROSE to R.string.event_short_rose,
    EventBead.DONUT to R.string.event_short_donut,
    EventBead.SPROUT to R.string.event_short_sprout,
    EventBead.ALIEN to R.string.event_short_alien,
    EventBead.CHECKERBOARD to R.string.event_short_checkerboard,
    EventBead.CAT to R.string.event_short_cat,
    EventBead.HIBISCUS to R.string.event_short_hibiscus,
    EventBead.PUPPY to R.string.event_short_puppy,
    EventBead.PERSIMMON to R.string.event_short_persimmon,
    EventBead.OLIVE to R.string.event_short_olive,
    EventBead.HANGEUL to R.string.event_short_hangeul,
    EventBead.PUMPKIN to R.string.event_short_pumpkin,
    EventBead.CHOCO_STICKS to R.string.event_short_choco_sticks,
    EventBead.SANTA to R.string.event_short_santa,
    EventBead.ORNAMENT to R.string.event_short_ornament,
    EventBead.BIRTHDAY to R.string.event_short_birthday,
)
