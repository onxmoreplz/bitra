package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidayType
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * 나무 달력의 하루 (2026-12-22 사진 시안): 날짜마다 흰 나무 원판, 오늘은 호두나무 원판, 특별한 날에는 호두나무 링과 작은 조각.
 * 달력 화면과 선반 위 작은 달력이 같은 그림·같은 규칙으로 그린다. 치수의 단위는 달력 한 칸의 폭을 [CELL_WIDTH] 로 본 것이다.
 */
@Immutable
class CalendarDayArt internal constructor(
    internal val discs: List<ImageBitmap>,
    internal val today: ImageBitmap,
    internal val ring: ImageBitmap,
    internal val hole: ImageBitmap,
    internal val pieces: Map<CalendarPiece, ImageBitmap>,
) {
    companion object {
        const val CELL_WIDTH = 46f

        /** 칸의 높이. 원판 아래에 보통 일정을 알리는 구슬 자리가 있다. */
        const val CELL_HEIGHT = 54f

        /** 칸 위에서 원판 가운데까지. */
        const val DISC_CENTER = 23.5f
    }
}

/** 날짜 하나를 어떻게 그릴지 정하는 것. */
data class DayLook(val day: LocalDate, val isToday: Boolean, val marks: DayMarks)

@Composable
fun rememberCalendarDayArt(): CalendarDayArt {
    val resources = LocalContext.current.resources
    return remember(resources) {
        // 작은 달력에서는 그림을 몇 배로 줄여 그리므로 밉맵을 켜 자글거리지 않게 한다
        fun load(id: Int) = ImageBitmap.imageResource(resources, id).also { it.asAndroidBitmap().setHasMipMap(true) }
        CalendarDayArt(
            discs = listOf(R.drawable.day_disc_1, R.drawable.day_disc_2, R.drawable.day_disc_3).map(::load),
            today = load(R.drawable.day_disc_today),
            ring = load(R.drawable.day_ring),
            hole = load(R.drawable.day_hole),
            pieces = CalendarPiece.entries.associateWith { load(it.image) },
        )
    }
}

/** 원판과 링. 숫자는 이 위에 얹고, 그다음 [drawDayPiece] 를 부른다. [center] 는 원판 가운데, [unit] 은 단위 1의 px. */
fun DrawScope.drawDayDisc(art: CalendarDayArt, look: DayLook, center: Offset, unit: Float) {
    if (look.marks.hasRing) drawCentered(art.ring, center, Size(RING_ART, RING_ART) * unit)
    val disc = if (look.isToday) art.today else art.discs[look.day.dayOfMonth % art.discs.size]
    drawCentered(disc, center, Size(DISC_ART, DISC_ART) * unit)
}

/** 특별한 날·명절의 작은 조각: 원판 오른쪽 아래에 걸쳐 놓인다. */
fun DrawScope.drawDayPiece(art: CalendarDayArt, marks: DayMarks, center: Offset, unit: Float) {
    val piece = marks.piece ?: return
    val place = center + Offset(PIECE_SHIFT, PIECE_SHIFT) * unit
    drawCentered(art.pieces.getValue(piece), place, Size(PIECE_ART, PIECE_ART) * unit)
}

/** 날짜가 없는 칸의 작은 구멍. */
fun DrawScope.drawDayHole(art: CalendarDayArt, center: Offset, unit: Float) =
    drawCentered(art.hole, center, Size(HOLE_ART, HOLE_ART) * unit)

/** 그날 붙일 조각: 내 특별한 날이 먼저, 없으면 명절(연휴·대체공휴일 말고 당일). */
val DayMarks.piece: CalendarPiece?
    get() = special?.let { CalendarPiece.of(it) }
        ?: holidays.filter { it.type != HolidayType.SUBSTITUTE }.firstNotNullOfOrNull { CalendarPiece.of(it.name) }

/** 숫자 색: 일요일·쉬는 날은 붉은 물감, 토요일은 푸른 물감, 오늘은 짙은 원판 위라 크림색. */
fun DayLook.ink(): Color = when {
    isToday -> TodayInk
    marks.isDayOff -> HolidayInk
    else -> weekdayInk(day.dayOfWeek)
}

fun weekdayInk(day: DayOfWeek): Color = when (day) {
    DayOfWeek.SUNDAY -> HolidayInk
    DayOfWeek.SATURDAY -> SaturdayInk
    else -> CarvedInk
}

// 그림 한 장의 폭 (둘레 그림자 여백까지, render_calendar_pieces.py 와 같은 값)
private const val DISC_ART = 50f
private const val RING_ART = 58f
private const val HOLE_ART = 8f
private const val PIECE_ART = 26f
private const val PIECE_SHIFT = 14.5f

/** 나무에 새겨 태운 듯한 짙은 갈색. */
val CarvedInk = Color(0xFF3F2618)
private val HolidayInk = Color(0xFFA83426)
private val SaturdayInk = Color(0xFF34597F)
private val TodayInk = Color(0xFFFAEEDC)
