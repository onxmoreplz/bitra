package com.habittracker.bitra.feature.habitlist

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.toastSurface
import com.habittracker.bitra.core.model.BeadStyle

/**
 * 완성한 병 보관함 (2026-12-17 시안): 목록 맨 아래, 새 습관 버튼 위에 바닥에 놓인 줄무늬 유리문 오크 장.
 * 그림은 `scripts/archive/make_archive_cabinet.py` 가 만든 같은 크기의 겹 — 뒤판, 병(자리마다), 앞틀·유리.
 * 병은 완성한 병이 있는 습관의 구슬 모양대로 최대 [ARCHIVE_VISIBLE_JARS] 개 보인다.
 * 글줄과 장 어디를 눌러도 보관함 화면(`feature:archive`)으로 간다 (2026-12-17).
 */
@Composable
internal fun ArchiveCabinet(
    sealedJars: Int,
    firstJar: BeadStyle,
    secondJar: BeadStyle?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = CabinetWidth,
) {
    val description = stringResource(R.string.habit_list_archive_description, sealedJars)
    val label = stringResource(R.string.habit_list_archive_label)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(width)
            .padding(top = ArchiveTop)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onOpen),
    ) {
        ArchivePill(label)
        Box(
            modifier = Modifier
                .padding(top = LabelGap)
                .width(width)
                .aspectRatio(CABINET_ASPECT)
                .semantics { contentDescription = description },
        ) {
            CabinetLayer(R.drawable.archive_cabinet_back)
            // 병이 하나면 가운데, 둘이면 왼쪽·오른쪽 (List 를 인자로 받으면 Compose 가 안정성을 못 안다)
            if (secondJar == null) {
                CabinetLayer(archiveJar(firstJar, JarSlot.CENTER))
            } else {
                CabinetLayer(archiveJar(firstJar, JarSlot.LEFT))
                CabinetLayer(archiveJar(secondJar, JarSlot.RIGHT))
            }
            CabinetLayer(R.drawable.archive_cabinet_front)
        }
    }
}

/** 보관함 위의 알약 (2026-12-18): 글자만 덩그러니 있던 것을 토스트와 같은 크림 바탕 알약에 꺾쇠를 붙여 눌리는 것으로 보이게 한다. */
@Composable
private fun ArchivePill(label: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(LabelHeight)
            .toastSurface(CircleShape)
            .padding(start = 18.dp, end = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = BitraButtonInk,
        )
        BitraIconImage(
            icon = BitraIcon.Chevron,
            tint = BookInkSoft,
            size = 14.dp,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun CabinetLayer(@DrawableRes id: Int) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize(),
    )
}

/** 유리 안 병 자리. 한 병이면 가운데, 두 병이면 왼쪽·오른쪽. */
internal enum class JarSlot {
    LEFT,
    RIGHT,
    CENTER,
}

@DrawableRes
internal fun archiveJar(style: BeadStyle, slot: JarSlot): Int = when (style) {
    BeadStyle.WOOD -> when (slot) {
        JarSlot.LEFT -> R.drawable.archive_jar_wood_left
        JarSlot.RIGHT -> R.drawable.archive_jar_wood_right
        JarSlot.CENTER -> R.drawable.archive_jar_wood_center
    }
    BeadStyle.WHITE -> when (slot) {
        JarSlot.LEFT -> R.drawable.archive_jar_white_left
        JarSlot.RIGHT -> R.drawable.archive_jar_white_right
        JarSlot.CENTER -> R.drawable.archive_jar_white_center
    }
    BeadStyle.ALTERNATING -> when (slot) {
        JarSlot.LEFT -> R.drawable.archive_jar_mixed_left
        JarSlot.RIGHT -> R.drawable.archive_jar_mixed_right
        JarSlot.CENTER -> R.drawable.archive_jar_mixed_center
    }
}

private val ArchiveTop = 36.dp
private val LabelGap = 14.dp
private val LabelHeight = 40.dp
internal val CabinetWidth = 280.dp

/** 올리브나무가 옆에 설 때의 장 너비. 조금 줄여 나무 자리를 낸다. */
internal val CabinetBesideTreeWidth = 232.dp

/**
 * 걸레받이 아래 끝(마루가 시작하는 줄)이 오는 높이: 장 몸통 아래쪽(그림 520px 지점)이라 뒤쪽 다리 끝(585px)보다 위다.
 * 2026-12-18: 장이 벽 가까이 떠 보여 마루를 더 위에서 시작해, 다리가 마루 안쪽에 서게 했다.
 * 보관함 블록(위 여백 + 글줄 + 간격) 위쪽부터의 거리이며, [FloorScene] 이 이 줄에 마루를 맞춘다.
 */
internal fun archiveFloorLine(width: Dp): Dp =
    ArchiveTop + LabelHeight + LabelGap + width * (FLOOR_LINE_PX / CABINET_PX_WIDTH)

private const val FLOOR_LINE_PX = 520f
private const val CABINET_PX_WIDTH = 1100f

/** 그림 한 장의 가로:세로 (1100 × 696 px). */
private const val CABINET_ASPECT = 1100f / 696f
