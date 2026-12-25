package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.habittracker.bitra.core.designsystem.component.DiaryBook
import com.habittracker.bitra.core.designsystem.component.DiaryBookSink
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.model.DiaryVolume

/** 선반 묶음 위의 글줄: "다이어리 2권", "완성한 병 4개". */
@Composable
internal fun ShelfSummary(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = SIDE_PADDING, bottom = SUMMARY_GAP),
    )
}

/**
 * 지난해 다이어리가 놓인 선반 한 줄 (2026-12-25). 메인 선반에 있던 그 책이 그대로 옮겨 온 모습이다.
 * 아래 벽에는 해와 그해에 쓴 글의 수를 적는다. 책이나 글줄을 누르면 그해 다이어리가 열린다.
 */
@Composable
internal fun DiaryShelf(
    row: DiaryRow,
    slots: Int,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val empty = slots - row.diaries.size
    Column(modifier = modifier.padding(bottom = SHELF_GAP)) {
        WallShelf(grain = 0) {
            row.diaries.forEach { diary ->
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.weight(1f)) {
                    // 화면 읽기는 아래 글줄 하나로 읽는다
                    DiaryBook(
                        year = diary.year,
                        contentDescription = null,
                        modifier = Modifier
                            .offset(y = DiaryBookSink)
                            .clearAndSetSemantics {}
                            .clickable { onOpen(diary.year) },
                    )
                }
            }
            repeat(empty) { Spacer(modifier = Modifier.weight(1f)) }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = CAPTION_SIDE, vertical = CAPTION_TOP)) {
            row.diaries.forEach { diary ->
                DiaryCaption(diary = diary, onClick = { onOpen(diary.year) }, modifier = Modifier.weight(1f))
            }
            repeat(empty) { Spacer(modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DiaryCaption(diary: DiaryVolume, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                onClickLabel = stringResource(R.string.archive_diary_open),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CAPTION_INNER),
    ) {
        Text(
            text = stringResource(R.string.archive_diary_year, diary.year),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = pluralStringResource(R.plurals.archive_diary_entries, diary.entries, diary.entries),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
