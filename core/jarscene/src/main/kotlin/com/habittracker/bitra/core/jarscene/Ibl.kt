package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Texture

/** 반사 큐브맵과 확산광 구면 조화(SH, 3밴드 = 27개 값). */
internal class Ibl(val reflections: Texture, val sphericalHarmonics: FloatArray)
