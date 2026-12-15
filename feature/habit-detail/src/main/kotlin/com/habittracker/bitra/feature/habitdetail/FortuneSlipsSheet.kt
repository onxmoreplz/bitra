package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.SharedJar
import java.time.format.DateTimeFormatter
import java.util.Locale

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
        SealedJarHeader(state = state)
        SlipsTitle(state = state, jarIndex = jarIndex, dateFormat = dateFormat)
        if (drops.isNotEmpty()) {
            Text(
                text = pluralStringResource(R.plurals.habit_detail_shelf_jar_notes, noted.size, noted.size, drops.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (noted.isEmpty()) {
            Text(
                text = stringResource(R.string.habit_detail_shelf_jar_no_notes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        SlipList(state = state, locale = locale, modifier = Modifier.padding(top = 20.dp))
    }
}

/** 어떤 습관의 병이었는지가 먼저다. 몇 번째 병인지는 기간과 함께 작게 둔다 (2026-12-15). */
@Composable
private fun SlipsTitle(
    state: HabitDetailState,
    jarIndex: Int,
    dateFormat: DateTimeFormatter,
    modifier: Modifier = Modifier,
) {
    val drops = state.openShelfJarDrops
    val zone = state.zone
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        state.subtitle?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val jarName = stringResource(R.string.habit_detail_shelf_jar_title, jarIndex + 1)
        val range = drops.takeIf { it.isNotEmpty() }?.let {
            val first = dateFormat.format(it.first().droppedAt.atZone(zone))
            val last = dateFormat.format(it.last().droppedAt.atZone(zone))
            stringResource(R.string.habit_detail_shelf_jar_range, first, last)
        }
        Text(
            text = listOfNotNull(jarName, range).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/** 메모가 있는 구슬만, 병 안의 순서(0부터)와 함께. 메모 없는 구슬도 순서에는 센다. */
private fun notedDrops(drops: List<BeadDrop>): List<IndexedValue<BeadDrop>> =
    drops.withIndex().filter { !it.value.note.isNullOrBlank() }

/** 메모 있는 구슬마다 종이 조각 한 장. 날짜는 기기 언어 형식으로 만든다. */
@Composable
private fun SlipList(state: HabitDetailState, locale: Locale, modifier: Modifier = Modifier) {
    val zone = state.zone
    val noted = notedDrops(state.openShelfJarDrops)
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, SLIP_DATE_SKELETON), locale)
    }
    // 함께 채운 병이면 담은 사람의 색, 혼자 채운 병이면 차례의 색
    val colors = state.shared?.let {
        SharedJar.beadColors(state.openShelfJarDrops, it.members, fallback = state.beadStyle.colorAt(0))
    } ?: state.beadStyle.colorsFor(state.openShelfJarDrops.size)
    Column(verticalArrangement = Arrangement.spacedBy(SLIP_GAP), modifier = modifier) {
        noted.forEachIndexed { slipIndex, (dropIndex, drop) ->
            PaperSlip(
                date = dateFormat.format(drop.droppedAt.atZone(zone)),
                note = drop.note.orEmpty(),
                ordinal = dropIndex + 1,
                beadColor = colors[dropIndex],
                seed = drop.id.hashCode(),
                tilt = if (slipIndex % 2 == 0) -SLIP_TILT else SLIP_TILT,
            )
        }
    }
}

/** 이 쪽지들이 나온 병: 선반과 같은 봉인한 병. */
@Composable
private fun SealedJarHeader(state: HabitDetailState, modifier: Modifier = Modifier) {
    val capacity = state.jarSize.beads
    val pile by produceState<SettledPile?>(initialValue = null, capacity) {
        value = settledPile(capacity, capacity)
    }
    Box(modifier = modifier.width(HEADER_JAR_WIDTH).height(HeaderSlotHeight)) {
        pile?.let {
            JarStill(
                beadCount = capacity,
                beadStyle = state.beadStyle,
                capacity = capacity,
                sealed = true,
                pile = it,
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(HEADER_JAR_WIDTH)
                    .offset(y = -HeaderJarTopGap),
            )
        }
    }
}

private const val DATE_SKELETON = "yMMMd"
private const val SLIP_DATE_SKELETON = "MMMd"
private const val SLIP_TILT = 0.8f
private const val STILL_ASPECT = 300f / 220f
private val SLIP_GAP = 10.dp
private val HEADER_JAR_WIDTH = 96.dp
private val HeaderJarHeight = HEADER_JAR_WIDTH * STILL_ASPECT
private val HeaderJarTopGap = HeaderJarHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val HeaderSlotHeight = HeaderJarHeight * JarSceneLayout.JAR_HEIGHT_FRACTION + 4.dp

@androidx.compose.ui.tooling.preview.Preview
@Composable
internal fun FortuneSlipsPreview() {
    com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme {
        FortuneSlipsContent(
            state = HabitDetailState(
                isLoading = false,
                title = "Read every day",
                subtitle = "A few pages on the way to work",
                drops = previewJarDrops(),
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
