package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.ResurfacedNote
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.model.BeadColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 되살린 메모가 붙은 구슬의 색. */
internal val HabitDetailState.resurfacedColor: BeadColor
    get() {
        val index = drops.indexOfFirst { it.id == resurfaced?.beadId }
        return if (index < 0) BeadColor.WOOD else colorOf(drops[index], index % jarSize.beads)
    }

/**
 * 구슬을 담을 때 가끔 뜨는 옛 메모 한 조각 (2026-12-15): "비 왔지만 그래도 갔다 / 47일 전에 남긴 메모 · 10월 29일".
 * 그 구슬과 메모를 흰 카드 한 장에 담고, 누르면 그날 기록을 연다 (2026-12-23, 누런 종이 조각을 바꿈).
 * 사라질 때도 내용이 남아 있도록 마지막으로 보인 메모를 기억한다.
 */
@Composable
internal fun ResurfacedNoteSlip(
    note: ResurfacedNote?,
    color: BeadColor,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastNote by remember { mutableStateOf<ResurfacedNote?>(null) }
    LaunchedEffect(note) { if (note != null) lastNote = note }
    val shown = note ?: lastNote
    AnimatedVisibility(
        visible = note != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        if (shown != null) {
            val locale = LocalConfiguration.current.locales[0]
            val format = remember(locale) {
                DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
            }
            Box(
                modifier = Modifier
                    .width(SLIP_WIDTH)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.habit_detail_resurfaced_open),
                        onClick = onOpen,
                    ),
            ) {
                val days = shown.daysAgo
                val ago = pluralStringResource(R.plurals.habit_detail_resurfaced_ago, days.toInt(), days)
                NoteCard(date = ago + DATE_SEPARATOR + shown.date.format(format), note = shown.note, color = color)
            }
        }
    }
}

@Composable
private fun NoteCard(date: String, note: String, color: BeadColor, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(CARD_ELEVATION, CardShape, ambientColor = CardShadow, spotColor = CardShadow)
            .background(MaterialTheme.colorScheme.surface, CardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        BeadDot(color = color, size = 22.dp, modifier = Modifier.padding(top = 2.dp))
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodyLarge,
                // 사용자가 적은 글은 다이어리와 같은 글꼴로 보인다
                fontFamily = GowunDodum,
            )
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
internal fun ResurfacedNoteSlipPreview() {
    HabitTrackerTheme {
        ResurfacedNoteSlip(
            note = ResurfacedNote(
                beadId = "b1",
                date = LocalDate.of(2026, 10, 29),
                note = "Rainy, but I still went.",
                daysAgo = PREVIEW_DAYS_AGO,
            ),
            color = BeadColor.WOOD,
            onOpen = {},
        )
    }
}

private const val DATE_SKELETON = "MMMd"
private const val DATE_SEPARATOR = " · "
private const val PREVIEW_DAYS_AGO = 47L
private val SLIP_WIDTH: Dp = 288.dp
private val CARD_ELEVATION = 6.dp
private val CardShape = RoundedCornerShape(16.dp)
private val CardShadow = Color(0xFF2A1C10).copy(alpha = 0.45f)
