package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * 묶음의 제목 (2026-12-26 사용자 요청, 작은 회색 글줄이 안내 글과 구분되지 않던 것을 바꿈).
 * 이름은 큰 마루부리로, 수는 그 옆에 밑선을 맞춘 작은 글로 적는다. 오른쪽 끝은 비워 둔다 (실물 상품으로 가는 길이 들어올 자리).
 */
@Composable
private fun ShelfHeading(title: String, detail: String?, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DetailGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SIDE_PADDING, end = SIDE_PADDING, bottom = HeadingGap)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.alignByBaseline())
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** "다이어리  3권 · 글 516편". 아직 꽂힌 권이 없으면 이름만. */
@Composable
internal fun DiaryHeading(diaries: Int, entries: Int, modifier: Modifier = Modifier) {
    val detail = if (diaries == 0) {
        null
    } else {
        pluralStringResource(R.plurals.archive_diaries, diaries, diaries) + " · " +
            pluralStringResource(R.plurals.archive_diary_entries, entries, entries)
    }
    ShelfHeading(title = stringResource(R.string.archive_books), detail = detail, modifier = modifier)
}

/** "완성한 병  4개 · 메모 16개". 메모를 남기지 않았으면 병의 수만. */
@Composable
internal fun JarHeading(jars: Int, notes: Int, modifier: Modifier = Modifier) {
    val count = stringResource(R.string.archive_jar_count, jars)
    val detail = when {
        jars == 0 -> null
        notes == 0 -> count
        else -> count + " · " + pluralStringResource(R.plurals.archive_jar_notes, notes, notes)
    }
    ShelfHeading(title = stringResource(R.string.archive_jars), detail = detail, modifier = modifier)
}

private val DetailGap = 10.dp
private val HeadingGap = 14.dp
