package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/**
 * 목표 창의 종이 윗변에 걸린 책갈피 (2026-12-17 실사화): 그림 한 장(`diary_ribbon.webp`, `scripts/diary/make_diary_ribbon.py`) —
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

private val RibbonShadowLeft = (-2).dp
private val RibbonImageWidth = 27.dp
/** 그림 높이 = 카드 위로 넘어온 7dp + 카드 안 34dp + 그림자 4dp. */
private val RibbonImageHeight = 45.dp
internal val PaperCream = Color(0xFFFCF6ED)
internal val PaperEdge = Color(0xFFF2EBDD)
internal val HintInk = Color(0xFF978879)
