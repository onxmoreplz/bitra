package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.toastSurface
import kotlinx.coroutines.delay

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

/**
 * 앱을 열었더니 올리브나무가 자랐을 때 머리줄 아래에 잠깐 뜨는 알림 (2026-12-17). 누르면 성장 현황을 연다.
 * 몇 초 뒤 저절로 사라진다.
 */
@Composable
internal fun OliveGrowthNotice(
    stage: Int,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var shown by remember(stage) { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(stage) {
        shown = true
        delay(NOTICE_MILLIS)
        shown = false
        delay(NOTICE_FADE_MILLIS)
        currentOnDismiss()
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .toastSurface(NoticeShape)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.habit_list_olive_grew),
                style = MaterialTheme.typography.labelLarge,
                color = BitraButtonInk,
            )
            BitraIconImage(
                icon = BitraIcon.Chevron,
                tint = BookInkSoft,
                size = 14.dp,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

/** 올리브나무 성장 현황: 지금 단계와 다음 단계까지 남은 시간대 수, 자라는 규칙. */
@Composable
internal fun OliveStatusDialog(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val stage = OliveGrowth.stage(activeHours)
    val remaining = OliveGrowth.hoursToNext(activeHours)
    val next = if (remaining == null) {
        stringResource(R.string.habit_list_olive_full)
    } else {
        pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining)
    }
    BitraAlertDialog(
        title = stringResource(R.string.habit_list_olive_title),
        message = listOf(
            stringResource(R.string.habit_list_olive_stage, stage + 1, OliveStages.COUNT),
            next,
            stringResource(R.string.habit_list_olive_how),
        ).joinToString(separator = "\n\n"),
        confirmText = stringResource(R.string.habit_list_olive_ok),
        onConfirm = onDismiss,
        modifier = modifier,
    )
}

private const val NOTICE_MILLIS = 5000L
private const val NOTICE_FADE_MILLIS = 300L
private val NoticeShape = RoundedCornerShape(24.dp)
