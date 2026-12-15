package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.BeadDrop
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
        FortuneCookie()
        Text(
            text = stringResource(R.string.habit_detail_shelf_jar_title, jarIndex + 1),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (drops.isNotEmpty()) {
            val first = dateFormat.format(drops.first().droppedAt.atZone(zone))
            val last = dateFormat.format(drops.last().droppedAt.atZone(zone))
            Text(
                text = if (first == last) first else stringResource(R.string.habit_detail_shelf_jar_range, first, last),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pluralStringResource(R.plurals.habit_detail_shelf_jar_notes, noted.size, noted.size, drops.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (noted.isEmpty()) {
            Text(
                text = stringResource(R.string.habit_detail_shelf_jar_no_notes),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 24.dp),
            )
            Text(
                text = stringResource(R.string.habit_detail_shelf_jar_no_notes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
        }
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

/** 포춘쿠키: 종이 끝이 살짝 삐져나온 반달 모양의 쿠키. */
@Composable
private fun FortuneCookie(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(COOKIE_WIDTH, COOKIE_HEIGHT)) { drawCookie() }
}

private fun DrawScope.drawCookie() {
    val w = size.width
    val h = size.height
    // 반달 모양 몸통: 위는 볼록, 아래는 안으로 살짝 휜 접힌 가장자리
    val body = Path().apply {
        moveTo(w * BODY_LEFT, h * BODY_BASE)
        cubicTo(w * BODY_LEFT, h * BODY_TOP, w * BODY_RIGHT, h * BODY_TOP, w * BODY_RIGHT, h * BODY_BASE)
        quadraticTo(w * BODY_MID, h * BODY_DIP, w * BODY_LEFT, h * BODY_BASE)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(CookieLight, CookieDark)))
    // 접힌 안쪽 그늘
    val fold = Path().apply {
        moveTo(w * FOLD_LEFT, h * BODY_BASE)
        quadraticTo(w * BODY_MID, h * FOLD_TOP, w * FOLD_RIGHT, h * BODY_BASE)
        quadraticTo(w * BODY_MID, h * BODY_DIP, w * FOLD_LEFT, h * BODY_BASE)
        close()
    }
    drawPath(fold, CookieFold)
    // 삐져나온 종이 조각 (쿠키 앞, 오른쪽 아래)
    rotate(PAPER_TIP_ANGLE, pivot = Offset(w * PAPER_X, h * PAPER_Y)) {
        drawRoundRect(
            color = PaperColor,
            topLeft = Offset(w * PAPER_X, h * PAPER_Y),
            size = Size(w * PAPER_LENGTH, h * PAPER_THICKNESS),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f),
        )
        drawRoundRect(
            color = CookieDark.copy(alpha = PAPER_EDGE_ALPHA),
            topLeft = Offset(w * PAPER_X, h * PAPER_Y),
            size = Size(w * PAPER_LENGTH, h * PAPER_THICKNESS),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f),
        )
    }
}

private const val DATE_SKELETON = "MMMd"
private const val SLIP_DATE_SKELETON = "yMMdd"
private const val SLIP_TIME_SKELETON = "jm"
private const val SLIP_DATE_TIME_SEPARATOR = " · "
private const val SLIP_TILT = 1.6f
private const val PAPER_EDGE_ALPHA = 0.35f
private const val PAPER_TIP_ANGLE = 14f
private const val PAPER_X = 0.6f
private const val PAPER_Y = 0.58f
private const val PAPER_LENGTH = 0.4f
private const val PAPER_THICKNESS = 0.18f
private const val BODY_LEFT = 0.04f
private const val BODY_RIGHT = 0.92f
private const val BODY_MID = 0.48f
private const val BODY_TOP = -0.1f
private const val BODY_BASE = 0.68f
private const val BODY_DIP = 0.98f
private const val FOLD_LEFT = 0.2f
private const val FOLD_RIGHT = 0.76f
private const val FOLD_TOP = 0.36f
private val SLIP_GAP = 12.dp
private val COOKIE_WIDTH = 72.dp
private val COOKIE_HEIGHT = 44.dp
private val CookieLight = Color(0xFFE9C998)
private val CookieDark = Color(0xFFCF9F68)
private val CookieFold = Color(0xFFB98650).copy(alpha = 0.45f)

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
