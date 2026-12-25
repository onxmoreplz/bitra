package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** 묶음 위의 글줄: "다이어리 3권 · 글 516편", "완성한 병 4개". */
@Composable
internal fun ShelfSummary(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = SIDE_PADDING, bottom = SUMMARY_GAP),
    )
}

@Composable
internal fun DiarySummary(diaries: Int, entries: Int) {
    ShelfSummary(
        if (diaries == 0) {
            stringResource(R.string.archive_books)
        } else {
            pluralStringResource(R.plurals.archive_diaries, diaries, diaries) + " · " +
                pluralStringResource(R.plurals.archive_diary_entries, entries, entries)
        },
    )
}

private val SUMMARY_GAP = 12.dp
