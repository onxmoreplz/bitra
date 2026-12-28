package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.drawBead
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.model.BeadColor
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlin.math.roundToInt

/** 요일마다 담은 양을 주판처럼 쌓는다. 뚜렷한 버릇이 있으면 제목이 그것을 말한다: "화요일에 가장 많이 담았어요". */
@Composable
internal fun HistoryWeek(history: HistoryYear, sprites: BeadSprites, modifier: Modifier = Modifier) {
    val rhythm = history.rhythm
    if (history.beads < HistoryRhythm.ENOUGH_BEADS) return
    val locale = LocalConfiguration.current.locales[0]
    val week = remember(locale) {
        val first = WeekFields.of(locale).firstDayOfWeek
        List(DayOfWeek.entries.size) { first.plus(it.toLong()) }
    }
    val hourFormat = rememberDateFormat(if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "h")
    Column(modifier = modifier) {
        HistoryHeading(
            title = rhythm.busiestDay?.getDisplayName(TextStyle.FULL, locale)
                ?.let { stringResource(R.string.habit_detail_history_busiest, it) }
                ?: stringResource(R.string.habit_detail_history_week),
            hint = rhythm.usualHour?.let {
                stringResource(R.string.habit_detail_history_usual_hour, hourFormat.format(LocalTime.of(it, 0)))
            },
        )
        Abacus(
            week = AbacusWeek(week.map { rhythm.byWeekday[it].orEmpty() }),
            sprites = sprites,
            modifier = Modifier.padding(top = 22.dp),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(start = RODS_SIDE, end = RODS_SIDE, top = 8.dp)) {
            week.forEach { day ->
                val count = rhythm.byWeekday[day]?.size ?: 0
                val spoken = pluralStringResource(
                    R.plurals.habit_detail_history_month,
                    count,
                    day.getDisplayName(TextStyle.FULL, locale),
                    count,
                )
                val busiest = day == rhythm.busiestDay
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (busiest) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (busiest) MaterialTheme.colorScheme.onBackground else HistoryInk.faint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                )
            }
        }
    }
}

/** 요일 일곱 줄에 담은 구슬들의 색. */
private class AbacusWeek(val beads: List<List<BeadColor>>) {
    private val most = beads.maxOf { it.size }.coerceAtLeast(1)

    /**
     * [index] 번째 줄에 꿸 구슬, 아래부터. 가장 많은 요일이 [ROD_BEADS] 알이고 나머지는 비율대로다.
     * 한 알이라도 담은 요일은 적어도 한 알을 꿴다. 두 색이 섞였으면 담은 비율대로 나무색을 아래에 모은다.
     */
    fun rod(index: Int): List<BeadColor> {
        val all = beads[index]
        if (all.isEmpty()) return emptyList()
        val count = (all.size.toFloat() / most * ROD_BEADS).roundToInt().coerceAtLeast(1)
        val wood = (all.count { it == BeadColor.WOOD }.toFloat() / all.size * count).roundToInt()
        return List(count) { if (it < wood) BeadColor.WOOD else BeadColor.WHITE }
    }
}

@Composable
private fun Abacus(week: AbacusWeek, sprites: BeadSprites, modifier: Modifier = Modifier) {
    val thread = HistoryThread.now
    val rod = RodColors(RodLight.now, RodShade.now)
    Canvas(modifier = modifier.fillMaxWidth().height(ROD_HEIGHT)) {
        val side = RODS_SIDE.toPx()
        val column = (size.width - side * 2) / DayOfWeek.entries.size
        repeat(DayOfWeek.entries.size) { index ->
            drawRod(week.rod(index), sprites, rod, side + column * (index + HALF))
        }
        // 막대들이 꽂힌 바닥
        val inset = HISTORY_SIDE.toPx()
        val line = 1.dp.toPx()
        drawRect(thread, Offset(inset, size.height - line), Size(size.width - inset * 2, line))
    }
}

/** 둥근 막대의 밝은 쪽과 그늘진 쪽. */
private class RodColors(val light: Color, val shade: Color)

private fun DrawScope.drawRod(beads: List<BeadColor>, sprites: BeadSprites, colors: RodColors, x: Float) {
    val width = ROD_WIDTH.toPx()
    drawRect(colors.light, Offset(x - width / 2, 0f), Size(width / 2, size.height))
    drawRect(colors.shade, Offset(x, 0f), Size(width / 2, size.height))
    val bead = ROD_BEAD.toPx()
    // 위 구슬의 그림자가 아래 구슬을 덮지 않게 위에서부터 그린다
    beads.indices.reversed().forEach { index ->
        drawBead(sprites, beads[index], Offset(x, size.height - ROD_FOOT.toPx() - bead * (index + HALF)), bead)
    }
}

private const val HALF = 0.5f
private const val ROD_BEADS = 7
private val ROD_BEAD = 17.dp

/** 맨 아래 구슬이 바닥 선에 파묻히지 않게 띄우는 거리. */
private val ROD_FOOT = 1.dp
private val ROD_HEIGHT = 140.dp
private val ROD_WIDTH = 2.dp

/** 첫 막대가 글줄의 왼쪽 끝 가까이에 오도록 칸을 조금 넓게 잡는다. */
private val RODS_SIDE = 12.dp
private val RodLight = DayNight(Color(0xFFDDD3C7), Color(0xFFA79C8E))
private val RodShade = DayNight(Color(0xFFBFB1A1), Color(0xFF857A6E))
