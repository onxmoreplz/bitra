package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BOWL_BEADS
import com.habittracker.bitra.core.designsystem.component.CABINET_BOOKS
import com.habittracker.bitra.core.designsystem.component.CabinetLoad
import com.habittracker.bitra.core.designsystem.component.CabinetPicture
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.cabinetFloorLine
import com.habittracker.bitra.core.designsystem.component.cabinetHeight
import com.habittracker.bitra.core.designsystem.component.lampSpill
import com.habittracker.bitra.core.jarscene.EventBeadRow
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.model.latestEventBeads
import kotlin.math.roundToInt

/**
 * 봉인한 병을 두는 호두나무 벽장 (2027-01-01 사용자 참고 사진, 아치 책장을 바꿈). 한 층이 네 칸이고 선반 위아래로 짧게 나온
 * 칸막이가 칸을 나눈다. 맨 위 판, 병이 늘면 늘어나는 층, 벽 그림자를 이어 그린다.
 * 그림은 `scripts/main/render_walnut_cabinet.py` 이고 치수가 같아야 한다.
 */
@Immutable
internal class CaseImages(
    val top: ImageBitmap,
    private val bays: List<ImageBitmap>,
    val foot: ImageBitmap,
    val floor: ImageBitmap,
    val bowl: ImageBitmap,
) {
    /** 위에서 [index] 번째 층. 맨 위층은 벽 그림자가 그 안에서 시작하고, 아래 층들은 번갈아 써 나뭇결이 덜 되풀이된다. */
    fun bay(index: Int): ImageBitmap = if (index == 0) bays.first() else bays[1 + (index - 1) % (bays.size - 1)]
}

@Composable
internal fun rememberCaseImages(): CaseImages {
    val top = ImageBitmap.imageResource(R.drawable.archive_case_top)
    val first = ImageBitmap.imageResource(R.drawable.archive_case_bay_1)
    val second = ImageBitmap.imageResource(R.drawable.archive_case_bay_2)
    val third = ImageBitmap.imageResource(R.drawable.archive_case_bay_3)
    val foot = ImageBitmap.imageResource(R.drawable.archive_case_foot)
    val floor = ImageBitmap.imageResource(R.drawable.archive_floor)
    val bowl = ImageBitmap.imageResource(R.drawable.archive_bowl)
    return remember(top, first, second, third, foot, floor, bowl) {
        CaseImages(top, listOf(first, second, third), foot, floor, bowl)
    }
}

/** 장의 크기와 병의 자리. 그림을 통째로 [unit] 배로 늘이고 줄인다. 넓은 화면에서는 [WidestCase] 에서 멈춰 가운데에 걸린다. */
@Immutable
internal class CasePlan(screenWidth: Dp) {
    private val width: Dp = minOf(screenWidth - RoomSide * 2, WidestCase)
    val unit: Float = width / CaseWidth

    /** 화면 옆에서 장까지. */
    val side: Dp = (screenWidth - width) / 2

    /** 화면 옆에서 병이 서는 안쪽까지. */
    val inside: Dp = side + CasePost * unit
    val cell: Dp = (width - CasePost * unit * 2) / CASE_COLUMNS
    val jarHeight: Dp = JarTall * unit

    /** 맨 위 판과, 한 층의 높이 (선반까지). */
    val topHeight: Dp = (CaseAbove + CasePost) * unit
    val bayHeight: Dp = (BayOpening + ShelfThick) * unit
    val shelf: Dp = ShelfThick * unit
}

/** 맨 위 판. */
internal fun Modifier.caseTop(image: ImageBitmap, plan: CasePlan, light: RoomLight): Modifier = drawBehind {
    drawCase(image, plan, size.height, light.filter())
}

/** 병이 서는 한 층. 밤에는 나무가 방과 함께 어두워지고 칸 속만 등이 켜진 듯 덜 어둡다. */
internal fun Modifier.caseBay(image: ImageBitmap, plan: CasePlan, light: RoomLight): Modifier = drawBehind {
    val outside = light.filter()
    drawCase(image, plan, size.height, outside)
    if (outside != null) {
        val inside = plan.inside.toPx()
        clipRect(left = inside, right = size.width - inside, bottom = size.height - plan.shelf.toPx()) {
            drawCase(image, plan, size.height, light.filter(near = true))
        }
    }
}

/** 그림에는 왼쪽 [ArtLeft], 오른쪽으로 벽 그림자까지의 둘레가 들어 있다. */
private fun DrawScope.drawCase(image: ImageBitmap, plan: CasePlan, height: Float, filter: ColorFilter?) = drawImage(
    image = image,
    dstOffset = IntOffset((plan.side - ArtLeft * plan.unit).toPx().roundToInt(), 0),
    dstSize = IntSize((ArtWidth * plan.unit).toPx().roundToInt(), height.roundToInt()),
    colorFilter = filter,
    filterQuality = FilterQuality.Medium,
)

/** 장의 밑이 벽에 지는 그림자. */
internal fun Modifier.caseFoot(image: ImageBitmap, plan: CasePlan, light: RoomLight): Modifier =
    height(FootArt * plan.unit).drawBehind { drawCase(image, plan, size.height, light.filter()) }

