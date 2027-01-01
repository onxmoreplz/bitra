package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.component.diarySpineArt
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.EventBead
import kotlin.math.roundToInt

/**
 * 보관함 왼쪽 칸에 비치는 것 (2027-01-01 사용자 승인). 지난 다이어리는 반년이 지나야 생겨 처음 쓰는 사람의 칸이 내내 비므로,
 * 첫날부터 나무 구슬이 담긴 그릇을 두고 받은 기념일 구슬([beads], 최근 것부터)을 그 위에 얹는다.
 * 지난 다이어리가 생기면 그릇이 비켜서고 최근 권([books], 오래된 것부터)이 꽂힌다.
 */
@Immutable
data class CabinetContents(
    val books: List<DiaryHalf> = emptyList(),
    val beads: List<EventBead> = emptyList(),
)

/** 장 그림과 같은 크기로 그 위에 겹친다. 자리는 모두 그림(가로 880px)의 점이다. */
@Composable
internal fun BeadBowl(contents: CabinetContents, modifier: Modifier = Modifier) {
    val moved = contents.books.isNotEmpty()
    val bowl = ImageBitmap.imageResource(
        if (moved) R.drawable.archive_bowl_right else R.drawable.archive_bowl_center,
    )
    val images = rememberEventBeadImages(contents.beads)
    val spines = contents.books.map { half -> key(half) { ImageBitmap.imageResource(diarySpineArt(half)) } }
    Spacer(
        modifier = modifier.drawBehind {
            scale(size.width / CABINET_ART_WIDTH, pivot = Offset.Zero) {
                drawImage(bowl, topLeft = BowlAt)
                val centre = if (moved) BOWL_MOVED else BOWL_CENTRE
                behindFlutes {
                    spines.forEachIndexed { index, spine -> drawSpine(spine, FIRST_BOOK + index * BOOK_PITCH) }
                    // 뒤에 앉은 것부터 그린다
                    BeadSeats.zip(contents.beads).asReversed().forEach { (seat, bead) ->
                        images[bead]?.let { drawSeated(it.image, Offset(centre + seat.x, seat.y)) }
                    }
                }
            }
        },
    )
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
internal const val BOWL_BEADS = 5
internal const val CABINET_BOOKS = 3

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
