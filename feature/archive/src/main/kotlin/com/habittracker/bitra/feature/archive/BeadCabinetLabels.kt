package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.shortDayName
import com.habittracker.bitra.core.model.EventBead
import kotlin.math.roundToInt

/** 한 칸에 적는 글: 그날의 짧은 이름과 날짜. */
internal class SlotLabel(val name: String, val date: String, val isEarned: Boolean)

/** 선반에 새긴 날짜의 색: 받은 칸과 받지 못한 칸. */
internal data class LabelInk(val lit: Color, val dim: Color)

/** 선반 앞면에 새긴 날짜. */
internal class CabinetLabels(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val nameStyle: TextStyle,
    private val slots: List<SlotLabel>,
    private val ink: LabelInk,
) {
    fun draw(scope: DrawScope, unit: Float) = with(scope) {
        val art = BeadCabinetArt.Page
        slots.forEachIndexed { index, slot ->
            val cell = art.cell(index)
            engrave(slot.date, art.label(cell) * unit, slot.isEarned)
            name(slot.name, cell, unit, slot.isEarned)
        }
    }

    private fun DrawScope.engrave(text: String, center: Offset, isEarned: Boolean) {
        val layout = measurer.measure(text, style)
        drawText(
            textLayoutResult = layout,
            color = if (isEarned) ink.lit else ink.dim,
            topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
        )
    }

    /** 칸 위쪽에 적는 그날의 이름. 등이 켜진 칸은 밝아 짙은 글자, 어두운 칸은 옅은 글자다. */
    private fun DrawScope.name(text: String, cell: Rect, unit: Float, isEarned: Boolean) {
        val layout = measurer.measure(
            text = text,
            style = nameStyle,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = (cell.width * unit).roundToInt()),
        )
        val center = Offset(cell.center.x, cell.top + NAME_DROP) * unit
        drawText(
            textLayoutResult = layout,
            color = if (isEarned) NameLit else NameDim,
            topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
        )
    }
}

@Composable
internal fun rememberCabinetLabels(cabinet: BeadCabinet): CabinetLabels {
    val measurer = rememberTextMeasurer(cacheSize = 2 * BeadCabinetArt.Page.cells)
    val style = MaterialTheme.typography.labelSmall.copy(
        fontSize = LabelSize,
        lineHeight = LabelLine,
        fontWeight = FontWeight.Medium,
    )
    val nameStyle = style.copy(fontSize = NameSize)
    val names = cabinet.slots.map { stringResource(it.day.bead.shortDayName) }
    val format = rememberShortDate()
    // 생일을 아직 모르면 마지막 칸에 날짜 대신 "입력하기" 를 새긴다
    val invite = SlotLabel(
        name = stringResource(EventBead.BIRTHDAY.shortDayName),
        date = stringResource(R.string.archive_birthday_add),
        isEarned = false,
    ).takeIf { cabinet.birthday == null }
    val ink = LabelInk(lit = LabelLit.now, dim = LabelDim.now)
    return remember(measurer, style, names, format, invite?.name, cabinet.slots, ink) {
        val labels = names.zip(cabinet.slots) { name, slot ->
            SlotLabel(name, format.format(slot.day.date), slot.isEarned)
        }
        CabinetLabels(measurer, style, nameStyle, labels + listOfNotNull(invite), ink)
    }
}

// 선반 앞면에 새긴 날짜는 밝은 오크 위의 짙은 글자, 칸 속의 이름은 등이 켜졌는지에 따라 짙거나 옅다
private val LabelLit = DayNight(day = Color(0xFF3E2718), night = NightTones.Ink)
private val LabelDim = DayNight(day = Color(0xFF634731), night = NightTones.Faint)
private val NameDim = Color(0xD9F0E2CC)
private val NameLit = Color(0xFF432B1B)
private val LabelSize = 9.5.textDp
private val NameSize = 8.textDp

/** 칸 윗변에서 이름 한가운데까지 (그림 dp). */
private const val NAME_DROP = 9f
private val LabelLine = 12.textDp
