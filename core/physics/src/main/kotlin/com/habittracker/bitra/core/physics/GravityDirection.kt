package com.habittracker.bitra.core.physics

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 구슬에 작용하는 중력의 방향 (단위 벡터, 기본은 바로 아래 -y).
 * [tilt]로 기기 기울기를 받되 수직에서 [PhysicsConfig.maxTiltDegrees] 이상은 기울지 않는다 (PHY-05).
 */
class GravityDirection internal constructor(
    private val config: PhysicsConfig,
    private val onChange: () -> Unit,
) {
    var x = 0f
        private set
    var y = -1f
        private set
    var z = 0f
        private set

    /**
     * [direction]은 장면 좌표계에서 본 "아래" 방향이며 길이는 상관없다. 기기를 뒤집어도 구슬은 바닥 쪽으로 쏠릴 뿐
     * 입구로 쏟아지지 않는다. 방향이 [PhysicsConfig.tiltWakeDegrees] 이상 바뀌었을 때만 반영하고 [onChange]를 부른다.
     */
    fun tilt(direction: Vec3) {
        val (gx, gy, gz) = clampTilt(direction, config.maxTiltDegrees)
        val cosChange = gx * x + gy * y + gz * z
        if (cosChange > cos(Math.toRadians(config.tiltWakeDegrees.toDouble())).toFloat()) return
        x = gx
        y = gy
        z = gz
        onChange()
    }
}

/**
 * 중력 방향을 정규화하고 수직(아래)에서 [maxDegrees] 이내로 자른다.
 * 거꾸로 뒤집혔거나 수평 성분이 없으면 기울어진 쪽 방향만 남기고 각도는 최대값으로 둔다.
 */
internal fun clampTilt(direction: Vec3, maxDegrees: Float): Triple<Float, Float, Float> {
    val horizontal = sqrt(direction.x * direction.x + direction.z * direction.z)
    val length = sqrt(horizontal * horizontal + direction.y * direction.y)
    if (length < TILT_EPSILON || horizontal < TILT_EPSILON) return Triple(0f, -1f, 0f)
    val down = -direction.y / length
    val maxRadians = Math.toRadians(maxDegrees.toDouble())
    val angle = acos(down.coerceIn(-1f, 1f).toDouble()).coerceAtMost(maxRadians)
    val side = sin(angle).toFloat() / horizontal
    return Triple(direction.x * side, -cos(angle).toFloat(), direction.z * side)
}

private const val TILT_EPSILON = 1e-6f
