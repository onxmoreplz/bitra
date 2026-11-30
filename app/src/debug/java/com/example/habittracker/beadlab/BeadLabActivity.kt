package com.example.habittracker.beadlab

import android.os.Bundle
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.habittracker.core.designsystem.theme.HabitTrackerTheme
import com.example.habittracker.core.physics.ImpactEvent
import kotlin.math.roundToInt

private const val HAPTIC_MIN_SPEED = 0.25f
private const val HAPTIC_MIN_INTERVAL_MS = 35L
private const val BATCH_DROP = 10
private const val MILLIS_DECIMALS = 100f
private val ScreenPadding = 16.dp
private val Sky = Color(0xFF6C7394)
private val ButtonSpacing = 8.dp

/**
 * 물리 엔진 확인용 디버그 화면 (debug 빌드에만 포함, 별도 런처 아이콘 "Bead Lab").
 * 떨어지는 느낌, 실기기 프레임 비용, 충돌 햅틱을 확인하고 PhysicsConfig 값을 조정하는 데 쓴다.
 */
class BeadLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HabitTrackerTheme {
                BeadLabScreen()
            }
        }
    }
}

@Composable
private fun BeadLabScreen(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val haptics = remember(view) { ImpactHaptics(view) }
    val simulation = rememberBeadSimulation(onImpact = haptics::onImpact)
    var use3d by rememberSaveable { mutableStateOf(true) }
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val sceneModifier = Modifier
                .fillMaxWidth()
                .weight(1f)
            if (use3d) {
                BeadJar3d(simulation = simulation, modifier = sceneModifier.background(Sky))
            } else {
                BeadJarCanvas(simulation = simulation, modifier = sceneModifier)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding, vertical = ButtonSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = statusText(simulation), modifier = Modifier.weight(1f))
                Text(text = "3D", modifier = Modifier.padding(end = ButtonSpacing))
                Switch(checked = use3d, onCheckedChange = { use3d = it })
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(ButtonSpacing),
            ) {
                Button(onClick = { simulation.drop() }, modifier = Modifier.weight(1f)) { Text("한 알") }
                Button(onClick = { simulation.drop(BATCH_DROP) }, modifier = Modifier.weight(1f)) { Text("10알") }
                OutlinedButton(onClick = { simulation.undo() }, modifier = Modifier.weight(1f)) { Text("되돌리기") }
                OutlinedButton(onClick = { simulation.reset() }, modifier = Modifier.weight(1f)) { Text("리셋") }
            }
        }
    }
}

/** 충돌 햅틱. 너무 잦으면 진동이 뭉개지므로 세기와 간격으로 거른다. */
private class ImpactHaptics(private val view: View) {
    private var lastAtMillis = 0L

    fun onImpact(impact: ImpactEvent) {
        val now = SystemClock.uptimeMillis()
        if (impact.speed < HAPTIC_MIN_SPEED || now - lastAtMillis < HAPTIC_MIN_INTERVAL_MS) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        lastAtMillis = now
    }
}

private fun statusText(simulation: BeadSimulation): String {
    val state = if (simulation.settled) "잠듦" else "계산 중"
    val millis = (simulation.averageStepMillis * MILLIS_DECIMALS).roundToInt() / MILLIS_DECIMALS
    return "${simulation.beadCount} / ${simulation.world.capacity}알 · $state · 물리 ${millis}ms/프레임"
}
