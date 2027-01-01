package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.model.JarSize

/**
 * 벽감 그림의 세로 자리 (그림 dp). 폰 그림과 펼친 폴드·태블릿 그림이 함께 쓴다.
 * `scripts/main/render_niche.py` 의 치수와 같아야 한다.
 */
internal object NicheArt {

    /** 돌 선반 앞면의 높이. 이름은 이 아래부터 적는다. */
    const val STONE_FACE = 12.4f

    /** 병 밑의 앞쪽과 구슬 바닥이 닿는 줄: 돌 앞 모서리에서 위로. */
    const val JAR_FLOOR = 5f
    const val SEAT_FLOOR = 5.5f

    /** 벽감 그림([NichePictures.niche])이 열린 자리보다 넓게 담는 둘레와, 돌 앞 모서리에서 그 아래 끝까지. */
    const val EDGE = 14f
    const val BELOW_STONE = 26f

    /** 병 그림자 그림의 높이. 아래 끝이 돌 앞 모서리다. */
    const val SHADOW_HEIGHT = 232f

    /** 벽감의 높이를 화면에 맞출 때 늘이고 줄이지 않는 자리: 둥근 두 귀가 있는 위쪽과, 병이 선 아래쪽. */
    const val CROWN = 28f
    const val FOOT = 152f

    /** 벽이 그림보다 길면 늘여 채우는 맨 끝 줄. */
    const val STRETCH_ROWS = 4f
}

/** 벽에 판 자리 (그림 dp). [height] 는 천장에서 돌 앞 모서리까지다. */
@Immutable
internal class NicheOpening(val left: Float, val right: Float, val height: Float, val tallest: Float)

/** 가로 가운데 (그림 dp): 벽에 건 시작한 날, 돌 위의 병, 구슬이 앉는 파인 자리. [innerRight] 는 안쪽 벽의 오른쪽 끝이다. */
@Immutable
internal class NicheSpots(val tagX: Float, val jarX: Float, val seatX: Float, val innerRight: Float)

/** 한 시각의 그림 두 장: 화면을 다 덮는 벽과, 그 위에 겹치는 또렷한 벽감. */
@Immutable
internal class NichePictures(@DrawableRes val wall: Int, @DrawableRes val niche: Int)

/** 폭에 따라 바뀌는 그림 한 벌. [above] 와 [below] 는 벽감 위와 돌 아래로 이어지는 벽의 높이다. */
@Immutable
internal class NicheKind(
    val opening: NicheOpening,
    val spots: NicheSpots,
    val above: Float,
    val below: Float,
    val day: NichePictures,
    val night: NichePictures,
) {
    /** 벽감이 화면 한가운데에 있어, 양옆 벽의 합이 곧 그림의 폭이다. */
    val width: Float get() = opening.left + opening.right

    /** 돌 앞 모서리의 y. */
    val stone: Float get() = above + opening.height
    val wallBounds: Rect get() = Rect(0f, 0f, width, stone + below)
    val nicheBounds: Rect
        get() = Rect(
            left = opening.left - NicheArt.EDGE,
            top = above - NicheArt.EDGE,
            right = opening.right + NicheArt.EDGE,
            bottom = stone + NicheArt.BELOW_STONE,
        )
}

private val PhoneNiche = NicheKind(
    opening = NicheOpening(left = 76f, right = 336f, height = 392f, tallest = 420f),
    spots = NicheSpots(tagX = 39f, jarX = 173f, seatX = 275.6f, innerRight = 328f),
    above = 240f,
    below = 520f,
    day = NichePictures(R.drawable.detail_wall, R.drawable.detail_niche),
    night = NichePictures(R.drawable.detail_wall_night, R.drawable.detail_niche_night),
)

/** 펼친 폴드·태블릿: 폰 그림을 늘리면 병과 구슬이 커지므로, 옆으로 긴 벽감을 따로 그렸다. */
private val WideNiche = NicheKind(
    opening = NicheOpening(left = 120f, right = 580f, height = 340f, tallest = 440f),
    spots = NicheSpots(tagX = 62f, jarX = 274.5f, seatX = 425.4f, innerRight = 566f),
    above = 420f,
    below = 560f,
    day = NichePictures(R.drawable.detail_wall_wide, R.drawable.detail_niche_wide),
    night = NichePictures(R.drawable.detail_wall_night_wide, R.drawable.detail_niche_night_wide),
)

