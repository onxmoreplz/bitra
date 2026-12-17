package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.YearMonth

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
    // 책갈피가 카드 윗변을 넘어 뒤로 감기도록 카드 밖(위)에 그린다. 카드 안에 두면 윗변에서 잘려 보였다 (2026-12-17)
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = CardShape,
            color = PaperCream,
            border = BorderStroke(width = 1.dp, color = PaperEdge),
            shadowElevation = CardElevation,
            modifier = Modifier.fillMaxWidth().padding(top = RibbonOverhang),
        ) {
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
        }
        Ribbon(modifier = Modifier.align(Alignment.TopEnd).padding(end = RibbonEnd))
    }
}

/**
 * 카드 윗변에 걸린 책갈피 (2026-12-17 실사화): 그림 한 장(`diary_ribbon.webp`, `scripts/diary/make_diary_ribbon.py`) —
 * 촘촘히 짠 직물 이랑, 가장자리 올, 제비꼬리 접힘, 카드 위에 드리운 그림자까지 담았다.
 * 윗부분 7dp 는 카드 윗변을 넘어 둥글게 뒤로 감기는 모습이라 카드 위로 삐져나온다.
 * 그림은 리본 둘레에 그림자 여백(왼쪽 2dp, 오른쪽 3dp, 아래 4dp)이 있어 그만큼 비켜 놓는다.
 */
@Composable
internal fun Ribbon(modifier: Modifier = Modifier) {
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
        GoalPaperDialog(
            edit = edit,
            onTextChange = { onIntent(DiaryListIntent.ChangeGoalText(it)) },
            onSave = { onIntent(DiaryListIntent.SaveGoal) },
            onDismiss = { onIntent(DiaryListIntent.DismissGoalEdit) },
        )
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
/** 그림 높이 = 카드 위로 넘어온 [RibbonOverhang] + 카드 안 34dp + 그림자 4dp. */
private val RibbonImageHeight = 45.dp
private val RibbonOverhang = 7.dp
internal val PaperCream = Color(0xFFFCF6ED)
internal val PaperEdge = Color(0xFFF2EBDD)
internal val HintInk = Color(0xFF978879)
