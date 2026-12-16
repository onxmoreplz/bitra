package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton

/**
 * 선반 아래 끝맺음: 완성한 병이 있으면 바닥의 보관함, 그 아래 "새 습관 추가하기" 버튼.
 * (2026-12-17: 오늘의 습관 알약과 "다음 구슬 채우기"는 버튼과 겹쳐 잘 안 보여 머리줄 아래 글줄로 옮겼다.)
 */
@Composable
internal fun HabitListFooter(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        val jars = state.archiveJarStyles
        if (state.sealedJarCount > 0 && jars.isNotEmpty()) {
            ArchiveCabinet(sealedJars = state.sealedJarCount, firstJar = jars[0], secondJar = jars.getOrNull(1))
        }
        BitraButton(
            text = stringResource(R.string.habit_list_create),
            onClick = { onIntent(HabitListIntent.CreateHabit) },
            containerColor = AddButtonBrown,
            contentColor = Color.White,
            modifier = Modifier.padding(top = 28.dp).width(ADD_BUTTON_WIDTH),
        )
    }
}

private val ADD_BUTTON_WIDTH = 280.dp
private val AddButtonBrown = Color(0xFF9C6E52)
