package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryHalf
import kotlin.math.roundToInt

/**
 * 유리문 오크 장 안에 든 것. 왼쪽 칸에는 나무 구슬 그릇과 그 위에 얹은 기념일 구슬의 그림([beads], 최근 것부터),
 * 곁에 최근의 지난 다이어리([books], 오래된 것부터). 오른쪽 칸에는 봉인한 병의 구슬 모양([firstJar]·[secondJar]).
 */
@Immutable
class CabinetLoad(
    val books: List<DiaryHalf>,
    val beads: List<ImageBitmap>,
    val firstJar: BeadStyle?,
    val secondJar: BeadStyle?,
)

/**
 * 메인 화면 바닥과 보관함 화면 맨 아래에 똑같이 서는 장 (2027-01-01). 그림은 `scripts/main/render_room.py` 가 3D 로 렌더링한 겹 —
 * 장, 왼쪽 칸의 구슬 그릇, 오른쪽 칸에 비친 병(자리마다, 그 부분만)이다.
 */
@Composable
fun CabinetPicture(load: CabinetLoad, light: RoomLight, width: Dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier.width(width).aspectRatio(CABINET_ASPECT).cabinetLight(light)) {
        CabinetLayer(R.drawable.archive_cabinet, modifier = Modifier.fillMaxSize())
        BeadBowl(load, modifier = Modifier.fillMaxSize())
        // 병은 오른쪽 칸에만 선다. 하나면 칸 가운데, 둘이면 나란히
        load.firstJar?.let { JarLayer(it, if (load.secondJar == null) JarSlot.CENTER else JarSlot.LEFT, width) }
        load.secondJar?.let { JarLayer(it, JarSlot.RIGHT, width) }
    }
}

/** 장 그림 위 끝에서 벽과 마루가 만나는 줄까지. 그 줄에 걸레받이의 아래 끝을 맞추면 다리가 마루에 원근대로 선다. */
fun cabinetFloorLine(width: Dp): Dp = width * (FLOOR_LINE_PX / CABINET_PX_WIDTH)

/** 장 그림의 높이. */
fun cabinetHeight(width: Dp): Dp = width / CABINET_ASPECT

