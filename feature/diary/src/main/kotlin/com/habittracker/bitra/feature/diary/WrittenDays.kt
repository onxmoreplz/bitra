package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** 글이 있는 날들. 컴포즈가 안정된 값으로 보도록 감싼다. */
@Immutable
internal class WrittenDays(val dates: Set<LocalDate>)
