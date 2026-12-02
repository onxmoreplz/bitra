package com.habittracker.bitra.core.jarscene

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.habittracker.bitra.core.physics.Vec3
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// 손 떨림을 거르는 저역 통과 비율 (센서 한 번마다 새 값을 얼마나 섞을지)
private const val SMOOTHING = 0.15f

// 사람이 자세를 바꾸면(누워서 보기 등) 몇 초에 걸쳐 그 자세를 "똑바로"로 받아들인다.
// 그래서 기울인 순간 구슬이 쏠렸다가, 그대로 들고 있으면 천천히 제자리로 돌아온다
private const val NEUTRAL_SECONDS = 4f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MIN_GRAVITY = 1f

/**
 * 기기 기울기를 장면의 "아래" 방향으로 바꿔 [onTilt]로 알린다.
 *
 * 기기 좌표: x = 화면 오른쪽, y = 화면 위쪽, z = 화면에서 사용자 쪽. 세로 화면 고정을 전제로 한다.
 * 사람마다 폰을 드는 각도(앞뒤 기울기)가 달라서, 들고 있는 각도를 기준(neutral)으로 삼고 그로부터의 변화만 쓴다.
 * 좌우 기울기는 기준 없이 그대로 쓴다: 폰을 오른쪽으로 기울이면 구슬이 오른쪽으로 쏠린다.
 */
internal class TiltSensor(
    context: Context,
    private val onTilt: (Vec3) -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var downX = 0f
    private var downY = -1f
    private var downZ = 0f
    private var neutralPitch: Float? = null
    private var lastTimestamp = 0L

    fun start() {
        val sensor = sensor ?: return
        neutralPitch = null
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val (ax, ay, az) = event.values
        val length = sqrt(ax * ax + ay * ay + az * az)
        if (length < MIN_GRAVITY) return
        // 센서는 중력의 반대(위쪽)를 준다. 부호를 뒤집어 "아래" 방향으로 쓴다
        downX += (-ax / length - downX) * SMOOTHING
        downY += (-ay / length - downY) * SMOOTHING
        downZ += (-az / length - downZ) * SMOOTHING

        val pitch = atan2(-downZ, -downY)
        val seconds = if (lastTimestamp == 0L) 0f else (event.timestamp - lastTimestamp) / NANOS_PER_SECOND
        lastTimestamp = event.timestamp
        val neutral = neutralPitch?.let { it + (pitch - it) * (seconds / NEUTRAL_SECONDS).coerceAtMost(1f) } ?: pitch
        neutralPitch = neutral

        // 들고 있는 앞뒤 각도만큼 x축으로 되돌려, 기준 자세에서 "아래"가 장면의 -y가 되게 한다
        val c = cos(-neutral)
        val s = sin(-neutral)
        onTilt(Vec3(downX, downY * c - downZ * s, downY * s + downZ * c))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
