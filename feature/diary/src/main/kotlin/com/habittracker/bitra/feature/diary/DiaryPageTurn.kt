package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import java.time.LocalDate

/** 날짜 오른쪽의 꺾쇠 두 개: 읽기 모드에서 앞뒤에 쓴 글로 넘긴다 (글이 없는 날은 건너뛴다). 이어진 글이 없으면 두지 않는다. */
@Composable
internal fun PageTurns(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.older == null && state.newer == null) return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_older_entry),
            enabled = state.older != null,
            onClick = { onIntent(DiaryEditorIntent.TurnToOlder) },
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.diary_newer_entry),
            enabled = state.newer != null,
            onClick = { onIntent(DiaryEditorIntent.TurnToNewer) },
        )
    }
}

/** 종이를 옆으로 밀어 넘긴다. 책처럼 오른쪽으로 밀면 앞서 쓴 글, 왼쪽으로 밀면 뒤에 쓴 글이다. */
internal fun Modifier.turnsPages(onIntent: (DiaryEditorIntent) -> Unit): Modifier = pointerInput(onIntent) {
    val far = TurnDistance.toPx()
    var dragged = 0f
    detectHorizontalDragGestures(
        onDragStart = { dragged = 0f },
        onDragEnd = {
            if (dragged > far) onIntent(DiaryEditorIntent.TurnToOlder)
            if (dragged < -far) onIntent(DiaryEditorIntent.TurnToNewer)
        },
    ) { change, amount ->
        change.consume()
        dragged += amount
    }
}

/** 빈 종이에 흐리게 적힌 물음. 오늘이면 날마다 다른 물음으로 첫 줄을 돕고, 지난 날이면 그날을 묻는다. */
@Composable
internal fun writingHint(date: LocalDate, isToday: Boolean): String {
    val questions = stringArrayResource(R.array.diary_questions)
    return if (isToday) questions[date.dayOfYear % questions.size] else stringResource(R.string.diary_hint_past)
}

private val TurnDistance = 64.dp
