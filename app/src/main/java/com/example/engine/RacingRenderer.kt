package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.BodyStyle
import com.example.model.CameraMode
import com.example.model.CarCustomization
import com.example.model.ControlInput
import com.example.model.GameCatalog
import com.example.model.HudTelemetry
import com.example.model.RacingTrack
import com.example.model.RimFinish
import com.example.model.Supercar
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class RacingRenderer(
    private val onTelemetry: (HudTelemetry) -> Unit,
    private val onSoundEvent: (GameSoundEvent) -> Unit,
    private val onAudioContinuous: (rpm: Float, speedKmh: Int, accel: Boolean, brake: Boolean, nitro: Boolean, turnHard: Boolean) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var isRacingMode: Boolean = false
    @Volatile var showroomCar: Supercar = GameCatalog.supercars.first()
    @Volatile var showroomCustomization: CarCustomization? = null
    @Volatile var showroomTimeOfDay: TimeOfDay = TimeOfDay.NIGHT
    @Volatile var showroomAutoRotate: Boolean = true
    @Volatile var showroomOrbitDeg: Float = 28f
    @Volatile var showroomElevationY: Float = 1.95f

    val sim = RacingWorldSimulation()
    val inputRef = AtomicReference(ControlInput())

    private lateinit var litShader: LitReflectShader
    private lateinit var roadShader: RoadShader
    private lateinit var skyShader: SkyShader
    private lateinit var effectShader: EffectShader

    // Cached meshes
    private val carBodies = HashMap<String, MeshGpu>()
    private lateinit var wheelMesh: MeshGpu
    private lateinit var cockpitMesh: MeshGpu
    private lateinit var steeringWheelMesh: MeshGpu
    private lateinit var turntableMesh: MeshGpu
    private lateinit var coinMesh: MeshGpu
    private lateinit var nitroMesh: MeshGpu
    private lateinit var barrierMesh: MeshGpu
    private val trafficMeshes = HashMap<String, MeshGpu>()

    // Scenery meshes
    private lateinit var skyscraperTall: MeshGpu
    private lateinit var skyscraperMid: MeshGpu
    private lateinit var streetLamp: MeshGpu
    private lateinit var pineTree: MeshGpu
    private lateinit var mountainPeak: MeshGpu
    private lateinit var palmTree: MeshGpu
    private lateinit var guardrail: MeshGpu

    // Dynamic buffers for sky, road strip, shadows, rain, nitro flames
    private lateinit var skyQuadBuf: FloatBuffer
    private lateinit var roadBuf: FloatBuffer
    private lateinit var shadowBuf: FloatBuffer
    private lateinit var rainBuf: FloatBuffer
    private lateinit var flameBuf: FloatBuffer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var aspectRatio = 16f / 9f
    private var lastFrameNs = System.nanoTime()
    private var elapsedSec = 0f
    private var camX = 0f
    private var camY = 2.6f
    private var camZ = 6.2f
    private var camFov = 62f
    private var telemetryAccum = 0f

    // Rain particle positions (x, y, z relative to camera)
    private val rainDrops = FloatArray(160 * 3)
    private val rainRng = Random(42)

    private val trafficColors = arrayOf(
        floatArrayOf(0.82f, 0.85f, 0.88f), // Silver
        floatArrayOf(0.16f, 0.24f, 0.42f), // Navy
        floatArrayOf(0.75f, 0.14f, 0.16f), // Red
        floatArrayOf(0.18f, 0.19f, 0.22f), // Charcoal
        floatArrayOf(0.88f, 0.72f, 0.20f), // Taxi Yellow
        floatArrayOf(0.14f, 0.48f, 0.36f)  // Forest Green
    )

    private var raceMeshesReady = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.03f, 0.04f, 0.07f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        carBodies.clear()
        trafficMeshes.clear()
        raceMeshesReady = false

        litShader = LitReflectShader()
        roadShader = RoadShader()
        skyShader = SkyShader()
        effectShader = EffectShader()

        // Build only essential showroom meshes immediately for ultra-fast first frame
        getCarBodyMesh(showroomCar)
        wheelMesh = MeshBuilder.buildWheel()
        turntableMesh = MeshBuilder.buildTurntable()

        initDynamicBuffers()
        lastFrameNs = System.nanoTime()
    }

    private fun getCarBodyMesh(car: Supercar): MeshGpu {
        return carBodies.getOrPut(car.id) {
            MeshBuilder.buildSupercarBody(
                car.bodyStyle, car.hasRearWing, car.hasRacingStripe, car.exhaustCount
            )
        }
    }

    private fun ensureRaceMeshes() {
        if (raceMeshesReady) return
        cockpitMesh = MeshBuilder.buildCockpitFrame()
        steeringWheelMesh = MeshBuilder.buildSteeringWheel()
        coinMesh = MeshBuilder.buildCoin()
        nitroMesh = MeshBuilder.buildNitroCanister()
        barrierMesh = MeshBuilder.buildBarrierObstacle()
        skyscraperTall = MeshBuilder.buildSkyscraper(38f, 9f, 9f)
        skyscraperMid = MeshBuilder.buildSkyscraper(24f, 8f, 8f)
        streetLamp = MeshBuilder.buildStreetLamp()
        pineTree = MeshBuilder.buildPineTree()
        mountainPeak = MeshBuilder.buildMountainPeak()
        palmTree = MeshBuilder.buildPalmTree()
        guardrail = MeshBuilder.buildGuardrailSegment(16f)
        raceMeshesReady = true
    }

    private fun getTrafficMesh(type: TrafficType, colorIndex: Int): MeshGpu {
        val ci = colorIndex.coerceIn(0, trafficColors.lastIndex)
        return trafficMeshes.getOrPut("${type.ordinal}_$ci") {
            val c = trafficColors[ci]
            MeshBuilder.buildTrafficVehicle(type.ordinal, c[0], c[1], c[2])
        }
    }

    private fun initDynamicBuffers() {
        val skyVerts = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuadBuf = makeFloatBuffer(skyVerts)

        // Road strip mesh (subdivided along Z so highway curves smoothly!)
        val segs = 36
        val roadList = ArrayList<Float>(segs * 2 * 5)
        val halfW = 18f
        val startZ = 24f
        val endZ = -260f
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val z = Math3D.lerp(startZ, endZ, t)
            // Left edge (u=0)
            roadList.add(-halfW); roadList.add(0f); roadList.add(z); roadList.add(0f); roadList.add(t)
            // Right edge (u=1)
            roadList.add(halfW); roadList.add(0f); roadList.add(z); roadList.add(1f); roadList.add(t)
        }
        roadBuf = makeFloatBuffer(roadList.toFloatArray())

        // Soft rectangular shadow quad
        val shadowVerts = floatArrayOf(
            -1.15f, 0.02f, -2.35f,
            1.15f, 0.02f, -2.35f,
            -1.15f, 0.02f, 2.35f,
            1.15f, 0.02f, 2.35f
        )
        shadowBuf = makeFloatBuffer(shadowVerts)

        // Nitro flame triangle cone
        val flameVerts = floatArrayOf(
            -0.12f, 0f, 0f,
            0.12f, 0f, 0f,
            0f, 0f, 1.35f,
            0f, -0.12f, 0f,
            0f, 0.12f, 0f,
            0f, 0f, 1.35f
        )
        flameBuf = makeFloatBuffer(flameVerts)

        for (i in 0 until 160) {
            rainDrops[i * 3] = (rainRng.nextFloat() - 0.5f) * 26f
            rainDrops[i * 3 + 1] = rainRng.nextFloat() * 12f
            rainDrops[i * 3 + 2] = -rainRng.nextFloat() * 32f
        }
        rainBuf = makeFloatBuffer(FloatArray(160 * 6))
    }

    private fun makeFloatBuffer(arr: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(arr); position(0) }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = (width.toFloat() / height.coerceAtLeast(1)).coerceIn(1.0f, 2.8f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        elapsedSec += dt

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (!isRacingMode) {
            renderShowroom(dt)
            onAudioContinuous(0f, 0, false, false, false, false)
        } else {
            val input = inputRef.get()
            sim.step(dt, input, onSoundEvent)
            renderRace(dt, input)

            telemetryAccum += dt
            if (telemetryAccum >= 0.04f) {
                telemetryAccum = 0f
                onTelemetry(sim.getTelemetry())
            }
            val tel = sim.getTelemetry()
            val turnHard = (input.leftPressed || input.rightPressed) && tel.speedKmh > 110
            onAudioContinuous(
                tel.rpmNormalized,
                tel.speedKmh,
                input.accelPressed && !sim.isPaused && !sim.isGameOver,
                input.brakePressed && !sim.isPaused && !sim.isGameOver,
                sim.isNitroActive && !sim.isPaused && !sim.isGameOver,
                turnHard && !sim.isPaused && !sim.isGameOver
            )
        }
    }

    private fun renderShowroom(dt: Float) {
        if (showroomAutoRotate) {
            showroomOrbitDeg = (showroomOrbitDeg + dt * 22f) % 360f
        }
        val rad = Math3D.degToRad(showroomOrbitDeg)
        val dist = 6.0f
        camX = sin(rad) * dist
        camZ = cos(rad) * dist
        camY = showroomElevationY.coerceIn(0.85f, 4.2f)

        Math3D.setPerspective(projMatrix, 46f, aspectRatio, 0.2f, 180f)
        Math3D.setLookAt(viewMatrix, camX, camY, camZ, 0f, 0.65f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val isNight = showroomTimeOfDay == TimeOfDay.NIGHT
        val nightF = if (isNight) 0.78f else 0.12f
        val skyTop = if (isNight) floatArrayOf(0.03f, 0.05f, 0.12f) else floatArrayOf(0.14f, 0.36f, 0.66f)
        val horizon = if (isNight) floatArrayOf(0.08f, 0.18f, 0.34f) else floatArrayOf(0.62f, 0.78f, 0.94f)
        val sunCol = if (isNight) floatArrayOf(0.65f, 0.80f, 1.0f) else floatArrayOf(1.0f, 0.96f, 0.88f)

        drawSky(skyTop, horizon, sunCol, 0.75f, 0.78f, nightF)

        // Floor / Turntable
        GLES20.glUseProgram(litShader.program)
        setLitEnvironmentUniforms(
            sunDir = floatArrayOf(0.55f, 0.8f, 0.45f),
            sunColor = sunCol,
            skyColor = skyTop,
            horizonColor = horizon,
            groundColor = floatArrayOf(0.06f, 0.08f, 0.13f),
            fogColor = horizon,
            fogDensity = 0.008f,
            nightFactor = nightF,
            curveStrength = 0f,
            curvePhase = 0f,
            playerZ = 0f
        )

        Matrix.setIdentityM(modelMatrix, 0)
        drawLitMesh(turntableMesh, useCustomPaint = false, paintRgb = floatArrayOf(1f, 1f, 1f), rimRgb = floatArrayOf(1f, 1f, 1f), brakeBoost = 0f)

        // Ground shadow under showroom car
        drawShadow(0f, 0f, 1.05f)

        val car = showroomCar
        val cust = showroomCustomization
        val paintHex = GameCatalog.getPaintById(cust?.paintId ?: car.defaultPaintId).hex
        val rimHex = (cust?.rimFinish ?: RimFinish.CHROME).colorHex
        val paintRgb = hexToRgb(paintHex)
        val rimRgb = hexToRgb(rimHex)

        GLES20.glUseProgram(litShader.program)
        Matrix.setIdentityM(modelMatrix, 0)
        drawLitMesh(
            getCarBodyMesh(car),
            useCustomPaint = true,
            paintRgb = paintRgb,
            rimRgb = rimRgb,
            brakeBoost = 0.25f
        )
        drawCarWheels(0f, 0f, 0f, 0f, 0f, paintRgb, rimRgb)
    }

    private fun renderRace(dt: Float, input: ControlInput) {
        ensureRaceMeshes()
        val isNight = sim.timeOfDay == TimeOfDay.NIGHT
        val nightF = if (isNight) 1.0f else 0.0f
        val wetness = if (sim.weather == WeatherType.RAIN) 1.0f else 0.0f

        val fogDensity = when (sim.weather) {
            WeatherType.CLEAR -> if (isNight) 0.0048f else 0.0032f
            WeatherType.RAIN -> 0.0078f
            WeatherType.FOG -> 0.0155f
        }

        val skyTop: FloatArray
        val horizon: FloatArray
        val fogColor: FloatArray
        val sunColor: FloatArray
        val groundColor: FloatArray
        val shoulderColor: FloatArray

        if (isNight) {
            skyTop = floatArrayOf(0.02f, 0.03f, 0.09f)
            horizon = when (sim.track) {
                RacingTrack.CITY_HIGHWAY -> floatArrayOf(0.08f, 0.14f, 0.28f)
                RacingTrack.COASTAL_SUNSET -> floatArrayOf(0.14f, 0.10f, 0.24f)
                else -> floatArrayOf(0.06f, 0.10f, 0.18f)
            }
            sunColor = floatArrayOf(0.65f, 0.78f, 1.0f)
            groundColor = floatArrayOf(0.04f, 0.05f, 0.08f)
        } else {
            when (sim.track) {
                RacingTrack.COASTAL_SUNSET -> {
                    skyTop = floatArrayOf(0.18f, 0.30f, 0.62f)
                    horizon = floatArrayOf(0.98f, 0.56f, 0.34f)
                    sunColor = floatArrayOf(1.0f, 0.85f, 0.64f)
                    groundColor = floatArrayOf(0.24f, 0.26f, 0.28f)
                }
                RacingTrack.MOUNTAIN_PASS -> {
                    skyTop = floatArrayOf(0.16f, 0.45f, 0.82f)
                    horizon = floatArrayOf(0.70f, 0.84f, 0.96f)
                    sunColor = floatArrayOf(1.0f, 0.97f, 0.90f)
                    groundColor = floatArrayOf(0.24f, 0.28f, 0.32f)
                }
                RacingTrack.FOREST_EXPRESSWAY -> {
                    skyTop = floatArrayOf(0.15f, 0.42f, 0.68f)
                    horizon = floatArrayOf(0.62f, 0.80f, 0.74f)
                    sunColor = floatArrayOf(1.0f, 0.95f, 0.84f)
                    groundColor = floatArrayOf(0.12f, 0.28f, 0.14f)
                }
                RacingTrack.CITY_HIGHWAY -> {
                    skyTop = floatArrayOf(0.18f, 0.48f, 0.85f)
                    horizon = floatArrayOf(0.68f, 0.84f, 0.96f)
                    sunColor = floatArrayOf(1.0f, 0.96f, 0.88f)
                    groundColor = floatArrayOf(0.20f, 0.22f, 0.25f)
                }
            }
        }

        shoulderColor = when (sim.track) {
            RacingTrack.CITY_HIGHWAY -> floatArrayOf(0.22f, 0.24f, 0.28f)
            RacingTrack.MOUNTAIN_PASS -> floatArrayOf(0.32f, 0.34f, 0.38f)
            RacingTrack.FOREST_EXPRESSWAY -> floatArrayOf(0.10f, 0.34f, 0.14f)
            RacingTrack.COASTAL_SUNSET -> floatArrayOf(0.72f, 0.62f, 0.42f)
        }

        fogColor = when (sim.weather) {
            WeatherType.FOG -> if (isNight) floatArrayOf(0.12f, 0.15f, 0.22f) else floatArrayOf(0.72f, 0.78f, 0.84f)
            WeatherType.RAIN -> if (isNight) floatArrayOf(0.06f, 0.09f, 0.16f) else floatArrayOf(0.45f, 0.54f, 0.64f)
            WeatherType.CLEAR -> horizon
        }

        val effectiveSkyTop = if (sim.weather == WeatherType.CLEAR) skyTop else fogColor
        val effectiveHorizon = if (sim.weather == WeatherType.CLEAR) horizon else fogColor

        // Camera smooth positioning
        val targetFov = if (sim.isNitroActive) 74f else 62f + (sim.speedMps / 110f) * 6f
        camFov = Math3D.lerp(camFov, targetFov, dt * 6f)
        Math3D.setPerspective(projMatrix, camFov, aspectRatio, 0.15f, 290f)

        val shakeX = if (sim.cameraShake > 0f) (sin(elapsedSec * 55f) * 0.18f * sim.cameraShake) else 0f
        val shakeY = if (sim.cameraShake > 0f) (cos(elapsedSec * 48f) * 0.14f * sim.cameraShake) else 0f

        if (sim.cameraMode == CameraMode.FIRST_PERSON) {
            camX = sim.playerX + shakeX * 0.4f
            camY = 0.96f + shakeY * 0.4f
            camZ = sim.playerZ - 0.12f
            val lookX = sim.playerX + sim.steerAngle * 1.4f
            Math3D.setLookAt(viewMatrix, camX, camY, camZ, lookX, 0.88f, sim.playerZ - 30f)
        } else {
            val targetCamX = sim.playerX * 0.88f + sim.steerAngle * 0.65f
            val pullBack = 5.4f + (sim.speedMps / 120f) * 1.3f + (if (sim.isNitroActive) 0.6f else 0f)
            camX = Math3D.lerp(camX, targetCamX, dt * 9f) + shakeX
            camY = Math3D.lerp(camY, 2.35f, dt * 8f) + shakeY
            camZ = sim.playerZ + pullBack
            Math3D.setLookAt(
                viewMatrix,
                camX, camY, camZ,
                sim.playerX, 0.85f, sim.playerZ - 14f
            )
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Draw Sky Dome
        drawSky(effectiveSkyTop, effectiveHorizon, sunColor, 0.72f, 0.76f, nightF)

        // 2. Draw Highway Road
        GLES20.glUseProgram(roadShader.program)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, sim.playerZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(roadShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(roadShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(roadShader.uRoadPlayerZ, sim.playerZ)
        GLES20.glUniform3f(roadShader.uCameraPos, camX, camY, camZ)
        GLES20.glUniform3f(roadShader.uPlayerPos, sim.playerX, 0f, sim.playerZ)
        GLES20.glUniform3fv(roadShader.uFogColor, 1, fogColor, 0)
        GLES20.glUniform1f(roadShader.uFogDensity, fogDensity)
        GLES20.glUniform1f(roadShader.uWetness, wetness)
        GLES20.glUniform1f(roadShader.uNightFactor, nightF)
        GLES20.glUniform3fv(roadShader.uHorizonColor, 1, effectiveHorizon, 0)
        GLES20.glUniform3fv(roadShader.uShoulderColor, 1, shoulderColor, 0)
        GLES20.glUniform1f(roadShader.uCurveStrength, sim.curveStrength)
        GLES20.glUniform1f(roadShader.uCurvePhase, sim.curvePhase)

        roadBuf.position(0)
        GLES20.glEnableVertexAttribArray(roadShader.aPosition)
        GLES20.glVertexAttribPointer(roadShader.aPosition, 3, GLES20.GL_FLOAT, false, 5 * 4, roadBuf)
        roadBuf.position(3)
        GLES20.glEnableVertexAttribArray(roadShader.aUv)
        GLES20.glVertexAttribPointer(roadShader.aUv, 2, GLES20.GL_FLOAT, false, 5 * 4, roadBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 37 * 2)

        // 3. Draw Scenery, Traffic, Pickups, and Player Car
        GLES20.glUseProgram(litShader.program)
        setLitEnvironmentUniforms(
            sunDir = floatArrayOf(0.4f, 0.85f, 0.35f),
            sunColor = sunColor,
            skyColor = effectiveSkyTop,
            horizonColor = effectiveHorizon,
            groundColor = groundColor,
            fogColor = fogColor,
            fogDensity = fogDensity,
            nightFactor = nightF,
            curveStrength = sim.curveStrength,
            curvePhase = sim.curvePhase,
            playerZ = sim.playerZ
        )

        drawRoadsideScenery()
        drawPickupsAndObstacles()
        drawTrafficVehicles()

        // Draw Player Car or Cockpit
        val car = sim.activeCar
        val cust = sim.activeCustomization
        val paintRgb = hexToRgb(GameCatalog.getPaintById(cust?.paintId ?: car.defaultPaintId).hex)
        val rimRgb = hexToRgb((cust?.rimFinish ?: RimFinish.CHROME).colorHex)

        val blinkHide = sim.invulnTimer > 0f && ((sim.invulnTimer * 14f).toInt() % 2 == 1)
        if (!blinkHide) {
            if (sim.cameraMode == CameraMode.FIRST_PERSON) {
                // Draw cockpit & rotating steering wheel attached to player car
                GLES20.glUseProgram(litShader.program)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sim.playerX, 0.94f, sim.playerZ)
                Matrix.rotateM(modelMatrix, 0, sim.bodyRollDeg * 0.45f, 0f, 0f, 1f)
                drawLitMesh(cockpitMesh, true, paintRgb, rimRgb, 0f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sim.playerX, 0.82f, sim.playerZ - 0.35f)
                Matrix.rotateM(modelMatrix, 0, -sim.steerAngle * 42f, 0f, 0f, 1f)
                drawLitMesh(steeringWheelMesh, false, paintRgb, rimRgb, 0f)
            } else {
                drawShadow(sim.playerX, sim.playerZ, 1.0f)

                GLES20.glUseProgram(litShader.program)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sim.playerX, 0f, sim.playerZ)
                Matrix.rotateM(modelMatrix, 0, -sim.steerAngle * 4.5f, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, sim.bodyRollDeg, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, sim.bodyPitchDeg, 1f, 0f, 0f)
                drawLitMesh(
                    getCarBodyMesh(car),
                    useCustomPaint = true,
                    paintRgb = paintRgb,
                    rimRgb = rimRgb,
                    brakeBoost = if (sim.isBraking) 1.0f else 0.0f
                )
                drawCarWheels(
                    sim.playerX, sim.playerZ,
                    sim.wheelSpinDeg, -sim.steerAngle * 18f,
                    sim.bodyRollDeg, paintRgb, rimRgb
                )

                if (sim.isNitroActive) {
                    drawNitroFlames(sim.playerX, sim.playerZ, sim.steerAngle)
                }
            }
        }

        // 4. Rain Weather Particles
        if (sim.weather == WeatherType.RAIN) {
            drawRainParticles(dt)
        }
    }

    private fun drawSky(
        top: FloatArray,
        horizon: FloatArray,
        sun: FloatArray,
        sunX: Float,
        sunY: Float,
        nightF: Float
    ) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyShader.program)
        GLES20.glUniform3fv(skyShader.uTopColor, 1, top, 0)
        GLES20.glUniform3fv(skyShader.uHorizonColor, 1, horizon, 0)
        GLES20.glUniform3fv(skyShader.uSunColor, 1, sun, 0)
        GLES20.glUniform2f(skyShader.uSunScreenPos, sunX, sunY)
        GLES20.glUniform1f(skyShader.uNightFactor, nightF)
        GLES20.glUniform1f(skyShader.uTime, elapsedSec)

        skyQuadBuf.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawRoadsideScenery() {
        val spacing = 16f
        val baseIndex = kotlin.math.floor(sim.playerZ / spacing).toInt()
        for (i in 1 downTo -14) {
            val idx = baseIndex + i
            val z = idx * spacing

            // Guardrails both sides
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -7.8f, 0f, z)
            drawLitMesh(guardrail, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 7.8f, 0f, z)
            drawLitMesh(guardrail, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)

            // Streetlamps every 2 segments
            if (idx % 2 == 0) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, -8.3f, 0f, z)
                drawLitMesh(streetLamp, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 8.3f, 0f, z)
                Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
                drawLitMesh(streetLamp, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
            }

            // Track-specific rich 3D environment props
            when (sim.track) {
                RacingTrack.CITY_HIGHWAY -> {
                    val meshL = if ((idx and 1) == 0) skyscraperTall else skyscraperMid
                    val meshR = if ((idx and 1) == 0) skyscraperMid else skyscraperTall
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, -16.5f - (idx % 3) * 1.2f, 0f, z)
                    drawLitMesh(meshL, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, 16.5f + ((idx + 1) % 3) * 1.2f, 0f, z)
                    drawLitMesh(meshR, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                }
                RacingTrack.MOUNTAIN_PASS -> {
                    if (idx % 2 == 0) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, -24f, 0f, z)
                        Matrix.rotateM(modelMatrix, 0, (idx * 37) % 360f, 0f, 1f, 0f)
                        drawLitMesh(mountainPeak, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)

                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, 24f, 0f, z)
                        Matrix.rotateM(modelMatrix, 0, (idx * 53) % 360f, 0f, 1f, 0f)
                        drawLitMesh(mountainPeak, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                    }
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, -11.5f, 0f, z)
                    drawLitMesh(pineTree, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, 11.5f, 0f, z)
                    drawLitMesh(pineTree, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                }
                RacingTrack.FOREST_EXPRESSWAY -> {
                    for (offset in listOf(-11.2f, -15.8f, 11.2f, 15.8f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        val jitter = if (offset < 0) -((idx * 3) % 3) else ((idx * 5) % 3)
                        Matrix.translateM(modelMatrix, 0, offset + jitter, 0f, z + (idx % 2) * 4f)
                        val s = 0.9f + ((idx + offset.toInt()) and 1) * 0.25f
                        Matrix.scaleM(modelMatrix, 0, s, s, s)
                        drawLitMesh(pineTree, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                    }
                }
                RacingTrack.COASTAL_SUNSET -> {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, -11.5f, 0f, z)
                    drawLitMesh(palmTree, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, 11.5f, 0f, z)
                    drawLitMesh(palmTree, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
                }
            }
        }
    }

    private fun drawTrafficVehicles() {
        for (t in sim.trafficList) {
            if (t.z < sim.playerZ - 240f || t.z > sim.playerZ + 18f) continue
            drawShadow(t.x, t.z, 0.95f)
            GLES20.glUseProgram(litShader.program)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, t.x, 0f, t.z)
            if (t.isOncoming) {
                Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
            }
            val mesh = getTrafficMesh(t.type, t.colorIndex)
            drawLitMesh(mesh, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0.15f)
        }
    }

    private fun drawPickupsAndObstacles() {
        val spin = (elapsedSec * 165f) % 360f
        for (p in sim.pickupList) {
            if (p.collected || p.z < sim.playerZ - 240f || p.z > sim.playerZ + 18f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            val bob = if (p.type != com.example.engine.PickupType.BARRIER) sin(elapsedSec * 4.5f + p.id) * 0.15f else 0f
            Matrix.translateM(modelMatrix, 0, p.x, p.y + bob, p.z)
            if (p.type != com.example.engine.PickupType.BARRIER) {
                Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
            }
            val mesh = when (p.type) {
                com.example.engine.PickupType.COIN -> coinMesh
                com.example.engine.PickupType.NITRO -> nitroMesh
                com.example.engine.PickupType.BARRIER -> barrierMesh
            }
            drawLitMesh(mesh, false, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 0f)
        }
    }

    private fun drawCarWheels(
        cx: Float,
        cz: Float,
        spinDeg: Float,
        frontSteerDeg: Float,
        rollDeg: Float,
        paintRgb: FloatArray,
        rimRgb: FloatArray
    ) {
        val wheelOffsets = arrayOf(
            floatArrayOf(-0.92f, 0.34f, -1.32f, 1f),
            floatArrayOf(0.92f, 0.34f, -1.32f, 1f),
            floatArrayOf(-0.95f, 0.34f, 1.32f, 0f),
            floatArrayOf(0.95f, 0.34f, 1.32f, 0f)
        )
        for (wo in wheelOffsets) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx + wo[0], wo[1], cz + wo[2])
            Matrix.rotateM(modelMatrix, 0, rollDeg * 0.4f, 0f, 0f, 1f)
            if (wo[3] > 0.5f) {
                Matrix.rotateM(modelMatrix, 0, frontSteerDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(modelMatrix, 0, -spinDeg, 1f, 0f, 0f)
            drawLitMesh(wheelMesh, true, paintRgb, rimRgb, 0f)
        }
    }

    private fun drawShadow(x: Float, z: Float, scale: Float) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        GLES20.glUseProgram(effectShader.program)
        Matrix.setIdentityM(modelMatrix, 0)
        val dz = maxOf(0f, sim.playerZ - z)
        val curveX = if (isRacingMode) sin(dz * 0.012f + sim.curvePhase) * (dz * dz * sim.curveStrength) else 0f
        Matrix.translateM(modelMatrix, 0, x + curveX, 0.01f, z)
        Matrix.scaleM(modelMatrix, 0, scale, 1f, scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(effectShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(effectShader.uColor, 0.01f, 0.01f, 0.02f, 0.55f)
        shadowBuf.position(0)
        GLES20.glEnableVertexAttribArray(effectShader.aPosition)
        GLES20.glVertexAttribPointer(effectShader.aPosition, 3, GLES20.GL_FLOAT, false, 0, shadowBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawNitroFlames(x: Float, z: Float, steerAngle: Float) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        GLES20.glUseProgram(effectShader.program)
        val pulse = 0.85f + 0.35f * sin(elapsedSec * 45f)
        for (ex in listOf(-0.28f, 0.28f)) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x + ex, 0.30f, z + 2.26f)
            Matrix.rotateM(modelMatrix, 0, -steerAngle * 4.5f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.1f, 1.1f, pulse)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(effectShader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(effectShader.uColor, 0.05f, 0.82f, 1.0f, 0.85f)

            flameBuf.position(0)
            GLES20.glEnableVertexAttribArray(effectShader.aPosition)
            GLES20.glVertexAttribPointer(effectShader.aPosition, 3, GLES20.GL_FLOAT, false, 0, flameBuf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawRainParticles(dt: Float) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(effectShader.program)

        rainBuf.clear()
        val fallSpeed = 24f
        for (i in 0 until 160) {
            var rx = rainDrops[i * 3]
            var ry = rainDrops[i * 3 + 1] - fallSpeed * dt
            var rz = rainDrops[i * 3 + 2] + sim.speedMps * 0.55f * dt
            if (ry < 0f || rz > 4f) {
                rx = (rainRng.nextFloat() - 0.5f) * 24f
                ry = 8f + rainRng.nextFloat() * 5f
                rz = -rainRng.nextFloat() * 28f
            }
            rainDrops[i * 3] = rx
            rainDrops[i * 3 + 1] = ry
            rainDrops[i * 3 + 2] = rz

            val wx = camX + rx
            val wy = ry
            val wz = camZ + rz
            rainBuf.put(wx); rainBuf.put(wy); rainBuf.put(wz)
            rainBuf.put(wx - 0.08f); rainBuf.put(wy + 0.72f); rainBuf.put(wz + 0.35f)
        }
        rainBuf.position(0)

        GLES20.glUniformMatrix4fv(effectShader.uMVPMatrix, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(effectShader.uColor, 0.72f, 0.85f, 0.98f, 0.48f)
        GLES20.glEnableVertexAttribArray(effectShader.aPosition)
        GLES20.glVertexAttribPointer(effectShader.aPosition, 3, GLES20.GL_FLOAT, false, 0, rainBuf)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 320)

        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun setLitEnvironmentUniforms(
        sunDir: FloatArray,
        sunColor: FloatArray,
        skyColor: FloatArray,
        horizonColor: FloatArray,
        groundColor: FloatArray,
        fogColor: FloatArray,
        fogDensity: Float,
        nightFactor: Float,
        curveStrength: Float,
        curvePhase: Float,
        playerZ: Float
    ) {
        GLES20.glUniform3f(litShader.uCameraPos, camX, camY, camZ)
        GLES20.glUniform3fv(litShader.uSunDir, 1, sunDir, 0)
        GLES20.glUniform3fv(litShader.uSunColor, 1, sunColor, 0)
        GLES20.glUniform3fv(litShader.uSkyColor, 1, skyColor, 0)
        GLES20.glUniform3fv(litShader.uHorizonColor, 1, horizonColor, 0)
        GLES20.glUniform3fv(litShader.uGroundColor, 1, groundColor, 0)
        GLES20.glUniform3fv(litShader.uFogColor, 1, fogColor, 0)
        GLES20.glUniform1f(litShader.uFogDensity, fogDensity)
        GLES20.glUniform1f(litShader.uNightFactor, nightFactor)
        GLES20.glUniform1f(litShader.uCurveStrength, curveStrength)
        GLES20.glUniform1f(litShader.uCurvePhase, curvePhase)
        GLES20.glUniform1f(litShader.uPlayerZ, playerZ)
    }

    private fun drawLitMesh(
        mesh: MeshGpu,
        useCustomPaint: Boolean,
        paintRgb: FloatArray,
        rimRgb: FloatArray,
        brakeBoost: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(litShader.uUseCustomPaint, if (useCustomPaint) 1f else 0f)
        GLES20.glUniform3fv(litShader.uPaintColor, 1, paintRgb, 0)
        GLES20.glUniform3fv(litShader.uRimColor, 1, rimRgb, 0)
        GLES20.glUniform1f(litShader.uBrakeBoost, brakeBoost)
        mesh.drawLit(litShader)
    }

    private fun hexToRgb(hex: Long): FloatArray {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        return floatArrayOf(r, g, b)
    }
}
