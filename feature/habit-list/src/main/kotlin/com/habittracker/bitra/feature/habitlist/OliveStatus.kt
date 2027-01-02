package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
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
 * 올리브나무를 누르면 뜨는 창 (2027-01-02 사용자 시안). 가운데에 선 나무 위로 지금이 몇 단계인지 크게 적고, 아래에는 스물한
 * 단계 가운데 어디쯤인지 보이는 선과 얼마나 더 열면 자라는지 한 줄만 둔다. 벽에는 다음에 크게 달라질 나무의 그림자가 비친다.
 */
@Composable
internal fun OliveStatusDialog(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Dialog(onDismissRequest = onDismiss) { OliveStatusContent(activeHours, onDismiss, modifier) }
}

@Composable
internal fun OliveStatusContent(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val stage = OliveGrowth.stage(activeHours)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.widthIn(max = OliveCardWidth).fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            OliveScene(stage = stage, ahead = oliveAhead(stage)) {
                OliveStageMark(stage)
                BitraIconButton(
                    icon = BitraIcon.Close,
                    contentDescription = stringResource(R.string.habit_list_olive_close),
                    onClick = onDismiss,
                    tint = OliveInk.now,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = CloseTop, end = CloseEnd),
                )
            }
            NextStage(
                activeHours = activeHours,
                modifier = Modifier.padding(horizontal = CardSide).padding(top = 30.dp, bottom = 34.dp),
            )
        }
    }
}

/** 그림 왼쪽 위의 비치는 흰 알약에 적는 "8 / 21단계". 단계 수가 한눈에 들어오게 크게 적는다. */
@Composable
internal fun OliveStageMark(stage: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .padding(start = MarkSide, top = MarkSide)
            .background(MarkPlate.now, CircleShape)
            .padding(horizontal = 18.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = (stage + 1).toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = MarkNumber, lineHeight = MarkLine),
            color = OliveInk.now,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = stringResource(R.string.habit_list_olive_total, OliveGrowth.STAGES),
            style = MaterialTheme.typography.bodyLarge,
            color = OliveInk.now,
            modifier = Modifier.alignByBaseline().padding(start = 5.dp),
        )
    }
}

/** 지금 자리를 보이는 선과, 다음 단계까지 어떻게 하면 되는지. 다 자랐으면 처음부터 함께한 나무라는 말뿐이다. */
@Composable
private fun NextStage(activeHours: Int, modifier: Modifier = Modifier) {
    val remaining = OliveGrowth.hoursToNext(activeHours)
    // 다음 단계까지 온 만큼도 점을 밀어, 열 때마다 조금씩 나아간 것이 보인다
    val within = if (remaining == null) 0f else OliveGrowth.progressToNext(activeHours)
    val here = (OliveGrowth.stage(activeHours) + within) / (OliveGrowth.STAGES - 1)
    val walked = remember { Animatable(0f) }
    LaunchedEffect(here) { walked.animateTo(here, tween(WALK_MILLIS, easing = FastOutSlowInEasing)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        OliveStageLine(position = { walked.value })
        Text(
            text = if (remaining == null) {
                stringResource(R.string.habit_list_olive_raised)
            } else {
                // 마지막 단계는 OliveGrowth.STAGES 이고, 화면의 단계는 1부터 센다
                val next = OliveGrowth.stage(activeHours) + 2
                pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining, next)
            },
            style = MaterialTheme.typography.titleLarge,
            color = OliveInk.now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 26.dp),
        )
        Text(
            text = stringResource(
                if (remaining == null) R.string.habit_list_olive_change_complete else R.string.habit_list_olive_rule,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** [stage] 다음에 모습이 크게 달라지는 단계: 가지·줄기·꽃·초록 열매·검은 열매·큰 화분·가득한 열매·완성. 다 자랐으면 null. */
internal fun oliveAhead(stage: Int): Int? = OliveMilestones.firstOrNull { it > stage }

private val OliveMilestones = listOf(3, 6, 7, 12, 13, 16, 17, 20)

/** 올리브나무 팝업 두 개의 최대 폭. */
internal val OliveCardWidth = 400.dp
internal val CardSide = 24.dp
private val OliveInk = DayNight(Color(0xFF302923), NightTones.Ink)

/** 단계를 적는 알약의 바탕. 뒤의 벽이 옅게 비친다. */
private val MarkPlate = DayNight(Color(0xCCFFFFFF), Color(0xCC56524E))

private val MarkSide = 16.dp
private val MarkNumber = 34.textDp
private val MarkLine = 40.textDp
private val CloseTop = 14.dp
private val CloseEnd = 10.dp
private const val WALK_MILLIS = 650