/** 지난 다이어리는 반년이 지나야 생기므로 첫날부터 그릇을 두고, 다이어리가 생기면 오른쪽으로 비켜선다. 자리는 그림(880px)의 점이다. */
@Composable
private fun BeadBowl(load: CabinetLoad, modifier: Modifier = Modifier) {
    val moved = load.books.isNotEmpty()
    val bowl = ImageBitmap.imageResource(
        if (moved) R.drawable.archive_bowl_right else R.drawable.archive_bowl_center,
    )
    val spines = load.books.map { half -> key(half) { ImageBitmap.imageResource(diarySpineArt(half)) } }
    Spacer(
        modifier = modifier.drawBehind {
            scale(size.width / CABINET_ART_WIDTH, pivot = Offset.Zero) {
                drawImage(bowl, topLeft = BowlAt)
                val centre = if (moved) BOWL_MOVED else BOWL_CENTRE
                behindFlutes {
                    spines.forEachIndexed { index, spine -> drawSpine(spine, FIRST_BOOK + index * BOOK_PITCH) }
                    // 뒤에 앉은 것부터 그린다
                    BeadSeats.zip(load.beads).asReversed().forEach { (seat, bead) ->
                        drawSeated(bead, Offset(centre + seat.x, seat.y))
                    }
                }
            }
        },
    )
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
private enum class JarSlot(val left: Float, val width: Float) {
    LEFT(left = 575f, width = 215f),
    RIGHT(left = 760f, width = 205f),
    CENTER(left = 575f, width = 390f),
}

@DrawableRes
private fun archiveJar(style: BeadStyle, slot: JarSlot): Int = when (style) {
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

private fun DrawScope.drawSpine(image: ImageBitmap, left: Float) = drawImage(
    image = image,
    dstOffset = IntOffset(
        x = (left - SPINE_LEFT * SPINE_SCALE).roundToInt(),
        y = (BOOK_FOOT - SPINE_FOOT * SPINE_SCALE).roundToInt(),
    ),
    dstSize = IntSize((SPINE_WIDTH * SPINE_SCALE).roundToInt(), (SPINE_HEIGHT * SPINE_SCALE).roundToInt()),
    colorFilter = InsideLight,
    filterQuality = FilterQuality.Medium,
)

private fun DrawScope.drawSeated(image: ImageBitmap, at: Offset) {
    val radius = BEAD_SIDE / 2f
    val foot = at + Offset(0f, radius * SHADE_DROP)
    drawCircle(
        brush = Brush.radialGradient(listOf(BeadShade, Color.Transparent), center = foot, radius = radius),
        radius = radius,
        center = foot,
    )
    drawImage(
        image = image,
        dstOffset = IntOffset((at.x - radius).roundToInt(), (at.y - radius).roundToInt()),
        dstSize = IntSize(BEAD_SIDE.roundToInt(), BEAD_SIDE.roundToInt()),
        colorFilter = InsideLight,
        filterQuality = FilterQuality.Medium,
    )
}

/** 앱이 그린 것도 장의 골진 유리 너머에 있는 것처럼, 그린 자리에만 세로 골의 그늘과 빛을 얹는다. */
private fun DrawScope.behindFlutes(content: DrawScope.() -> Unit) {
    val glass = Rect(Offset(GLASS_LEFT, GLASS_TOP), Size(GLASS_WIDTH, GLASS_HEIGHT))
    drawIntoCanvas { it.saveLayer(glass, Paint()) }
    content()
    var x = glass.left
    while (x < glass.right) {
        drawFlute(FluteShade, x, glass)
        drawFlute(FluteShine, x + FLUTE * SHINE_AT, glass)
        x += FLUTE
    }
    drawIntoCanvas { it.restore() }
}

private fun DrawScope.drawFlute(color: Color, x: Float, glass: Rect) = drawLine(
    color = color,
    start = Offset(x, glass.top),
    end = Offset(x, glass.bottom),
    strokeWidth = FLUTE * FLUTE_LINE,
    blendMode = BlendMode.SrcAtop,
)

/** 그릇에 얹는 기념일 구슬의 수와, 꽂히는 지난 다이어리의 수. */
const val BOWL_BEADS = 5
const val CABINET_BOOKS = 3

// 장 그림(880px) 위의 자리. 그릇 겹은 `scripts/main/render_room.py` 의 BOWL_CROP 과 같아야 한다
private const val CABINET_ART_WIDTH = 880f
private val BowlAt = Offset(92f, 80f)
private const val BOWL_CENTRE = 260f
private const val BOWL_MOVED = 322f

/** 그릇 가운데에서 구슬까지의 가로 거리와 세로 자리. 가장 최근 구슬이 맨 앞 가운데다. */
private val BeadSeats = listOf(
    Offset(0f, 266f),
    Offset(-47f, 262f),
    Offset(47f, 262f),
    Offset(-25f, 224f),
    Offset(25f, 224f),
)
private const val BEAD_SIDE = 60f
private const val SHADE_DROP = 0.35f
private val BeadShade = Color(0x8A2A1508)

// 책등 그림 (78×188): 책등은 왼쪽에서 14, 바닥은 위에서 172
private const val SPINE_SCALE = 1.12f
private const val SPINE_WIDTH = 78f
private const val SPINE_HEIGHT = 188f
private const val SPINE_LEFT = 14f
private const val SPINE_FOOT = 172f
private const val FIRST_BOOK = 116f
private const val BOOK_PITCH = 29f
private const val BOOK_FOOT = 352f

/** 왼쪽 유리의 자리와 골 하나의 폭. */
private const val GLASS_LEFT = 103f
private const val GLASS_TOP = 94f
private const val GLASS_WIDTH = 319f
private const val GLASS_HEIGHT = 267f
private const val FLUTE = 7.25f
private const val FLUTE_LINE = 0.3f
private const val SHINE_AT = 0.4f
private val FluteShade = Color(0x26201008)
private val FluteShine = Color(0x1FFFE9CC)

/** 칸 안의 따뜻한 등. */
private val InsideLight = ColorFilter.tint(Color(0xFFFFE6C6), BlendMode.Modulate)

/** 걸레받이 아래 끝이 오는 줄: 장 그림을 렌더링한 방의 벽 모서리. */
private const val FLOOR_LINE_PX = 568f
private const val CABINET_PX_WIDTH = 1100f

/** 병 그림의 세로 자리 (장 그림 기준, 자리와 무관하게 같다). */
private const val JAR_TOP_PX = 90f
private const val JAR_HEIGHT_PX = 380f

/** 장 그림의 가로:세로. 자리 값은 렌더링 크기(1100 × 696)로 적고, 파일은 880px 로 줄여 둔다. */
private const val CABINET_ASPECT = 1100f / 696f
