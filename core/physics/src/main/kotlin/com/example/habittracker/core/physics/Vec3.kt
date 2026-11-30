package com.example.habittracker.core.physics

import kotlin.math.sqrt

/**
 * 3차원 벡터 (PHY-01: 2.5D로 그리더라도 물리는 3축으로 계산한다).
 *
 * 불변 값 타입이라 연산마다 객체가 생성된다. 구슬 위치 스냅샷, 저장, 렌더러 전달처럼
 * 호출 빈도가 낮은 경계에서 쓴다. 매 프레임 수백 번 도는 시뮬레이션 내부 루프는
 * GC 부담을 피하기 위해 FloatArray 기반으로 따로 구현할 예정이다.
 */
data class Vec3(val x: Float, val y: Float, val z: Float) {

    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun lengthSquared(): Float = x * x + y * y + z * z

    fun length(): Float = sqrt(lengthSquared())

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
    }
}
