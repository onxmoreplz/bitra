package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.DiaryBook
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.diaryHalfName
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 1월과 7월에 새 권으로 바뀌고 처음 앱을 열었을 때 한 번 뜨는 안내 (2026-12-25): 지난 다이어리 [volume] 이 어디로 갔는지와 거기 담긴 글의 수.
 * 선반의 다이어리가 말없이 바뀌면 그동안 쓴 글이 사라진 줄 알 수 있어서다. 지난 반기에 쓴 글이 없으면 뜨지 않는다.
 */
@Composable
internal fun ShelvedDiaryDialog(
    volume: DiaryVolume,
    newBook: DiaryHalf,
    onOpenArchive: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = onDismiss) {
        ShelvedDiaryContent(volume, newBook, onOpenArchive, onDismiss, modifier)
    }
}

@Composable
internal fun ShelvedDiaryContent(
    volume: DiaryVolume,
    newBook: DiaryHalf,
    onOpenArchive: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        ) {
            DiaryBook(
                half = volume.half,
                contentDescription = null,
                modifier = Modifier.padding(vertical = 26.dp).scale(BOOK_SCALE),
            )
            Text(
                text = pluralStringResource(
                    R.plurals.habit_list_shelved_title,
                    volume.entries,
                    diaryHalfName(volume.half),
                    volume.entries,
                ),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.habit_list_shelved_message, diaryHalfName(newBook)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
            BitraTextButton(
                text = stringResource(R.string.habit_list_archive_label),
                onClick = onOpenArchive,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** 선반에 놓인 크기의 배수. */
private const val BOOK_SCALE = 1.8f
