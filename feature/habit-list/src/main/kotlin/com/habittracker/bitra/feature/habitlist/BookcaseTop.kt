package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OLIVE_POT_DEPTH
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankFront
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.WallShelf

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

/** 맨 위 선반: 오른쪽에 다이어리. 왼쪽은 새 물건을 정할 때까지 비워 둔다 (2026-12-24, 사진 액자를 뺌). */
@Composable
internal fun BookcaseTop(
    onOpenDiary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().height(TopSpace + PlankHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {}
        Image(
            painter = painterResource(R.drawable.diary_book),
            contentDescription = stringResource(R.string.habit_list_diary),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // 그림 아래 그림자 자리만큼 판자 쪽으로 내린다 (padding 은 음수가 될 수 없어 offset 으로)
                .padding(end = BOOK_END, bottom = PlankFront + PlankFace * OLIVE_POT_DEPTH)
                .offset(y = BOOK_SINK)
                .width(BOOK_WIDTH)
                .clickable(role = Role.Button, onClick = onOpenDiary),
        )
    }
}

/** 선반 위로 비워 두는 높이. */
private val TopSpace = 78.dp

/** 다이어리 그림 가장자리 → 선반 오른쪽 끝, 그림 아래의 그림자 여백만큼 내려 판자에 닿게 한다. */
private val BOOK_END = 30.dp
private val BOOK_WIDTH = 100.dp
private val BOOK_SINK = 9.7.dp