/** 벽감 그림을 화면 폭에 맞춰 통째로 늘이고 줄인 치수. */
@Immutable
internal data class NicheMetrics(val width: Dp) {
    val kind: NicheKind = if (width >= WideFrom) WideNiche else PhoneNiche
    private val scale: Float get() = width.value / kind.width

    /** 그림에서 [art] dp 인 길이가 이 화면에서 차지하는 길이. */
    fun at(art: Float): Dp = (art * scale).dp

    /** 돌에 선 병의 보이는 높이. 병이 작을수록 낮아 구슬이 지나치게 커 보이지 않는다 (2026-12-23 사용자 요청). */
    fun jarHeight(size: JarSize): Dp = at(JAR * JarSceneLayout.closeUpScale(size.beads))

    /** 돌에 놓인 구슬의 지름. 병 안의 구슬과 같다. */
    fun beadDiameter(size: JarSize): Dp = jarHeight(size) * JarSceneLayout.beadToJarHeight(size.beads)

    /**
     * 머리줄 아래에 남은 [room] 을 벽감 위 여백·벽감·이름 위 여백으로 나눈다.
     * 화면이 낮으면 벽감과 위 여백이 함께 줄고, 아주 높으면 남는 높이를 위아래에 나눈다.
     */
    fun fit(room: Dp): NicheFit {
        val shortest = at(SHORTEST)
        val tallest = at(kind.opening.tallest)
        val tight = shortest + TightGap
        val ample = tallest + AmpleGap
        val share = ((room - tight) / (ample - tight)).coerceIn(0f, 1f)
        val niche = lerp(shortest, tallest, share)
        val gap = lerp(TightGap, AmpleGap, share)
        val spare = (room - niche - gap).coerceAtLeast(0.dp)
        return NicheFit(gap = gap + spare * SPARE_ABOVE, niche = niche, captionGap = spare * SPARE_BELOW)
    }

    private companion object {
        val WideFrom = 520.dp

        /** 100알 병의 높이 (2026-12-27 사용자 요청으로 240 에서 줄임: 구슬이 커 보였다). 병 그림자 그림과 맞춘 값이다. */
        const val JAR = 200f

        /** 가장 낮은 벽감: 100알 병 위로 숨 쉴 만큼만 남긴다. */
        const val SHORTEST = 232f
        val TightGap = 10.dp

        /** 머리줄과 벽감 사이. 담기 안내가 여기에 내려온다. */
        val AmpleGap = 88.dp
        const val SPARE_ABOVE = 0.5f
        const val SPARE_BELOW = 0.14f
    }
}

/** 화면에 놓인 벽감: 머리줄에서 벽감까지, 벽감의 높이, 돌에서 이름까지 더 띄우는 거리. */
@Immutable
internal data class NicheFit(val gap: Dp, val niche: Dp, val captionGap: Dp)

/** 병이 돌과 안쪽 벽에 드리우는 그림자. 벽까지의 거리가 같아 병 크기마다 그림이 따로 있다. */
@DrawableRes
internal fun NicheKind.jarShadow(size: JarSize): Int {
    val wide = this === WideNiche
    return when (size) {
        JarSize.TINY -> if (wide) R.drawable.detail_jar_shadow_14_wide else R.drawable.detail_jar_shadow_14
        JarSize.SMALL -> if (wide) R.drawable.detail_jar_shadow_30_wide else R.drawable.detail_jar_shadow_30
        JarSize.LARGE -> if (wide) R.drawable.detail_jar_shadow_100_wide else R.drawable.detail_jar_shadow_100
    }
}

/** 그림 한 장과, 그 그림이 담은 자리 (그림 dp). */
@Immutable
internal class NichePlate(val image: ImageBitmap, val bounds: Rect)
