package com.habittracker.bitra.feature.archive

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * 봉인한 병을 두는 아치 책장 (2026-12-31 사용자 참고 사진, 병 이름표가 붙은 진열장을 바꿈). 둥근 지붕 아래의 첫 층,
 * 병이 늘면 늘어나는 층, 다리 토막을 이어 그린다. 그림은 `scripts/main/render_arch_cabinet.py` 이고 치수가 같아야 한다.
 */
@Immutable
internal class ArchImages(
    val roof: ImageBitmap,
    private val bays: List<ImageBitmap>,
    val foot: ImageBitmap,
    val floor: ImageBitmap,
    val bowl: ImageBitmap,
) {
    /** 지붕 아래로 [index] 번째 층. 돌려 써 나뭇결이 되풀이되지 않는다. */
    fun bay(index: Int): ImageBitmap = bays[index % bays.size]
}

@Composable
internal fun rememberArchImages(): ArchImages {
    val roof = ImageBitmap.imageResource(R.drawable.archive_arch_top)
    val first = ImageBitmap.imageResource(R.drawable.archive_arch_bay_1)
    val second = ImageBitmap.imageResource(R.drawable.archive_arch_bay_2)
    val third = ImageBitmap.imageResource(R.drawable.archive_arch_bay_3)
    val foot = ImageBitmap.imageResource(R.drawable.archive_arch_foot)
    val floor = ImageBitmap.imageResource(R.drawable.archive_floor)
    val bowl = ImageBitmap.imageResource(R.drawable.archive_bowl)
    return remember(roof, first, second, third, foot, floor, bowl) {
        ArchImages(roof, listOf(first, second, third), foot, floor, bowl)
    }
}

/** 책장의 크기와 병의 자리. 그림을 통째로 [unit] 배로 늘이고 줄인다. 넓은 화면에서는 [WidestCase] 에서 멈춰 가운데에 선다. */
@Immutable
internal class ArchPlan(jars: Int, screenWidth: Dp) {
    private val width: Dp = minOf(screenWidth - RoomSide * 2, WidestCase)
    val unit: Float = width / CaseWidth

    /** 화면 옆에서 책장까지. */
    val side: Dp = (screenWidth - width) / 2

    /** 화면 옆에서 병이 서는 안쪽까지. */
    val inside: Dp = side + CasePost * unit

    /** 한 층에 놓는 병의 수. 많아지면 작게 하나 더 놓아 스크롤을 줄인다. */
    val columns: Int = if (jars > ROOMY_JARS) MANY_COLUMNS else FEW_COLUMNS
    val cell: Dp = (width - CasePost * unit * 2) / columns
    val jarHeight: Dp = (if (columns == FEW_COLUMNS) RoomyJar else SmallJar) * unit

    /** 지붕 아래 층과 그 아래 한 층의 높이 (선반까지). */
    val roofHeight: Dp = (RoofAbove + RoofRise + ShelfThick) * unit
    val bayHeight: Dp = (BayOpening + ShelfThick) * unit
    val shelf: Dp = ShelfThick * unit
}

