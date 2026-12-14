package com.example.game.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.PlayerPreferences
import com.example.game.model.RaceHudState
import com.example.game.model.SteeringMode
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboGold

@Composable
fun RaceHudOverlay(
    hud: RaceHudState,
    prefs: PlayerPreferences,
    onLeftSteer: (Boolean) -> Unit,
    onRightSteer: (Boolean) -> Unit,
    onTiltSteer: (Float) -> Unit,
    onBrake: (Boolean) -> Unit,
    onNitro: () -> Unit,
    onPauseToggle: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler {
        if (hud.isGameOver) {
            onExitToMenu()
        } else {
            onPauseToggle()
        }
    }

    // Real Accelerometer listener when Tilt steering is selected
    if (prefs.steeringMode == SteeringMode.TILT && !hud.isPaused && !hud.isGameOver) {
        val context = LocalContext.current
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    // Tilting left yields positive x on portrait Android phones
                    val norm = (-x / 4.2f).coerceIn(-1f, 1f)
                    onTiltSteer(norm)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
                onTiltSteer(0f)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Touch Zones steering layer (behind interactive HUD buttons)
        if (prefs.steeringMode == SteeringMode.TOUCH_ZONES && !hud.isPaused && !hud.isGameOver) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onLeftSteer(true)
                                waitForUpOrCancellation()
                                onLeftSteer(false)
                            }
                        }
                        .testTag("steer_zone_left")
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onRightSteer(true)
                                waitForUpOrCancellation()
                                onRightSteer(false)
                            }
                        }
                        .testTag("steer_zone_right")
                )
            }
        }

        // Foreground HUD telemetry & pedals
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Score & Combo
                Surface(
                    color = GlassPanel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${hud.score}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            if (hud.comboMultiplier > 1) {
                                Surface(
                                    color = TurboGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, TurboGold)
                                ) {
                                    Text(
                                        text = "x${hud.comboMultiplier}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TurboGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${hud.distanceMeters} М • ОБГОНЫ: ${hud.nearMissCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Hull Integrity + Shield Indicator + Pause
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hud.shieldSecondsLeft > 0f) {
                        Surface(
                            color = PlasmaEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PlasmaEmerald)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = PlasmaEmerald, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${hud.shieldSecondsLeft.toInt() + 1}с", style = MaterialTheme.typography.labelSmall, color = PlasmaEmerald)
                            }
                        }
                    }

                    Surface(
                        color = GlassPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (i in 1..hud.maxHullIntegrity) {
                                val alive = i <= hud.hullIntegrity
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (alive) ElectricCyan else CrimsonAlert.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }

                    Surface(
                        color = GlassPanel,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        IconButton(
                            onClick = onPauseToggle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Пауза", tint = TextPrimary)
                        }
                    }
                }
            }

            // Center Dynamic Event Banner
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = hud.eventBanner != null && !hud.isPaused && !hud.isGameOver,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Surface(
                        color = DeepCarbon.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, hud.eventBannerColor)
                    ) {
                        Text(
                            text = hud.eventBanner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = hud.eventBannerColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom Speedometer + Nitro + Optional Pedals
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Speedometer + Nitro Bar
                    Surface(
                        color = GlassPanel,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hud.nitroActive) TurboGold else ElectricCyan.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${hud.speedKmh}",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                                    color = if (hud.nitroActive) TurboGold else TextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.hud_kmh),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { hud.nitroCharge.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (hud.nitroActive) TurboGold else NeonMagenta,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }

                    // Brake + Nitro Action Pedals
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Brake Pedal
                        Surface(
                            modifier = Modifier
                                .size(width = 72.dp, height = 64.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onBrake(true)
                                        waitForUpOrCancellation()
                                        onBrake(false)
                                    }
                                }
                                .testTag("brake_button"),
                            color = GlassPanel,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, CrimsonAlert.copy(alpha = 0.65f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("ТОРМОЗ", style = MaterialTheme.typography.labelSmall, color = CrimsonAlert)
                            }
                        }

                        // Nitro Boost Button
                        val nitroReady = hud.nitroCharge > 0.14f
                        Surface(
                            modifier = Modifier
                                .size(width = 88.dp, height = 64.dp)
                                .pointerInput(nitroReady) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        if (nitroReady) onNitro()
                                    }
                                }
                                .testTag("nitro_button"),
                            color = if (hud.nitroActive) TurboGold else if (nitroReady) NeonMagenta.copy(alpha = 0.25f) else GlassPanel,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, if (nitroReady) TurboGold else Color.White.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = stringResource(R.string.hud_nitro),
                                    tint = if (hud.nitroActive) DeepCarbon else if (nitroReady) TurboGold else TextSecondary
                                )
                                Text(
                                    text = stringResource(R.string.hud_nitro),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hud.nitroActive) DeepCarbon else if (nitroReady) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }

                // Explicit Left / Right Steer Buttons when SteeringMode.BUTTONS is active
                if (prefs.steeringMode == SteeringMode.BUTTONS && !hud.isPaused && !hud.isGameOver) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SteerButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Влево",
                            testTag = "steer_btn_left",
                            onPressChanged = onLeftSteer
                        )
                        SteerButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Вправо",
                            testTag = "steer_btn_right",
                            onPressChanged = onRightSteer
                        )
                    }
                }
            }
        }

        // Pause Modal Overlay
        if (hud.isPaused && !hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepCarbon.copy(alpha = 0.78f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GlassPanel),
                    border = BorderStroke(1.5.dp, ElectricCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                        Button(
                            onClick = onResume,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCarbon)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_restart_button"),
                            border = BorderStroke(1.dp, TurboGold)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = TurboGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelLarge, color = TurboGold)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_menu_button"),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Game Over Summary Overlay
        if (hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepCarbon.copy(alpha = 0.82f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GlassPanel),
                    border = BorderStroke(1.5.dp, NeonMagenta)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(stringResource(R.string.game_over_title), style = MaterialTheme.typography.headlineMedium, color = NeonMagenta)
                        Spacer(modifier = Modifier.height(4.dp))
                        SummaryStatRow(stringResource(R.string.hud_score), "${hud.score}", ElectricCyan)
                        SummaryStatRow(stringResource(R.string.hud_best), "${hud.sessionBestScore}", TurboGold)
                        SummaryStatRow(stringResource(R.string.hud_distance), "${hud.distanceMeters} м", TextPrimary)
                        SummaryStatRow("Опасные обгоны", "${hud.nearMissCount}", PlasmaEmerald)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restart_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCarbon)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_menu_button"),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SteerButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onPressChanged: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .size(width = 112.dp, height = 64.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    onPressChanged(false)
                }
            }
            .testTag(testTag),
        color = GlassPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.55f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = ElectricCyan, modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
private fun SummaryStatRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}
