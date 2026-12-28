package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import com.habittracker.bitra.core.physics.ImpactEvent
import kotlin.math.pow
import kotlin.random.Random

private const val MAX_STREAMS = 8
private const val PRIORITY = 1
private const val NO_LOOP = 0
private const val HARD_VARIANTS = 3
private const val SOFT_VARIANTS = 2

/** 이보다 느리게 닿으면(m/s) 둥근 소리를 쓴다. 살살 닿을수록 작아지기만 하는 것이 아니라 어두워진다. */
private const val SOFT_BELOW = 0.45f

// 충돌 속력 → 소리 크기
private const val LOUDEST_SPEED = 1.4f
private const val LOUDNESS_CURVE = 0.85f
private const val MIN_VOLUME = 0.08f
private const val MAX_VOLUME = 0.75f

/** 같은 소리가 되풀이돼 기계처럼 들리지 않게 재생 속도(=음높이)를 조금씩 흔든다. */
private const val PITCH_JITTER = 0.04f

/** 병이 찰수록 음이 조금씩 높아진다 (물이 차오르는 병처럼). 가득 차면 이만큼 높다. */
private const val FILL_PITCH = 0.12f

/** 구슬이 닿은 쪽으로 소리를 살짝 기울인다. */
private const val PAN = 0.18f

/**
 * 구슬이 부딪히는 소리 (PHY-03, 2026-12-28 다시 만듦). 유리(바닥·벽)에 닿을 때와 쌓인 구슬에 닿을 때가 다르고,
 * 센 소리와 둥근 소리를 따로 둔다. 소리 파일은 녹음이 아니라 `scripts/sound/make_beads.py` 가 식으로 만든다.
 * 어떤 충돌에 소리를 낼지는 [ImpactFeedbackGate] 가 정한다.
 */
internal class ImpactSounds(private val assets: AssetManager) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val onGlass = Voices("glass")
    private val onBead = Voices("wood")
    private val random = Random(seed = 11)

    fun onHit(hit: BeadHit) {
        val voices = if (hit.surface == ImpactEvent.Surface.BEAD) onBead else onGlass
        val volume = (MAX_VOLUME * (hit.speed / LOUDEST_SPEED).pow(LOUDNESS_CURVE)).coerceIn(MIN_VOLUME, MAX_VOLUME)
        val rate = (1f + FILL_PITCH * hit.fill) * (1f + (random.nextFloat() * 2f - 1f) * PITCH_JITTER)
        val left = volume * (1f - PAN * hit.side.coerceAtLeast(0f))
        val right = volume * (1f + PAN * hit.side.coerceAtMost(0f))
        pool.play(voices.next(soft = hit.speed < SOFT_BELOW), left, right, PRIORITY, NO_LOOP, rate)
    }

    fun release() = pool.release()

    /** 한 면의 소리들. 같은 파일이 잇달아 나지 않게 차례로 돌려 쓴다. */
    private inner class Voices(surface: String) {
        private val hard = IntArray(HARD_VARIANTS) { load("${surface}_hard_${it + 1}") }
        private val soft = IntArray(SOFT_VARIANTS) { load("${surface}_soft_${it + 1}") }
        private var turn = 0

        fun next(soft: Boolean): Int {
            val set = if (soft) this.soft else hard
            return set[turn++ % set.size]
        }

        private fun load(name: String): Int = assets.openFd("sounds/$name.ogg").use { pool.load(it, PRIORITY) }
    }
}
