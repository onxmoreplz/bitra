package com.example.habittracker.core.model

import java.time.Instant

/** 로컬과 서버를 id 기준으로 병합할 수 있는 기록. */
interface Syncable {
    val syncId: String
    val syncUpdatedAt: Instant
}
