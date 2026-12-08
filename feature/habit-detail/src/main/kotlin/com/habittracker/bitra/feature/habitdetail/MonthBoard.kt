package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 달 단위 달력: 나뭇결 사진(Poly Haven, CC0. 판은 노란 오크 톤으로, 조각은 더 밝게 보정한 사본)을 깐 판에 못이 박혀 있고, 구슬을 담은 날엔 둥근 나무 조각이 걸린다(누르면 그날 카드).
 * 담지 않은 날은 판에 새긴 숫자만 보인다. 판·못·조각은 그림자와 빛 테두리로 입체감을 낸다.
 * 오늘은 가는 테두리, 시작한 날 이전과 앞으로 올 날은 흐리게. 한 주의 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun MonthBoard(
    month: YearMonth,
    beadCounts: BeadCounts,
    today: LocalDate,
    startDate: LocalDate?,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek) }
    val woodBitmap = ImageBitmap.imageResource(R.drawable.month_token_wood)
    val wood = remember(woodBitmap) { ShaderBrush(ImageShader(woodBitmap, TileMode.Repeated, TileMode.Repeated)) }
    val shape = RoundedCornerShape(BOARD_CORNER)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(BOARD_ELEVATION, shape)
            .clip(shape)
            .drawWithContent {
                drawContent()
                drawBoardFinish()
            },
    ) {
        Image(
            painter = painterResource(R.drawable.month_board_wood),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Column(modifier = Modifier.padding(horizontal = BOARD_PADDING, vertical = BOARD_PADDING_VERTICAL)) {
            WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
            weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        DayCell(
                            day = day,
                            beads = day?.let { beadCounts[it] } ?: 0,
                            today = today,
                            startDate = startDate,
                            selected = day != null && day == selectedDay,
                            onSelect = onSelectDay,
                            wood = wood,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.labelLarge.copy(shadow = Engraved),
                fontWeight = FontWeight.SemiBold,
                color = BoardInk.copy(alpha = HEADER_ALPHA),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate?,
    beads: Int,
    today: LocalDate,
    startDate: LocalDate?,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    wood: Brush,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.height(CELL_HEIGHT)) {
        if (day == null) return@Box
        val done = beads > 0
        val muted = day.isAfter(today) || (startDate != null && day.isBefore(startDate))
        val isToday = day == today
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = TOKEN_TOP)
                .size(TOKEN_SIZE)
                .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
                .dayCellSemantics(dayDescription(day, beads), selected, done)
                .drawWithContent {
                    if (done) drawToken(wood, day.dayOfMonth, selected) else if (isToday) drawTodayRing()
                    drawContent()
                    drawPeg(wood, faded = muted && !done)
                },
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(shadow = if (done) null else Engraved),
                fontWeight = if (isToday || done) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    done -> TokenInk
                    muted -> BoardInk.copy(alpha = MUTED_ALPHA)
                    else -> BoardInk.copy(alpha = ENGRAVED_ALPHA)
                },
                modifier = Modifier.padding(top = NUMBER_DROP),
            )
        }
    }
}

@Composable
private fun dayDescription(day: LocalDate, beads: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    return "${formatter.format(day)}, $count"
}

private fun Modifier.dayCellSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

/**
 * 판 마감: 왼쪽 위는 살짝 밝고 오른쪽 아래와 네 귀퉁이는 살짝 어둡게 빛을 얹고,
 * 가장자리는 위가 빛이 닿은 밝은 테, 아래가 어두운 테.
 */
private fun DrawScope.drawBoardFinish() {
    drawRect(brush = Brush.linearGradient(listOf(LightWash, Color.Transparent, ShadeWash)))
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Vignette),
            radius = size.maxDimension * VIGNETTE_REACH,
        ),
    )
    val stroke = BOARD_EDGE.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(EdgeLight, Color.Transparent, EdgeDark)),
        topLeft = Offset(stroke / 2, stroke / 2),
        size = size.copy(width = size.width - stroke, height = size.height - stroke),
        cornerRadius = CornerRadius(BOARD_CORNER.toPx()),
        style = Stroke(width = stroke),
    )
}

/**
 * 못: 정면에서 본 월넛 나무 못의 끝. 판(또는 조각) 위로 오른쪽 아래 그림자, 아래로 살짝 보이는 옆면,
 * 나뭇결을 짙게 물들인 끝면에 왼쪽 위 빛과 나이테 한 줄. 조각이 걸린 날은 조각 위에 그려 못에 꿰인 것처럼 보인다.
 */
private fun DrawScope.drawPeg(wood: Brush, faded: Boolean) {
    val r = PEG_RADIUS.toPx()
    val c = Offset(center.x, PEG_Y.toPx())
    val alpha = if (faded) MUTED_ALPHA else 1f
    val shadowCenter = c + Offset(PEG_SHADOW_X.toPx(), PEG_SHADOW_Y.toPx())
    val shadow = ShadowInk.copy(alpha = PEG_SHADOW_ALPHA * alpha)
    drawCircle(color = shadow, radius = r + 1.dp.toPx(), center = shadowCenter)
    drawCircle(color = shadow, radius = r, center = shadowCenter)
    drawCircle(color = PegSide, radius = r, center = c + Offset(0f, PEG_DEPTH.toPx()), alpha = alpha)
    drawCircle(brush = wood, radius = r, center = c, alpha = alpha)
    drawCircle(color = PegTint, radius = r, center = c, alpha = alpha)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(PegGlint, Color.Transparent),
            center = c - Offset(r * PEG_GLINT_SHIFT, r * PEG_GLINT_SHIFT),
            radius = r * PEG_GLINT_SPREAD,
        ),
        radius = r,
        center = c,
        alpha = alpha,
    )
    drawCircle(
        color = PegRing,
        radius = r * PEG_RING,
        center = c,
        style = Stroke(width = 0.6f.dp.toPx()),
        alpha = alpha,
    )
}

