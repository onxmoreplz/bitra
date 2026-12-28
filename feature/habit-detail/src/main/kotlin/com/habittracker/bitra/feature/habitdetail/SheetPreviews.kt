package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.BitraSheetHandle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import java.time.Instant
import java.time.ZonedDateTime

/* 메모 시트와 ⋯ 시트의 안쪽 프리뷰. 캡처 테스트(TEST-05)도 이 프리뷰를 그린다. */

private val PreviewBead = NotedBead(
    ordinal = 4,
    at = ZonedDateTime.parse("2026-12-22T23:25:00+09:00[Asia/Seoul]"),
    previous = BeadDrop("p", "h", Instant.parse("2026-12-19T12:00:00Z"), note = "Rainy, but I still went."),
)

@Composable
private fun SheetFrame(content: @Composable ColumnScope.() -> Unit) {
    HabitTrackerTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
            BitraSheetHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
            content()
        }
    }
}

@Preview
@Composable
internal fun BeadNoteEmptyPreview() {
    SheetFrame {
        BeadNoteContent(BeadNoteForm("b", "", isEditing = false), PreviewBead, onType = {}, onSave = {})
    }
}

/** 처음 남기는 메모라 앞 메모가 없다. */
@Preview
@Composable
internal fun BeadNoteFirstPreview() {
    SheetFrame {
        BeadNoteContent(
            form = BeadNoteForm("b", "", isEditing = false),
            bead = PreviewBead.copy(previous = null),
            onType = {},
            onSave = {},
        )
    }
}

/** 60자를 꽉 채워 종이가 길어진 모습. */
@Preview
@Composable
internal fun BeadNoteLongPreview() {
    SheetFrame {
        val note = "Almost skipped it because of the rain, but I went anyway :-)"
        BeadNoteContent(BeadNoteForm("b", note, isEditing = true), PreviewBead, onType = {}, onSave = {})
    }
}

@Preview
@Composable
internal fun HabitMenuPreview() {
    SheetFrame {
        HabitMenuContent(shared = false, canInvite = false, onChoose = {})
    }
}

/** 함께 채우는 병이고 빈자리가 있을 때. */
@Preview
@Composable
internal fun HabitMenuSharedPreview() {
    SheetFrame {
        HabitMenuContent(shared = true, canInvite = true, onChoose = {})
    }
}
