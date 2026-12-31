package com.habittracker.bitra.core.jarscene

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.habittracker.bitra.core.model.EventBead
import java.util.concurrent.ConcurrentHashMap

/** 기념일 구슬 그림 (`scripts/jar/render_event_beads.py`). 병에 하나 있을까 말까라 쓰이는 것만 읽어 기억한다. */
internal class EventBeadArt(private val resources: Resources) {
    private val images = ConcurrentHashMap<EventBead, ImageBitmap>()

    fun image(bead: EventBead): ImageBitmap = images.getOrPut(bead) { resources.eventBeadImage(bead, IN_JAR) }
}

/** 그림(480px)을 [shrink] 분의 1로 줄여 읽는다. 병 속의 구슬은 작아서 큰 그림을 메모리에 둘 까닭이 없다. */
internal fun Resources.eventBeadImage(bead: EventBead, shrink: Int): ImageBitmap {
    val options = BitmapFactory.Options().apply { inSampleSize = shrink }
    return BitmapFactory.decodeResource(this, Drawables.getValue(bead), options).asImageBitmap()
}

/** 병 속이나 멀리 보이는 작은 구슬. */
internal const val IN_JAR = 4

/** 빠진 구슬이 없는지는 `JarStillBitmapTest.jarWithEveryEventBead` 가 모두 그려 확인한다. */
private val Drawables: Map<EventBead, Int> = mapOf(
    EventBead.NEW_YEAR_SUN to R.drawable.event_bead_new_year_sun,
    EventBead.SNOWMAN to R.drawable.event_bead_snowman,
    EventBead.LUCKY_POUCH to R.drawable.event_bead_lucky_pouch,
    EventBead.LOVE_LETTER to R.drawable.event_bead_love_letter,
    EventBead.FULL_MOON to R.drawable.event_bead_full_moon,
    EventBead.POLAR_BEAR to R.drawable.event_bead_polar_bear,
    EventBead.TAEGEUK to R.drawable.event_bead_taegeuk,
    EventBead.RIBBON to R.drawable.event_bead_ribbon,
    EventBead.SMILE to R.drawable.event_bead_smile,
    EventBead.ASTRONAUT to R.drawable.event_bead_astronaut,
    EventBead.EARTH to R.drawable.event_bead_earth,
    EventBead.PENGUIN to R.drawable.event_bead_penguin,
    EventBead.HARD_HAT to R.drawable.event_bead_hard_hat,
    EventBead.PINWHEEL to R.drawable.event_bead_pinwheel,
    EventBead.CARNATION to R.drawable.event_bead_carnation,
    EventBead.ROSE to R.drawable.event_bead_rose,
    EventBead.DONUT to R.drawable.event_bead_donut,
    EventBead.SPROUT to R.drawable.event_bead_sprout,
    EventBead.ALIEN to R.drawable.event_bead_alien,
    EventBead.CHECKERBOARD to R.drawable.event_bead_checkerboard,
    EventBead.CAT to R.drawable.event_bead_cat,
    EventBead.HIBISCUS to R.drawable.event_bead_hibiscus,
    EventBead.PUPPY to R.drawable.event_bead_puppy,
    EventBead.PERSIMMON to R.drawable.event_bead_persimmon,
    EventBead.OLIVE to R.drawable.event_bead_olive,
    EventBead.HANGEUL to R.drawable.event_bead_hangeul,
    EventBead.PUMPKIN to R.drawable.event_bead_pumpkin,
    EventBead.CHOCO_STICKS to R.drawable.event_bead_choco_sticks,
    EventBead.SANTA to R.drawable.event_bead_santa,
    EventBead.ORNAMENT to R.drawable.event_bead_ornament,
    EventBead.BIRTHDAY to R.drawable.event_bead_birthday_cake,
)