/**
 * 걸린 나무 조각: 아래로 번지는 그림자, 나뭇결 원판(날짜마다 결의 자리를 옮겨 조각마다 다르게), 왼쪽 위 빛과 가장자리 그늘,
 * 빛 테두리. 걸이 구멍 자리는 못이 덮는다. 고른 날은 진한 테.
 */
private fun DrawScope.drawToken(wood: Brush, dayOfMonth: Int, selected: Boolean) {
    val r = size.minDimension / 2
    for (step in 1..SHADOW_STEPS) {
        drawCircle(
            color = ShadowInk.copy(alpha = SHADOW_ALPHA / step),
            radius = r + step * 0.8f.dp.toPx(),
            center = center + Offset(0f, (1 + step).dp.toPx()),
        )
    }
    val shift = Offset(
        x = (dayOfMonth * GRAIN_SHIFT_X % GRAIN_SPAN).toFloat(),
        y = (dayOfMonth * GRAIN_SHIFT_Y % GRAIN_SPAN).toFloat(),
    )
    translate(left = -shift.x, top = -shift.y) {
        drawCircle(brush = wood, radius = r, center = center + shift)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(TokenHighlight, Color.Transparent, TokenShade),
            center = center - Offset(r * LIGHT_X, r * LIGHT_Y),
            radius = r * LIGHT_SPREAD,
        ),
        radius = r,
    )
    drawCircle(
        brush = Brush.verticalGradient(listOf(RimLight, RimDark)),
        radius = r - 0.5f.dp.toPx(),
        style = Stroke(width = 1.dp.toPx()),
    )
    if (selected) {
        drawCircle(color = SelectedLine, radius = r - 1.dp.toPx(), style = Stroke(width = SELECT_BORDER.toPx()))
    }
}

private fun DrawScope.drawTodayRing() {
    drawCircle(
        color = BoardInk.copy(alpha = ENGRAVED_ALPHA),
        radius = size.minDimension / 2 - 1.dp.toPx(),
        style = Stroke(1.dp.toPx()),
    )
}

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private const val DAYS_IN_WEEK = 7
private const val MUTED_ALPHA = 0.35f
private const val ENGRAVED_ALPHA = 0.72f
private const val HEADER_ALPHA = 0.75f
private const val SHADOW_STEPS = 3
private const val SHADOW_ALPHA = 0.2f
private const val GRAIN_SHIFT_X = 53
private const val GRAIN_SHIFT_Y = 31
private const val GRAIN_SPAN = 300
private const val PEG_SHADOW_ALPHA = 0.35f
private const val LIGHT_X = 0.35f
private const val LIGHT_Y = 0.45f
private const val LIGHT_SPREAD = 1.5f
private const val VIGNETTE_REACH = 0.75f
private const val PEG_GLINT_SHIFT = 0.4f
private const val PEG_GLINT_SPREAD = 1.2f
private const val PEG_RING = 0.55f
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val CELL_HEIGHT = 50.dp
private val TOKEN_TOP = 3.dp
private val PEG_RADIUS = 4.5.dp
private val PEG_Y = 6.dp
private val PEG_DEPTH = 1.dp
private val PEG_SHADOW_X = 1.2.dp
private val PEG_SHADOW_Y = 2.4.dp
private val NUMBER_DROP = 6.dp
private val TOKEN_SIZE = 40.dp
private val BOARD_CORNER = 8.dp
private val BOARD_ELEVATION = 6.dp
private val BOARD_EDGE = 3.dp
private val BOARD_PADDING = 8.dp
private val BOARD_PADDING_VERTICAL = 14.dp
private val SELECT_BORDER = 2.dp
private val Engraved = Shadow(color = Color.White.copy(alpha = 0.35f), offset = Offset(0f, 1.5f), blurRadius = 0f)
private val RimLight = Color.White.copy(alpha = 0.55f)
private val RimDark = Color(0xFF2A1C10).copy(alpha = 0.25f)
private val EdgeLight = Color.White.copy(alpha = 0.35f)
private val EdgeDark = Color.Black.copy(alpha = 0.25f)
private val ShadowInk = Color(0xFF2A1C10)
private val PegTint = Color(0xFF3B2416).copy(alpha = 0.8f)
private val PegSide = Color(0xFF24150B)
private val PegGlint = Color.White.copy(alpha = 0.35f)
private val PegRing = Color(0xFF1A0E06).copy(alpha = 0.35f)
private val LightWash = Color.White.copy(alpha = 0.12f)
private val ShadeWash = Color(0xFF2A1C10).copy(alpha = 0.10f)
private val Vignette = Color(0xFF2A1C10).copy(alpha = 0.14f)
private val TokenHighlight = Color.White.copy(alpha = 0.4f)
private val TokenShade = Color(0xFF2A1C10).copy(alpha = 0.18f)
private val TokenInk = Color(0xFF3F2E20)
private val BoardInk = Color(0xFF3E2C1E)
private val SelectedLine = Color(0xFF5B4330)
