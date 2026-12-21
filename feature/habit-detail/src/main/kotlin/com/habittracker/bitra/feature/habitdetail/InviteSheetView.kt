package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP

/**
 * 초대 시트 (시안 26). 링크를 공유하는 것이 기본이고, 코드는 직접 넣을 때를 위해 크게 보여준다.
 * 코드는 열 때마다 새로 받는다 (48시간, 한 사람).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InviteSheetView(
    sheet: InviteSheet,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        sheetMaxWidth = MAX_CONTENT_WIDTH_DP.dp,
        onDismissRequest = { onIntent(HabitDetailSharedIntent.CloseInvite) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
            Text(
                text = stringResource(R.string.habit_detail_invite_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.habit_detail_invite_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            when (sheet) {
                InviteSheet.Loading -> Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(INVITE_BODY_HEIGHT),
                ) { CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp) }
                is InviteSheet.Ready -> InviteReady(sheet, onIntent)
                InviteSheet.JarFull ->
                    InviteProblem(R.string.habit_detail_invite_full, retry = false, onIntent = onIntent)
                InviteSheet.Failed ->
                    InviteProblem(R.string.habit_detail_invite_failed, retry = true, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun InviteReady(
    sheet: InviteSheet.Ready,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val spoken = sheet.code.toList().joinToString(" ")
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, bottom = 8.dp)
                // 화면 읽기는 글자를 하나씩 읽게 한다
                .semantics(mergeDescendants = true) { contentDescription = spoken },
        ) {
            sheet.code.forEach { char ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 52.dp)
                        .background(CodeTile, RoundedCornerShape(10.dp)),
                ) { Text(text = char.toString(), style = MaterialTheme.typography.headlineSmall) }
            }
        }
        Text(
            text = stringResource(R.string.habit_detail_invite_code_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        BitraButton(
            text = stringResource(R.string.habit_detail_invite_share),
            onClick = { onIntent(HabitDetailSharedIntent.ShareInvite) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
        )
        BitraSecondaryButton(
            text = stringResource(R.string.habit_detail_invite_copy),
            onClick = { clipboard.setText(AnnotatedString(sheet.code)) },
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun InviteProblem(
    message: Int,
    retry: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
    ) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (retry) {
            BitraButton(
                text = stringResource(R.string.habit_detail_invite_retry),
                onClick = { onIntent(HabitDetailSharedIntent.OpenInvite) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
            )
        }
    }
}

private val INVITE_BODY_HEIGHT = 180.dp
private val CodeTile = Color(0xFFF6F1EA)
