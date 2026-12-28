package com.habittracker.bitra.core.physics

import kotlin.math.sqrt

/**
 * 구슬-구슬, 구슬-바닥, 구슬-병 벽 충돌을 위치 보정으로 해소한다.
 *
 * 구슬끼리는 모든 쌍을 검사한다 (n=100이면 쌍 4,950개). 병 하나의 용량이 100알로 정해져 있어
 * 공간 분할 없이도 프레임 예산 안에 들어온다고 판단했다. 용량이 커지면 그리드 버킷으로 바꿔야 한다.
 */
internal class ContactSolver(
    private val state: BeadState,
    private val jar: JarShape,
    private val beadRadius: Float,
    private val config: PhysicsConfig,
) {

    private val impacts = ArrayList<ImpactEvent>()
    private var recording = false

    /**
     * 충돌을 한 번 해소한다. 서브스텝마다 여러 번 반복 호출되므로,
     * 같은 충돌을 중복 기록하지 않도록 [recordImpacts]는 첫 반복에서만 true로 준다.
     */
    fun solve(recordImpacts: Boolean) {
        this.recording = recordImpacts
        solveBeadPairs()
        for (i in 0 until state.count) {
            solveFloor(i)
            solveWall(i)
            solveLid(i)
        }
    }

    /** 지금까지 기록된 충돌을 꺼내고 비운다. */
    fun drainImpacts(): List<ImpactEvent> {
        if (impacts.isEmpty()) return emptyList()
        val drained = impacts.toList()
        impacts.clear()
        return drained
    }

    private fun record(beadIndex: Int, approachSpeed: Float, surface: ImpactEvent.Surface, other: Int = NONE) {
        if (recording && approachSpeed > config.impactSpeed) {
            impacts += ImpactEvent(beadIndex, approachSpeed, surface, other)
        }
    }

    /** 겹친 구슬 쌍을 중심선 방향으로 절반씩 밀어낸다. */
    private fun solveBeadPairs() {
        for (i in 0 until state.count) {
            for (j in i + 1 until state.count) separate(i, j)
        }
    }

    private fun separate(i: Int, j: Int) = with(state) {
        val minDistance = beadRadius * 2f
        val dx = x[j] - x[i]
        val dy = y[j] - y[i]
        val dz = z[j] - z[i]
        val distanceSq = dx * dx + dy * dy + dz * dz
        if (distanceSq >= minDistance * minDistance || distanceSq < EPSILON) return@with
        val distance = sqrt(distanceSq)
        val approach = (
            (x[i] - prevX[i] - x[j] + prevX[j]) * dx +
                (y[i] - prevY[i] - y[j] + prevY[j]) * dy +
                (z[i] - prevZ[i] - z[j] + prevZ[j]) * dz
            ) / distance
        record(i, approach / config.subStep, ImpactEvent.Surface.BEAD, other = j)
        val push = (minDistance - distance) * HALF / distance
        x[i] -= dx * push
        y[i] -= dy * push
        z[i] -= dz * push
        x[j] += dx * push
        y[j] += dy * push
        z[j] += dz * push
        if (config.beadRestitution > 0f && approach / config.subStep > BOUNCE_MIN_SPEED) bounceOff(i, j, approach)
    }

    /**
     * 막 겹침을 푼 두 구슬 가운데 나중에 들어온 [j] 만 [approach] 의 [PhysicsConfig.beadRestitution] 배로 튕긴다.
     * 위치만 떼어 놓으면 더미에 닿는 순간 멎어, 떨어진 구슬이 달라붙는 것처럼 보였다 (2026-12-28).
     */
    private fun bounceOff(i: Int, j: Int, approach: Float) = with(state) {
        val dx = x[j] - x[i]
        val dy = y[j] - y[i]
        val dz = z[j] - z[i]
        val distanceSq = dx * dx + dy * dy + dz * dz
        val distance = sqrt(distanceSq)
        val left = (
            (x[i] - prevX[i] - x[j] + prevX[j]) * dx +
                (y[i] - prevY[i] - y[j] + prevY[j]) * dy +
                (z[i] - prevZ[i] - z[j] + prevZ[j]) * dz
            ) / distance
        val kick = (left + approach * config.beadRestitution) / distance
        prevX[j] -= dx * kick
        prevY[j] -= dy * kick
        prevZ[j] -= dz * kick
    }

    /** 바닥(y = 반지름)을 뚫으면 올려놓고, 아래로 향하던 속도를 반사·감쇠한다. */
    private fun solveFloor(i: Int) = with(state) {
        if (y[i] >= beadRadius) return@with
        val vx = x[i] - prevX[i]
        val vy = y[i] - prevY[i]
        val vz = z[i] - prevZ[i]
        y[i] = beadRadius
        record(i, -vy / config.subStep, ImpactEvent.Surface.FLOOR)
        val bounceVy = if (vy < 0f) -vy * config.restitution else vy
        val slide = 1f - config.friction
        prevX[i] = x[i] - vx * slide
        prevY[i] = y[i] - bounceVy
        prevZ[i] = z[i] - vz * slide
    }

    /**
     * 입구 높이에 보이지 않는 뚜껑을 둔다. 기울기 제한([PhysicsConfig.maxTiltDegrees])이 있어도
     * 세게 흔들면 구슬이 튀어 오를 수 있어, 어떤 경우에도 병 밖으로 나가지 않게 하는 마지막 안전장치다.
     */
    private fun solveLid(i: Int) = with(state) {
        val top = jar.height - beadRadius
        if (y[i] <= top) return@with
        val vy = y[i] - prevY[i]
        // 위에서 들어오는 구슬은 입구를 그대로 지나간다
        if (config.openMouth && vy <= 0f) return@with
        y[i] = top
        prevY[i] = y[i] - if (vy > 0f) -vy * config.restitution else vy
    }

    /**
     * 병 안쪽 벽을 넘으면 벽면의 법선 방향으로 밀어내고, 벽으로 향하던 속도를 반사·감쇠한다.
     *
     * 법선은 높이에 따른 반지름 기울기(dr/dy)를 반영한다. 수평으로만 밀면, 위로 좁아지는 벽(물방울형 병의 어깨)
     * 아래에 낀 구슬이 아래로 미끄러지지 못하고 옆 구슬 쪽으로만 밀려 깊게 겹친다 (2026-12-03 BeadWorldTest).
     */
    private fun solveWall(i: Int) = with(state) {
        if (y[i] >= jar.height) return@with
        val limit = jar.innerRadiusAt(y[i]) - beadRadius
        val radial = sqrt(x[i] * x[i] + z[i] * z[i])
        if (radial <= limit || radial < EPSILON) return@with
        val slope = (jar.innerRadiusAt(y[i] + SLOPE_DELTA) - jar.innerRadiusAt(y[i] - SLOPE_DELTA)) / (2f * SLOPE_DELTA)
        // 벽면 (r = limit(y)) 의 바깥 법선: 수평 성분 1, 세로 성분 -slope 를 정규화
        val norm = sqrt(1f + slope * slope)
        val nr = 1f / norm
        val ny = -slope / norm
        val ux = x[i] / radial
        val uz = z[i] / radial
        val depth = (radial - limit) * nr
        val nx = ux * nr
        val nz = uz * nr
        var vx = x[i] - prevX[i]
        var vy = y[i] - prevY[i]
        var vz = z[i] - prevZ[i]
        val newRadial = radial - depth * nr
        x[i] = ux * newRadial
        z[i] = uz * newRadial
        y[i] -= depth * ny
        val normalSpeed = vx * nx + vy * ny + vz * nz
        record(i, normalSpeed / config.subStep, ImpactEvent.Surface.WALL)
        if (normalSpeed > 0f) {
            val bounce = (1f + config.restitution) * normalSpeed
            val slide = 1f - config.friction
            vx = (vx - bounce * nx) * slide
            vy = (vy - bounce * ny) * slide
            vz = (vz - bounce * nz) * slide
        }
        prevX[i] = x[i] - vx
        prevY[i] = y[i] - vy
        prevZ[i] = z[i] - vz
    }

    private companion object {
        const val HALF = 0.5f
        const val EPSILON = 1e-12f
        const val SLOPE_DELTA = 1e-4f
        const val NONE = ImpactEvent.NONE

        /** 이보다 느리게 닿은 구슬(m/s)은 튕기지 않는다. 쉬고 있는 더미가 스스로 들썩이지 않게 한다. */
        const val BOUNCE_MIN_SPEED = 0.25f
    }
}
