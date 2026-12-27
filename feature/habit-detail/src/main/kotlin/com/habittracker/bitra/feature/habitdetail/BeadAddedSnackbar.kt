package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.ToastFill
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.roundToInt

/**
 * 구슬을 담은 직후 날짜 아래에서 위→아래로 내려오는 스낵바 "N번째 구슬이 추가되었습니다 | 메모 남기기 | 되돌리기" (2026-12-21 시안).
 * 자동으로 닫히지 않는다: 닫히면 메모도 되돌리기도 못 하기 때문이다. 다시 담거나 되돌리거나 메모 창을 열거나 화면을 떠나면 사라진다.
 * 위로 밀면 그 자리에서 치운다 (2026-12-27 사용자 요청).
 * 토스트와 같은 크림 바탕(`ToastFill`)에 투명도를 살짝 주고(92%), 좌우 여백은 아래 버튼과 같다(2026-12-21).
 * 시트 안에 두면 선반을 밀어 시트가 스크롤되므로(2026-12-03) 시트 위에 띄운다.
 */
@Composable
internal fun BeadAddedSnackbar(
    visible: Boolean,
    color: BeadColor,
    onAddNote: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        SwipeUpToDismiss(visible = visible, onDismiss = onDismiss) {
            SnackbarRow(color = color, onAddNote = onAddNote, onUndo = onUndo, onDismiss = onDismiss)
        }
    }
}

@Composable
private fun SnackbarRow(
    color: BeadColor,
    onAddNote: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SnackbarSideMargin)
            .shadow(SnackbarShadow, RoundedCornerShape(SnackbarCorner))
            .background(ToastFill.copy(alpha = SNACKBAR_FILL_ALPHA), RoundedCornerShape(SnackbarCorner))
            .padding(start = 16.dp, end = 2.dp, top = 1.dp, bottom = 1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                // 밀 수 없는 화면 읽기 사용자도 치울 수 있게 한다
                dismiss {
                    onDismiss()
                    true
                }
            },
    ) {
        BeadDot(color = color, size = BeadDotSize)
        Text(
            text = stringResource(R.string.habit_detail_added_snackbar),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = SnackbarTextSize),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp, end = 2.dp),
        )
        BitraTextButton(
            text = stringResource(R.string.habit_detail_add_note),
            onClick = onAddNote,
            compact = true,
        )
        Spacer(
            modifier = Modifier
                .width(1.dp)
                .height(16.dp)
                .background(SnackbarDivider),
        )
        BitraTextButton(
            text = stringResource(R.string.habit_detail_undo),
            onClick = onUndo,
            compact = true,
        )
    }
}

/** 손가락을 따라 위로만 움직인다. 조금 넘게 밀거나 빠르게 튕기면 치우고, 덜 밀었으면 제자리로 돌아온다. */
@Composable
private fun SwipeUpToDismiss(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var lifted by remember { mutableFloatStateOf(0f) }
    val distance = with(LocalDensity.current) { DismissDistance.toPx() }
    val flick = with(LocalDensity.current) { DismissFlick.toPx() }
    // 치워지는 동안 구슬을 다시 담으면 같은 안내가 제자리로 내려온다
    LaunchedEffect(visible) { if (visible) lifted = 0f }
    Box(
        modifier = modifier
            .offset { IntOffset(0, lifted.roundToInt()) }
            .draggable(
                state = rememberDraggableState { delta -> lifted = (lifted + delta).coerceAtMost(0f) },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (lifted < -distance || velocity < -flick) {
                        onDismiss()
                    } else {
                        animate(initialValue = lifted, targetValue = 0f) { value, _ -> lifted = value }
                    }
                },
            ),
    ) {
        content()
    }
}

/** 이만큼 위로 밀거나, 1초에 이만큼 가는 빠르기로 튕기면 치운다. */
private val DismissDistance = 20.dp
private val DismissFlick = 300.dp

/** 아래 "구슬 담기" 버튼과 같은 좌우 여백(시트 24dp). */
private val SnackbarSideMargin = 24.dp
private val SnackbarTextSize = 13.textDp
private val SnackbarCorner = 16.dp
private val SnackbarShadow = 4.dp
private const val SNACKBAR_FILL_ALPHA = 0.92f
private val SnackbarDivider = Color(0xFFD9CDBA)
private val BeadDotSize = 10.dp

@Preview(widthDp = 360, heightDp = 120)
@Composable
internal fun BeadAddedSnackbarPreview() {
    HabitTrackerTheme {
        BeadAddedSnackbar(
            visible = true,
            color = BeadColor.WOOD,
            onAddNote = {},
            onUndo = {},
            onDismiss = {},
            modifier = Modifier.padding(vertical = 24.dp),
        )
    }
}