/**
 * 화면 맨 아래: 메인 화면에서 누른 바로 그 장이 걸레받이 앞 마루에 서 있다 (2027-01-01 사용자 지적 "장을 눌렀는데 갑자기 별도
 * 벽장이 나와 이어지는 느낌이 덜하다"). 누르는 것이 아니다. 벽을 보는 화면이라 마루는 장의 다리 앞까지만 보인다.
 */
@Composable
internal fun ArchiveFloor(
    state: ArchiveState,
    image: ImageBitmap,
    light: RoomLight,
    screenWidth: Dp,
    bottomBar: Dp,
    modifier: Modifier = Modifier,
) {
    val earned = state.cabinet?.earnedDays.orEmpty()
    val row = remember(earned) { EventBeadRow(earned.latestEventBeads(BOWL_BEADS)) }
    val images = rememberEventBeadImages(row)
    val books = remember(state.diaries) { state.diaries.map { it.half }.sorted().takeLast(CABINET_BOOKS) }
    val jars = state.cabinetJars
    val load = remember(row, images, books, jars) {
        CabinetLoad(books, row.beads.mapNotNull { images[it]?.image }, jars.getOrNull(0), jars.getOrNull(1))
    }
    val width = minOf(screenWidth * CABINET_SHARE, WidestCabinet)
    val line = CabinetAbove + cabinetFloorLine(width)
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .height(line + FloorShown + bottomBar)
            // 마루가 이 칸을 넘쳐 그려지므로 층을 만드는 litBy 대신 그림에 빛을 입힌다
            .drawBehind { drawFloor(image, line.toPx(), light.filter()) }
            .clearAndSetSemantics {},
    ) {
        CabinetPicture(
            load = load,
            light = light,
            width = width,
            modifier = Modifier.padding(top = CabinetAbove).lampSpill(light, cabinetHeight = cabinetHeight(width)),
        )
    }
}

/** 벽에 걸린 것들을 위에서부터 놓고 마지막(마루)은 화면 바닥에 붙인다. 벽이 화면보다 길면 그 아래에 이어진다. */
internal object FloorAtBottom : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var top = 0
        sizes.forEachIndexed { index, size ->
            outPositions[index] = if (index == sizes.lastIndex) maxOf(top, totalSize - size) else top
            top += size
        }
    }
}

/** 걸레받이는 높이를 지키고 마루는 화면 폭을 덮게 키운다. 이 칸보다 아래로 넘쳐도 목록의 끝이라 보기 좋게 이어진다. */
private fun DrawScope.drawFloor(image: ImageBitmap, line: Float, filter: ColorFilter?) {
    val unit = 1.dp.toPx()
    val scale = maxOf(size.width, FLOOR_ART_WIDTH * unit) / FLOOR_ART_WIDTH
    val left = (size.width - FLOOR_ART_WIDTH * scale) / 2f
    // 걸레받이의 윗부분이 장과 그 그림자를 덮지 않게 한다
    clipRect(top = 0f, bottom = line + PLANKS * scale) {
        drawSliced(image, SkirtingArt, Rect(0f, line - SKIRTING * unit, size.width, line), unit, filter)
        drawSliced(
            image = image,
            art = PlanksArt,
            place = Rect(Offset(left, line), Offset(left + FLOOR_ART_WIDTH * scale, line + PLANKS * scale)),
            unit = unit,
            filter = filter,
        )
    }
}

/** 벽에 걸고 세운 것들과 화면 옆 사이. */
internal val RoomSide = 24.dp
private val WidestCase = 520.dp

/** 한 층의 칸 수. 칸막이가 그림에 들어 있어 병의 수에 따라 바뀌지 않는다. */
internal const val CASE_COLUMNS = 4

// 장 그림의 치수 (폭 364dp 기준). 스크립트와 같아야 한다
private val CaseWidth = 364.dp
private val CasePost = 12.dp
private val ArtLeft = 14.dp
private val ArtWidth = 408.dp
private val CaseAbove = 10.dp
private val BayOpening = 96.dp
private val ShelfThick = 9.dp
private val FootArt = 70.dp
private val JarTall = 74.dp

// 마루 그림 (412×430dp): 위 30dp 는 걸레받이, 그 아래 400dp 가 마루
private const val FLOOR_ART_WIDTH = 412f
private const val SKIRTING = 30f
private const val PLANKS = 400f
private val SkirtingArt = SlicedArt(FLOOR_ART_WIDTH, Rect(0f, 0f, FLOOR_ART_WIDTH, SKIRTING), Rect(0f, 12f, 0f, 12f))
private val PlanksArt =
    SlicedArt(FLOOR_ART_WIDTH, Rect(0f, SKIRTING, FLOOR_ART_WIDTH, SKIRTING + PLANKS), Rect.Zero)

/** 걸레받이 아래로 보이는 마루. 장의 다리와 그 그림자가 다 들어간다. */
private val FloorShown = 42.dp

/** 병 벽장의 그림자에서 장까지. */
private val CabinetAbove = 22.dp
private const val CABINET_SHARE = 0.64f
private val WidestCabinet = 320.dp
