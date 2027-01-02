package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DiaryBook
import com.habittracker.bitra.core.designsystem.component.DiaryBookSink
import com.habittracker.bitra.core.designsystem.component.Hourglass
import com.habittracker.bitra.core.designsystem.component.HourglassCast
import com.habittracker.bitra.core.designsystem.component.HourglassSink
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.shelfSlotsPerRow
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.EventBead

/** 습관이 하나도 없을 때 선반 위에 두는 한 줄. */
@Composable
internal fun EmptyShelfHint(light: RoomLight, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.habit_list_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

/**
 * 맨 위 선반: 왼쪽 첫 칸에 모래시계(누르면 타이머, 2026-12-27), 오른쪽 끝 칸에 다이어리 한 권 (2026-12-26 사용자 결정, 그 전에는 다이어리만 두었다).
 * 표지는 권마다 다르다([book], 2026-12-31). 책등이 정면을 보고, 아래 줄의 마지막 병과 같은 칸 가운데에 선다.
 * 기념일에는 그 사이의 작은 그릇에 그날의 구슬([todayEvent])이 떨어져 앉는다 (2026-12-29 사용자 승인). 받은 뒤([eventEarned])에도 남는다.
 */
@Composable
internal fun BookcaseTop(
    book: DiaryHalf,
    sandQuarters: Int,
    todayEvent: EventBead?,
    eventEarned: Boolean,
    drop: ShelfDrop,
    light: RoomLight,
    onOpenDiary: () -> Unit,
    onOpenHourglass: () -> Unit,
    onOpenEvent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = shelfSlotsPerRow()
    Box(modifier = modifier.fillMaxWidth().height(TopSpace + PlankHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter), light = light) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                // 모래와 유리가 밤의 어두운 벽에 묻히지 않게, 병과 같은 은은한 빛을 뒤에 둔다 (2026-12-27)
                modifier = Modifier
                    .weight(1f)
                    .drawBehind { drawNightHalo(size.height, HourglassGlow.toPx(), light.darkness, GlowRoom.toPx()) },
            ) {
                HourglassCast(light, modifier = Modifier.matchParentSize())
                Hourglass(
                    quarters = sandQuarters,
                    contentDescription = stringResource(R.string.habit_list_hourglass),
                    modifier = Modifier
                        .offset(y = HourglassSink)
                        .litBy(light, near = true)
                        .clickable(role = Role.Button, onClick = onOpenHourglass),
                )
            }
            // 기념일에만 가운데가 찬다 (2026-12-29)
            Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.weight(slots - 2f)) {
                todayEvent?.let {
                    EventShelfBead(
                        bead = it,
                        earned = eventEarned,
                        drop = drop,
                        light = light,
                        onClick = onOpenEvent,
                    )
                }
            }
            Box(
                contentAlignment = Alignment.BottomCenter,
                // 다이어리도 눌러 여는 물건이라 밤에는 모래시계와 같은 빛을 뒤에 둔다 (2026-12-28 사용자 요청)
                modifier = Modifier
                    .weight(1f)
                    .drawBehind { drawNightHalo(size.height, DiaryGlow.toPx(), light.darkness, GlowRoom.toPx()) },
            ) {
                DiaryBook(
                    half = book,
                    contentDescription = stringResource(R.string.habit_list_diary),
                    modifier = Modifier
                        .offset(y = DiaryBookSink)
                        .litBy(light, near = true)
                        .clickable(role = Role.Button, onClick = onOpenDiary),
                )
            }
        }
    }
}

/** 선반 위로 비워 두는 높이. 키가 큰 모래시계가 인사말에 닿지 않는 만큼이다 (2026-12-27, 58dp 에서). */
private val TopSpace = 72.dp

/** 선반에서 목록의 위 끝까지. 빛이 여기서 잘리지 않고 스러지게 한다 (2026-12-28). */
private val GlowRoom = 82.dp

/** 모래시계 뒤의 빛이 기준으로 삼는 유리의 높이. */
private val HourglassGlow = 80.dp

/** 다이어리 뒤의 빛. 책은 낮고 넓어 옆으로 넉넉히 번지게 한다. */
private val DiaryGlow = 76.dp
