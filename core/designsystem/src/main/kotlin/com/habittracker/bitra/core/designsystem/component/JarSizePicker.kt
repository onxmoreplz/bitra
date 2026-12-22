package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize

/**
 * 병 크기 고르기 (2026-12-22): 14·30·100알을 담은 병 셋을 한 바닥선에 나란히 세운다. 구슬 크기가 같고 병만 커서 차이가 바로 보인다.
 * 구슬은 앱의 병보다 작게 그려 여백을 남긴다 (가득 채운 그림은 구슬이 커서 답답했다).
 * 병은 미리 만든 그림이다(물리를 돌리지 않는다). 늘 같은 너비의 세 칸이라 화면이 좁아도 줄이 바뀌지 않는다.
 * 병 수정에서는 키우기만 되므로 지금 크기를 [smallest] 로 넘긴다. 그보다 작은 병은 흐리게 두고 누를 수 없다. 새 병이면 null.
 */
@Composable
fun JarSizePicker(
    selected: JarSize,
    beadStyle: BeadStyle,
    onSelect: (JarSize) -> Unit,
    modifier: Modifier = Modifier,
    smallest: JarSize? = null,
) {
    val hint = when (smallest) {
        null -> null
        JarSize.entries.last() -> R.string.jar_form_size_largest
        else -> R.string.jar_form_size_grow_only
    }
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            JarFormLabel(stringResource(R.string.jar_form_size))
            if (hint != null) {
                Text(
                    text = stringResource(hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 12.dp).fillMaxWidth().selectableGroup(),
        ) {
            JarSize.entries.forEach { size ->
                JarTile(
                    size = size,
                    beadStyle = beadStyle,
                    selected = selected == size,
                    enabled = smallest == null || size.beads >= smallest.beads,
                    onClick = { onSelect(size) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun JarTile(
    size: JarSize,
    beadStyle: BeadStyle,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill by animateColorAsState(if (selected) TileFill else TileFill.copy(alpha = 0f), tileSpec(), label = "fill")
    val ring by animateColorAsState(if (selected) TileRing else TileRing.copy(alpha = 0f), tileSpec(), label = "ring")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .alpha(if (enabled) 1f else LOCKED_ALPHA)
            .clip(TileShape)
            .background(fill)
            .border(RING_WIDTH, ring, TileShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(top = 14.dp, bottom = 12.dp),
    ) {
        // 큰 병 높이만큼 자리를 두고 바닥을 맞춘다
        Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.height(JarSize.LARGE.pictureHeight())) {
            Image(
                painter = painterResource(size.picture(beadStyle)),
                contentDescription = null,
                contentScale = ContentScale.FillHeight,
                modifier = Modifier.height(size.pictureHeight()),
            )
        }
        Text(
            text = stringResource(R.string.jar_form_size_beads, size.beads),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

private fun tileSpec() = tween<Color>(BitraMotion.STATE_MILLIS)

/** 구슬이 셋 다 같은 크기로 보이는 그림 높이(px ÷ 4). 병 아래 그림자 자리 3dp 를 포함한다 (`scripts/edit/make_jar_sizes.py`). */
private fun JarSize.pictureHeight(): Dp = when (this) {
    JarSize.TINY -> 55.25.dp
    JarSize.SMALL -> 68.5.dp
    JarSize.LARGE -> 99.dp
}

@DrawableRes
private fun JarSize.picture(style: BeadStyle): Int = when (this) {
    JarSize.TINY -> style.pick(R.drawable.jar_size_14_wood, R.drawable.jar_size_14_white, R.drawable.jar_size_14_mixed)
    JarSize.SMALL -> style.pick(R.drawable.jar_size_30_wood, R.drawable.jar_size_30_white, R.drawable.jar_size_30_mixed)
    JarSize.LARGE ->
        style.pick(R.drawable.jar_size_100_wood, R.drawable.jar_size_100_white, R.drawable.jar_size_100_mixed)
}

private fun BeadStyle.pick(wood: Int, white: Int, mixed: Int): Int = when (this) {
    BeadStyle.WOOD -> wood
    BeadStyle.WHITE -> white
    BeadStyle.ALTERNATING -> mixed
}

private const val LOCKED_ALPHA = 0.32f
private val RING_WIDTH = 1.5.dp
private val TileShape = RoundedCornerShape(16.dp)
private val TileFill = Color(0xFFF8F6F1)

/** 새 병 화면에서 고른 구슬 색에 두르는 고리와 같은 색. */
private val TileRing = Color(0xFFC9A27A)
