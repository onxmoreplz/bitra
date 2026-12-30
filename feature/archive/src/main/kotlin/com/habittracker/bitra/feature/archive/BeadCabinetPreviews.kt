package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
import java.time.LocalDate

@Composable
private fun Cabinet(cabinet: BeadCabinet, dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        val light = rememberCloseUpLight(dayPart)
        RoomInk(light, daySoft = PlasterSoft) {
            BeadCabinetPage(cabinet = cabinet, light = light, onIntent = {})
        }
    }
}

@Preview
@Composable
internal fun BeadCabinetPreview() = Cabinet(SampleCabinet)

/** 아직 시작되지 않은 첫해: 모든 칸이 어둡다. */
@Preview
@Composable
internal fun BeadCabinetFirstPreview() =
    Cabinet(BeadCabinet(year = 2027, today = LocalDate.of(2026, 12, 29)))

/** 이듬해에 지난해 장식장에서 받지 못한 칸을 골랐을 때. */
@Preview
@Composable
internal fun BeadCabinetChosenPreview() =
    Cabinet(SampleCabinet.copy(today = LocalDate.of(2028, 1, 3), chosen = LocalDate.of(2027, 10, 31)))

@Preview
@Composable
internal fun BeadCabinetNightPreview() = Cabinet(SampleCabinet, DayPart.NIGHT)
