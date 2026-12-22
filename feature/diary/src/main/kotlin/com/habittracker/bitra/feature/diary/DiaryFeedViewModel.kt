package com.habittracker.bitra.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * 모아보기. 끝에 가까워질 때마다 읽는 편수를 [PAGE_SIZE] 씩 늘린다. 하루 한 편이라 많아야 한 해 수백 편이어서 Paging 라이브러리
 * 대신 Room 의 LIMIT 만 쓴다. 글을 고치거나 지우고 돌아오면 바뀐 내용이 바로 보인다.
 */
@HiltViewModel
class DiaryFeedViewModel @Inject constructor(
    private val repository: DiaryRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(DiaryFeedState())
    val state: StateFlow<DiaryFeedState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryFeedSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryFeedSideEffect> = effects.receiveAsFlow()

    private val limit = MutableStateFlow(PAGE_SIZE)

    init {
        observePages()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePages() {
        limit
            .flatMapLatest { count -> repository.observeLatest(count + 1).map { rows -> rows to count } }
            .onEach { (rows, count) -> mutableState.update { DiaryFeedReducer.loaded(it, rows, count) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DiaryFeedIntent) {
        when (intent) {
            DiaryFeedIntent.ScrollNearEnd -> loadNextPage()
            is DiaryFeedIntent.OpenEntry -> effects.trySend(DiaryFeedSideEffect.NavigateToEntry(intent.date))
        }
    }

    /** 앞서 늘린 쪽을 아직 읽는 중이면 또 늘리지 않는다. */
    private fun loadNextPage() {
        val current = mutableState.value
        if (current.hasMore && current.entries.size == limit.value) limit.value += PAGE_SIZE
    }

    internal companion object {
        const val PAGE_SIZE = 20
    }
}
