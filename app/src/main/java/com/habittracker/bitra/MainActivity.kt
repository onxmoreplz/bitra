package com.habittracker.bitra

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
        val showOnboarding = !onboardingRepository.isCompleted()
        setContent {
            HabitTrackerTheme {
                HabitTrackerNavHost(showOnboarding = showOnboarding)
            }
        }
    }
}
