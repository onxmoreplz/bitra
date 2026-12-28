package com.habittracker.bitra.feature.habitdetail

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.toastSurface
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.nameWithoutId

/**
 * 함께 채우는 병의 몫 (시안 30, 2026-12-28 벽감 아래 가운데로 옮기며 가늘게): 두 색으로 나눈 선 아래에
 * 두 사람이 나란히 서고, 이름과 담은 수 밑에 오늘 담은 수를 적는다. 아직 혼자면 옆자리가 비어 있고 초대를 권한다.
 */
@Composable
internal fun SharedCounts(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shared = state.shared ?: return
    val me = shared.member(shared.myUid)
    val partner = shared.partner
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        ShareBar(state)
        Row(
            verticalAlignment = if (partner == null) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(top = if (partner == null) 0.dp else 12.dp),
        ) {
            me?.let { MemberShare(state, it, stringResource(R.string.habit_detail_shared_you)) }
            when {
                partner != null ->
                    MemberShare(state, partner, partner.displayLabel(), Modifier.weight(1f, fill = false))
                shared.hasOpenSeat -> OpenSeat(onInvite = { onIntent(HabitDetailSharedIntent.OpenInvite) })
                else -> Text(
                    text = stringResource(R.string.habit_detail_shared_waiting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // 상대가 나가 자리가 다시 났다
        if (partner != null && !partner.isActive && shared.hasOpenSeat) {
            BitraTextButton(
                text = stringResource(R.string.habit_detail_shared_invite),
                onClick = { onIntent(HabitDetailSharedIntent.OpenInvite) },
            )
        }
    }
}

/** 한 사람의 몫: "● 나 41" 과 그 아래 "오늘 1". 하루 한도가 사람마다라 내 몫만으로는 둘의 하루가 보이지 않는다 (시안 30). */
@Composable
private fun MemberShare(state: HabitDetailState, member: JarMember, name: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        MemberCount(member.color, name, state.jarBeadsPerMember[member.uid] ?: 0)
        if (state.shared?.partner != null) {
            Text(
                text = stringResource(R.string.habit_detail_shared_today, state.todayBeadsPerMember[member.uid] ?: 0),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

/** 비어 있는 옆자리: 속이 빈 구슬과 "초대하기". */
@Composable
private fun OpenSeat(onInvite: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Box(modifier = Modifier.size(10.dp).border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
        BitraTextButton(
            text = stringResource(R.string.habit_detail_shared_invite),
            onClick = onInvite,
            modifier = Modifier.offset(x = -SeatPull),
        )
    }
}

/** 두 색으로 나눈 가는 선: 병 크기 중 각자 담은 몫. */
@Composable
private fun ShareBar(state: HabitDetailState, modifier: Modifier = Modifier) {
    val members = state.shared?.members.orEmpty()
    val counts = state.jarBeadsPerMember
    val capacity = state.jarSize.beads.coerceAtLeast(1)
    Row(
        modifier = modifier
            .width(BarWidth)
            .height(BarHeight)
            .clip(CircleShape)
            .background(BarTrack.now),
    ) {
        members.forEach { member ->
            val share = (counts[member.uid] ?: 0).toFloat() / capacity
            if (share > 0f) {
                Box(
                    modifier = Modifier
                        .weight(share)
                        .fillMaxHeight()
                        .background(if (member.color == BeadColor.WOOD) BarWood else BarWhite),
                )
            }
        }
        val rest = 1f - counts.values.sum().toFloat() / capacity
        if (rest > 0f) Box(modifier = Modifier.weight(rest))
    }
}

@Composable
internal fun MemberCount(color: BeadColor, name: String, count: Int, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        BeadDot(color)
        Text(
            text = stringResource(R.string.habit_detail_shared_member_count, name, count),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** 멤버 이름. 계정을 지운 사람은 "Deleted account", 이름이 없으면 "Partner". */
@Composable
internal fun JarMember.displayLabel(): String = when {
    accountDeleted -> stringResource(R.string.habit_detail_shared_deleted_account)
    leftAt != null -> stringResource(R.string.habit_detail_shared_former_member)
    displayName.isBlank() -> stringResource(R.string.habit_detail_shared_partner)
    else -> nameWithoutId(displayName)
}

/** 상대 구슬이 막 도착했을 때 위쪽에 잠깐 뜨는 안내 "● Mina added 2 beads". */
@Composable
internal fun PartnerArrivalToast(arrival: PartnerArrival?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = arrival != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        val shown = arrival ?: return@AnimatedVisibility
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .toastSurface(RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            BeadDot(shown.member.color, size = 12.dp)
            Text(
                text = pluralStringResource(
                    R.plurals.habit_detail_shared_arrival,
                    shown.count,
                    shown.member.displayLabel(),
                    shown.count,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** 초대 링크를 Android 공유 창으로 보낸다. 받는 사람이 앱이 없어도 링크가 웹 초대 페이지로 이어진다. */
internal fun Context.shareInvite(effect: HabitDetailSideEffect.ShareInvite) {
    val text = getString(R.string.habit_detail_invite_message, effect.jarTitle, effect.invite.link, effect.invite.code)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, getString(R.string.habit_detail_invite_share_title)))
}

/** 글자 버튼의 안쪽 여백을 덜어, 빈 구슬과 글자 사이를 이름 줄과 같게 한다. */
private val SeatPull = 6.dp
private val BarWidth = 200.dp
private val BarHeight = 4.dp
private val BarTrack = DayNight(Color(0xFFE2DED8), Color(0xFF807A73))
private val BarWood = Color(0xFFD3AF88)
private val BarWhite = Color(0xFFFFFFFF)
