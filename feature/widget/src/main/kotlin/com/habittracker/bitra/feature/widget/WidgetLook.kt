package com.habittracker.bitra.feature.widget

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.theme.NightTones

/** 위젯의 낮과 밤 (2026-12-28). Glance 는 앱 테마를 쓸 수 없어 앱과 같은 색을 여기에 옮겨 둔다. */
internal class WidgetLook private constructor(
    val night: Boolean,
    val surface: Color,
    val ink: Color,
    val soft: Color,
    @DrawableRes val button: Int,
    @DrawableRes val plainButton: Int,
) {
    companion object {
        private val Day = WidgetLook(
            night = false,
            surface = Color(0xFFFFFFFF),
            ink = Color(0xFF2B2926),
            soft = Color(0xFF6F6D6A),
            button = R.drawable.widget_button,
            plainButton = R.drawable.widget_button_plain,
        )

        /** 바탕은 밤의 시트·창과 같다. */
        private val Night = WidgetLook(
            night = true,
            surface = Color(0xFF56524E),
            ink = NightTones.Ink,
            soft = NightTones.Soft,
            button = R.drawable.widget_button_night,
            plainButton = R.drawable.widget_button_plain_night,
        )

        fun of(night: Boolean): WidgetLook = if (night) Night else Day
    }
}

/** 밤에 메인 선반의 병 뒤에 비치는 은은한 빛. 위젯 바탕 전체에 늘여 깐다. */
internal fun haloBitmap(): Bitmap {
    val image = ImageBitmap(HALO_PX, HALO_PX)
    val side = HALO_PX.toFloat()
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side, side)) {
        drawNightHalo(floor = side * HALO_FLOOR, height = side * HALO_HEIGHT, strength = 1f)
    }
    return image.asAndroidBitmap()
}

private const val HALO_PX = 160
private const val HALO_FLOOR = 0.64f
private const val HALO_HEIGHT = 0.58f
