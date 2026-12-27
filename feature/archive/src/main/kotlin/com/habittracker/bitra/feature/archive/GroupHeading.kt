package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 묶음의 제목: 큰 마루부리 이름과 그 아래 작은 수. 벽 왼쪽 위에 바로 적는다. */
@Composable
private fun GroupHeading(title: String, detail: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = SIDE_PADDING).semantics(mergeDescendants = true) { heading() },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = HeadingText, lineHeight = HeadingLine),
        )
        if (detail != null) WallNote(text = detail, modifier = Modifier.padding(top = DetailGap))
    }
}

/** "다이어리 / 3권 · 글 516편". 아직 꽂힌 권이 없으면 이름만. */
@Composable
internal fun DiaryHeading(diaries: Int, entries: Int, modifier: Modifier = Modifier) {
    val detail = if (diaries == 0) {
        null
    } else {
        pluralStringResource(R.plurals.archive_diaries, diaries, diaries) + " · " +
            pluralStringResource(R.plurals.archive_diary_entries, entries, entries)
    }
    GroupHeading(title = stringResource(R.string.archive_books), detail = detail, modifier = modifier)
}

/** "완성한 병 / 4개 · 메모 16개". 메모를 남기지 않았으면 병의 수만. */
@Composable
internal fun JarHeading(jars: Int, notes: Int, modifier: Modifier = Modifier) {
    val count = stringResource(R.string.archive_jar_count, jars)
    val detail = when {
        jars == 0 -> null
        notes == 0 -> count
        else -> count + " · " + pluralStringResource(R.plurals.archive_jar_notes, notes, notes)
    }
    GroupHeading(title = stringResource(R.string.archive_jars), detail = detail, modifier = modifier)
}

private val HeadingText = 28.textDp
private val HeadingLine = 38.textDp
private val DetailGap = 2.dp
