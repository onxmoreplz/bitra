package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.BeadStyle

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

/** 걸레받이 아래 끝이 오는 줄: 장 그림을 렌더링한 방의 벽 모서리. */
private const val FLOOR_LINE_PX = 568f
private const val CABINET_PX_WIDTH = 1100f

/** 병 그림의 세로 자리 (장 그림 기준, 자리와 무관하게 같다). */
private const val JAR_TOP_PX = 90f
private const val JAR_HEIGHT_PX = 380f

/** 장 그림의 가로:세로. 자리 값은 렌더링 크기(1100 × 696)로 적고, 파일은 880px 로 줄여 둔다. */
private const val CABINET_ASPECT = 1100f / 696f
