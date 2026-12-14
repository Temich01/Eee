package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class GameScreen {
    MENU,
    GARAGE,
    SHADER_LAB,
    SETTINGS,
    RACING
}

enum class SteeringMode(val titleRu: String, val descRu: String) {
    TOUCH_ZONES("Зоны экрана", "Касайся левой или правой части экрана"),
    BUTTONS("Кнопки", "Крупные сенсорные педали руля и тормоза"),
    TILT("Гироскоп", "Наклоняй телефон для плавного руления")
}

enum class ShaderPreset(
    val id: Int,
    val titleRu: String,
    val subtitleRu: String,
    val bloom: Float,
    val wetness: Float,
    val chromatic: Float,
    val rain: Float,
    val scanlines: Float
) {
    CYBER_NEON(
        id = 0,
        titleRu = "Кибер-Неон",
        subtitleRu = "Глубокий bloom + зеркальный мокрый асфальт",
        bloom = 0.85f,
        wetness = 0.90f,
        chromatic = 0.45f,
        rain = 0.25f,
        scanlines = 0.10f
    ),
    SUNSET_SYNTH(
        id = 1,
        titleRu = "Ретро-Синт",
        subtitleRu = "CRT-строки, тёплое свечение и мягкий хром",
        bloom = 0.70f,
        wetness = 0.55f,
        chromatic = 0.35f,
        rain = 0.0f,
        scanlines = 0.55f
    ),
    RAIN_STORM(
        id = 2,
        titleRu = "Ночной Ливень",
        subtitleRu = "Капли на линзе камеры и глубокие лужи",
        bloom = 0.80f,
        wetness = 1.0f,
        chromatic = 0.40f,
        rain = 0.95f,
        scanlines = 0.0f
    ),
    OVERDRIVE(
        id = 3,
        titleRu = "Овердрайв",
        subtitleRu = "Максимум хроматики и гипер-скорости",
        bloom = 1.0f,
        wetness = 0.75f,
        chromatic = 0.90f,
        rain = 0.15f,
        scanlines = 0.20f
    )
}

data class ShaderSettings(
    val preset: ShaderPreset = ShaderPreset.CYBER_NEON,
    val bloomIntensity: Float = ShaderPreset.CYBER_NEON.bloom,
    val wetness: Float = ShaderPreset.CYBER_NEON.wetness,
    val chromaticAberration: Float = ShaderPreset.CYBER_NEON.chromatic,
    val rainIntensity: Float = ShaderPreset.CYBER_NEON.rain,
    val scanlines: Float = ShaderPreset.CYBER_NEON.scanlines
)

data class CarSpec(
    val id: String,
    val name: String,
    val classLabel: String,
    val topSpeedKmh: Int,
    val accelerationRating: Float,
    val handlingRating: Float,
    val nitroRating: Float,
    val defaultBodyColor: Color,
    val defaultUnderglowColor: Color,
    val bodyStyleId: Int
)

val AvailableCars = listOf(
    CarSpec(
        id = "valkyrie",
        name = "Valkyrie GT",
        classLabel = "GT-PRO",
        topSpeedKmh = 340,
        accelerationRating = 0.84f,
        handlingRating = 0.88f,
        nitroRating = 0.85f,
        defaultBodyColor = Color(0xFF00E5FF),
        defaultUnderglowColor = Color(0xFF00F0FF),
        bodyStyleId = 0
    ),
    CarSpec(
        id = "spectre",
        name = "Spectre R",
        classLabel = "DRIFT SPEC",
        topSpeedKmh = 325,
        accelerationRating = 0.92f,
        handlingRating = 0.96f,
        nitroRating = 0.82f,
        defaultBodyColor = Color(0xFFFF2A85),
        defaultUnderglowColor = Color(0xFFFF2A85),
        bodyStyleId = 1
    ),
    CarSpec(
        id = "hyperion",
        name = "Hyperion X",
        classLabel = "HYPER",
        topSpeedKmh = 380,
        accelerationRating = 0.88f,
        handlingRating = 0.78f,
        nitroRating = 0.98f,
        defaultBodyColor = Color(0xFFFFB800),
        defaultUnderglowColor = Color(0xFF00FF9D),
        bodyStyleId = 2
    )
)

data class PaintSwatch(
    val id: String,
    val nameRu: String,
    val color: Color
)

val CarPaintSwatches = listOf(
    PaintSwatch("cyan", "Циан", Color(0xFF00E5FF)),
    PaintSwatch("magenta", "Неон-розовый", Color(0xFFFF2A85)),
    PaintSwatch("gold", "Золотой", Color(0xFFFFB800)),
    PaintSwatch("crimson", "Алый", Color(0xFFFF334B)),
    PaintSwatch("emerald", "Изумруд", Color(0xFF00FF9D)),
    PaintSwatch("pearl", "Титан", Color(0xFFE2ECFF))
)

