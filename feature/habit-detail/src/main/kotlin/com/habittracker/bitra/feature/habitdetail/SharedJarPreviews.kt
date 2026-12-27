package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.JarMember
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/*
 * 함께 채우는 병 화면의 프리뷰 (시안 26·30·31). 캡처 테스트(TEST-05)도 이 프리뷰를 그린다.
 * 위쪽 3D 장면은 Robolectric 에서 그릴 수 없어 시트·창·안내만 따로 그린다.
 */

private val PreviewZone: ZoneId = ZoneId.of("Asia/Seoul")
private val PreviewToday: LocalDate = LocalDate.parse("2026-12-07")
private val Me = JarMember("jar", "me", "Doyoung", BeadColor.WOOD, Instant.parse("2026-11-20T00:00:00Z"))
private val Mina = JarMember("jar", "mina", "Mina", BeadColor.WHITE, Instant.parse("2026-11-21T00:00:00Z"))
private const val MY_BEADS = 41
private const val MINA_BEADS = 35

/** 나 41알, Mina 35알에 오늘 한 알씩 더 (시안 30). 오늘 Mina 의 구슬에는 메모가 있다. */
private fun sharedPreviewState(): HabitDetailState {
    // 8시간마다 한 알: 어제까지 76알이 차도록 시작을 잡는다 (오늘 수가 "1 today" 와 맞게)
    val start = Instant.parse("2026-11-10T22:00:00Z")
    val drops = List(MY_BEADS + MINA_BEADS) { i ->
        // 처음 70알은 번갈아, 나머지는 내 구슬
        val mine = i >= MINA_BEADS * 2 || i % 2 == 0
        BeadDrop(
            id = "b$i",
            habitId = "jar",
            droppedAt = start.plusSeconds(i * HOURS_8),
            ownerUid = if (mine) Me.uid else Mina.uid,
        )
    }.let { list ->
        val today = Instant.parse("2026-12-06T22:12:00Z")
        list + BeadDrop("t1", "jar", today, ownerUid = Mina.uid, note = "Ran along the river, so cold!") +
            BeadDrop("t2", "jar", today.plusSeconds(HOURS_8 * 2), ownerUid = Me.uid)
    }
    return HabitDetailState(
        isLoading = false,
        title = "Run 3 times a week",
        beadStyle = BeadStyle.WOOD,
        startDate = LocalDate.parse("2026-11-11"),
        today = PreviewToday,
        zone = PreviewZone,
        drops = drops,
        totalBeads = drops.size,
        todayBeads = 1,
        shared = SharedJarInfo(listOf(Me, Mina), myUid = Me.uid),
    )
}

private const val HOURS_8 = 8L * 60 * 60

@Preview(heightDp = 420)
@Composable
internal fun SharedHabitSheetPreview() {
    HabitTrackerTheme { HabitSheet(state = sharedPreviewState(), onIntent = {}) }
}

/** 밤에 함께 채우는 병: 서랍에 적힌 두 사람의 몫이 읽히는지 본다 (2026-12-28). */
@Preview
@Composable
internal fun SharedHabitDetailNightPreview() {
    HabitTrackerTheme(night = true) {
        HabitDetailScreen(
            state = sharedPreviewState(),
            onIntent = {},
            onBack = {},
            light = rememberCloseUpLight(DayPart.NIGHT),
        )
    }
}

/** 아직 아무도 참여하지 않은 병: "Waiting for someone" 과 초대 링크. */
@Preview(heightDp = 420)
@Composable
internal fun SharedHabitSheetWaitingPreview() {
    val state = sharedPreviewState().let { full ->
        val mine = full.drops.filter { it.ownerUid == Me.uid }.take(3)
        full.copy(drops = mine, totalBeads = mine.size, shared = SharedJarInfo(listOf(Me), myUid = Me.uid))
    }
    HabitTrackerTheme { HabitSheet(state = state, onIntent = {}) }
}

@Preview(widthDp = 411, heightDp = 1800)
@Composable
internal fun SharedHistoryPagePreview() {
    val state = sharedPreviewState().copy(boardYear = 2026, dailyLimit = 3)
    val byDay = state.drops.groupingBy { it.droppedAt.atZone(PreviewZone).toLocalDate() }.eachCount()
    HabitTrackerTheme { HistoryPage(state = state.copy(beadsByDay = byDay), onIntent = {}) }
}

@Preview(heightDp = 120)
@Composable
internal fun PartnerArrivalToastPreview() {
    HabitTrackerTheme {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
            PartnerArrivalToast(arrival = PartnerArrival(Mina, count = 2))
        }
    }
}

@Preview
@Composable
internal fun InviteSheetPreview() {
    HabitTrackerTheme {
        InviteSheetView(sheet = InviteSheet.Ready("4KQ7PZ", AppLinks.invite("4KQ7PZ")), onIntent = {})
    }
}

@Preview
@Composable
internal fun LeaveJarDialogPreview() {
    HabitTrackerTheme {
        LeaveJarDialog(state = sharedPreviewState().copy(leave = LeaveDialog.Asking), onIntent = {})
    }
}
