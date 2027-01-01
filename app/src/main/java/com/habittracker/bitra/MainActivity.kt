package com.habittracker.bitra

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.OnboardingRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.dayPart
import com.habittracker.bitra.core.data.time.dayParts
import com.habittracker.bitra.core.designsystem.component.BitraNoticeHost
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.restoreBarIcons
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.fixFontScale
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.navigation.HabitTrackerNavHost
import com.habittracker.bitra.navigation.PendingDestination
import com.habittracker.bitra.navigation.ScreenViewModel
import com.habittracker.bitra.navigation.pendingDestination
import com.habittracker.bitra.notice.text
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var onboardingRepository: OnboardingRepository

    @Inject
    lateinit var appEntryRepository: AppEntryRepository

    @Inject
    lateinit var timeSource: TimeSource

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var installReferrerInvites: InstallReferrerInvites

    @Inject
    lateinit var appNotices: AppNotices

    private val screens: ScreenViewModel by viewModels()

    /** 앱이 보일 때만 받는다. 가려진 동안 온 알림은 다시 보일 때 뜬다. */
    private val visibleNotices by lazy { appNotices.posted.flowWithLifecycle(lifecycle) }

    /** 메인과 상세 화면들이 함께 따르는 시간대의 빛. 밤낮 테마를 껐으면 null 이다. */
    private val dayParts by lazy { timeSource.dayParts(settingsRepository.daylight) }

    /** 위젯의 병이나 초대 링크처럼 앱 밖에서 열라고 한 화면. 화면이 그곳으로 이동하면 비운다. */
    private var pending by mutableStateOf<PendingDestination?>(null)
    private var showComposeSplash by mutableStateOf(false)
    private var fadeComposeSplash by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        fixFontScale()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        showComposeSplash = savedInstanceState == null
        val splashStartedAt = SystemClock.uptimeMillis()
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (restartForNewFonts()) return
        splashScreen.setKeepOnScreenCondition {
            SystemClock.uptimeMillis() - splashStartedAt < MIN_SPLASH_DURATION_MS
        }
        splashScreen.setOnExitAnimationListener { provider ->
            provider.remove()
            window.restoreBarIcons()
            fadeComposeSplash = true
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
        val showOnboarding = !onboardingRepository.isCompleted()
        // 회전 등으로 다시 만들어질 때는 이미 그곳으로 이동했으므로 다시 이동하지 않는다
        if (savedInstanceState == null) {
            // 화면(ViewModel)이 읽기 전에 센다
            appEntryRepository.recordEntry(timeSource.now().toEpochMilli())
            pending = intent.pendingDestination()
            // 링크 없이 켜졌으면, 초대 링크로 설치한 첫 실행인지 Play 에 한 번 묻는다
            if (pending == null) {
                lifecycleScope.launch {
                    installReferrerInvites.takeInviteCode()?.let { pending = PendingDestination.JoinJar(it) }
                }
            }
        }
        val firstDayPart = timeSource.dayPart(settingsRepository.daylight.value)
        setContent {
            val dayPart by dayParts.collectAsState(firstDayPart)
            HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
                // 화면이 따로 정하지 않으면 시스템 바 아이콘도 테마를 따른다
                NightSystemBars(night = dayPart == DayPart.NIGHT)
                // 화면이 넘어가며 옅어지는 동안과 가로 화면의 양옆에 흰 창 바탕이 비치지 않게 한다
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    // 넓은 화면(태블릿·폴드 펼침·가로)에서 화면을 가운데에 두는 틀은 NavHost 안에 있다
                    HabitTrackerNavHost(
                        showOnboarding = showOnboarding,
                        pendingDestination = pending,
                        onPendingConsume = { pending = null },
                        dayPart = dayPart,
                        onScreenShow = screens::onScreenShow,
                        // 가로 화면의 컷아웃(노치)·옆 시스템 바 자리를 모든 화면에서 비운다. 이미 비운 화면은 소비돼 두 번 들어가지 않는다 (2026-12-21)
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                                .only(WindowInsetsSides.Horizontal),
                        ),
                    )
                    BitraNoticeHost(visibleNotices, Modifier.align(Alignment.TopCenter)) { it.text() }
                    if (showComposeSplash) {
                        ComposeSplashCover(
                            shouldFade = fadeComposeSplash,
                            onFadeEnd = { showComposeSplash = false },
                            onHandoverTimeout = { fadeComposeSplash = true },
                        )
                    }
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

private const val MIN_SPLASH_DURATION_MS = 1_000L
private const val SPLASH_EXIT_FADE_MS = 200

/** 첫 화면을 그린 뒤 시스템 시작 화면이 끝났다는 알림을 기다리는 시간. 느린 기기에서 알림보다 먼저 걷히지 않게 넉넉히 둔다. */
private const val SPLASH_HANDOVER_TIMEOUT_MS = 1_000L
// Match AOSP Android 12+ SplashScreenView: its branding slot has a fixed 60dp bottom margin.
private const val SPLASH_BRANDING_BOTTOM_MARGIN_DP = 60

/**
 * 시스템 시작 화면과 똑같이 그려 앱 화면으로 옅어지며 넘어가는 덮개.
 * 시스템이 시작 화면을 띄우지 않고 이 액티비티를 만들면(이미 떠 있는 앱 위에 하나 더 뜰 때) 끝났다는 알림이 오지 않는다.
 * 그 알림만 기다리면 덮개가 영영 남으므로(2026-12-29 괴롭히기에서 발견), 그려진 뒤 잠시 지나면 [onHandoverTimeout] 으로 스스로 걷는다.
 */
@Composable
private fun ComposeSplashCover(shouldFade: Boolean, onFadeEnd: () -> Unit, onHandoverTimeout: () -> Unit) {
    var isDrawn by remember { mutableStateOf(false) }
    val currentOnHandoverTimeout by rememberUpdatedState(onHandoverTimeout)
    LaunchedEffect(isDrawn) {
        if (isDrawn) {
            delay(SPLASH_HANDOVER_TIMEOUT_MS)
            currentOnHandoverTimeout()
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (shouldFade) 0f else 1f,
        animationSpec = tween(durationMillis = SPLASH_EXIT_FADE_MS, easing = LinearEasing),
        finishedListener = { if (shouldFade && it == 0f) onFadeEnd() },
        label = "splash-cover",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .drawBehind { isDrawn = true }
            .background(androidx.compose.ui.graphics.Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(com.habittracker.bitra.R.drawable.ic_splash_jar),
            contentDescription = null,
            modifier = Modifier.size(288.dp),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Image(
                painter = painterResource(com.habittracker.bitra.R.drawable.ic_splash_branding),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = SPLASH_BRANDING_BOTTOM_MARGIN_DP.dp)
                    .size(width = 200.dp, height = 80.dp),
            )
        }
    }
}
