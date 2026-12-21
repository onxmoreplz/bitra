package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP

/**
 * 선반의 완성 병을 눌렀을 때: 그 병에 남긴 메모를 포춘쿠키 속 종이 조각처럼 한 장씩 꺼내 본다 (2026-12-09).
 * 메모가 없는 구슬은 조각이 없다. 읽기만 하고 고치지는 않는다 (고치기는 한 해 보기의 날짜 카드).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FortuneSlipsSheet(
    state: HabitDetailState,
    jarIndex: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        sheetMaxWidth = MAX_CONTENT_WIDTH_DP.dp,
        onDismissRequest = { onIntent(HabitDetailShelfIntent.CloseShelfJar) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        modifier = modifier,
    ) {
        FortuneSlipsContent(state = state, jarIndex = jarIndex)
    }
}

@Composable
private fun FortuneSlipsContent(state: HabitDetailState, jarIndex: Int, modifier: Modifier = Modifier) {
    val drops = state.openShelfJarDrops
    val zone = state.zone
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
    }
    // 병 안에서 몇 번째 구슬인지는 담은 순서(1부터)다. 메모 없는 구슬도 순서에는 센다.
    val noted = notedDrops(drops)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
    ) {
        SealedJar(capacity = state.jarSize.beads, beadStyle = state.beadStyle)
        Text(
            text = stringResource(R.string.habit_detail_shelf_jar_title, jarIndex + 1),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (drops.isNotEmpty()) {
            val first = dateFormat.format(drops.first().droppedAt.atZone(zone))
            val last = dateFormat.format(drops.last().droppedAt.atZone(zone))
            Text(
                text = if (first == last) {
                    stringResource(R.string.habit_detail_shelf_jar_range_day, first)
                } else {
                    stringResource(R.string.habit_detail_shelf_jar_range, first, last)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = pluralStringResource(R.plurals.habit_detail_shelf_jar_notes, noted.size, noted.size, drops.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (noted.isEmpty()) EmptySlip(modifier = Modifier.padding(top = 28.dp, bottom = 16.dp))
        SlipList(state = state, locale = locale, modifier = Modifier.padding(top = 20.dp))
    }
}

/** 메모가 있는 구슬만, 병 안의 순서(0부터)와 함께. 메모 없는 구슬도 순서에는 센다. */
private fun notedDrops(drops: List<BeadDrop>): List<IndexedValue<BeadDrop>> =
    drops.withIndex().filter { !it.value.note.isNullOrBlank() }

/** 메모 있는 구슬마다 종이 조각 한 장. 날짜와 시각은 기기 언어 형식으로 만든다. */
@Composable
private fun SlipList(state: HabitDetailState, locale: Locale, modifier: Modifier = Modifier) {
    val zone = state.zone
    val noted = notedDrops(state.openShelfJarDrops)
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, SLIP_DATE_SKELETON), locale)
    }
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, SLIP_TIME_SKELETON), locale)
    }
    Column(verticalArrangement = Arrangement.spacedBy(SLIP_GAP), modifier = modifier) {
        noted.forEachIndexed { slipIndex, (dropIndex, drop) ->
            val at = drop.droppedAt.atZone(zone)
            PaperSlip(
                date = dateFormat.format(at) + SLIP_DATE_TIME_SEPARATOR + timeFormat.format(at),
                note = drop.note.orEmpty(),
                ordinal = dropIndex + 1,
                seed = drop.id.hashCode(),
                tilt = if (slipIndex % 2 == 0) -SLIP_TILT else SLIP_TILT,
            )
        }
    }
}

/** 봉인한 병 그림. 선반에 놓인 병과 같은 그림이라 "이 병의 기록"임이 바로 보인다. */
@Composable
private fun SealedJar(capacity: Int, beadStyle: BeadStyle, modifier: Modifier = Modifier) {
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    SealedJarSlot(capacity = capacity, beadStyle = beadStyle, pile = pile, modifier = modifier)
}

/** 메모가 하나도 없을 때: 메모가 생기면 이 자리에 쌓일 종이 조각의 점선 자리. */
@Composable
private fun EmptySlip(modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .rotate(-SLIP_TILT)
            .drawBehind {
                val stroke = Stroke(
                    width = EMPTY_STROKE.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(EMPTY_DASH.dp.toPx(), EMPTY_DASH.dp.toPx())),
                )
                val radius = CornerRadius(EMPTY_RADIUS.dp.toPx())
                drawRoundRect(color = EmptySlipEdge, cornerRadius = radius, style = stroke)
            }
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Text(
            text = stringResource(R.string.habit_detail_shelf_jar_no_notes),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.habit_detail_shelf_jar_no_notes_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private const val DATE_SKELETON = "MMMd"
private const val SLIP_DATE_SKELETON = "yMMdd"
private const val SLIP_TIME_SKELETON = "jm"
private const val SLIP_DATE_TIME_SEPARATOR = " · "
private const val SLIP_TILT = 1.6f
private const val EMPTY_STROKE = 1.5f
private const val EMPTY_DASH = 6
private const val EMPTY_RADIUS = 10
private val SLIP_GAP = 12.dp
private val EmptySlipEdge = Color(0xFFCDC6B8)

@androidx.compose.ui.tooling.preview.Preview
@Composable
internal fun FortuneSlipsPreview() {
    com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme {
        FortuneSlipsContent(
            state = HabitDetailState(
                isLoading = false,
                drops = previewJarDrops(),
                totalBeads = PREVIEW_BEADS,
                openShelfJar = 0,
                zone = java.time.ZoneId.of("Asia/Seoul"),
            ),
            jarIndex = 0,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
internal fun FortuneSlipsEmptyPreview() {
    com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme {
        FortuneSlipsContent(
            state = HabitDetailState(
                isLoading = false,
                drops = previewJarDrops().map { it.copy(note = null) },
                totalBeads = PREVIEW_BEADS,
                openShelfJar = 0,
                zone = java.time.ZoneId.of("Asia/Seoul"),
            ),
            jarIndex = 0,
        )
    }
}

private val PreviewNotes = listOf(
    "Read on the subway, 20 pages",
    "Rainy day, did it anyway",
    "Finished the chapter I kept skipping",
    "Almost forgot. Glad I didn't.",
)

private fun previewJarDrops(): List<BeadDrop> {
    val start = java.time.Instant.parse("2026-10-02T03:00:00Z")
    return (0 until PREVIEW_BEADS).map {
        val note = if (it % PREVIEW_NOTE_EVERY == 0) PreviewNotes[it / PREVIEW_NOTE_EVERY] else null
        BeadDrop("b$it", "h", start.plus(it.toLong(), java.time.temporal.ChronoUnit.DAYS), note = note)
    }
}

private const val PREVIEW_BEADS = 100
private const val PREVIEW_NOTE_EVERY = 25
