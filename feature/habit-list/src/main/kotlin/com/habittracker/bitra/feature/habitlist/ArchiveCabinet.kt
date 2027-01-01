package com.habittracker.bitra.feature.habitlist

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadStyle

/**
 * 완성한 병 보관함 (2026-12-17 시안): 목록 맨 아래, 새 습관 버튼 위에 바닥에 놓인 줄무늬 유리문 오크 장.
 * 그림은 `scripts/main/render_room.py` 가 3D 로 렌더링한 겹 — 장, 왼쪽 칸의 구슬 그릇([BeadBowl]), 오른쪽 칸에 비친 병(자리마다, 그 부분만).
 * 병은 완성한 병이 있는 습관의 구슬 모양대로 최대 [ARCHIVE_VISIBLE_JARS] 개 보인다.
 * 글줄과 장 어디를 눌러도 보관함 화면(`feature:archive`)으로 간다 (2026-12-17).
 */
@Composable
internal fun ArchiveCabinet(
    light: RoomLight,
    sealedJars: Int,
    diaries: Int,
    contents: CabinetContents,
    firstJar: BeadStyle?,
    secondJar: BeadStyle?,
    width: Dp,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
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
        ArchiveWord(stringResource(R.string.habit_list_archive_name), color = light.look.ink ?: BookInk)
        Box(
            modifier = Modifier
                .padding(top = LabelGap)
                .width(width)
                .aspectRatio(CABINET_ASPECT)
                .cabinetLight(light)
                .semantics { contentDescription = description },
        ) {
            CabinetLayer(R.drawable.archive_cabinet, modifier = Modifier.fillMaxSize())
            BeadBowl(contents, modifier = Modifier.fillMaxSize())
            // 병은 오른쪽 칸에만 선다. 하나면 칸 가운데, 둘이면 나란히 (List 를 인자로 받으면 Compose 가 안정성을 못 안다)
            // 봉인한 병이 없으면 오른쪽 칸은 비어 있다
            firstJar?.let { JarLayer(it, if (secondJar == null) JarSlot.CENTER else JarSlot.LEFT, width) }
            secondJar?.let { JarLayer(it, JarSlot.RIGHT, width) }
        }
    }
}

/** 보관함 위 벽에 바로 적은 이름 (2026-12-27 사용자 결정, 크림 알약을 바꿈). 가는 밑줄과 화살표로 눌리는 것임을 알린다 (화살표 2026-12-30 시안). */
@Composable
private fun ArchiveWord(label: String, color: Color, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.height(LabelHeight)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = WordSize),
            color = color,
            modifier = Modifier.drawBehind {
                val y = size.height + UnderlineGap.toPx()
                val line = color.copy(alpha = UNDERLINE_ALPHA)
                drawLine(line, Offset(0f, y), Offset(size.width, y), UnderlineWidth.toPx())
                drawArrow(color)
            },
        )
    }
}

/** 이름 오른쪽에 붙는 가는 화살표. 이름은 장 가운데에 그대로 두려고 글 상자 밖에 그린다. */
private fun DrawScope.drawArrow(color: Color) {
    val tip = Offset(size.width + (ArrowGap + ArrowLength).toPx(), size.height / 2f)
    val head = ArrowHead.toPx()
    val stroke = ArrowWidth.toPx()
    drawLine(color, tip.copy(x = size.width + ArrowGap.toPx()), tip, stroke, StrokeCap.Round)
    drawLine(color, tip, tip + Offset(-head, -head), stroke, StrokeCap.Round)
    drawLine(color, tip, tip + Offset(-head, head), stroke, StrokeCap.Round)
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
private val WordSize = 16.textDp
private val UnderlineGap = 2.dp
private val ArrowGap = 7.dp
private val ArrowLength = 11.dp
private val ArrowHead = 4.dp
private val ArrowWidth = 1.dp
private val UnderlineWidth = 1.dp
private const val UNDERLINE_ALPHA = 0.55f
private val CabinetWidth = 232.dp

/** 펼친 폴드·태블릿에서는 벽이 넓어 장도 크게 선다 (2026-12-26). */
private val WideCabinetWidth = 300.dp

/** 좁은 폰(360dp 안팎)에서 장이 차지하는 폭의 비율. 나머지는 왼쪽에 선 나무의 자리다. */
private const val CABINET_SHARE = 0.56f

/** 이 화면에 놓는 장의 폭. 좁은 폰에서는 다 자란 나무와 겹치지 않게 조금 줄인다 (2026-12-31). */
@Composable
internal fun archiveCabinetWidth(wide: Boolean): Dp {
    if (wide) return WideCabinetWidth
    return minOf(CabinetWidth, LocalConfiguration.current.screenWidthDp.dp * CABINET_SHARE)
}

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
