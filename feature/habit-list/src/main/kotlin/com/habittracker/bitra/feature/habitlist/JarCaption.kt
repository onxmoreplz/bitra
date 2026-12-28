package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
private const val SEPARATOR = " · "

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
        NameRow(habit, light)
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

/** 이름 한 줄: 병 이름 + (함께 채우는 병이면) 두 사람의 얼굴 원 (2026-12-14 시안). 사진 대신 이름 첫 글자를 구슬 색 위에 얹는다. */
@Composable
private fun NameRow(habit: HabitCardUi, light: RoomLight, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // 얼굴 원이 없는 병도 같은 높이로 두어, 한 줄에 놓인 이름들의 밑선이 맞는다 (2026-12-24)
        modifier = modifier.heightIn(min = AVATAR_SIZE).padding(horizontal = 4.dp),
    ) {
        Text(
            text = habit.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = NAME_SIZE,
                lineHeight = NAME_LINE,
                fontWeight = FontWeight.Bold,
            ),
            color = light.look.ink ?: BookInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        habit.shared?.let { MemberAvatars(it, modifier = Modifier.padding(start = 5.dp)) }
    }
}

@Composable
private fun MemberAvatars(shared: SharedCardUi, modifier: Modifier = Modifier) {
    val withText = shared.partnerName?.let { stringResource(R.string.habit_list_shared_with, it) }
    Row(modifier = modifier.clearAndSetSemantics { withText?.let { contentDescription = it } }) {
        shared.counts.forEachIndexed { index, member ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = -AVATAR_OVERLAP * index)
                    .size(AVATAR_SIZE)
                    .border(1.5.dp, Color.White, CircleShape),
            ) {
                BeadDot(member.color, size = AVATAR_SIZE)
                // 글자 위아래 여백(font padding)을 빼 원 한가운데에 놓는다 (2026-12-15, 글자가 아래로 쏠렸음)
                Text(
                    text = initialOf(member.name),
                    color = BookInk,
                    style = TextStyle(
                        fontSize = AVATAR_TEXT,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                    ),
                )
            }
        }
    }
}

/** 이름의 첫 글자(없으면 빈 글). 글자 하나가 두 칸짜리 코드면 두 칸을 함께 가져온다. */
internal fun initialOf(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return ""
    return String(Character.toChars(trimmed.codePointAt(0))).uppercase()
}

/** 함께 채우는 병의 몫 "● 6 · ○ 2": 판자 앞에 얹는 작은 알약 (2026-12-14 시안). */
@Composable
internal fun SharedCountPill(shared: SharedCardUi, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shadow(2.dp, CircleShape)
            .background(PillFill.now, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        shared.counts.forEachIndexed { index, member ->
            if (index > 0) Text(text = SEPARATOR, style = style, color = PillInkSoft.now)
            BeadDot(member.color, size = 8.dp)
            Text(
                text = member.count.toString(),
                style = style,
                color = PillInk.now,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

private val PillFill = DayNight(Color(0xF2FFFFFF), Color(0xF26A6058))
private val PillInk = DayNight(BookInk, NightTones.Ink)
private val PillInkSoft = DayNight(BookInkSoft, NightTones.Soft)
private val AVATAR_SIZE = 18.dp
private val AVATAR_OVERLAP = 5.dp
private val AVATAR_TEXT = 9.textDp
