package com.habittracker.bitra.core.jarscene.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.BeadPaint
import com.habittracker.bitra.core.jarscene.ImpactHaptics
import com.habittracker.bitra.core.jarscene.JarSceneView
import com.habittracker.bitra.core.jarscene.JarSimulation
import com.habittracker.bitra.core.jarscene.rememberJarSimulation
import com.habittracker.bitra.core.physics.BeadWorld
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.roundToInt

private const val BATCH_DROP = 10
private const val MILLIS_DECIMALS = 100f
private val ScreenPadding = 16.dp
private val ButtonSpacing = 8.dp

/**
 * 물리·렌더러 확인용 디버그 화면 (debug 빌드에만 포함). 앱 아이콘을 길게 눌러 "Bead Lab" 바로가기로 연다.
 * 떨어지는 느낌, 실기기 프레임 비용, 충돌 햅틱을 확인하고 PhysicsConfig 값을 조정하는 데 쓴다.
 */
class BeadLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                BeadLabScreen()
            }
        }
    }
}

@Composable
private fun BeadLabScreen(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val haptics = remember(view) { ImpactHaptics(view) }
    var style by remember { mutableStateOf(BeadStyle.ALTERNATING) }
    val paint = remember { BeadPaint() }
    // 색 구성을 바꾸면 장면을 다시 만들지 않고 구슬만 다시 칠한다 (함께 채우는 병과 같은 길)
    SideEffect { paint.colors = style.colorsFor(BeadWorld.TUMBLER_CAPACITY) }
    val simulation = rememberJarSimulation(
        initialBeadCount = 0,
        capacity = BeadWorld.TUMBLER_CAPACITY,
        onImpact = haptics::onImpact,
    )
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            JarSceneView(
                simulation = simulation,
                paint = paint,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            Text(
                text = statusText(simulation, style),
                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = ButtonSpacing),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(ButtonSpacing),
            ) {
                Button(onClick = { simulation.change(1) }, modifier = Modifier.weight(1f)) {
                    Text("한 알")
                }
                Button(onClick = { simulation.change(BATCH_DROP) }, modifier = Modifier.weight(1f)) {
                    Text("10알")
                }
                OutlinedButton(onClick = { simulation.change(-1) }, modifier = Modifier.weight(1f)) {
                    Text("되돌리기")
                }
                OutlinedButton(onClick = { simulation.showBeads(0) }, modifier = Modifier.weight(1f)) {
                    Text("리셋")
                }
            }
        }
    }
}

/** 버튼을 누른 순간의 목표 수에서 [delta]만큼 바꾼다. 목표 수는 Compose 상태가 아니라 클릭 시점에 읽어야 한다. */
private fun JarSimulation.change(delta: Int) = showBeads(targetBeadCount + delta)

private fun statusText(simulation: JarSimulation, style: BeadStyle): String {
    val state = if (simulation.settled) "잠듦" else "계산 중"
    val millis = (simulation.averageStepMillis * MILLIS_DECIMALS).roundToInt() / MILLIS_DECIMALS
    return "${simulation.beadCount} / ${simulation.world.capacity}알 · $style · $state · 물리 ${millis}ms/프레임"
}
