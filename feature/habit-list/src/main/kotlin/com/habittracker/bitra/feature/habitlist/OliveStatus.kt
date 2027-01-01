package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.domain.OliveGrowth

/** 올리브나무 둘레에 더하는 눌림 여유 (나무 그림 밖 가장자리까지 누르기 쉽게). */
internal val OliveTapMargin = 12.dp

/**
 * 올리브나무 그림 자리만 눌린다 (2026-12-17). 그림이 가로로 넓은 상자를 채우므로 빈 벽을 눌러 열리지 않게
 * [bounds] 로 나무가 선 자리만 정한다. 화면 읽기에는 누를 수 있는 단추로 알린다.
 */
internal fun Modifier.oliveTappable(
    key: Any,
    description: String,
    bounds: Density.(IntSize) -> Rect,
    onOpen: () -> Unit,
): Modifier = this
    .pointerInput(key) { detectTapGestures { if (bounds(size).contains(it)) onOpen() } }
    .semantics {
        contentDescription = description
        role = Role.Button
        onClick { onOpen(); true }
    }

@Composable
internal fun oliveDescription(stage: Int): String =
    stringResource(R.string.habit_list_olive_description, stage + 1)

/**
 * 올리브나무를 누르면 뜨는 창 (2027-01-01 다시 만듦). 앞으로의 모습을 알려 주지 않고 궁금하게 둔다: 지금 나무 곁의 벽에는
 * 다음에 크게 달라질 나무의 그림자가 먼저 비치고, 글은 그 낌새 한 줄이다. 단계 이름과 전체 단계 수는 적지 않는다.
 */
@Composable
internal fun OliveStatusDialog(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Dialog(onDismissRequest = onDismiss) { OliveStatusContent(activeHours, onDismiss, modifier) }
}

@Composable
internal fun OliveStatusContent(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val stage = OliveGrowth.stage(activeHours)
    val ahead = oliveAhead(stage)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.widthIn(max = OliveCardWidth).fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            OliveScene(
                stage = stage,
                height = StatusSceneHeight,
                treeAt = if (ahead == null) 0.5f else TREE_AT,
                ahead = ahead,
            )
            Text(
                text = stringResource(ahead?.let(::oliveHint) ?: R.string.habit_list_olive_raised),
                style = MaterialTheme.typography.titleLarge,
                color = OliveInk.now,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = CardSide).padding(top = 26.dp),
            )
            NextLook(activeHours, modifier = Modifier.padding(horizontal = CardSide).padding(top = 18.dp))
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier.padding(start = CardSide, end = CardSide, top = 24.dp, bottom = CardSide),
            )
        }
    }
}

/** 다음 모습까지 온 만큼의 실과 남은 수. 다 자랐으면 처음부터 함께한 나무라는 한 줄뿐이다. */
@Composable
private fun NextLook(activeHours: Int, modifier: Modifier = Modifier) {
    val remaining = OliveGrowth.hoursToNext(activeHours)
    if (remaining == null) {
        Text(
            text = stringResource(R.string.habit_list_olive_change_complete),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = modifier,
        )
    } else {
        VisitsLeft(remaining, OliveGrowth.progressToNext(activeHours), modifier)
    }
}

@Composable
private fun VisitsLeft(remaining: Int, progress: Float, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        ProgressThread(progress)
        Text(
            text = pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining),
            style = MaterialTheme.typography.bodyLarge,
            color = OliveInk.now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(R.string.habit_list_olive_rule),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** 실에 꿴 구슬 하나가 속이 빈 다음 자리로 다가간다. */
@Composable
private fun ProgressThread(progress: Float) {
    val passed = BitraAccent.now
    val rest = ThreadAhead.now
    Canvas(modifier = Modifier.size(ThreadLength, BeadSize)) {
        val radius = size.height / 2f
        val stroke = ThreadWidth.toPx()
        val end = size.width - radius
        val now = radius + (end - radius * THREAD_GAP - radius) * progress
        drawLine(rest, Offset(now, radius), Offset(end - radius, radius), stroke)
        drawLine(passed, Offset(0f, radius), Offset(now, radius), stroke)
        drawCircle(passed, radius = radius - stroke, center = Offset(now, radius))
        drawCircle(rest, radius = radius - stroke, center = Offset(end, radius), style = Stroke(stroke))
    }
}

/** [stage] 다음에 크게 달라지는 단계. 다 자랐으면 null. */
internal fun oliveAhead(stage: Int): Int? = OliveMilestones.firstOrNull { it > stage }

/** 그 단계를 짐작하게 하는 한 줄. 무엇이 올지는 말하지 않는다. */
internal fun oliveHint(milestone: Int): Int = HINTS.getValue(milestone)

private val HINTS = mapOf(
    3 to R.string.habit_list_olive_hint_branches,
    6 to R.string.habit_list_olive_hint_trunk,
    7 to R.string.habit_list_olive_hint_flowers,
    12 to R.string.habit_list_olive_hint_fruit,
    13 to R.string.habit_list_olive_hint_ripe,
    16 to R.string.habit_list_olive_hint_pot,
    17 to R.string.habit_list_olive_hint_full,
    20 to R.string.habit_list_olive_hint_complete,
)

/** 올리브나무 팝업 두 개의 최대 폭. */
internal val OliveCardWidth = 400.dp
internal val CardSide = 24.dp
private val StatusSceneHeight = 286.dp
private val OliveInk = DayNight(Color(0xFF302923), NightTones.Ink)

private val ThreadAhead = DayNight(Color(0xFFD8CFC3), Color(0xFF8F8880))
private val ThreadLength = 168.dp
private val ThreadWidth = 1.5.dp
private val BeadSize = 11.dp

/** 다 왔을 때 구슬이 빈 자리 바로 앞에 멈추게 띄우는 거리 (반지름의 배수). */
private const val THREAD_GAP = 2f

/** 오른쪽 벽에 그림자가 비치도록 나무는 왼쪽으로 비켜선다. */
private const val TREE_AT = 0.27f