enum class TrackTheme(
    val id: Int,
    val titleRu: String,
    val subtitleRu: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val skyTop: Color,
    val skyHorizon: Color,
    val trafficDensity: Float
) {
    NEON_METROPOLIS(
        id = 0,
        titleRu = "Неоновый Мегаполис",
        subtitleRu = "Ночной дождь, небоскрёбы и лазерные арки",
        primaryColor = Color(0xFF00F0FF),
        secondaryColor = Color(0xFFFF2A85),
        skyTop = Color(0xFF030510),
        skyHorizon = Color(0xFF1A0D36),
        trafficDensity = 1.0f
    ),
    SUNSET_HIGHWAY(
        id = 1,
        titleRu = "Закатный Хайвей",
        subtitleRu = "Синтвейв-солнце, янтарный хром и горы",
        primaryColor = Color(0xFFFFB800),
        secondaryColor = Color(0xFFFF2E93),
        skyTop = Color(0xFF120726),
        skyHorizon = Color(0xFF6B1839),
        trafficDensity = 0.92f
    ),
    ORBITAL_CIRCUIT(
        id = 2,
        titleRu = "Орбитальный Трек",
        subtitleRu = "Гипер-магистраль с изумрудными разрядами",
        primaryColor = Color(0xFF00FF9D),
        secondaryColor = Color(0xFF3A7BFF),
        skyTop = Color(0xFF020914),
        skyHorizon = Color(0xFF072B38),
        trafficDensity = 1.15f
    )
}

enum class TrafficType(val id: Int) {
    SEDAN(0),
    SPORT(1),
    TRUCK(2),
    POLICE(3)
}

enum class PickupType(val id: Int) {
    BOOST_PAD(0),
    SHIELD_ORB(1)
}

data class TrafficEntity(
    val uid: Int,
    var lanePos: Float, // -1.0 .. 1.0 across road width
    var zDist: Float,   // 0.0 (player) .. 120.0 (horizon)
    var speedFactor: Float,
    val type: TrafficType,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    var nearMissed: Boolean = false
)

data class PickupEntity(
    val uid: Int,
    var lanePos: Float,
    var zDist: Float,
    val type: PickupType,
    var collected: Boolean = false
)

data class RenderSnapshot(
    val timeSec: Float = 0f,
    val distance: Float = 0f,
    val speedNorm: Float = 0.35f,
    val playerX: Float = 0f,
    val steerAngle: Float = 0f,
    val roadCurve: Float = 0f,
    val roadHill: Float = 0f,
    val nitroActive: Boolean = false,
    val braking: Boolean = false,
    val shieldActive: Boolean = false,
    val crashFlash: Float = 0f,
    val cameraShake: Float = 0f,
    val driftIntensity: Float = 0f,
    val carColorR: Float = 0f,
    val carColorG: Float = 0.9f,
    val carColorB: Float = 1f,
    val underglowR: Float = 0f,
    val underglowG: Float = 0.94f,
    val underglowB: Float = 1f,
    val trackId: Int = 0,
    val accentR: Float = 0f,
    val accentG: Float = 0.94f,
    val accentB: Float = 1f,
    val secondaryR: Float = 1f,
    val secondaryG: Float = 0.16f,
    val secondaryB: Float = 0.52f,
    val bloom: Float = 0.85f,
    val wetness: Float = 0.9f,
    val chromatic: Float = 0.45f,
    val rain: Float = 0.25f,
    val scanlines: Float = 0.1f,
    val traffic: List<TrafficEntity> = emptyList(),
    val pickups: List<PickupEntity> = emptyList(),
    val isMenuShowcase: Boolean = true
)

data class RaceHudState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val speedKmh: Int = 0,
    val speedNorm: Float = 0f,
    val nitroCharge: Float = 0.65f,
    val nitroActive: Boolean = false,
    val shieldSecondsLeft: Float = 0f,
    val hullIntegrity: Int = 3,
    val maxHullIntegrity: Int = 3,
    val score: Int = 0,
    val distanceMeters: Int = 0,
    val nearMissCount: Int = 0,
    val comboMultiplier: Int = 1,
    val sessionBestScore: Int = 0,
    val eventBanner: String? = null,
    val eventBannerColor: Color = Color(0xFF00F0FF)
)

data class PlayerPreferences(
    val selectedCarId: String = AvailableCars.first().id,
    val selectedPaintId: String = CarPaintSwatches.first().id,
    val selectedUnderglowId: String = CarPaintSwatches.first().id,
    val selectedTrack: TrackTheme = TrackTheme.NEON_METROPOLIS,
    val steeringMode: SteeringMode = SteeringMode.TOUCH_ZONES,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val shaderSettings: ShaderSettings = ShaderSettings()
)
