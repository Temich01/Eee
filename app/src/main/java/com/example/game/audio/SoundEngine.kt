package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

class SoundEngine {
    private val sampleRate = 22050

    @Volatile
    private var running = false

    @Volatile
    private var enabled = true

    @Volatile
    private var activeDriving = false

    @Volatile
    private var speedNorm = 0.2f

    @Volatile
    private var nitroActive = false

    @Volatile
    private var chimeTime = 0f

    @Volatile
    private var chimeFreq = 880f

    @Volatile
    private var impactTime = 0f

    private var workerThread: Thread? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun updateTelemetry(driving: Boolean, speed: Float, nitro: Boolean) {
        activeDriving = driving
        speedNorm = speed.coerceIn(0f, 1.3f)
        nitroActive = nitro
    }

    fun playNearMiss() {
        chimeFreq = 987.77f // B5
        chimeTime = 0.22f
    }

    fun playBoost() {
        chimeFreq = 1318.5f // E6
        chimeTime = 0.28f
    }

    fun playCrash() {
        impactTime = 0.30f
    }

    fun start() {
        if (running) return
        running = true
        workerThread = thread(start = true, isDaemon = true, name = "NeonApexAudio") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@thread

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, 2048))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                null
            } ?: return@thread

            try {
                track.play()
                val chunk = ShortArray(512)
                var phase1 = 0.0
                var phase2 = 0.0
                var chimePhase = 0.0
                var noiseSeed = 12345
                val dt = 1f / sampleRate

                while (running) {
                    if (!enabled || !activeDriving) {
                        chunk.fill(0)
                        track.write(chunk, 0, chunk.size)
                        Thread.sleep(20)
                        continue
                    }

                    val baseFreq = 58.0 + speedNorm * 125.0 + (if (nitroActive) 42.0 else 0.0)
                    val step1 = 2.0 * PI * baseFreq / sampleRate
                    val step2 = 2.0 * PI * (baseFreq * 1.505) / sampleRate

                    for (i in chunk.indices) {
                        phase1 += step1
                        phase2 += step2
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                        // Warm synth engine saw/sine blend
                        var sample = (sin(phase1) * 0.55 + sin(phase2) * 0.30 + sin(phase1 * 2.0) * 0.15) * 0.14

                        if (nitroActive) {
                            noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
                            val white = (noiseSeed / 1073741824.0) - 1.0
                            sample += white * 0.07
                        }

                        if (chimeTime > 0f) {
                            chimeTime -= dt
                            chimePhase += 2.0 * PI * chimeFreq / sampleRate
                            if (chimePhase > 2.0 * PI) chimePhase -= 2.0 * PI
                            sample += sin(chimePhase) * (chimeTime * 0.9f).coerceAtMost(0.24f)
                        }

                        if (impactTime > 0f) {
                            impactTime -= dt
                            noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
                            val white = (noiseSeed / 1073741824.0) - 1.0
                            sample += white * (impactTime * 1.4f).coerceAtMost(0.35f)
                        }

                        val clamped = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                        chunk[i] = clamped
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Throwable) {
                // Ignore audio hardware interruptions cleanly
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stop() {
        running = false
        workerThread?.interrupt()
        workerThread = null
    }
}
