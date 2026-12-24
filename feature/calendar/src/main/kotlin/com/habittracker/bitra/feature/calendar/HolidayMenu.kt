package com.habittracker.bitra.feature.calendar

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraSheetRow
import com.habittracker.bitra.core.designsystem.component.JarFormLine
import com.habittracker.bitra.core.model.HolidayRegion
import kotlinx.coroutines.launch
import com.habittracker.bitra.core.designsystem.R as DesignR

/** 우측 상단 ⋯ 와 그것이 여는 시트 (2026-12-23, 버튼 아래에 뜨던 작은 메뉴를 바꿈): 공휴일을 어느 나라 기준으로 볼지 고른다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HolidayMenu(region: HolidayRegion, onChoose: (HolidayRegion) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        BitraRoundButton(
            symbol = stringResource(R.string.calendar_menu_symbol),
            contentDescription = stringResource(R.string.calendar_menu),
            onClick = { open = true },
        )
        if (open) {
            BitraSheet(onDismissRequest = { open = false }, sheetState = sheet) {
                HolidayMenuContent(
                    region = region,
                    // 고르면 바로 바꾸고 시트를 내린다: 내려가는 동안 달력이 달라지는 것이 보인다
                    onChoose = { choice ->
                        onChoose(choice)
                        scope.launch {
                            sheet.hide()
                            open = false
                        }
                    },
                )
            }
        }
    }
}

/** 나라마다 그 나라 명절의 도자기 조각을, 숨기기에는 아무것도 걸리지 않은 빈 못을 둔다. */
@Composable
internal fun HolidayMenuContent(
    region: HolidayRegion,
    onChoose: (HolidayRegion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp).selectableGroup()) {
        HolidayRegion.entries.forEachIndexed { index, choice ->
            if (index > 0) JarFormLine()
            BitraSheetRow(
                picture = choice.picture,
                title = stringResource(choice.label),
                onClick = { onChoose(choice) },
                chosen = choice == region,
            )
        }
    }
}

@get:DrawableRes
private val HolidayRegion.picture: Int
    get() = when (this) {
        HolidayRegion.KR -> DesignR.drawable.piece_pouch
        HolidayRegion.US -> DesignR.drawable.piece_pumpkin
        HolidayRegion.NONE -> DesignR.drawable.day_pin
    }
