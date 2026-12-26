package com.habittracker.bitra.feature.hourglass

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import com.habittracker.bitra.core.data.repository.HourglassRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.HourglassRun
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 모래가 흐르는 동안만 도는 포그라운드 서비스 (2026-12-27).
 * 정확한 시각 알람 권한을 쓰지 않는 앱이라, 화면을 꺼 두어도 제때 끝을 알리려면 그동안 깨어 있어야 한다. 길어도 한 시간이다.
 * 남은 시간은 저장된 [HourglassRun] 에서 읽으므로 서비스가 다시 떠도 이어진다.
 */
class HourglassService : Service() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Parts {
        fun hourglass(): HourglassRepository

        fun hourglassNotifier(): HourglassNotifier

        fun timeSource(): TimeSource
    }

    private val parts by lazy { EntryPointAccessors.fromApplication(applicationContext, Parts::class.java) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val awake by lazy {
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "bitra:hourglass")
            .apply { setReferenceCounted(false) }
    }
    private var following: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) parts.hourglass().clear()
        val run = parts.hourglass().run.value
        val following = run != null && showRunning(run)
        if (!following) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (this.following == null) this.following = scope.launch { parts.hourglass().run.collectLatest(::follow) }
        return START_STICKY
    }

    private suspend fun follow(run: HourglassRun?) {
        if (run != null) {
            showRunning(run)
            var left = left(run)
            awake.acquire(left + GRACE_MILLIS)
            // 서버 시각이 도착해 시계가 바로잡혔을 수 있어, 깨어난 뒤에 다시 잰다
            while (left > 0L) {
                delay(left)
                left = left(run)
            }
            parts.hourglassNotifier().finished(run)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun left(run: HourglassRun): Long = run.remaining(parts.timeSource().now()).toMillis()

    /** 진행 알림을 띄운다. 앱이 뒤에 있을 때 시스템이 막으면(Android 12 이상) false. */
    private fun showRunning(run: HourglassRun): Boolean = try {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, HourglassNotifier.RUNNING_ID, parts.hourglassNotifier().running(run), type)
        true
    } catch (e: IllegalStateException) {
        Log.w(TAG, "cannot show the running hourglass", e)
        false
    }

    override fun onDestroy() {
        scope.cancel()
        if (awake.isHeld) awake.release()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Hourglass"
        private const val ACTION_STOP = "com.habittracker.bitra.hourglass.STOP"
        private const val GRACE_MILLIS = 10_000L

        /** 화면이 보일 때 부른다. 이미 돌고 있으면 알림만 다시 띄운다. */
        fun start(context: Context) {
            try {
                context.startService(Intent(context, HourglassService::class.java))
            } catch (e: IllegalStateException) {
                // 그 사이 앱이 뒤로 갔다: 다음에 화면을 열 때 다시 시작한다
                Log.w(TAG, "cannot start the hourglass service", e)
            }
        }

        internal fun stopIntent(context: Context): PendingIntent = PendingIntent.getService(
            context,
            0,
            Intent(context, HourglassService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
