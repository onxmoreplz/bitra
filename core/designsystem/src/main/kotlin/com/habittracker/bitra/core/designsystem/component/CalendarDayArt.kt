package com.habittracker.bitra.core.designsystem.component

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidayType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import kotlin.math.roundToInt

/**
 * 도자기 달력의 하루 (2026-12-23 사진 시안): 숫자가 눌려 찍힌 백유 타일을 황동 못에 건다. 오늘은 청자 타일,
 * 특별한 날은 못에 붉은 흙 고리를 함께 건다. 내가 붙인 조각은 타일 오른쪽 위, 명절 조각은 오른쪽 아래, 아이콘 없는 일정은 왼쪽 위의 흙 구슬.
 * 달력 화면과 메인 벽의 작은 달력이 같은 그림·같은 규칙으로 그린다. 그림은 `scripts/calendar/render_ceramic_calendar.py`.
 */
@Immutable
class CalendarDayArt internal constructor(
    internal val tiles: ImageBitmap,
    /** 숫자 홈에 스민 안료만 따로 둔 그림. 날짜에 맞는 색을 입혀 [tiles] 위에 겹친다. */
    internal val ink: ImageBitmap,
    internal val pin: ImageBitmap,
    internal val hoop: ImageBitmap,
    internal val bud: ImageBitmap,
    internal val pieces: Map<CalendarPiece, ImageBitmap>,
)

/** 날짜 하나를 어떻게 그릴지 정하는 것. */
data class DayLook(val day: LocalDate, val isToday: Boolean, val marks: DayMarks)

/** [small] 은 메인 벽의 작은 달력용: 타일 그림을 절반 크기로 읽는다 (펼친 메모리가 1/4). */
@Composable
fun rememberCalendarDayArt(small: Boolean = false): CalendarDayArt {
    val resources = LocalContext.current.resources
    return remember(resources, small) {
        val sample = if (small) 2 else 1
        CalendarDayArt(
            tiles = resources.loadArt(R.drawable.day_tiles, sample),
            ink = resources.loadArt(R.drawable.day_tile_ink, sample),
            pin = resources.loadArt(R.drawable.day_pin),
            hoop = resources.loadArt(R.drawable.day_hoop),
            bud = resources.loadArt(R.drawable.day_bud),
            pieces = CalendarPiece.entries.associateWith { resources.loadArt(it.image) },
        )
    }
}

/** 몇 배로 줄여 그리는 그림이라 밉맵을 켜 자글거리지 않게 한다. */
private fun Resources.loadArt(@DrawableRes id: Int, sample: Int = 1): ImageBitmap {
    val options = BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = sample
    }
    return BitmapFactory.decodeResource(this, id, options).apply { setHasMipMap(true) }.asImageBitmap()
}

/** 타일 하나와 거기 걸린 것 모두. [center] 는 칸 가운데, [unit] 은 달력 그림 단위([CalendarLayout]) 1의 px. */
fun DrawScope.drawDayTile(art: CalendarDayArt, look: DayLook, center: Offset, unit: Float) {
    val day = look.day.dayOfMonth
    drawTile(art.tiles, day, center, unit, if (look.isToday) Celadon else null)
    drawTile(art.ink, day, center, unit, ColorFilter.tint(look.ink()))
    val hole = center - Offset(0f, PIN_UP * unit)
    if (look.marks.hasRing) drawCentered(art.hoop, hole + Offset(0f, HOOP_DROP * unit), square(HOOP_ART, unit))
    drawCentered(art.pin, hole, square(PIN_ART, unit))
    if (look.marks.hasPlans) drawCentered(art.bud, center + Offset(BUD_X, BUD_Y) * unit, square(BUD_ART, unit))
    look.marks.holidayPiece?.let { drawPiece(art, it, center + Offset(PIECE_X, HOLIDAY_PIECE_Y) * unit, unit) }
    look.marks.myPiece?.let { drawPiece(art, it, center + Offset(PIECE_X, MY_PIECE_Y) * unit, unit) }
}

private fun DrawScope.drawPiece(art: CalendarDayArt, piece: CalendarPiece, center: Offset, unit: Float) =
    drawCentered(art.pieces.getValue(piece), center, square(PIECE_ART, unit))

