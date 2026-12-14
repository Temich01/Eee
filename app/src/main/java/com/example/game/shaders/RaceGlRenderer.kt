package com.example.game.shaders

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.example.game.model.RenderSnapshot
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.pow

class RaceGlRenderer(
    private val snapshotRef: AtomicReference<RenderSnapshot>,
    private val onFrameTick: ((Float) -> Unit)? = null
) : GLSurfaceView.Renderer {

    private var worldProgram: ShaderProgram? = null
    private var playerProgram: ShaderProgram? = null
    private var trafficProgram: ShaderProgram? = null
    private var pickupProgram: ShaderProgram? = null
    private var postProgram: ShaderProgram? = null

    private lateinit var fullQuadBuffer: FloatBuffer

    private var fboId = 0
    private var fboTextureId = 0
    private var fboReady = false
    private var viewWidth = 1
    private var viewHeight = 1
    private var lastFrameNanos = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.02f, 0.03f, 0.07f, 1.0f)

        val quadCoords = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f
        )
        fullQuadBuffer = ByteBuffer.allocateDirect(quadCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(quadCoords)
                position(0)
            }

        worldProgram = ShaderProgram(GlslShaders.FULLSCREEN_VERTEX, GlslShaders.WORLD_ROAD_FRAGMENT, "WorldRoad")
        playerProgram = ShaderProgram(GlslShaders.ENTITY_QUAD_VERTEX, GlslShaders.PLAYER_CAR_FRAGMENT, "PlayerCar")
        trafficProgram = ShaderProgram(GlslShaders.ENTITY_QUAD_VERTEX, GlslShaders.TRAFFIC_CAR_FRAGMENT, "TrafficCar")
        pickupProgram = ShaderProgram(GlslShaders.ENTITY_QUAD_VERTEX, GlslShaders.PICKUP_FRAGMENT, "Pickup")
        postProgram = ShaderProgram(GlslShaders.FULLSCREEN_VERTEX, GlslShaders.POST_PROCESS_FRAGMENT, "PostProcess")

        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = max(width, 1)
        viewHeight = max(height, 1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        setupFbo(viewWidth, viewHeight)
    }

    private fun setupFbo(width: Int, height: Int) {
        if (fboId != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
            fboId = 0
        }
        if (fboTextureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(fboTextureId), 0)
            fboTextureId = 0
        }

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        fboTextureId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTextureId)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES20.GL_RGBA,
            width,
            height,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            null
        )
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        val fboIds = IntArray(1)
        GLES20.glGenFramebuffers(1, fboIds, 0)
        fboId = fboIds[0]
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER,
            GLES20.GL_COLOR_ATTACHMENT0,
            GLES20.GL_TEXTURE_2D,
            fboTextureId,
            0
        )

        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        fboReady = (status == GLES20.GL_FRAMEBUFFER_COMPLETE)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        onFrameTick?.invoke(dt)

        val snap = snapshotRef.get()
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        val aspectFactorX = max(aspect / 0.92f, 1.0f)
        val horizonY = 0.52f + snap.roadHill * 0.10f
        val camX = snap.playerX * 0.84f
        val cameraRoll = snap.steerAngle * 0.045f + (if (snap.cameraShake > 0f) kotlin.math.sin(snap.timeSec * 55f) * snap.cameraShake * 0.03f else 0f)
        val nitroF = if (snap.nitroActive) 1.0f else 0.0f

        if (fboReady) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        } else {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        }
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // 1. World, Sky, Wet Asphalt Road & Reflections Pass
        GLES20.glDisable(GLES20.GL_BLEND)
        worldProgram?.let { prog ->
            prog.use()
            val posLoc = prog.attrib("aPosition")
            GLES20.glEnableVertexAttribArray(posLoc)
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)

            GLES20.glUniform1f(prog.uniform("uTime"), snap.timeSec)
            GLES20.glUniform1f(prog.uniform("uDistance"), snap.distance)
            GLES20.glUniform1f(prog.uniform("uAspect"), aspect)
            GLES20.glUniform1f(prog.uniform("uPlayerX"), camX)
            GLES20.glUniform1f(prog.uniform("uRoadCurve"), snap.roadCurve)
            GLES20.glUniform1f(prog.uniform("uRoadHill"), snap.roadHill)
            GLES20.glUniform1f(prog.uniform("uCameraRoll"), cameraRoll)
            GLES20.glUniform1f(prog.uniform("uSpeedNorm"), snap.speedNorm)
            GLES20.glUniform1f(prog.uniform("uNitro"), nitroF)
            GLES20.glUniform1f(prog.uniform("uWetness"), snap.wetness)
            GLES20.glUniform1i(prog.uniform("uTrackId"), snap.trackId)
            GLES20.glUniform3f(prog.uniform("uAccentColor"), snap.accentR, snap.accentG, snap.accentB)
            GLES20.glUniform3f(prog.uniform("uSecondaryColor"), snap.secondaryR, snap.secondaryG, snap.secondaryB)
            GLES20.glUniform3f(prog.uniform("uUnderglowColor"), snap.underglowR, snap.underglowG, snap.underglowB)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(posLoc)
        }

        // Enable alpha blending for road pickups, traffic, and player supercar
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // 2. Pickups (Boost Pads & Shield Orbs)
        pickupProgram?.let { prog ->
            prog.use()
            val posLoc = prog.attrib("aLocalPos")
            GLES20.glEnableVertexAttribArray(posLoc)
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)

            GLES20.glUniform1f(prog.uniform("uHorizonY"), horizonY)
            GLES20.glUniform1f(prog.uniform("uAspectFactorX"), aspectFactorX)
            GLES20.glUniform1f(prog.uniform("uCameraRoll"), cameraRoll)
            GLES20.glUniform1f(prog.uniform("uTime"), snap.timeSec)

            val sortedPickups = snap.pickups.sortedByDescending { it.zDist }
            for (item in sortedPickups) {
                if (item.collected || item.zDist < 4.5f || item.zDist > 60f) continue
                val persp = 2.2f / item.zDist
                val curve = snap.roadCurve * max(0f, 0.5f - persp).pow(2) * 1.6f
                val xNorm = (item.lanePos - camX) * 0.90f * persp + curve
                val uvX = 0.5f + xNorm / aspectFactorX
                val uvY = horizonY - (persp - 0.025f)
                val sizeX = (0.28f * 0.90f * persp) / aspectFactorX
                val sizeY = 0.24f * persp

                GLES20.glUniform2f(prog.uniform("uCenterUv"), uvX, uvY)
                GLES20.glUniform2f(prog.uniform("uSizeUv"), sizeX, sizeY)
                GLES20.glUniform1f(prog.uniform("uBankAngle"), 0f)
                GLES20.glUniform1f(prog.uniform("uPickupType"), item.type.id.toFloat())
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            }
            GLES20.glDisableVertexAttribArray(posLoc)
        }

        // 3. Traffic Cars (sorted back-to-front)
        trafficProgram?.let { prog ->
            prog.use()
            val posLoc = prog.attrib("aLocalPos")
            GLES20.glEnableVertexAttribArray(posLoc)
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)

            GLES20.glUniform1f(prog.uniform("uHorizonY"), horizonY)
            GLES20.glUniform1f(prog.uniform("uAspectFactorX"), aspectFactorX)
            GLES20.glUniform1f(prog.uniform("uCameraRoll"), cameraRoll)
            GLES20.glUniform1f(prog.uniform("uTime"), snap.timeSec)

            val sortedTraffic = snap.traffic.sortedByDescending { it.zDist }
            for (car in sortedTraffic) {
                if (car.zDist < 4.2f || car.zDist > 58f) continue
                val persp = 2.2f / car.zDist
                val curve = snap.roadCurve * max(0f, 0.5f - persp).pow(2) * 1.6f
                val xNorm = (car.lanePos - camX) * 0.90f * persp + curve
                val uvX = 0.5f + xNorm / aspectFactorX
                val isTruck = car.type.id == 2
                val sizeX = (0.31f * 0.90f * persp) / aspectFactorX
                val sizeY = (if (isTruck) 0.44f else 0.34f) * persp
                val uvY = horizonY - (persp - 0.025f) + sizeY * 0.35f
                val fog = ((car.zDist - 22f) / 36f).coerceIn(0f, 1f)

                GLES20.glUniform2f(prog.uniform("uCenterUv"), uvX, uvY)
                GLES20.glUniform2f(prog.uniform("uSizeUv"), sizeX, sizeY)
                GLES20.glUniform1f(prog.uniform("uBankAngle"), snap.roadCurve * 0.04f)
                GLES20.glUniform3f(prog.uniform("uCarColor"), car.colorR, car.colorG, car.colorB)
                GLES20.glUniform1f(prog.uniform("uVehicleType"), car.type.id.toFloat())
                GLES20.glUniform1f(prog.uniform("uFog"), fog)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            }
            GLES20.glDisableVertexAttribArray(posLoc)
        }

        // 4. Player Supercar Shader
        playerProgram?.let { prog ->
            prog.use()
            val posLoc = prog.attrib("aLocalPos")
            GLES20.glEnableVertexAttribArray(posLoc)
            GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)

            val playerZ = 6.1f
            val persp = 2.2f / playerZ
            val curve = snap.roadCurve * max(0f, 0.5f - persp).pow(2) * 1.6f
            val xNorm = (snap.playerX - camX) * 0.90f * persp + curve
            val uvX = 0.5f + xNorm / aspectFactorX
            val sizeX = (0.35f * 0.90f * persp) / aspectFactorX
            val sizeY = 0.38f * persp
            val uvY = horizonY - (persp - 0.025f) + sizeY * 0.35f

            GLES20.glUniform2f(prog.uniform("uCenterUv"), uvX, uvY)
            GLES20.glUniform2f(prog.uniform("uSizeUv"), sizeX, sizeY)
            GLES20.glUniform1f(prog.uniform("uHorizonY"), horizonY)
            GLES20.glUniform1f(prog.uniform("uAspectFactorX"), aspectFactorX)
            GLES20.glUniform1f(prog.uniform("uCameraRoll"), cameraRoll)
            GLES20.glUniform1f(prog.uniform("uBankAngle"), -snap.steerAngle * 0.14f)

            GLES20.glUniform1f(prog.uniform("uTime"), snap.timeSec)
            GLES20.glUniform1f(prog.uniform("uSteer"), snap.steerAngle)
            GLES20.glUniform1f(prog.uniform("uNitro"), nitroF)
            GLES20.glUniform1f(prog.uniform("uBraking"), if (snap.braking) 1f else 0f)
            GLES20.glUniform1f(prog.uniform("uShield"), if (snap.shieldActive) 1f else 0f)
            GLES20.glUniform1f(prog.uniform("uDrift"), snap.driftIntensity)
            GLES20.glUniform3f(prog.uniform("uCarColor"), snap.carColorR, snap.carColorG, snap.carColorB)
            GLES20.glUniform3f(prog.uniform("uUnderglowColor"), snap.underglowR, snap.underglowG, snap.underglowB)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(posLoc)
        }

        // 5. Screen-Space Post-Processing Pass (Bloom, Chromatic Aberration, Raindrops, Scanlines)
        if (fboReady) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, viewWidth, viewHeight)
            GLES20.glDisable(GLES20.GL_BLEND)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            postProgram?.let { prog ->
                prog.use()
                val posLoc = prog.attrib("aPosition")
                GLES20.glEnableVertexAttribArray(posLoc)
                GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)

                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTextureId)
                GLES20.glUniform1i(prog.uniform("uSceneTex"), 0)
                GLES20.glUniform2f(prog.uniform("uTexelSize"), 1f / viewWidth, 1f / viewHeight)
                GLES20.glUniform1f(prog.uniform("uTime"), snap.timeSec)
                GLES20.glUniform1f(prog.uniform("uSpeedNorm"), snap.speedNorm)
                GLES20.glUniform1f(prog.uniform("uNitro"), nitroF)
                GLES20.glUniform1f(prog.uniform("uBloom"), snap.bloom)
                GLES20.glUniform1f(prog.uniform("uChromatic"), snap.chromatic)
                GLES20.glUniform1f(prog.uniform("uRain"), snap.rain)
                GLES20.glUniform1f(prog.uniform("uScanlines"), snap.scanlines)
                GLES20.glUniform1f(prog.uniform("uCrashFlash"), snap.crashFlash)

                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GLES20.glDisableVertexAttribArray(posLoc)
            }
        }
    }
}
