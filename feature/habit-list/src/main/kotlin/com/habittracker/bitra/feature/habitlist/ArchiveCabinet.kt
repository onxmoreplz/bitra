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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.BitraButtonText
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.toastSurface
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.model.BeadStyle

/**
 * 완성한 병 보관함 (2026-12-17 시안): 목록 맨 아래, 새 습관 버튼 위에 바닥에 놓인 줄무늬 유리문 오크 장.
 * 그림은 `scripts/main/render_room.py` 가 3D 로 렌더링한 겹 — 장(왼쪽 칸에 다이어리), 오른쪽 칸에 비친 병(자리마다, 그 부분만).
 * 병은 완성한 병이 있는 습관의 구슬 모양대로 최대 [ARCHIVE_VISIBLE_JARS] 개 보인다.
 * 글줄과 장 어디를 눌러도 보관함 화면(`feature:archive`)으로 간다 (2026-12-17).
 */
@Composable
internal fun ArchiveCabinet(
    light: RoomLight,
    sealedJars: Int,
    diaries: Int,
    firstJar: BeadStyle?,
    secondJar: BeadStyle?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = CabinetWidth,
) {
    val description = listOfNotNull(
        diaries.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.habit_list_archive_diaries, it, it) },
        sealedJars.takeIf { it > 0 }?.let { stringResource(R.string.habit_list_archive_description, it) },
    ).joinToString().ifEmpty { stringResource(R.string.habit_list_archive_empty) }
    val label = stringResource(R.string.habit_list_archive_label)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(width)
            .lampSpill(light, cabinetHeight = width / CABINET_ASPECT)
            .padding(top = ArchiveTop)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onOpen),
    ) {
        ArchivePill(label)
        Box(
            modifier = Modifier
                .padding(top = LabelGap)
                .width(width)
                .aspectRatio(CABINET_ASPECT)
                .cabinetLight(light)
                .semantics { contentDescription = description },
        ) {
            CabinetLayer(R.drawable.archive_cabinet, modifier = Modifier.fillMaxSize())
            // 병은 오른쪽 칸에만 선다. 하나면 칸 가운데, 둘이면 나란히 (List 를 인자로 받으면 Compose 가 안정성을 못 안다)
            // 봉인한 병이 없으면 오른쪽 칸은 비어 있다
            firstJar?.let { JarLayer(it, if (secondJar == null) JarSlot.CENTER else JarSlot.LEFT, width) }
            secondJar?.let { JarLayer(it, JarSlot.RIGHT, width) }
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
            style = BitraButtonText,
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

/** 병이 비치는 유리 부분만 담은 그림을 장 그림의 제자리에 놓는다 (2026-12-22, 메모리를 아끼려 투명한 곳을 잘라 냄). */
@Composable
private fun JarLayer(style: BeadStyle, slot: JarSlot, cabinetWidth: Dp, modifier: Modifier = Modifier) {
    val px = cabinetWidth / CABINET_PX_WIDTH
    CabinetLayer(
        id = archiveJar(style, slot),
        modifier = modifier
            .offset(x = px * slot.left, y = px * JAR_TOP_PX)
            .size(width = px * slot.width, height = px * JAR_HEIGHT_PX),
    )
}

@Composable
private fun CabinetLayer(@DrawableRes id: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier,
    )
}

/** 오른쪽 칸 안의 병 자리. 한 병이면 가운데, 두 병이면 왼쪽·오른쪽. [left]·[width] 는 장 그림(가로 1100) 기준 자리다. */
internal enum class JarSlot(val left: Float, val width: Float) {
    LEFT(left = 575f, width = 215f),
    RIGHT(left = 760f, width = 205f),
    CENTER(left = 575f, width = 390f),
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
internal val CabinetWidth = 232.dp

/** 펼친 폴드·태블릿에서는 벽이 넓어 장도 크게 선다 (2026-12-26). */
internal val WideCabinetWidth = 300.dp

/**
 * 걸레받이 아래 끝(마루가 시작하는 줄)이 오는 높이: 장 그림을 렌더링한 방의 벽 모서리(그림 568px)라, 다리가 마루에 원근대로 선다.
 * 보관함 블록(위 여백 + 글줄 + 간격) 위쪽부터의 거리이며, [FloorScene] 이 이 줄에 마루를 맞춘다.
 */
internal fun archiveFloorLine(width: Dp): Dp =
    ArchiveTop + LabelHeight + LabelGap + width * (FLOOR_LINE_PX / CABINET_PX_WIDTH)

private const val FLOOR_LINE_PX = 568f
private const val CABINET_PX_WIDTH = 1100f

/** 병 그림의 세로 자리 (장 그림 기준, 자리와 무관하게 같다). */
private const val JAR_TOP_PX = 90f
private const val JAR_HEIGHT_PX = 380f

/** 장 그림의 가로:세로. 자리 값은 렌더링 크기(1100 × 696)로 적고, 파일은 880px 로 줄여 둔다. */
private const val CABINET_ASPECT = 1100f / 696f