/** 31일이 한 장에 들어 있는 그림([SHEET_COLUMNS]×[SHEET_ROWS])에서 [day] 칸을 떠 그린다. */
private fun DrawScope.drawTile(sheet: ImageBitmap, day: Int, center: Offset, unit: Float, filter: ColorFilter?) {
    val cell = IntSize(sheet.width / SHEET_COLUMNS, sheet.height / SHEET_ROWS)
    val side = (TILE_ART * unit).roundToInt()
    drawImage(
        image = sheet,
        srcOffset = IntOffset((day - 1) % SHEET_COLUMNS * cell.width, (day - 1) / SHEET_COLUMNS * cell.height),
        srcSize = cell,
        dstOffset = IntOffset((center.x - side / 2f).roundToInt(), (center.y - side / 2f).roundToInt()),
        dstSize = IntSize(side, side),
        colorFilter = filter,
        filterQuality = FilterQuality.High,
    )
}

private fun square(side: Float, unit: Float) = Size(side * unit, side * unit)

/** [month] 의 도자기 명패. 한국어면 "12월", 그 밖에는 "December" 가 찍혀 있다 (drawable-ko). */
@DrawableRes
fun monthPlaque(month: Month): Int = MonthPlaques[month.ordinal]

private val MonthPlaques = listOf(
    R.drawable.month_plaque_1,
    R.drawable.month_plaque_2,
    R.drawable.month_plaque_3,
    R.drawable.month_plaque_4,
    R.drawable.month_plaque_5,
    R.drawable.month_plaque_6,
    R.drawable.month_plaque_7,
    R.drawable.month_plaque_8,
    R.drawable.month_plaque_9,
    R.drawable.month_plaque_10,
    R.drawable.month_plaque_11,
    R.drawable.month_plaque_12,
)

/** 내가 붙인 조각. 하루에 여럿이면 먼저 오는 것 하나. */
val DayMarks.myPiece: CalendarPiece? get() = special?.let { CalendarPiece.of(it) }

/** 명절·기념일의 조각 (연휴·대체공휴일 말고 당일). 내 조각과 자리가 달라 같이 보인다. */
val DayMarks.holidayPiece: CalendarPiece?
    get() = holidays.filter { it.type != HolidayType.SUBSTITUTE }.firstNotNullOfOrNull { CalendarPiece.of(it.name) }

/** 숫자 홈에 스민 안료: 일요일·쉬는 날은 붉은 진사, 토요일은 푸른 청화, 오늘은 청자에 넣은 흰 상감. */
private fun DayLook.ink(): Color = when {
    isToday -> InlayWhite
    marks.isDayOff || day.dayOfWeek == DayOfWeek.SUNDAY -> CopperRed
    day.dayOfWeek == DayOfWeek.SATURDAY -> CobaltBlue
    else -> IronBlack
}

private val IronBlack = Color(0xFF2E2622)
private val CopperRed = Color(0xFFA83426)
private val CobaltBlue = Color(0xFF34597F)
private val InlayWhite = Color(0xFFFCF9F1)

/** 백유 타일에 곱하면 청자색이 된다. 그림자는 검정이라 그대로 남는다. */
private val Celadon = ColorFilter.tint(Color(0xFF6F9386), BlendMode.Modulate)

// 그림 한 장의 폭과 자리 (render_ceramic_calendar.py, render_calendar_pieces.py 와 같은 값)
private const val SHEET_COLUMNS = 7
private const val SHEET_ROWS = 5
private const val TILE_ART = 56f
private const val PIN_ART = 18f
private const val HOOP_ART = 46f
private const val BUD_ART = 12f
private const val PIECE_ART = 23f

/** 칸 가운데에서 못까지, 못에서 거기 걸린 고리 가운데까지. */
private const val PIN_UP = 14f
private const val HOOP_DROP = 15.2f
private const val BUD_X = -13.2f
private const val BUD_Y = -13.6f
private const val PIECE_X = 17f
private const val HOLIDAY_PIECE_Y = 16f
private const val MY_PIECE_Y = -14f
