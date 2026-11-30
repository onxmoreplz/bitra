package com.example.habittracker.core.physics

/**
 * 구슬 상태 저장소. 축별 FloatArray로 둔다 (Structure of Arrays).
 * 매 프레임 수백 번 도는 루프에서 객체를 만들지 않기 위해서이며, 외부로 내보낼 때만 [Vec3]를 만든다.
 *
 * Verlet 적분이라 속도는 저장하지 않는다: 속도 = (현재 위치 - 이전 위치) / 서브스텝 시간.
 */
internal class BeadState(val capacity: Int) {
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val z = FloatArray(capacity)
    val prevX = FloatArray(capacity)
    val prevY = FloatArray(capacity)
    val prevZ = FloatArray(capacity)
    var count: Int = 0

    /** 모든 구슬의 속도를 0으로 만든다 (이전 위치 = 현재 위치). */
    fun freezeVelocities() {
        x.copyInto(prevX, endIndex = count)
        y.copyInto(prevY, endIndex = count)
        z.copyInto(prevZ, endIndex = count)
    }
}
