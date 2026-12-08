package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.BeadDrop
import java.time.format.DateTimeFormatter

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
        containerColor = MaterialTheme.colorScheme.background,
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
    val noted = drops.filter { !it.note.isNullOrBlank() }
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
                text = stringResource(R.string.habit_detail_shelf_jar_range, first, last),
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(SLIP_GAP), modifier = Modifier.padding(top = 20.dp)) {
            noted.forEachIndexed { index, drop ->
                PaperSlip(
                    date = dateFormat.format(drop.droppedAt.atZone(zone)),
                    note = drop.note.orEmpty(),
                    tilt = if (index % 2 == 0) -SLIP_TILT else SLIP_TILT,
                )
            }
        }
    }
}

/** 종이 조각 한 장: 아주 옅은 크림색 종이에 날짜는 작게, 메모는 가운데에. 장마다 살짝 기울여 손으로 꺼낸 느낌을 낸다. */
@Composable
private fun PaperSlip(date: String, note: String, tilt: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(SLIP_CORNER)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .rotate(tilt)
            .fillMaxWidth()
            .background(PaperColor, shape)
            .border(1.dp, PaperEdge, shape)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = note,
            style = MaterialTheme.typography.titleMedium,
            color = PaperInk,
            textAlign = TextAlign.Center,
        )
        Text(
            text = date,
            style = MaterialTheme.typography.labelSmall,
            color = PaperInk.copy(alpha = DATE_ALPHA),
            modifier = Modifier.padding(top = 6.dp),
        )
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
    // 삐져나온 종이 조각
    rotate(PAPER_TIP_ANGLE, pivot = Offset(w * PAPER_X, h * PAPER_Y)) {
        drawRoundRect(
            color = PaperColor,
            topLeft = Offset(w * PAPER_X, h * PAPER_Y),
            size = Size(w * PAPER_LENGTH, h * PAPER_THICKNESS),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f),
        )
    }
    // 쿠키 몸통과 접힌 자리
    drawOval(
        brush = Brush.verticalGradient(listOf(CookieLight, CookieDark)),
        topLeft = Offset(0f, h * BODY_TOP),
        size = Size(w * BODY_WIDTH, h * BODY_HEIGHT),
    )
    drawOval(
        color = CookieFold,
        topLeft = Offset(w * FOLD_X, h * FOLD_TOP),
        size = Size(w * FOLD_WIDTH, h * FOLD_HEIGHT),
    )
}

private const val DATE_SKELETON = "MMMd"
private const val DATE_ALPHA = 0.6f
private const val SLIP_TILT = 1.2f
private const val PAPER_TIP_ANGLE = 14f
private const val PAPER_X = 0.62f
private const val PAPER_Y = 0.5f
private const val PAPER_LENGTH = 0.4f
private const val PAPER_THICKNESS = 0.2f
private const val BODY_TOP = 0.1f
private const val BODY_WIDTH = 0.82f
private const val BODY_HEIGHT = 0.8f
private const val FOLD_X = 0.14f
private const val FOLD_TOP = 0.3f
private const val FOLD_WIDTH = 0.54f
private const val FOLD_HEIGHT = 0.5f
private val SLIP_GAP = 12.dp
private val SLIP_CORNER = 4.dp
private val COOKIE_WIDTH = 72.dp
private val COOKIE_HEIGHT = 44.dp
private val PaperColor = Color(0xFFFFFCF4)
private val PaperEdge = Color(0xFFE9DFCB)
private val PaperInk = Color(0xFF4A3B2D)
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