/** 둥근 지붕 아래의 첫 층. 칸 속은 밤에도 은은하게 밝다. */
internal fun Modifier.archRoof(image: ImageBitmap, plan: ArchPlan, light: RoomLight): Modifier = drawBehind {
    val unit = plan.unit.dp.toPx()
    drawPart(image, plan, light) {
        val centre = size.width / 2
        val sill = size.height - plan.shelf.toPx()
        val across = (CaseWidth.value / 2 - CasePost.value) * unit
        val rise = (RoofRise.value - CasePost.value) * unit
        for (step in 0..ROOF_STEPS) {
            val turn = PI.toFloat() * step / ROOF_STEPS
            val x = centre - across * sign(cos(turn)) * abs(cos(turn)).pow(ROOF_ROUND)
            val y = sill - rise * sin(turn).coerceAtLeast(0f).pow(ROOF_ROUND)
            if (step == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/** 지붕 아래로 이어지는 층. */
internal fun Modifier.archBay(image: ImageBitmap, plan: ArchPlan, light: RoomLight): Modifier = drawBehind {
    drawPart(image, plan, light) {
        val inside = plan.inside.toPx()
        addRect(Rect(inside, 0f, size.width - inside, size.height - plan.shelf.toPx()))
    }
}

/** 책장의 한 토막. 밤에는 나무가 방과 함께 어두워지고 [inside] 만 등이 켜진 듯 덜 어둡다. */
private fun DrawScope.drawPart(image: ImageBitmap, plan: ArchPlan, light: RoomLight, inside: Path.() -> Unit) {
    val outside = light.filter()
    drawCase(image, plan, size.height, outside)
    if (outside != null) {
        clipPath(Path().apply(inside)) { drawCase(image, plan, size.height, light.filter(near = true)) }
    }
}

/** 그림에는 왼쪽 [ArtLeft], 오른쪽으로 벽 그림자까지의 둘레가 들어 있다. */
private fun DrawScope.drawCase(image: ImageBitmap, plan: ArchPlan, height: Float, filter: ColorFilter?) = drawImage(
    image = image,
    dstOffset = IntOffset((plan.side - ArtLeft * plan.unit).toPx().roundToInt(), 0),
    dstSize = IntSize((ArtWidth * plan.unit).toPx().roundToInt(), height.roundToInt()),
    colorFilter = filter,
    filterQuality = FilterQuality.Medium,
)

/** 책장의 다리와 마루. 목록이 짧으면 마루가 화면 끝까지 이어지고, 내비게이션 바 뒤까지 깔린다. */
@Composable
internal fun ArchFoot(
    images: ArchImages,
    plan: ArchPlan,
    light: RoomLight,
    bottomBar: Dp,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(FootArt * plan.unit + FloorBelow + bottomBar)
            .drawBehind {
                // 마루가 이 칸을 넘쳐 그려지므로 층을 만드는 litBy 대신 그림마다 빛을 입힌다
                val filter = light.filter()
                drawFloor(images.floor, (FloorLine * plan.unit).toPx(), filter)
                drawCase(images.foot, plan, (FootArt * plan.unit).toPx(), filter)
            },
    )
}

/** 걸레받이는 높이를 지키고 마루는 화면 폭을 덮게 키운다. 이 칸보다 아래로 넘쳐도 목록의 끝이라 보기 좋게 이어진다. */
private fun DrawScope.drawFloor(image: ImageBitmap, line: Float, filter: ColorFilter?) {
    val unit = 1.dp.toPx()
    val scale = maxOf(size.width, FLOOR_ART_WIDTH * unit) / FLOOR_ART_WIDTH
    val left = (size.width - FLOOR_ART_WIDTH * scale) / 2f
    // 걸레받이의 윗부분이 이 칸 위의 선반을 덮지 않게 한다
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

// 책장 그림의 치수 (폭 364dp 기준). 스크립트와 같아야 한다
private val CaseWidth = 364.dp
private val CasePost = 12.dp
private val ArtLeft = 14.dp
private val ArtWidth = 408.dp
private val RoofAbove = 10.dp
private val RoofRise = 132.dp
private val BayOpening = 100.dp
private val ShelfThick = 10.dp
private val FootArt = 70.dp

/** 지붕 곡선의 둥글기 (스크립트의 2 / ROUND). */
private const val ROOF_ROUND = 2f / 2.12f
private const val ROOF_STEPS = 48

private const val ROOMY_JARS = 14
private const val FEW_COLUMNS = 4
private const val MANY_COLUMNS = 5
private val RoomyJar = 74.dp
private val SmallJar = 60.dp

// 마루 그림 (412×430dp): 위 30dp 는 걸레받이, 그 아래 400dp 가 마루
private const val FLOOR_ART_WIDTH = 412f
private const val SKIRTING = 30f
private const val PLANKS = 400f
private val SkirtingArt = SlicedArt(FLOOR_ART_WIDTH, Rect(0f, 0f, FLOOR_ART_WIDTH, SKIRTING), Rect(0f, 12f, 0f, 12f))
private val PlanksArt =
    SlicedArt(FLOOR_ART_WIDTH, Rect(0f, SKIRTING, FLOOR_ART_WIDTH, SKIRTING + PLANKS), Rect.Zero)

/** 마지막 선반 아래에서 벽과 마루가 만나는 줄까지. */
private val FloorLine = 31.7.dp

/** 다리 앞에 보이는 마루. */
private val FloorBelow = 54.dp
