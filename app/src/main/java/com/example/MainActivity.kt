package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.engine.GameViewModel
import com.example.game.model.GameScreen
import com.example.game.shaders.RaceSurfaceView
import com.example.game.ui.GarageScreenOverlay
import com.example.game.ui.MainMenuOverlay
import com.example.game.ui.RaceHudOverlay
import com.example.game.ui.SettingsScreenOverlay
import com.example.game.ui.ShaderLabScreenOverlay
import com.example.ui.theme.NeonApexTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NeonApexTheme {
                val gameViewModel: GameViewModel = viewModel()
                val screen by gameViewModel.screen.collectAsStateWithLifecycle()
                val prefs by gameViewModel.preferences.collectAsStateWithLifecycle()
                val hud by gameViewModel.hudState.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent 60fps OpenGL ES Shader Canvas running beneath all screens
                    RaceSurfaceView(
                        snapshotRef = gameViewModel.snapshotRef,
                        onFrameTick = { dt -> gameViewModel.onGlFrameTick(dt) },
                        modifier = Modifier.fillMaxSize()
                    )

                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "ScreenTransition"
                    ) { currentScreen ->
                        when (currentScreen) {
                            GameScreen.MENU -> MainMenuOverlay(
                                prefs = prefs,
                                bestScore = hud.sessionBestScore,
                                onNavigate = { gameViewModel.navigateTo(it) },
                                onToggleSound = { gameViewModel.setSoundEnabled(!prefs.soundEnabled) }
                            )

                            GameScreen.GARAGE -> GarageScreenOverlay(
                                prefs = prefs,
                                onSelectCar = { gameViewModel.selectCar(it) },
                                onSelectPaint = { gameViewModel.selectPaint(it) },
                                onSelectUnderglow = { gameViewModel.selectUnderglow(it) },
                                onSelectTrack = { gameViewModel.selectTrack(it) },
                                onStartRace = { gameViewModel.startRace() },
                                onBack = { gameViewModel.navigateTo(GameScreen.MENU) }
                            )

                            GameScreen.SHADER_LAB -> ShaderLabScreenOverlay(
                                prefs = prefs,
                                onApplyPreset = { gameViewModel.applyShaderPreset(it) },
                                onUpdateSliders = { b, w, c, r, s ->
                                    gameViewModel.updateShaderSliders(b, w, c, r, s)
                                },
                                onBack = { gameViewModel.navigateTo(GameScreen.MENU) }
                            )

                            GameScreen.SETTINGS -> SettingsScreenOverlay(
                                prefs = prefs,
                                onSelectSteering = { gameViewModel.selectSteeringMode(it) },
                                onToggleSound = { gameViewModel.setSoundEnabled(it) },
                                onToggleVibration = { gameViewModel.setVibrationEnabled(it) },
                                onBack = { gameViewModel.navigateTo(GameScreen.MENU) }
                            )

                            GameScreen.RACING -> RaceHudOverlay(
                                hud = hud,
                                prefs = prefs,
                                onLeftSteer = { gameViewModel.setLeftSteer(it) },
                                onRightSteer = { gameViewModel.setRightSteer(it) },
                                onTiltSteer = { gameViewModel.setTiltSteer(it) },
                                onBrake = { gameViewModel.setBrake(it) },
                                onNitro = { gameViewModel.triggerNitro() },
                                onPauseToggle = { gameViewModel.togglePause() },
                                onResume = { gameViewModel.resumeRace() },
                                onRestart = { gameViewModel.startRace() },
                                onExitToMenu = { gameViewModel.navigateTo(GameScreen.MENU) }
                            )
                        }
                    }
                }
            }
        }
    }
}
