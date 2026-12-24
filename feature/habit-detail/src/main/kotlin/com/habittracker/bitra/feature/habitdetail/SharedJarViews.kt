package com.habittracker.bitra.feature.habitdetail

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.toastSurface
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.nameWithoutId

/**
 * 함께 채우는 병의 몫 (시안 30): 두 색으로 나눈 막대와 "● You 41 ● Mina 35".
 * 아직 아무도 참여하지 않았으면 초대를 권한다.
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
    val counts = state.jarBeadsPerMember
    Column(modifier = modifier.fillMaxWidth()) {
        ShareBar(state)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) {
            me?.let { MemberCount(it.color, stringResource(R.string.habit_detail_shared_you), counts[it.uid] ?: 0) }
            if (partner != null) {
                Box(modifier = Modifier.size(10.dp))
                MemberCount(partner.color, partner.displayLabel(), counts[partner.uid] ?: 0)
                // 오늘 각자 담은 수: 하루 한도가 사람마다라 내 몫만으로는 둘의 하루가 보이지 않는다 (시안 30)
                val today = state.todayBeadsPerMember
                Text(
                    text = stringResource(
                        R.string.habit_detail_shared_today,
                        today[shared.myUid] ?: 0,
                        partner.displayLabel(),
                        today[partner.uid] ?: 0,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = stringResource(R.string.habit_detail_shared_waiting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
        if (partner?.isActive != true && shared.hasOpenSeat) {
            Text(
                text = stringResource(R.string.habit_detail_shared_invite),
                style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clickable(role = Role.Button) { onIntent(HabitDetailSharedIntent.OpenInvite) }
                    .padding(vertical = 6.dp),
            )
        }
    }
}

/** 두 색으로 나눈 막대: 병 크기 중 각자 담은 몫. */
@Composable
private fun ShareBar(state: HabitDetailState, modifier: Modifier = Modifier) {
    val members = state.shared?.members.orEmpty()
    val counts = state.jarBeadsPerMember
    val capacity = state.jarSize.beads.coerceAtLeast(1)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(BarTrack),
    ) {
        members.forEach { member ->
            val share = (counts[member.uid] ?: 0).toFloat() / capacity
            if (share > 0f) {
                Box(
                    modifier = Modifier
                        .weight(share)
                        .height(8.dp)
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

private val BarTrack = Color(0xFFF3EFEA)
private val BarWood = Color(0xFFE3C9AD)
private val BarWhite = Color(0xFFDCD9D4)
