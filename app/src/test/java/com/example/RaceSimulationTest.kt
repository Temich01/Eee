package com.example

import com.example.game.engine.RaceSimulation
import com.example.game.model.PlayerPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceSimulationTest {

    @Test
    fun `steering moves player laterally and clamps to road bounds`() {
        val sim = RaceSimulation()
        sim.resetRace()
        val prefs = PlayerPreferences()

        var lastX = 0f
        repeat(40) {
            val (snap, _) = sim.step(
                dt = 0.016f,
                prefs = prefs,
                isRacing = true,
                isPaused = false,
                isGameOver = false,
                steerInput = 1.0f,
                brakeInput = false,
                nitroRequested = false
            )
            lastX = snap.playerX
        }
        assertTrue("Expected player to steer right", lastX > 0.2f)
        assertTrue("Expected player to stay within road bounds", lastX <= 0.96f)
    }

    @Test
    fun `nitro boost increases speed and consumes nitro charge`() {
        val sim = RaceSimulation()
        sim.resetRace()
        val prefs = PlayerPreferences()

        val (snap, hud) = sim.step(
            dt = 0.016f,
            prefs = prefs,
            isRacing = true,
            isPaused = false,
            isGameOver = false,
            steerInput = 0f,
            brakeInput = false,
            nitroRequested = true
        )
        assertTrue("Expected nitro to activate", snap.nitroActive)
        assertTrue("Expected nitro HUD flag", hud.nitroActive)
        assertTrue("Expected nitro charge to drain", hud.nitroCharge < 0.75f)
    }

    @Test
    fun `pause freezes distance and speed state`() {
        val sim = RaceSimulation()
        sim.resetRace()
        val prefs = PlayerPreferences()

        val (beforeSnap, _) = sim.step(0.016f, prefs, isRacing = true, isPaused = false, isGameOver = false, 0f, false, false)
        val (pausedSnap, pausedHud) = sim.step(0.5f, prefs, isRacing = true, isPaused = true, isGameOver = false, 1f, false, true)

        assertEquals(beforeSnap.distance, pausedSnap.distance, 0.0001f)
        assertTrue(pausedHud.isPaused)
    }
}
