package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import kotlin.math.roundToInt

/**
 * 봉인한 병을 두는 밝은 오크 장 (2027-01-02 사용자 시안, 호두나무 벽장을 바꿈). 액자처럼 45도로 맞춘 틀이고 층마다 위에
 * 가는 등이 있다. 맨 위 판, 병이 늘면 늘어나는 층, 아래 귀를 이어 그린다.
 * 그림은 `scripts/main/render_oak_case.py` 이고 치수가 같아야 한다.
 */
@Immutable
internal class CaseImages(
    val top: ImageBitmap,
    private val bays: List<ImageBitmap>,
    val foot: ImageBitmap,
    val floor: ImageBitmap,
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
    return remember(top, first, second, third, foot, floor) {
        CaseImages(top, listOf(first, second, third), foot, floor)
    }
}

/**
 * 보관함에 거는 것들의 자리. 폭 412dp 에 맞춘 그림을 통째로 [unit] 배로 늘이고 줄인다. 장식장·선반·병 장의 양 끝이
 * 나란하다. 넓은 화면에서는 [WidestCase] 에서 멈춰 가운데에 걸린다.
 */
@Immutable
internal class CasePlan(screenWidth: Dp) {
    val width: Dp = minOf(screenWidth - RoomSide * 2, WidestCase)
    val unit: Float = width / CaseWidth

    /** 화면 옆에서 장까지. */
    val side: Dp = (screenWidth - width) / 2

    /** 화면 옆에서 병이 서는 안쪽까지. */
    val inside: Dp = side + CasePost * unit
    val cell: Dp = (width - CasePost * unit * 2) / CASE_COLUMNS
    val jarHeight: Dp = JarTall * unit

    /** 맨 위 판과, 한 층의 높이 (밑판까지), 장의 밑으로 더 담는 벽. */
    val topHeight: Dp = (CaseAbove + CasePost) * unit
    val bayHeight: Dp = (BayOpening + ShelfThick) * unit
    val shelf: Dp = ShelfThick * unit
    val footHeight: Dp = FootBelow * unit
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

/**
 * 장의 아래 귀와 벽에 지는 그림자. 그림의 윗부분은 마지막 층의 밑판과 겹치므로 양 끝의 맞춤만 덧그려
 * 밑판에 새긴 해를 가리지 않는다.
 */
internal fun Modifier.caseFoot(image: ImageBitmap, plan: CasePlan, light: RoomLight): Modifier =
    height(plan.footHeight).drawBehind {
        val over = plan.shelf.toPx()
        val edge = plan.side.toPx()
        val corner = plan.inside.toPx()
        val filter = light.filter()
        fun part(left: Float, top: Float, right: Float, bottom: Float) = clipRect(left, top, right, bottom) {
            translate(top = -over) { drawCase(image, plan, size.height + over, filter) }
        }
        part(0f, 0f, size.width, size.height)
        // 벽의 그림자까지 덧그리면 두 번 짙어지므로 나무 자리만
        part(edge, -over, corner, 0f)
        part(size.width - corner, -over, size.width - edge, 0f)
    }

/** 화면 맨 아래의 오크 걸레받이와 마루. 벽을 보는 화면이라 마루는 조금만 보인다. */
@Composable
internal fun ArchiveFloor(
    image: ImageBitmap,
    light: RoomLight,
    bottomBar: Dp,
    modifier: Modifier = Modifier,
) {
    val line = FloorAbove + SKIRTING.dp
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(line + FloorShown + bottomBar)
            // 마루가 이 칸을 넘쳐 그려지므로 층을 만드는 litBy 대신 그림에 빛을 입힌다
            .drawBehind { drawFloor(image, line.toPx(), light.filter()) },
    )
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
internal val RoomSide = 22.dp
private val WidestCase = 520.dp

/** 한 층의 칸 수. */
internal const val CASE_COLUMNS = 6

// 장 그림의 치수 (폭 368dp 기준). 스크립트와 같아야 한다
private val CaseWidth = 368.dp
private val CasePost = 11.dp
private val ArtLeft = 14.dp
private val ArtWidth = 412.dp
private val CaseAbove = 10.dp
private val BayOpening = 100.dp
private val ShelfThick = 15.dp
private val FootBelow = 60.dp
private val JarTall = 74.dp

// 마루 그림 (412×430dp): 위 30dp 는 걸레받이, 그 아래 400dp 가 마루
private const val FLOOR_ART_WIDTH = 412f
private const val SKIRTING = 30f
private const val PLANKS = 400f
private val SkirtingArt = SlicedArt(FLOOR_ART_WIDTH, Rect(0f, 0f, FLOOR_ART_WIDTH, SKIRTING), Rect(0f, 12f, 0f, 12f))
private val PlanksArt =
    SlicedArt(FLOOR_ART_WIDTH, Rect(0f, SKIRTING, FLOOR_ART_WIDTH, SKIRTING + PLANKS), Rect.Zero)

/** 병 장의 그림자에서 걸레받이까지의 벽과, 걸레받이 아래로 보이는 마루. */
private val FloorAbove = 16.dp
private val FloorShown = 60.dp
