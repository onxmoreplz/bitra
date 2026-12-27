package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadDrop
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 칸에 넣은 완성 병을 눌렀을 때: 그 병에 남긴 메모를 읽는다 (2026-12-23 개편, 누런 종이 조각을 없앰).
 * 병이 가는 선 위에 서고, 그 아래로 늘어진 실 한 가닥에 메모를 남긴 구슬이 담은 순서대로 꿰여 있다. 글은 모두 한 세로줄에 맞춘다.
 * 메모가 없는 구슬은 꿰지 않는다. 읽기만 하고 고치지는 않는다 (고치기는 기록 화면).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FortuneSlipsSheet(
    state: HabitDetailState,
    jarIndex: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraSheet(
        onDismissRequest = { onIntent(HabitDetailShelfIntent.CloseShelfJar) },
        modifier = modifier,
    ) {
        FortuneSlipsContent(state = state, jarIndex = jarIndex)
    }
}

@Composable
private fun FortuneSlipsContent(state: HabitDetailState, jarIndex: Int, modifier: Modifier = Modifier) {
    // 병 안에서 몇 번째 구슬인지는 담은 순서다. 메모 없는 구슬도 순서에는 센다
    val noted = state.openShelfJarDrops.withIndex().filter { !it.value.note.isNullOrBlank() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(start = SIDE, end = SIDE, top = 4.dp, bottom = 40.dp),
    ) {
        JarHeader(state = state, jarIndex = jarIndex, notes = noted.size)
        if (noted.isEmpty()) {
            ThreadRow(bead = null, first = true, last = true) { NoNotes() }
        }
        noted.forEachIndexed { row, (inJar, drop) ->
            ThreadRow(bead = state.colorOf(drop, inJar), first = row == 0, last = row == noted.lastIndex) {
                Note(drop = drop, ordinal = inJar + 1, zone = state.zone)
            }
        }
    }
}

/** 선 위에 선 봉인한 병과, 그 오른쪽 아래에 맞춘 몇 번째 병·채운 기간·알 수. */
@Composable
private fun JarHeader(state: HabitDetailState, jarIndex: Int, notes: Int, modifier: Modifier = Modifier) {
    val capacity = state.jarSize.beads
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .fillMaxWidth()
            // 병 바닥이 닿는 선. 병보다 먼저 그려 병 뒤에 놓인다
            .drawBehind {
                val y = size.height - JarFoot.toPx()
                drawLine(LineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            },
    ) {
        Box(modifier = Modifier.width(THREAD_COLUMN)) {
            SealedJarSlot(
                capacity = capacity,
                beadStyle = state.beadStyle,
                pile = pile,
                jarHeight = JAR_HEIGHT,
                // 병 그림 상자는 칸보다 넓다. 병이 실 바로 위에 오게 가운데를 맞춘다
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .jarFootShadow(JAR_HEIGHT, LineShadows, shown = { if (pile == null) 0f else FOOT_SHADOW }),
            )
        }
        Column(modifier = Modifier.padding(bottom = 18.dp)) {
            Text(
                text = stringResource(R.string.habit_detail_shelf_jar_title, jarIndex + 1),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            periodOf(state)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = PeriodSize, lineHeight = PeriodLine),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = pluralStringResource(R.plurals.habit_detail_shelf_jar_notes, notes, notes, capacity),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** 병을 채운 기간 "10월 2일 – 1월 9일". 하루에 다 채웠으면 그날만. */
@Composable
private fun periodOf(state: HabitDetailState): String? {
    val drops = state.openShelfJarDrops
    if (drops.isEmpty()) return null
    val format = rememberDateFormat(PERIOD_SKELETON)
    val first = format.format(drops.first().droppedAt.atZone(state.zone))
    val last = format.format(drops.last().droppedAt.atZone(state.zone))
    return if (first == last) first else stringResource(R.string.habit_detail_shelf_jar_range, first, last)
}

/** 기기 언어의 차례로 적는 날짜 형식. */
@Composable
internal fun rememberDateFormat(skeleton: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

/** 기기의 12·24시간 설정을 따르는 시각 "7:12 AM" / "07:12". */
@Composable
internal fun rememberTimeFormat(): DateTimeFormatter =
    rememberDateFormat(if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm")

private const val PERIOD_SKELETON = "MMMd"

private val SIDE = 24.dp

private val JAR_HEIGHT = 108.dp
private const val FOOT_SHADOW = 0.4f
private val LineColor = Color(0xFFE7E5E2)
private val PeriodSize = 22.textDp
private val PeriodLine = 30.textDp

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
