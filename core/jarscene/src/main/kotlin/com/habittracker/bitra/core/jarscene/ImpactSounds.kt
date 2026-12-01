package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import com.habittracker.bitra.core.physics.ImpactEvent
import kotlin.random.Random

private const val MAX_STREAMS = 4
private const val GLASS_SOUND = "sounds/glass.wav"
private const val BEAD_SOUND = "sounds/bead.wav"

// 충돌 속력(m/s) → 소리 크기. 낙하 첫 충돌은 1~3m/s, 튀김은 0.3~1m/s 정도다 (JVM 측정)
private const val LOUDEST_SPEED = 2.5f
private const val MIN_VOLUME = 0.15f
private const val MAX_VOLUME = 0.8f

// 같은 소리가 반복돼 기계적으로 들리지 않도록 재생 속도(=음높이)를 조금씩 흔든다
private const val PITCH_JITTER = 0.08f
private const val PRIORITY = 1
private const val NO_LOOP = 0

/**
 * 충돌 소리 (PHY-03). 유리(병 벽·바닥)에 닿으면 맑은 소리, 구슬끼리는 짧고 둔한 소리.
 * 효과음은 `scripts/generate-sounds.py` 로 합성한 것이다.
 * 어떤 충돌에 소리를 낼지는 [JarSimulation]이 정한다 (떨어진 직후에만).
 */
internal class ImpactSounds(assets: AssetManager) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val glass = assets.openFd(GLASS_SOUND).use { pool.load(it, PRIORITY) }
    private val bead = assets.openFd(BEAD_SOUND).use { pool.load(it, PRIORITY) }
    private val random = Random(seed = 11)

    fun onImpact(impact: ImpactEvent) {
        val sound = if (impact.surface == ImpactEvent.Surface.BEAD) bead else glass
        val volume = (impact.speed / LOUDEST_SPEED * MAX_VOLUME).coerceIn(MIN_VOLUME, MAX_VOLUME)
        val rate = 1f + (random.nextFloat() * 2f - 1f) * PITCH_JITTER
        pool.play(sound, volume, volume, PRIORITY, NO_LOOP, rate)
    }

    fun release() = pool.release()
}
