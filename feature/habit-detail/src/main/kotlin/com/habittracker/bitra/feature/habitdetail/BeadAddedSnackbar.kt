package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.ToastFill
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor

/**
 * 구슬을 담은 직후 날짜 아래에서 위→아래로 내려오는 스낵바 "N번째 구슬이 추가되었습니다 | 메모 남기기 | 되돌리기" (2026-12-21 시안).
 * 자동으로 닫히지 않는다: 닫히면 메모도 되돌리기도 못 하기 때문이다. 다시 담거나 되돌리거나 메모 창을 열거나 화면을 떠나면 사라진다.
 * 토스트와 같은 크림 바탕(`ToastFill`)에 투명도를 살짝 주고(92%), 좌우 여백은 아래 버튼과 같다(2026-12-21).
 * 시트 안에 두면 선반을 밀어 시트가 스크롤되므로(2026-12-03) 시트 위에 띄운다.
 */
@Composable
internal fun BeadAddedSnackbar(
    visible: Boolean,
    color: BeadColor,
    onAddNote: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SnackbarSideMargin)
                .shadow(SnackbarShadow, RoundedCornerShape(SnackbarCorner))
                .background(ToastFill.copy(alpha = SNACKBAR_FILL_ALPHA), RoundedCornerShape(SnackbarCorner))
                .padding(start = 16.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            BeadDot(color = color)
            Text(
                text = stringResource(R.string.habit_detail_added_snackbar),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = SnackbarTextSize),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp, end = 2.dp),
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
    val image = if (color == BeadColor.WOOD) R.drawable.snackbar_bead_wood else R.drawable.snackbar_bead_white
    Image(
        painter = painterResource(image),
        contentDescription = null,
        modifier = modifier.size(BeadDotSize),
    )
}

@Composable
private fun SnackbarAction(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = SnackbarActionSize),
        color = color,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    )
}

/** 아래 "구슬 담기" 버튼과 같은 좌우 여백(시트 24dp). */
private val SnackbarSideMargin = 24.dp
private val SnackbarTextSize = 13.sp
private val SnackbarActionSize = 13.sp
private val SnackbarCorner = 16.dp
private val SnackbarShadow = 4.dp
private const val SNACKBAR_FILL_ALPHA = 0.92f
private val SnackbarDivider = Color(0xFFD9CDBA)
private val SnackbarSubInk = Color(0xFF94806C)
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
            modifier = Modifier.padding(vertical = 24.dp),
        )
    }
}
