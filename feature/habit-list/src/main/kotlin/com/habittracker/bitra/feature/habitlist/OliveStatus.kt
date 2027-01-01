package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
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
 * 올리브나무를 누르면 뜨는 창 (2027-01-01 사용자 요청으로 쉽게 고침). 그림 안에 지금이 몇 단계인지 적고, 아래에는 가지에 잎이
 * 찬 만큼([OliveSprig])과 얼마나 더 열면 자라는지를 말로 풀어 쓴다. 벽에는 다음에 크게 달라질 나무의 그림자가 비친다.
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
            ) { OliveStageMark(stage) }
            NextStage(activeHours, modifier = Modifier.padding(horizontal = CardSide).padding(top = 24.dp))
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier.padding(start = CardSide, end = CardSide, top = 24.dp, bottom = CardSide),
            )
        }
    }
}

/** 그림 왼쪽 위에 적는 "8 / 21단계". */
@Composable
internal fun OliveStageMark(stage: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier.padding(start = CardSide, top = MarkTop).semantics(mergeDescendants = true) {}) {
        Text(
            text = (stage + 1).toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = MarkNumber, lineHeight = MarkNumber),
            color = OliveInk.now,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = stringResource(R.string.habit_list_olive_total, OliveGrowth.STAGES),
            style = MaterialTheme.typography.bodyMedium,
            color = OliveInk.now.copy(alpha = MARK_SOFT),
            modifier = Modifier.alignByBaseline().padding(start = 5.dp),
        )
    }
}

/** 가지에 찬 잎과, 다음 단계까지 어떻게 하면 되는지. 다 자랐으면 처음부터 함께한 나무라는 말뿐이다. */
@Composable
private fun NextStage(activeHours: Int, modifier: Modifier = Modifier) {
    val remaining = OliveGrowth.hoursToNext(activeHours)
    val progress = if (remaining == null) 1f else OliveGrowth.progressToNext(activeHours)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        OliveSprig(progress)
        Text(
            text = stringResource(if (remaining == null) R.string.habit_list_olive_raised else oliveMood(progress)),
            style = MaterialTheme.typography.titleLarge,
            color = OliveInk.now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 18.dp),
        )
        Text(
            text = if (remaining == null) {
                stringResource(R.string.habit_list_olive_change_complete)
            } else {
                // 마지막 단계는 OliveGrowth.STAGES 이고, 화면의 단계는 1부터 센다
                val next = OliveGrowth.stage(activeHours) + 2
                pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining, next)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = OliveInk.now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        if (remaining != null) {
            Text(
                text = stringResource(R.string.habit_list_olive_rule),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** 지금 단계에서 온 만큼을 말로. */
private fun oliveMood(progress: Float): Int = when {
    progress < EARLY -> R.string.habit_list_olive_mood_early
    progress < NEARLY -> R.string.habit_list_olive_mood_growing
    else -> R.string.habit_list_olive_mood_nearly
}

/** [stage] 다음에 모습이 크게 달라지는 단계: 가지·줄기·꽃·초록 열매·검은 열매·큰 화분·가득한 열매·완성. 다 자랐으면 null. */
internal fun oliveAhead(stage: Int): Int? = OliveMilestones.firstOrNull { it > stage }

private val OliveMilestones = listOf(3, 6, 7, 12, 13, 16, 17, 20)

/** 올리브나무 팝업 두 개의 최대 폭. */
internal val OliveCardWidth = 400.dp
internal val CardSide = 24.dp
private val StatusSceneHeight = 286.dp
private val OliveInk = DayNight(Color(0xFF302923), NightTones.Ink)

private val MarkTop = 18.dp
private val MarkNumber = 38.textDp
private const val MARK_SOFT = 0.72f
private const val EARLY = 0.34f
private const val NEARLY = 0.75f

/** 오른쪽 벽에 그림자가 비치도록 나무는 왼쪽으로 비켜선다. */
private const val TREE_AT = 0.27f
