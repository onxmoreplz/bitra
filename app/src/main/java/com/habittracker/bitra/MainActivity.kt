package com.habittracker.bitra

import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.habittracker.bitra.core.data.repository.OnboardingRepository
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.navigation.HabitTrackerNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var onboardingRepository: OnboardingRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // 라이트 고정 테마에 맞춰 시스템 바 아이콘을 항상 어둡게 (다크 모드여도 흰 아이콘이 흰 화면에 묻히지 않게)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // 시작 화면은 처음 한 번만 정한다 (회전 등으로 다시 만들어져도 온보딩 도중이면 NavHost 가 상태를 되살린다)
        // TODO(onboarding): 온보딩 확인용 임시 설정. debug 빌드에서는 켤 때마다 온보딩을 띄운다 (2026-12-03 요청).
        //  확인이 끝나면 ALWAYS_SHOW_ONBOARDING_IN_DEBUG 를 false 로 되돌린다. release 빌드에는 영향 없음
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val showOnboarding = (ALWAYS_SHOW_ONBOARDING_IN_DEBUG && isDebuggable) || !onboardingRepository.isCompleted()
        setContent {
            HabitTrackerTheme {
                HabitTrackerNavHost(showOnboarding = showOnboarding)
            }
        }
    }
}

private const val ALWAYS_SHOW_ONBOARDING_IN_DEBUG = true
