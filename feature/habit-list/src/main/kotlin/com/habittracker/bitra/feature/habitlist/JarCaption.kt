package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp

internal val BookInk = Color(0xFF3A2E24)
internal val BookInkSoft = Color(0xFF7A6652)
private val NAME_SIZE = 12.textDp
private val COUNT_SIZE = 10.textDp
private val NAME_LINE = 18.textDp
private val COUNT_LINE = 14.textDp
private val CAPTION_GAP = 6.dp

/** 병 위의 글줄: 이름 → 담은 수. 오늘 담았는지는 병의 이름표와 밝기, 접근성 설명으로 알린다 (2026-12-10 시안). */
@Composable
internal fun JarCaption(habit: HabitCardUi, light: RoomLight) {
    val countDescription = pluralStringResource(
        R.plurals.habit_list_count_description,
        habit.beadsInCurrentJar,
        habit.beadsInCurrentJar,
        habit.jarCapacity,
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        JarName(habit.title, light)
        Row(
            verticalAlignment = Alignment.Bottom,
            // "86" "/100" 을 따로 읽지 않고 한 문장으로
            modifier = Modifier.clearAndSetSemantics { contentDescription = countDescription },
        ) {
            Text(
                text = habit.beadsInCurrentJar.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = COUNT_SIZE, lineHeight = COUNT_LINE),
                color = light.look.ink ?: BookInk,
            )
            Text(
                text = stringResource(R.string.habit_list_of_jar, habit.jarCapacity),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = COUNT_SIZE, lineHeight = COUNT_LINE),
                color = light.look.inkSoft ?: BookInkSoft,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(CAPTION_GAP))
    }
}

/** 이름 한 줄. 함께 채우는 병도 이름만 둔다: 얼굴 원이 옆에 있으면 이름이 잘려 알약으로 옮겼다 (2026-12-29, [SharedCountPill]). */
@Composable
private fun JarName(title: String, light: RoomLight, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = NAME_SIZE,
            lineHeight = NAME_LINE,
            fontWeight = FontWeight.Bold,
        ),
        color = light.look.ink ?: BookInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** 이름의 첫 글자(없으면 빈 글). 글자 하나가 두 칸짜리 코드면 두 칸을 함께 가져온다. */
internal fun initialOf(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return ""
    return String(Character.toChars(trimmed.codePointAt(0))).uppercase()
}

/**
 * 함께 채우는 병의 몫: 판자 앞에 얹는 작은 알약 (2026-12-14 시안). 사람마다 얼굴 원과 담은 수를 나란히 둔다.
 * 누구와 채우는지는 병의 접근성 설명이 말하므로 원 안의 첫 글자는 따로 읽지 않는다.
 */
@Composable
internal fun SharedCountPill(shared: SharedCardUi, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            // 폭 320dp 폰은 병 한 칸이 알약보다 좁아 수가 두 줄로 꺾였다. 칸을 조금 넘더라도 한 줄로 둔다 (2026-12-29)
            .wrapContentWidth(unbounded = true)
            .shadow(2.dp, CircleShape)
            .background(PillFill.now, CircleShape)
            // 도자기 이름표처럼 테 안쪽에 가는 선이 한 줄 돈다 (2026-12-30 시안)
            .padding(1.5.dp)
            .border(PILL_LINE, PillRim.now, CircleShape)
            .padding(start = 3.dp, top = 2.dp, end = 7.dp, bottom = 2.dp),
    ) {
        shared.counts.forEachIndexed { index, member ->
            if (index > 0) Box(modifier = Modifier.size(PILL_DOT).background(PillInk.now, CircleShape))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MemberFace(member)
                Text(
                    text = member.count.toString(),
                    style = MaterialTheme.typography.labelSmall
                        .copy(fontSize = PILL_TEXT, lineHeight = PILL_LINE_HEIGHT),
                    color = PillInk.now,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 3.dp),
                )
            }
        }
    }
}

/** 얼굴 원: 사진 대신 이름 첫 글자를 그 사람의 구슬 위에 얹는다. */
@Composable
private fun MemberFace(member: MemberBeads, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(FACE_SIZE).clearAndSetSemantics {}) {
        BeadDot(member.color, size = FACE_SIZE)
        // 글자 위아래 여백(font padding)을 빼 원 한가운데에 놓는다 (2026-12-15, 글자가 아래로 쏠렸음)
        Text(
            text = initialOf(member.name),
            color = BookInk,
            style = TextStyle(
                fontSize = FACE_TEXT,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
    }
}

private val PillFill = DayNight(Color(0xFFFAF6EC), Color(0xF26A6058))
private val PillRim = DayNight(Color(0xFFDDD0B9), Color(0x33F4ECDE))
private val PILL_LINE = 0.75.dp
private val PILL_DOT = 2.dp
private val PillInk = DayNight(BookInk, NightTones.Ink)
private val PILL_TEXT = 9.5.textDp
private val PILL_LINE_HEIGHT = 13.textDp
private val FACE_SIZE = 13.dp
private val FACE_TEXT = 7.5.textDp
