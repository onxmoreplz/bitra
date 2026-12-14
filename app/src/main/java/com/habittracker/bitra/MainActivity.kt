package com.habittracker.bitra

import android.content.Intent
import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.OnboardingRepository
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.navigation.HabitTrackerNavHost
import com.habittracker.bitra.navigation.PendingDestination
import com.habittracker.bitra.navigation.pendingDestination
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var onboardingRepository: OnboardingRepository

    @Inject
    lateinit var appEntryRepository: AppEntryRepository

    @Inject
    lateinit var installReferrerInvites: InstallReferrerInvites

    /** 위젯의 병이나 초대 링크처럼 앱 밖에서 열라고 한 화면. 화면이 그곳으로 이동하면 비운다. */
    private var pending by mutableStateOf<PendingDestination?>(null)

    // reason: 폰(최소 폭 600dp 미만)만 세로로 고정한다. 태블릿·폴드 펼친 화면은 시스템 방향을 따른다 (2026-12-14)
    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < LARGE_SCREEN_MIN_DP) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        // 상태 바: 투명 + 어두운 아이콘. 흰 바탕은 각 화면(과 창 배경 흰색)이 바 뒤까지 칠해서 보인다.
        //  상세 화면은 창가 사진이 바 뒤까지 보인다 (2026-12-04).
        //  색을 여기서 흰색으로 정하면 Android 15 이상에서는 activity 라이브러리가 바 자리에 흰 막을 따로 그려,
        //  화면에서 바꿀 수 없다. 그래서 투명으로 두고 화면이 칠한다
        // 내비게이션 바: 상태 바처럼 투명 + 어두운 아이콘. 각 화면의 바탕색이 바 뒤까지 보여 화면과 같은 색이 된다 (2026-12-13)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // 3버튼 내비게이션에 시스템이 얹는 반투명 회색 막을 끈다
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        // 시작 화면은 처음 한 번만 정한다 (회전 등으로 다시 만들어져도 온보딩 도중이면 NavHost 가 상태를 되살린다)
        // TODO(onboarding): 온보딩 확인용 임시 설정. debug 빌드에서는 켤 때마다 온보딩을 띄운다 (2026-12-03 요청).
        //  확인이 끝나면 ALWAYS_SHOW_ONBOARDING_IN_DEBUG 를 false 로 되돌린다. release 빌드에는 영향 없음
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val showOnboarding = (ALWAYS_SHOW_ONBOARDING_IN_DEBUG && isDebuggable) || !onboardingRepository.isCompleted()
        // 회전 등으로 다시 만들어질 때는 이미 그곳으로 이동했으므로 다시 이동하지 않는다
        if (savedInstanceState == null) {
            // 화면(ViewModel)이 읽기 전에 센다
            appEntryRepository.recordEntry()
            pending = intent.pendingDestination()
            // 링크 없이 켜졌으면, 초대 링크로 설치한 첫 실행인지 Play 에 한 번 묻는다
            if (pending == null) {
                lifecycleScope.launch {
                    installReferrerInvites.takeInviteCode()?.let { pending = PendingDestination.JoinJar(it) }
                }
            }
        }
        setContent {
            HabitTrackerTheme {
                // 넓은 화면(태블릿·폴드 펼침·가로)에서는 폰 폭의 화면을 가운데에 두고 양옆은 창 배경(흰색)으로 둔다
                Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    HabitTrackerNavHost(
                        showOnboarding = showOnboarding,
                        pendingDestination = pending,
                        onPendingConsume = { pending = null },
                        modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH_DP.dp).fillMaxHeight(),
                    )
                }
            }
        }
    }

    /** 앱이 이미 열려 있을 때 위젯을 누르면 새 화면 대신 여기로 온다 (위젯이 SINGLE_TOP 으로 연다). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.pendingDestination()?.let { pending = it }
    }
}

private const val LARGE_SCREEN_MIN_DP = 600
private const val MAX_CONTENT_WIDTH_DP = 480
private const val ALWAYS_SHOW_ONBOARDING_IN_DEBUG = true
