package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.shelfSlotsPerRow

/** 습관이 하나도 없을 때 선반 위에 두는 한 줄. */
@Composable
internal fun EmptyShelfHint(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.habit_list_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

/**
 * 맨 위 선반: 다이어리 한 권만 놓는다 (2026-12-24 사용자 결정, 사진 액자를 뺌).
 * 책등이 정면을 보고, 아래 줄의 마지막 병과 같은 칸 가운데에 선다.
 */
@Composable
internal fun BookcaseTop(
    onOpenDiary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = shelfSlotsPerRow()
    Box(modifier = modifier.fillMaxWidth().height(TopSpace + PlankHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {
            Spacer(modifier = Modifier.weight(slots - 1f))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                Image(
                    painter = painterResource(R.drawable.diary_book),
                    contentDescription = stringResource(R.string.habit_list_diary),
                    modifier = Modifier
                        // 그림 아래의 그림자 여백만큼 판자 쪽으로 내린다
                        .offset(y = BOOK_SINK)
                        // 좁은 폰(320dp)에서는 칸보다 조금 넓다: 줄이지 않고 가운데에 맞춘다
                        .requiredWidth(BOOK_WIDTH)
                        .clickable(role = Role.Button, onClick = onOpenDiary),
                )
            }
        }
    }
}

/** 선반 위로 비워 두는 높이. 날짜 아래 안내가 두 줄이 된 만큼 줄여 병 자리는 그대로다 (2026-12-24, 78dp 에서). */
private val TopSpace = 58.dp

/** 다이어리 그림 폭(둘레 그림자 포함)과, 책 앞 모서리가 판자 앞 모서리보다 3dp 안쪽에 놓이게 내리는 길이. */
private val BOOK_WIDTH = 100.dp
private val BOOK_SINK = 9.5.dp
