package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.MonthDayWheel
import com.habittracker.bitra.core.designsystem.component.Text
import java.time.MonthDay

/** 생일을 묻는 시트 (2026-12-31). 태어난 해는 묻지 않고, 이 기기에만 저장한다고 바로 알린다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BirthdaySheet(birthday: MonthDay?, onIntent: (ArchiveIntent) -> Unit) {
    BitraSheet(onDismissRequest = { onIntent(ArchiveIntent.DismissBirthday) }) {
        BirthdayContent(birthday = birthday, onIntent = onIntent)
    }
}

@Composable
internal fun BirthdayContent(
    birthday: MonthDay?,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picked by rememberSaveable { mutableStateOf(birthday ?: MonthDay.of(1, 1)) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = SIDE_PADDING)
            .padding(bottom = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.archive_birthday_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.archive_birthday_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        MonthDayWheel(
            date = picked,
            onDateChange = { picked = it },
            modifier = Modifier.padding(vertical = 24.dp),
        )
        BitraButton(
            text = stringResource(R.string.archive_birthday_save),
            onClick = { onIntent(ArchiveIntent.SaveBirthday(picked)) },
        )
        if (birthday != null) {
            BitraTextButton(
                text = stringResource(R.string.archive_birthday_delete),
                onClick = { onIntent(ArchiveIntent.SaveBirthday(null)) },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
