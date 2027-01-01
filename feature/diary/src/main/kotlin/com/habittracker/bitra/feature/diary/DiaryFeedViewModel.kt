package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.feature.diary.navigation.BOOK_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * 모아보기. 끝에 가까워질 때마다 읽는 편수를 [PAGE_SIZE] 씩 늘린다. 하루 한 편이라 많아야 한 해 수백 편이어서 Paging 라이브러리
 * 대신 Room 의 LIMIT 만 쓴다. 글을 고치거나 지우고 돌아오면 바뀐 내용이 바로 보인다.
 */
@HiltViewModel
class DiaryFeedViewModel @Inject constructor(
    private val repository: DiaryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val book: DiaryHalf? = savedStateHandle.get<String>(BOOK_ARG)?.toIntOrNull()?.let(DiaryHalf::fromKey)

    private val mutableState = MutableStateFlow(DiaryFeedState(book = book))
    val state: StateFlow<DiaryFeedState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryFeedSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryFeedSideEffect> = effects.receiveAsFlow()

    private val page = MutableStateFlow(FeedPage())

    init {
        observePages()
        // 지난 오늘은 지금 쓰는 권에서만 떠올린다
        if (book == null) observeMemory()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePages() {
        page
            .flatMapLatest { page ->
                flow {
                    // 한글은 낱자마다 글이 바뀐다. 잠깐 멈췄을 때 찾아야 결과가 깜박이지 않는다
                    if (page.query.isNotBlank()) delay(TYPING_PAUSE_MILLIS)
                    val latest = repository.observeLatest(page.limit + 1, page.query, book)
                    emitAll(latest.map { rows -> rows to page.limit })
                }
            }
            .onEach { (rows, limit) -> mutableState.update { DiaryFeedReducer.loaded(it, rows, limit) } }
            .launchIn(viewModelScope)
    }

    private fun observeMemory() {
        val today = repository.today()
        combine(
            repository.observe(today.minusYears(1)),
            repository.observe(today.minusMonths(1)),
        ) { yearAgo, monthAgo -> DiaryMemory.of(yearAgo, monthAgo) }
            .onEach { memory -> mutableState.update { DiaryFeedReducer.withMemory(it, memory) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DiaryFeedIntent) {
        mutableState.update { DiaryFeedReducer.reduce(it, intent) }
        when (intent) {
            // 찾지 않고 닫았으면 읽어 둔 글을 그대로 둔다
            DiaryFeedIntent.ToggleSearch -> if (page.value.query.isNotEmpty()) page.value = FeedPage()
            is DiaryFeedIntent.Search -> page.value = FeedPage(query = mutableState.value.query)
            DiaryFeedIntent.ScrollNearEnd -> loadNextPage()
            is DiaryFeedIntent.OpenEntry -> effects.trySend(DiaryFeedSideEffect.NavigateToEntry(intent.date))
        }
    }

    /** 앞서 늘린 쪽을 아직 읽는 중이면 또 늘리지 않는다. */
    private fun loadNextPage() {
        val current = mutableState.value
        if (current.hasMore && current.entries.size == page.value.limit) {
            page.update { it.copy(limit = it.limit + PAGE_SIZE) }
        }
    }

    private data class FeedPage(val query: String = "", val limit: Int = PAGE_SIZE)

    internal companion object {
        const val PAGE_SIZE = 20
        const val TYPING_PAUSE_MILLIS = 250L
    }
}
