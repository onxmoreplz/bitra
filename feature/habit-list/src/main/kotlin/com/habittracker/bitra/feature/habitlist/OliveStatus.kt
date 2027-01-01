package com.habittracker.bitra.feature.habitlist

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
import com.habittracker.bitra.core.designsystem.component.OliveStages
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
    stringResource(R.string.habit_list_olive_description, stage + 1, OliveStages.COUNT)

/** 올리브나무 성장 현황 (2026-12-26 다시 만듦): 방에 선 지금 나무와 이름, 묘목부터 다 자란 나무까지의 길, 다음 단계까지 남은 것. */
@Composable
internal fun OliveStatusDialog(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Dialog(onDismissRequest = onDismiss) { OliveStatusContent(activeHours, onDismiss, modifier) }
}

@Composable
internal fun OliveStatusContent(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val stage = OliveGrowth.stage(activeHours)
    val remaining = OliveGrowth.hoursToNext(activeHours)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.widthIn(max = OliveCardWidth).fillMaxWidth(),
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            OliveScene(stage = stage, height = StatusSceneHeight, treeAt = TREE_AT) {
                StageTitle(stage, modifier = Modifier.padding(start = CardSide, top = 26.dp))
            }
            OliveTimeline(
                stage = stage,
                progress = OliveGrowth.progressToNext(activeHours),
                modifier = Modifier.padding(horizontal = 8.dp).padding(top = 22.dp),
            )
            NextStage(remaining, modifier = Modifier.padding(horizontal = CardSide).padding(top = 20.dp))
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier.padding(start = CardSide, end = CardSide, top = 24.dp, bottom = CardSide),
            )
        }
    }
}

/** 벽의 빈 왼쪽 위에 적는 이름과 단계. */
@Composable
private fun StageTitle(stage: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(TITLE_WIDTH)) {
        Text(
            text = stringResource(oliveStageName(stage)),
            style = MaterialTheme.typography.headlineMedium,
            color = OliveInk.now,
        )
        Text(
            text = stringResource(R.string.habit_list_olive_stage, stage + 1, OliveStages.COUNT),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** 다음 단계까지 남은 수와, 어떻게 자라는지. */
@Composable
private fun NextStage(remaining: Int?, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (remaining == null) {
                stringResource(R.string.habit_list_olive_full)
            } else {
                pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining)
            },
            style = MaterialTheme.typography.titleMedium,
            color = OliveInk.now,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                if (remaining == null) R.string.habit_list_olive_rule_full else R.string.habit_list_olive_rule,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** 성장 시안의 구간 이름. [stage] 는 0부터다. */
private val STAGE_NAMES = listOf(
    0 to R.string.habit_list_olive_name_sapling,
    3 to R.string.habit_list_olive_name_branching,
    6 to R.string.habit_list_olive_name_young,
    9 to R.string.habit_list_olive_name_lush,
    12 to R.string.habit_list_olive_name_fruit,
    16 to R.string.habit_list_olive_name_mature,
    20 to R.string.habit_list_olive_name_complete,
)

internal fun oliveStageName(stage: Int): Int = STAGE_NAMES.last { stage >= it.first }.second

/** 이름이 바뀌는 단계들. [OliveTimeline] 의 작은 나무가 서는 자리다. */
internal val OliveNamedStages: List<Int> = STAGE_NAMES.map { it.first }

/** 올리브나무 팝업 두 개의 최대 폭. */
internal val OliveCardWidth = 400.dp
internal val CardSide = 24.dp
private val StatusSceneHeight = 286.dp
private val OliveInk = DayNight(Color(0xFF302923), NightTones.Ink)

/** 이름이 왼쪽 벽에 놓이도록 나무는 오른쪽으로 비켜선다. */
private const val TREE_AT = 0.66f
private const val TITLE_WIDTH = 0.5f
