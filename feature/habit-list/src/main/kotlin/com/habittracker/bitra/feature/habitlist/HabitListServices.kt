package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import javax.inject.Inject

/** 병 기록 말고 메인 화면이 쓰는 것: 올리브나무(앱을 연 시간), 액자 사진, 구독이 끝나 잠긴 습관. ViewModel 생성자를 짧게 둔다. */
class HabitListServices @Inject constructor(
    val appEntry: AppEntryRepository,
    val framePhotos: FramePhotoRepository,
    val locks: HabitLocks,
)
