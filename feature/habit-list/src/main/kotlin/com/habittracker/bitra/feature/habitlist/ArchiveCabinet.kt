package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.CabinetLoad
import com.habittracker.bitra.core.designsystem.component.CabinetPicture
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.cabinetFloorLine
import com.habittracker.bitra.core.designsystem.component.cabinetHeight
import com.habittracker.bitra.core.designsystem.component.lampSpill
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.EventBeadRow
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.model.BeadStyle

/**
 * 완성한 병 보관함 (2026-12-17 시안): 목록 맨 아래, 새 습관 버튼 위에 바닥에 놓인 유리문 오크 장([CabinetPicture]).
 * 보관함 화면 맨 아래에도 똑같은 장이 서서 두 화면이 같은 방으로 이어진다 (2027-01-01).
 * 이름은 장 위에 세운 작은 카드에 적는다. 카드와 장 어디를 눌러도 보관함 화면(`feature:archive`)으로 간다.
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
    val images = rememberEventBeadImages(remember(contents) { EventBeadRow(contents.beads) })
    val load = remember(contents, images, firstJar, secondJar) {
        CabinetLoad(contents.books, contents.beads.mapNotNull { images[it]?.image }, firstJar, secondJar)
    }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .width(width)
            .lampSpill(light, cabinetHeight = cabinetHeight(width))
            .padding(top = ArchiveTop)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.habit_list_archive_label),
                onClick = onOpen,
            ),
    ) {
        CabinetPicture(
            load = load,
            light = light,
            width = width,
            modifier = Modifier
                .padding(top = cabinetTop(width))
                .semantics { contentDescription = description },
        )
        NameCard(stringResource(R.string.habit_list_archive_name))
    }
}

/**
 * 장 위에 세운 이름 카드 (2027-01-01 사용자 지적 "글자가 장과 너무 떨어져 있다", 벽에 적던 것을 바꿈).
 * 벽에 적으면 허리 몰딩 위로 올려야 해서 장과 멀어진다. 가는 화살표로 눌리는 것임을 알린다.
 */
@Composable
private fun NameCard(label: String, modifier: Modifier = Modifier) {
    val paper = CardPaper.now
    val fold = CardFold.now
    val ink = CardInk.now
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(CardHeight)
            .drawBehind { drawCard(paper, fold) }
            .padding(horizontal = CardSides),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = WordSize, lineHeight = WordSize),
            color = ink,
            maxLines = 1,
        )
        Spacer(
            modifier = Modifier
                .padding(start = ArrowGap)
                .size(ArrowLength, ArrowHead * 2)
                .drawBehind { drawArrow(ink) },
        )
    }
}

/** 두꺼운 미색 종이 한 장: 오른쪽 아래로 지는 짧은 그림자와, 위쪽이 살짝 밝은 면. */
private fun DrawScope.drawCard(paper: Color, fold: Color) {
    val round = CornerRadius(CardRound.toPx())
    val shade = CardShade.toPx()
    drawOval(FootShade, topLeft = Offset(shade, size.height - shade), size = Size(size.width, shade * 2))
    drawRoundRect(SideShade, topLeft = Offset(shade, shade / 2), size = size, cornerRadius = round)
    drawRoundRect(Brush.verticalGradient(listOf(paper, fold)), cornerRadius = round)
}

private fun DrawScope.drawArrow(color: Color) {
    val tip = Offset(size.width, size.height / 2f)
    val head = ArrowHead.toPx()
    val stroke = ArrowWidth.toPx()
    drawLine(color, tip.copy(x = 0f), tip, stroke, StrokeCap.Round)
    drawLine(color, tip, tip + Offset(-head, -head), stroke, StrokeCap.Round)
    drawLine(color, tip, tip + Offset(-head, head), stroke, StrokeCap.Round)
}

/** 카드의 밑이 장 윗면 안쪽에 닿도록, 카드 높이보다 조금 덜 내린다. */
private fun cabinetTop(width: Dp): Dp = CardHeight - width * CARD_SINK

private val ArchiveTop = 30.dp
private val CardHeight = 27.dp
private val CardSides = 13.dp
private val CardRound = 2.dp
private val CardShade = 2.dp
private const val CARD_SINK = 0.036f
private val CardPaper = DayNight(Color(0xFFFCF9F2), Color(0xFF756C63))
private val CardFold = DayNight(Color(0xFFF1EBDF), Color(0xFF665E56))
private val CardInk = DayNight(BookInk, Color(0xFFF7F0E3))
private val FootShade = Color(0x40281A0E)
private val SideShade = Color(0x24281A0E)
private val WordSize = 14.textDp
private val ArrowGap = 8.dp
private val ArrowLength = 11.dp
private val ArrowHead = 3.5.dp
private val ArrowWidth = 1.dp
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
 * 걸레받이 아래 끝(마루가 시작하는 줄)이 오는 높이. 보관함 묶음(위 여백 + 카드) 위쪽부터의 거리이며, [FloorScene] 이 이 줄에 마루를 맞춘다.
 */
internal fun archiveFloorLine(width: Dp): Dp = ArchiveTop + cabinetTop(width) + cabinetFloorLine(width)
