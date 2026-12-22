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

/**
 * 맨 위 선반: 왼쪽에 백자 달항아리 하나, 오른쪽에 다이어리 (2026-12-23, 벽걸이 달력을 머리줄 아이콘으로 옮기고 비운 자리).
 * 달항아리는 누를 수 없는 장식이다. 이 선반에는 이 둘만 두고 더 늘어놓지 않는다.
 */
@Composable
internal fun BookcaseTop(onOpenDiary: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(TopSpace + PlankHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {}
        Image(
            painter = painterResource(R.drawable.moon_jar),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = JAR_START, bottom = PlankFront + PlankFace * OLIVE_POT_DEPTH)
                .offset(y = JAR_SINK)
                .width(JAR_WIDTH),
        )
        Image(
            painter = painterResource(R.drawable.diary_book),
            contentDescription = stringResource(R.string.habit_list_diary),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // 그림 아래 그림자·가름끈 자리만큼 판자 쪽으로 내린다 (padding 은 음수가 될 수 없어 offset 으로)
                .padding(end = BOOK_END, bottom = PlankFront + PlankFace * OLIVE_POT_DEPTH)
                .offset(y = BOOK_SINK)
                .width(BOOK_WIDTH)
                .clickable(role = Role.Button, onClick = onOpenDiary),
        )
    }
}

/** 선반 위로 비워 두는 높이. 달항아리(64dp) 위에 벽이 조금 남는다. */
private val TopSpace = 84.dp

/** 달항아리 그림(둘레 그림자까지)의 폭과 자리. 그림 아래 24dp 는 판자에 지는 그림자다. */
private val JAR_WIDTH = 130.dp
private val JAR_START = 26.dp
private val JAR_SINK = 24.dp

/** 다이어리 그림 가장자리 → 선반 오른쪽 끝, 그림 아래의 그림자 여백만큼 내려 판자에 닿게 한다. */
private val BOOK_END = 22.dp
private val BOOK_WIDTH = 116.dp
private val BOOK_SINK = 13.dp
