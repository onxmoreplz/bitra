package com.habittracker.bitra.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.data.repository.HolidayRepository
import com.habittracker.bitra.core.data.repository.ScheduleRepository
import com.habittracker.bitra.core.domain.Feature
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: ScheduleRepository,
    private val holidayRepository: HolidayRepository,
    entitlementRepository: EntitlementRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(CalendarState())
    val state: StateFlow<CalendarState> = mutableState.asStateFlow()

    private val sideEffects = Channel<CalendarSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<CalendarSideEffect> = sideEffects.receiveAsFlow()

    init {
        repository.observeAll()
            .onEach { schedules ->
                mutableState.update { CalendarReducer.withSchedules(it, repository.today(), schedules) }
            }
            .launchIn(viewModelScope)
        holidayRepository.observe()
            .onEach { holidays -> mutableState.update { it.copy(holidays = holidays) } }
            .launchIn(viewModelScope)
        entitlementRepository.entitlements
            .onEach { owned -> mutableState.update { it.copy(iconsUnlocked = owned.has(Feature.CALENDAR_ICONS)) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CalendarIntent) {
        val before = mutableState.value
        mutableState.update { CalendarReducer.reduce(it, intent) }
        when (intent) {
            is ScheduleFormIntent.Save -> before.form?.takeIf { it.canSave }?.let { form ->
                val named = form.copy(title = form.title.ifBlank { intent.untitled })
                viewModelScope.launch { repository.save(named.toDraft()) }
            }
            ScheduleFormIntent.Delete -> before.form?.id?.let { viewModelScope.launch { repository.delete(it) } }
            is CalendarIntent.ChooseRegion -> holidayRepository.choose(intent.region)
            else -> if (CalendarReducer.needsUpgrade(before, intent)) {
                viewModelScope.launch { sideEffects.send(CalendarSideEffect.OpenPaywall) }
            }
        }
    }
}
