package com.example

import com.example.engine.RacingWorldSimulation
import com.example.model.CameraMode
import com.example.model.ControlInput
import com.example.model.DifficultyLevel
import com.example.model.GameCatalog
import com.example.model.RacingTrack
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RacingSimulationTest {

    @Test
    fun catalog_has_ten_distinct_supercars() {
        assertEquals(10, GameCatalog.supercars.size)
        assertEquals(10, GameCatalog.supercars.map { it.id }.toSet().size)
    }

    @Test
    fun acceleration_brake_steering_and_nitro_affect_simulation() {
        val sim = RacingWorldSimulation()
        sim.startNewRace(
            car = GameCatalog.supercars.first(),
            customization = null,
            track = RacingTrack.CITY_HIGHWAY,
            timeOfDay = TimeOfDay.NIGHT,
            weather = WeatherType.RAIN,
            difficulty = DifficultyLevel.PRO,
            cameraMode = CameraMode.THIRD_PERSON,
            steeringSensitivity = 1.0f
        )

        val initialSpeed = sim.speedMps
        val initialX = sim.playerX

        // Accelerate + steer left
        repeat(20) {
            sim.step(0.03f, ControlInput(leftPressed = true, accelPressed = true)) {}
        }
        assertTrue("Expected speed to increase while accelerating", sim.speedMps > initialSpeed)
        assertTrue("Expected playerX to move left", sim.playerX < initialX)
        assertTrue("Expected distance to increase", sim.distanceMeters > 0f)

        val preNitroSpeed = sim.speedMps
        val preNitroFuel = sim.nitroAmount
        repeat(15) {
            sim.step(0.03f, ControlInput(nitroPressed = true)) {}
        }
        assertTrue("Expected nitro to boost speed", sim.speedMps > preNitroSpeed)
        assertTrue("Expected nitro fuel to drain while active", sim.nitroAmount < preNitroFuel)

        val preBrakeSpeed = sim.speedMps
        repeat(15) {
            sim.step(0.03f, ControlInput(brakePressed = true, rightPressed = true)) {}
        }
        assertTrue("Expected braking to reduce speed", sim.speedMps < preBrakeSpeed)
    }
}
