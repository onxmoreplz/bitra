package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
import javax.inject.Inject

/** 병 기록 말고 메인 화면의 방을 채우는 것: 올리브나무(앱을 연 시간)와 액자 사진. ViewModel 생성자를 짧게 둔다. */
class HabitListServices @Inject constructor(val appEntry: AppEntryRepository, val framePhotos: FramePhotoRepository)
