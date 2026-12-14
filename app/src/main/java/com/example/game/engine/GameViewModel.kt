package com.example.game.engine

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEngine
import com.example.game.data.SettingsRepository
import com.example.game.model.GameScreen
import com.example.game.model.PlayerPreferences
import com.example.game.model.RaceHudState
import com.example.game.model.RenderSnapshot
import com.example.game.model.ShaderPreset
import com.example.game.model.SteeringMode
import com.example.game.model.TrackTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    private val simulation = RaceSimulation()
    private val soundEngine = SoundEngine()

    val snapshotRef = AtomicReference(RenderSnapshot())

    val preferences: StateFlow<PlayerPreferences> = repository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PlayerPreferences()
    )

    private val _screen = MutableStateFlow(GameScreen.MENU)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private val _hudState = MutableStateFlow(RaceHudState())
    val hudState: StateFlow<RaceHudState> = _hudState.asStateFlow()

    @Volatile
    private var isPaused = false

    @Volatile
    private var isGameOver = false

    @Volatile
    private var touchSteerLeft = false

    @Volatile
    private var touchSteerRight = false

    @Volatile
    private var tiltSteer = 0f

    @Volatile
    private var brakePressed = false

    @Volatile
    private var nitroRequested = false

    private var lastHudEmitTime = 0L

    init {
        soundEngine.start()
        simulation.onNearMissEvent = {
            soundEngine.playNearMiss()
            vibratePulse(35L)
        }
        simulation.onBoostEvent = {
            soundEngine.playBoost()
            vibratePulse(50L)
        }
        simulation.onCrashEvent = {
            soundEngine.playCrash()
            vibratePulse(140L)
        }

        viewModelScope.launch {
            preferences.collect { prefs ->
                soundEngine.setEnabled(prefs.soundEnabled)
            }
        }
    }

    private fun vibratePulse(durationMs: Long) {
        if (!preferences.value.vibrationEnabled) return
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    fun navigateTo(target: GameScreen) {
        if (target == GameScreen.RACING) {
            startRace()
        } else {
            isPaused = false
            isGameOver = false
            clearInputs()
            _screen.value = target
        }
    }

    fun startRace() {
        simulation.resetRace()
        isPaused = false
        isGameOver = false
        clearInputs()
        _screen.value = GameScreen.RACING
    }

    fun togglePause() {
        if (_screen.value == GameScreen.RACING && !isGameOver) {
            isPaused = !isPaused
        }
    }

    fun resumeRace() {
        isPaused = false
    }

    fun setLeftSteer(pressed: Boolean) {
        touchSteerLeft = pressed
    }

    fun setRightSteer(pressed: Boolean) {
        touchSteerRight = pressed
    }

    fun setTiltSteer(value: Float) {
        tiltSteer = value.coerceIn(-1f, 1f)
    }

    fun setBrake(pressed: Boolean) {
        brakePressed = pressed
    }

    fun triggerNitro() {
        nitroRequested = true
    }

    private fun clearInputs() {
        touchSteerLeft = false
        touchSteerRight = false
        brakePressed = false
        nitroRequested = false
    }

    fun onGlFrameTick(dt: Float) {
        val currentScreen = _screen.value
        val isRacing = currentScreen == GameScreen.RACING
        val prefs = preferences.value

        val steerInput = when (prefs.steeringMode) {
            SteeringMode.TILT -> tiltSteer
            SteeringMode.TOUCH_ZONES, SteeringMode.BUTTONS -> {
                var s = 0f
                if (touchSteerLeft) s -= 1f
                if (touchSteerRight) s += 1f
                s
            }
        }

        val consumeNitro = nitroRequested
        nitroRequested = false

        val (snap, hud) = synchronized(simulation) {
            simulation.step(
                dt = dt,
                prefs = prefs,
                isRacing = isRacing,
                isPaused = isPaused,
                isGameOver = isGameOver,
                steerInput = steerInput,
                brakeInput = brakePressed,
                nitroRequested = consumeNitro
            )
        }

        if (hud.isGameOver && !isGameOver) {
            isGameOver = true
        }

        snapshotRef.set(snap)
        soundEngine.updateTelemetry(
            driving = isRacing && !isPaused && !isGameOver,
            speed = snap.speedNorm,
            nitro = snap.nitroActive
        )

        val now = System.currentTimeMillis()
        if (now - lastHudEmitTime >= 32L || hud.isGameOver != _hudState.value.isGameOver || hud.isPaused != _hudState.value.isPaused) {
            lastHudEmitTime = now
            _hudState.value = hud
        }
    }

    fun selectCar(carId: String) = viewModelScope.launch { repository.setSelectedCar(carId) }
    fun selectPaint(paintId: String) = viewModelScope.launch { repository.setPaintId(paintId) }
    fun selectUnderglow(underglowId: String) = viewModelScope.launch { repository.setUnderglowId(underglowId) }
    fun selectTrack(track: TrackTheme) = viewModelScope.launch { repository.setTrack(track) }
    fun selectSteeringMode(mode: SteeringMode) = viewModelScope.launch { repository.setSteeringMode(mode) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.setSoundEnabled(enabled) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    fun applyShaderPreset(preset: ShaderPreset) = viewModelScope.launch { repository.applyShaderPreset(preset) }

    fun updateShaderSliders(
        bloom: Float? = null,
        wetness: Float? = null,
        chromatic: Float? = null,
        rain: Float? = null,
        scanlines: Float? = null
    ) = viewModelScope.launch {
        repository.updateShaderValues(bloom, wetness, chromatic, rain, scanlines)
    }

    override fun onCleared() {
        soundEngine.stop()
        super.onCleared()
    }
}
