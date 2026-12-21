package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.toastSurface
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor

/**
 * 구슬을 담은 직후 화면 아래에 뜨는 스낵바 "N번째 구슬이 추가되었습니다 | 메모 남기기 | 되돌리기" (2026-12-21 시안).
 * 자동으로 닫히지 않는다: 닫히면 메모도 되돌리기도 못 하기 때문이다. 다시 담거나 되돌리거나 메모 창을 열거나 화면을 떠나면 사라진다.
 * 시트 안에 두면 선반을 밀어 시트가 스크롤되므로(2026-12-03) 시트 위에 띄운다.
 */
@Composable
internal fun BeadAddedSnackbar(
    visible: Boolean,
    ordinal: String,
    color: BeadColor,
    onAddNote: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SnackbarSideMargin)
                .toastSurface(RoundedCornerShape(SnackbarCorner))
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            BeadDot(color = color)
            Text(
                text = stringResource(R.string.habit_detail_added_snackbar, ordinal),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 14.dp, end = 8.dp),
            )
            SnackbarAction(
                text = stringResource(R.string.habit_detail_add_note),
                color = BitraWalnut,
                onClick = onAddNote,
            )
            Spacer(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(SnackbarDivider),
            )
            SnackbarAction(
                text = stringResource(R.string.habit_detail_undo),
                color = SnackbarSubInk,
                onClick = onUndo,
            )
        }
    }
}

@Composable
private fun BeadDot(color: BeadColor, modifier: Modifier = Modifier) {
    val (light, dark) = if (color == BeadColor.WOOD) WoodDot else WhiteDot
    Spacer(
        modifier = modifier
            .size(BeadDotSize)
            .background(
                Brush.radialGradient(
                    colors = listOf(light, dark),
                    center = Offset(x = BEAD_DOT_HIGHLIGHT, y = BEAD_DOT_HIGHLIGHT),
                    radius = BEAD_DOT_RADIUS,
                ),
                CircleShape,
            ),
    )
}

@Composable
private fun SnackbarAction(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    )
}

private val SnackbarSideMargin = 20.dp
private val SnackbarCorner = 16.dp
private val SnackbarDivider = Color(0xFFD9CDBA)
private val SnackbarSubInk = Color(0xFF94806C)
private val BeadDotSize = 32.dp
private const val BEAD_DOT_HIGHLIGHT = 38f
private const val BEAD_DOT_RADIUS = 70f
private val WoodDot = Color(0xFFE6CDAA) to Color(0xFFB08A60)
private val WhiteDot = Color(0xFFFFFFFF) to Color(0xFFD8D1C4)

@Preview(widthDp = 360, heightDp = 120)
@Composable
internal fun BeadAddedSnackbarPreview() {
    HabitTrackerTheme {
        BeadAddedSnackbar(
            visible = true,
            ordinal = "21st",
            color = BeadColor.WOOD,
            onAddNote = {},
            onUndo = {},
            modifier = Modifier.padding(vertical = 24.dp),
        )
    }
}
