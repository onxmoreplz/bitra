package com.habittracker.bitra.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.HolidayRepository
import com.habittracker.bitra.core.data.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: ScheduleRepository,
    private val holidayRepository: HolidayRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(CalendarState())
    val state: StateFlow<CalendarState> = mutableState.asStateFlow()

    init {
        repository.observeAll()
            .onEach { schedules ->
                mutableState.update { CalendarReducer.withSchedules(it, repository.today(), schedules) }
            }
            .launchIn(viewModelScope)
        holidayRepository.observe()
            .onEach { holidays -> mutableState.update { it.copy(holidays = holidays) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CalendarIntent) {
        val form = mutableState.value.form
        mutableState.update { CalendarReducer.reduce(it, intent) }
        when (intent) {
            ScheduleFormIntent.Save -> form?.takeIf { it.canSave }?.let {
                viewModelScope.launch { repository.save(it.toDraft()) }
            }
            ScheduleFormIntent.Delete -> form?.id?.let { viewModelScope.launch { repository.delete(it) } }
            is CalendarIntent.ChooseRegion -> holidayRepository.choose(intent.region)
            else -> Unit
        }
    }
}
