package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * 다이어리 위쪽의 목표 카드 (2026-12-14, 시안 B "책갈피 카드"): 이 달의 목표 한 줄 (평생 목표는 2026-12-14 에 뺐다).
 * 줄을 누르면 고치는 창이 열린다. 비어 있으면 적어 보라는 흐린 안내만 보인다.
 */
@Composable
internal fun GoalCard(
    month: YearMonth,
    goals: DiaryGoals,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = goals.monthGoal(month)
    Surface(
        shape = CardShape,
        color = PaperCream,
        border = BorderStroke(width = 1.dp, color = PaperEdge),
        shadowElevation = CardElevation,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box {
            Text(
                text = text.ifEmpty { stringResource(R.string.diary_goal_hint_month) },
                style = MaterialTheme.typography.bodyLarge,
                color = if (text.isEmpty()) HintInk else MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onEdit)
                    .padding(start = RowPadding, end = TextEnd, top = CardPadding, bottom = CardPadding),
            )
            Ribbon(modifier = Modifier.align(Alignment.TopEnd).padding(end = RibbonEnd))
        }
    }
}

/**
 * 카드 윗변에 걸린 책갈피 (2026-12-17 실사화): 그림 한 장(`diary_ribbon.webp`, `scripts/diary/make_diary_ribbon.py`) —
 * 촘촘히 짠 직물 이랑, 가장자리 올, 제비꼬리 접힘, 카드 위에 드리운 그림자까지 담았다.
 * 그림은 리본 둘레에 그림자 여백(왼쪽 2dp, 오른쪽 3dp, 아래 4dp)이 있어 그만큼 비켜 놓는다.
 */
@Composable
private fun Ribbon(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.diary_ribbon),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .offset(x = RibbonShadowLeft)
            .size(width = RibbonImageWidth, height = RibbonImageHeight),
    )
}

@Composable
internal fun DiaryGoalDialog(state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    state.goalEdit?.let { edit ->
        GoalEditDialog(
            edit = edit,
            onTextChange = { onIntent(DiaryListIntent.ChangeGoalText(it)) },
            onSave = { onIntent(DiaryListIntent.SaveGoal) },
            onDismiss = { onIntent(DiaryListIntent.DismissGoalEdit) },
        )
    }
}

/** 목표 고치기 창: 한 줄 입력, 저장. 빈 글로 저장하면 목표를 지운다. */
@Composable
private fun GoalEditDialog(
    edit: GoalEdit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = Locale.getDefault()
    val monthName = remember(edit.month, locale) { edit.month.month.getDisplayName(TextStyle.FULL, locale) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(DialogCorner), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(DialogPadding), verticalArrangement = Arrangement.spacedBy(RowPadding)) {
                BitraTextField(
                    value = edit.text,
                    onValueChange = onTextChange,
                    label = stringResource(R.string.diary_goal_month, monthName),
                    placeholder = stringResource(R.string.diary_goal_hint_month),
                    maxLength = DiaryGoals.MAX_LENGTH,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    BitraButton(text = stringResource(R.string.diary_goal_save), onClick = onSave)
                }
            }
        }
    }
}

private val CardShape = RoundedCornerShape(18.dp)
private val CardElevation = 3.dp
private val RowPadding = 16.dp
private val CardPadding = 20.dp
private val TextEnd = 64.dp
private val RibbonEnd = 20.dp
private val RibbonShadowLeft = (-2).dp
private val RibbonImageWidth = 27.dp
private val RibbonImageHeight = 38.dp
private val DialogCorner = 20.dp
private val DialogPadding = 20.dp
private val PaperCream = Color(0xFFFCF6ED)
private val PaperEdge = Color(0xFFF2EBDD)
private val HintInk = Color(0xFF978879)
