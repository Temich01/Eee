package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.AvailableCars
import com.example.game.model.CarPaintSwatches
import com.example.game.model.PickupEntity
import com.example.game.model.PickupType
import com.example.game.model.PlayerPreferences
import com.example.game.model.RaceHudState
import com.example.game.model.RenderSnapshot
import com.example.game.model.TrafficEntity
import com.example.game.model.TrafficType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class RaceSimulation {
    private val lanes = floatArrayOf(-0.75f, -0.25f, 0.25f, 0.75f)
    private val trafficPalette = listOf(
        Triple(0.18f, 0.78f, 1.0f),
        Triple(0.95f, 0.24f, 0.45f),
        Triple(0.98f, 0.72f, 0.14f),
        Triple(0.68f, 0.76f, 0.92f),
        Triple(0.18f, 0.94f, 0.65f)
    )

    private var timeSec = 0f
    private var distance = 0f
    private var playerX = 0f
    private var lateralVel = 0f
    private var steerAngle = 0f
    private var speedNorm = 0.42f
    private var nitroCharge = 0.70f
    private var nitroTimer = 0f
    private var shieldTimer = 0f
    private var invulnTimer = 0f
    private var crashFlash = 0f
    private var cameraShake = 0f
    private var hull = 3
    private var scoreAcc = 0f
    private var nearMissCount = 0
    private var combo = 1
    private var comboTimer = 0f
    private var sessionBest = 0

    private var bannerText: String? = null
    private var bannerColor = Color(0xFF00F0FF)
    private var bannerTimer = 0f

    private var spawnTimer = 0.8f
    private var pickupTimer = 3.2f
    private var nextUid = 1

    private val traffic = mutableListOf<TrafficEntity>()
    private val pickups = mutableListOf<PickupEntity>()

    var onNearMissEvent: (() -> Unit)? = null
    var onBoostEvent: (() -> Unit)? = null
    var onCrashEvent: (() -> Unit)? = null

    fun resetRace() {
        distance = 0f
        playerX = 0f
        lateralVel = 0f
        steerAngle = 0f
        speedNorm = 0.45f
        nitroCharge = 0.75f
        nitroTimer = 0f
        shieldTimer = 0f
        invulnTimer = 0f
        crashFlash = 0f
        cameraShake = 0f
        hull = 3
        scoreAcc = 0f
        nearMissCount = 0
        combo = 1
        comboTimer = 0f
        bannerText = null
        bannerTimer = 0f
        traffic.clear()
        pickups.clear()
        spawnTimer = 0.6f
        pickupTimer = 2.8f

        // Seed a couple of distant cars so the highway looks alive immediately
        spawnTrafficWave(42f)
        spawnTrafficWave(56f)
    }

    private fun spawnTrafficWave(startZ: Float = 58f) {
        val count = if (Random.nextFloat() < 0.48f) 2 else 1
        val chosenIndices = lanes.indices.shuffled().take(count)
        for (idx in chosenIndices) {
            val typeRoll = Random.nextFloat()
            val type = when {
                typeRoll < 0.14f -> TrafficType.POLICE
                typeRoll < 0.34f -> TrafficType.TRUCK
                typeRoll < 0.65f -> TrafficType.SPORT
                else -> TrafficType.SEDAN
            }
            val rgb = trafficPalette.random()
            val speedFactor = when (type) {
                TrafficType.TRUCK -> 0.40f
                TrafficType.SEDAN -> 0.52f
                TrafficType.SPORT -> 0.64f
                TrafficType.POLICE -> 0.68f
            }
            traffic.add(
                TrafficEntity(
                    uid = nextUid++,
                    lanePos = lanes[idx],
                    zDist = startZ + Random.nextFloat() * 4f,
                    speedFactor = speedFactor,
                    type = type,
                    colorR = rgb.first,
                    colorG = rgb.second,
                    colorB = rgb.third
                )
            )
        }
    }

    private fun spawnPickup() {
        val lane = lanes.random()
        val type = if (Random.nextFloat() < 0.68f) PickupType.BOOST_PAD else PickupType.SHIELD_ORB
        pickups.add(
            PickupEntity(
                uid = nextUid++,
                lanePos = lane,
                zDist = 58f,
                type = type
            )
        )
    }

    private fun showBanner(text: String, color: Color) {
        bannerText = text
        bannerColor = color
        bannerTimer = 1.4f
    }

    fun step(
        dt: Float,
        prefs: PlayerPreferences,
        isRacing: Boolean,
        isPaused: Boolean,
        isGameOver: Boolean,
        steerInput: Float,
        brakeInput: Boolean,
        nitroRequested: Boolean
    ): Pair<RenderSnapshot, RaceHudState> {
        val car = AvailableCars.find { it.id == prefs.selectedCarId } ?: AvailableCars.first()
        val paint = CarPaintSwatches.find { it.id == prefs.selectedPaintId }?.color ?: car.defaultBodyColor
        val underglow = CarPaintSwatches.find { it.id == prefs.selectedUnderglowId }?.color ?: car.defaultUnderglowColor
        val track = prefs.selectedTrack
        val shaders = prefs.shaderSettings

        if (isPaused) {
            return buildOutputs(car.topSpeedKmh, paint, underglow, prefs, isRacing, isPaused = true, isGameOver = isGameOver, braking = false)
        }

        timeSec += dt
        if (crashFlash > 0f) crashFlash = (crashFlash - dt * 2.4f).coerceAtLeast(0f)
        if (cameraShake > 0f) cameraShake = (cameraShake - dt * 3.2f).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (shieldTimer > 0f) shieldTimer = (shieldTimer - dt).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 1
        }

        val roadCurve = sin(distance * 0.016f) * 0.72f + sin(distance * 0.007f) * 0.45f
        val roadHill = sin(distance * 0.012f) * 0.45f + cos(distance * 0.021f) * 0.25f

        var effectiveSteer = steerInput.coerceIn(-1f, 1f)
        var braking = brakeInput && isRacing && !isGameOver

        if (!isRacing || isGameOver) {
            // Live Showcase Autopilot for Menu / Garage / Shader Lab
            val targetX = sin(timeSec * 0.75f) * 0.55f
            effectiveSteer = ((targetX - playerX) * 2.4f).coerceIn(-0.8f, 0.8f)
            speedNorm = if (isGameOver) (speedNorm - dt * 0.4f).coerceAtLeast(0.12f) else 0.58f
            nitroTimer = 0f
            braking = false
        } else {
            // Active Racing Physics
            if (nitroRequested && nitroCharge > 0.14f && nitroTimer <= 0f) {
                nitroTimer = 2.2f * (0.85f + car.nitroRating * 0.3f)
                onBoostEvent?.invoke()
            }

            if (nitroTimer > 0f) {
                nitroTimer -= dt
                nitroCharge = (nitroCharge - dt * 0.34f).coerceAtLeast(0f)
            } else {
                nitroCharge = (nitroCharge + dt * 0.032f).coerceAtMost(1f)
            }

            val nitroActive = nitroTimer > 0f
            val targetMaxSpeed = if (nitroActive) 1.24f else 0.96f
            val accel = (0.28f + car.accelerationRating * 0.26f) * (if (nitroActive) 1.75f else 1.0f)

            speedNorm = when {
                braking -> (speedNorm - dt * 0.75f).coerceAtLeast(0.24f)
                speedNorm < targetMaxSpeed -> (speedNorm + dt * accel).coerceAtMost(targetMaxSpeed)
                else -> (speedNorm - dt * 0.35f).coerceAtLeast(targetMaxSpeed)
            }

            // Score climbs faster at high speed and higher combo
            scoreAcc += dt * (45f * speedNorm * combo)
            val currentScore = scoreAcc.toInt()
            if (currentScore > sessionBest) sessionBest = currentScore
        }

        // Lateral steering & centrifugal drift physics
        val handling = 1.65f + car.handlingRating * 1.15f
        val centrifugal = -roadCurve * speedNorm * 0.22f
        val targetVel = effectiveSteer * handling + centrifugal
        lateralVel += (targetVel - lateralVel) * (dt * 9.5f).coerceAtMost(1f)
        playerX = (playerX + lateralVel * dt).coerceIn(-0.96f, 0.96f)
        steerAngle += (effectiveSteer - steerAngle) * (dt * 12f).coerceAtMost(1f)

        // Advance forward distance
        val forwardRate = (18f + speedNorm * 44f)
        distance += forwardRate * dt

        // Traffic & Pickup updates
        val densityInterval = (1.15f / track.trafficDensity) / (0.65f + speedNorm * 0.55f)
        spawnTimer -= dt
        if (spawnTimer <= 0f && traffic.size < 9) {
            spawnTrafficWave()
            spawnTimer = densityInterval * (0.75f + Random.nextFloat() * 0.55f)
        }

        pickupTimer -= dt
        if (pickupTimer <= 0f && pickups.size < 3) {
            spawnPickup()
            pickupTimer = 4.2f + Random.nextFloat() * 2.5f
        }

        val playerZ = 6.1f
        val trafficIter = traffic.iterator()
        while (trafficIter.hasNext()) {
            val carObj = trafficIter.next()
            val relSpeed = (speedNorm - carObj.speedFactor * 0.58f) * 34f
            carObj.zDist -= relSpeed * dt

            if (isRacing && !isGameOver) {
                val dz = abs(carObj.zDist - playerZ)
                val dx = abs(carObj.lanePos - playerX)

                // Collision check
                if (dz < 1.35f && dx < 0.30f) {
                    if (shieldTimer > 0f) {
                        scoreAcc += 150 * combo
                        showBanner("ЩИТ СРАБОТАЛ! +150", Color(0xFF00FF9D))
                        onBoostEvent?.invoke()
                        trafficIter.remove()
                        continue
                    } else if (invulnTimer <= 0f) {
                        hull = (hull - 1).coerceAtLeast(0)
                        invulnTimer = 2.0f
                        crashFlash = 1.0f
                        cameraShake = 1.0f
                        speedNorm = (speedNorm * 0.45f).coerceAtLeast(0.25f)
                        nitroTimer = 0f
                        combo = 1
                        showBanner("СТОЛКНОВЕНИЕ!", Color(0xFFFF3B4E))
                        onCrashEvent?.invoke()
                        trafficIter.remove()
                        continue
                    }
                } else if (!carObj.nearMissed && carObj.zDist < playerZ && dz < 2.2f && dx in 0.30f..0.52f) {
                    carObj.nearMissed = true
                    nearMissCount++
                    combo = (combo + 1).coerceAtMost(5)
                    comboTimer = 4.5f
                    val bonus = 250 * combo
                    scoreAcc += bonus
                    nitroCharge = (nitroCharge + 0.18f).coerceAtMost(1f)
                    showBanner("ОПАСНЫЙ ОБГОН! +$bonus", Color(0xFF00F0FF))
                    onNearMissEvent?.invoke()
                }
            }

            if (carObj.zDist < 2.5f || carObj.zDist > 68f) {
                trafficIter.remove()
            }
        }

        val pickupIter = pickups.iterator()
        while (pickupIter.hasNext()) {
            val item = pickupIter.next()
            item.zDist -= forwardRate * 0.72f * dt
            if (isRacing && !isGameOver && !item.collected) {
                val dz = abs(item.zDist - playerZ)
                val dx = abs(item.lanePos - playerX)
                if (dz < 1.55f && dx < 0.34f) {
                    item.collected = true
                    when (item.type) {
                        PickupType.BOOST_PAD -> {
                            nitroCharge = (nitroCharge + 0.32f).coerceAtMost(1f)
                            nitroTimer = maxOf(nitroTimer, 1.6f)
                            scoreAcc += 200 * combo
                            showBanner("ТУРБО-УСКОРЕНИЕ!", Color(0xFFFFB800))
                            onBoostEvent?.invoke()
                        }
                        PickupType.SHIELD_ORB -> {
                            shieldTimer = 8.0f
                            if (hull < 3) hull++
                            scoreAcc += 200 * combo
                            showBanner("ЭНЕРГОЩИТ АКТИВЕН!", Color(0xFF00FF9D))
                            onNearMissEvent?.invoke()
                        }
                    }
                    pickupIter.remove()
                    continue
                }
            }
            if (item.zDist < 2.5f) {
                pickupIter.remove()
            }
        }

        val gameOverNow = isRacing && hull <= 0
        return buildOutputs(
            car.topSpeedKmh,
            paint,
            underglow,
            prefs,
            isRacing,
            isPaused = false,
            isGameOver = gameOverNow,
            braking = braking
        )
    }

    private fun buildOutputs(
        topSpeedKmh: Int,
        paint: Color,
        underglow: Color,
        prefs: PlayerPreferences,
        isRacing: Boolean,
        isPaused: Boolean,
        isGameOver: Boolean,
        braking: Boolean
    ): Pair<RenderSnapshot, RaceHudState> {
        val track = prefs.selectedTrack
        val shaders = prefs.shaderSettings
        val nitroActive = nitroTimer > 0f
        val drift = (abs(steerAngle) * speedNorm).coerceIn(0f, 1f)

        val snapshot = RenderSnapshot(
            timeSec = timeSec,
            distance = distance,
            speedNorm = speedNorm.coerceIn(0f, 1.3f),
            playerX = playerX,
            steerAngle = steerAngle,
            roadCurve = sin(distance * 0.016f) * 0.72f + sin(distance * 0.007f) * 0.45f,
            roadHill = sin(distance * 0.012f) * 0.45f + cos(distance * 0.021f) * 0.25f,
            nitroActive = nitroActive,
            braking = braking,
            shieldActive = shieldTimer > 0f,
            crashFlash = crashFlash,
            cameraShake = cameraShake,
            driftIntensity = if (drift > 0.42f) drift else 0f,
            carColorR = paint.red,
            carColorG = paint.green,
            carColorB = paint.blue,
            underglowR = underglow.red,
            underglowG = underglow.green,
            underglowB = underglow.blue,
            trackId = track.id,
            accentR = track.primaryColor.red,
            accentG = track.primaryColor.green,
            accentB = track.primaryColor.blue,
            secondaryR = track.secondaryColor.red,
            secondaryG = track.secondaryColor.green,
            secondaryB = track.secondaryColor.blue,
            bloom = shaders.bloomIntensity,
            wetness = shaders.wetness,
            chromatic = shaders.chromaticAberration,
            rain = shaders.rainIntensity,
            scanlines = shaders.scanlines,
            traffic = traffic.map { it.copy() },
            pickups = pickups.map { it.copy() },
            isMenuShowcase = !isRacing
        )

        val hud = RaceHudState(
            isRunning = isRacing && !isGameOver,
            isPaused = isPaused,
            isGameOver = isGameOver,
            speedKmh = (speedNorm * topSpeedKmh).toInt().coerceAtLeast(0),
            speedNorm = (speedNorm / 1.24f).coerceIn(0f, 1f),
            nitroCharge = nitroCharge,
            nitroActive = nitroActive,
            shieldSecondsLeft = shieldTimer,
            hullIntegrity = hull,
            maxHullIntegrity = 3,
            score = scoreAcc.toInt(),
            distanceMeters = (distance * 2.2f).toInt(),
            nearMissCount = nearMissCount,
            comboMultiplier = combo,
            sessionBestScore = sessionBest,
            eventBanner = bannerText,
            eventBannerColor = bannerColor
        )
        return snapshot to hud
    }
}
