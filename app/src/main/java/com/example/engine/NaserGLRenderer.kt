package com.example.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CameraMode
import com.example.data.CargoType
import com.example.data.DrivePhase
import com.example.data.GameCatalog
import com.example.data.GameScreen
import com.example.data.GraphicsQuality
import com.example.data.PlayerProgress
import com.example.data.RouteBiome
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class NaserGLRenderer(
    context: Context,
    val physics: TruckPhysicsEngine,
    private val onTick: () -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var currentScreen: GameScreen = GameScreen.MAIN_MENU
    @Volatile var currentBiome: RouteBiome = RouteBiome.ZAGROS_PASS
    @Volatile var currentCargoType: CargoType = CargoType.SAND
    @Volatile var currentLiveryId: String = "saffron_classic"
    @Volatile var playerProgress: PlayerProgress = PlayerProgress()
    @Volatile var routeLengthMeters: Float = 1450f
    @Volatile var garageOrbitOffsetDeg: Float = 0f
    @Volatile var measuredFps: Int = 60

    private val signTextureCache = SignTextureCache(context.applicationContext)

    private var worldProgram = 0
    private var skyProgram = 0
    private var particleProgram = 0
    private var texturedProgram = 0

    private var truckAssets: TruckAssets? = null
    private var worldAssets: WorldAssets? = null
    private var loadedBiome: RouteBiome? = null
    private var loadedRouteLen: Float = -1f

    // Reusable matrices (zero GC pressure per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val vpNoTransMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpMatrix = FloatArray(16)

    // Smooth camera state
    private var camX = 0f
    private var camY = 6f
    private var camZ = -15f
    private var lookX = 0f
    private var lookY = 2f
    private var lookZ = 10f
    private var lastFrameNs = System.nanoTime()
    private var hudAccum = 0f
    private var surfaceWidth = 1
    private var surfaceHeight = 1
    private var lastAppliedFov = -1f
    private var fpsAccumTime = 0f
    private var fpsFrameCount = 0

    // Particle dynamic buffer
    private val particleFloats = FloatArray(64 * 8) // x,y,z,size,r,g,b,a
    private val particleBuffer: FloatBuffer = ByteBuffer.allocateDirect(particleFloats.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    // Unit quad facing -Z (toward approaching player) with unmirrored RTL UVs (+X is left on screen)
    private val signQuadFloats = floatArrayOf(
        +0.5f, +0.5f, 0f, 0f, 0f,
        +0.5f, -0.5f, 0f, 0f, 1f,
        -0.5f, -0.5f, 0f, 1f, 1f,
        +0.5f, +0.5f, 0f, 0f, 0f,
        -0.5f, -0.5f, 0f, 1f, 1f,
        -0.5f, +0.5f, 0f, 1f, 0f
    )
    private val signQuadBuffer: FloatBuffer = ByteBuffer.allocateDirect(signQuadFloats.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(signQuadFloats)
            position(0)
        }

    // Cached shader locations
    private var uMVP = 0; private var uModel = 0; private var uNormalMat = 0
    private var uCamPos = 0; private var uSunDir = 0; private var uSunColor = 0
    private var uSkyColor = 0; private var uAmbientColor = 0; private var uFogColor = 0
    private var uFogDensity = 0; private var uTime = 0
    private var uHeadlightPos = 0; private var uHeadlightDir = 0; private var uHeadlightOn = 0
    private var uOncomingLightPos = 0; private var uOncomingLightDir = 0; private var uOncomingFlash = 0
    private var uTintColor = 0; private var uTintMix = 0
    private var uTruckShadowPos = 0; private var uTruckShadowSC = 0
    private var uTrailerShadowPos = 0; private var uTrailerShadowSC = 0
    private var uQualityLevel = 0; private var uReflectionsOn = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aMat = 0

    private var skyVPNoTrans = 0; private var skyTop = 0; private var skyMid = 0
    private var skyHorizon = 0; private var skySunDir = 0; private var skySunCol = 0
    private var skyTime = 0; private var skyQualityLevel = 0
    private var skyPos = 0

    private var pVP = 0; private var pPos = 0; private var pSize = 0; private var pCol = 0

    private var tMVP = 0; private var tModel = 0; private var tTex = 0
    private var tCamPos = 0; private var tFogCol = 0; private var tFogDensity = 0
    private var tPos = 0; private var tUv = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glClearColor(0.10f, 0.08f, 0.14f, 1f)

        worldProgram = GameShaders.compileWorldProgram()
        skyProgram = GameShaders.compileSkyProgram()
        particleProgram = GameShaders.compileParticleProgram()
        texturedProgram = GameShaders.compileTexturedProgram()

        cacheLocations()

        signTextureCache.initTextures()
        truckAssets = TruckMeshFactory.buildAll()
        rebuildWorldIfNeeded()
        lastFrameNs = System.nanoTime()
    }

    private fun cacheLocations() {
        uMVP = GLES20.glGetUniformLocation(worldProgram, "uMVP")
        uModel = GLES20.glGetUniformLocation(worldProgram, "uModel")
        uNormalMat = GLES20.glGetUniformLocation(worldProgram, "uNormalMat")
        uCamPos = GLES20.glGetUniformLocation(worldProgram, "uCamPos")
        uSunDir = GLES20.glGetUniformLocation(worldProgram, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(worldProgram, "uSunColor")
        uSkyColor = GLES20.glGetUniformLocation(worldProgram, "uSkyColor")
        uAmbientColor = GLES20.glGetUniformLocation(worldProgram, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        uTime = GLES20.glGetUniformLocation(worldProgram, "uTime")
        uHeadlightPos = GLES20.glGetUniformLocation(worldProgram, "uHeadlightPos")
        uHeadlightDir = GLES20.glGetUniformLocation(worldProgram, "uHeadlightDir")
        uHeadlightOn = GLES20.glGetUniformLocation(worldProgram, "uHeadlightOn")
        uOncomingLightPos = GLES20.glGetUniformLocation(worldProgram, "uOncomingLightPos")
        uOncomingLightDir = GLES20.glGetUniformLocation(worldProgram, "uOncomingLightDir")
        uOncomingFlash = GLES20.glGetUniformLocation(worldProgram, "uOncomingFlash")
        uTintColor = GLES20.glGetUniformLocation(worldProgram, "uTintColor")
        uTintMix = GLES20.glGetUniformLocation(worldProgram, "uTintMix")
        uTruckShadowPos = GLES20.glGetUniformLocation(worldProgram, "uTruckShadowPos")
        uTruckShadowSC = GLES20.glGetUniformLocation(worldProgram, "uTruckShadowSC")
        uTrailerShadowPos = GLES20.glGetUniformLocation(worldProgram, "uTrailerShadowPos")
        uTrailerShadowSC = GLES20.glGetUniformLocation(worldProgram, "uTrailerShadowSC")
        uQualityLevel = GLES20.glGetUniformLocation(worldProgram, "uQualityLevel")
        uReflectionsOn = GLES20.glGetUniformLocation(worldProgram, "uReflectionsOn")
        aPos = GLES20.glGetAttribLocation(worldProgram, "aPos")
        aNormal = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        aColor = GLES20.glGetAttribLocation(worldProgram, "aColor")
        aMat = GLES20.glGetAttribLocation(worldProgram, "aMat")

        skyVPNoTrans = GLES20.glGetUniformLocation(skyProgram, "uVPNoTrans")
        skyTop = GLES20.glGetUniformLocation(skyProgram, "uSkyTop")
        skyMid = GLES20.glGetUniformLocation(skyProgram, "uSkyMid")
        skyHorizon = GLES20.glGetUniformLocation(skyProgram, "uSkyHorizon")
        skySunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skySunCol = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyQualityLevel = GLES20.glGetUniformLocation(skyProgram, "uQualityLevel")
        skyPos = GLES20.glGetAttribLocation(skyProgram, "aPos")

        pVP = GLES20.glGetUniformLocation(particleProgram, "uVP")
        pPos = GLES20.glGetAttribLocation(particleProgram, "aPos")
        pSize = GLES20.glGetAttribLocation(particleProgram, "aSize")
        pCol = GLES20.glGetAttribLocation(particleProgram, "aColor")

        tMVP = GLES20.glGetUniformLocation(texturedProgram, "uMVP")
        tModel = GLES20.glGetUniformLocation(texturedProgram, "uModel")
        tTex = GLES20.glGetUniformLocation(texturedProgram, "uTex")
        tCamPos = GLES20.glGetUniformLocation(texturedProgram, "uCamPos")
        tFogCol = GLES20.glGetUniformLocation(texturedProgram, "uFogColor")
        tFogDensity = GLES20.glGetUniformLocation(texturedProgram, "uFogDensity")
        tPos = GLES20.glGetAttribLocation(texturedProgram, "aPos")
        tUv = GLES20.glGetAttribLocation(texturedProgram, "aUv")
    }

    private fun rebuildWorldIfNeeded() {
        if (loadedBiome != currentBiome || loadedRouteLen != routeLengthMeters) {
            worldAssets?.release()
            worldAssets = WorldBuilder.buildForBiome(currentBiome, routeLengthMeters)
            loadedBiome = currentBiome
            loadedRouteLen = routeLengthMeters
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        lastAppliedFov = -1f
        updateProjectionIfNeeded()
    }

    private fun updateProjectionIfNeeded() {
        val baseFov = playerProgress.cameraFovDeg.toFloat().coerceIn(45f, 74f)
        if (baseFov != lastAppliedFov) {
            lastAppliedFov = baseFov
            val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
            val effFov = if (aspect < 0.8f) (baseFov + 4f).coerceAtMost(78f) else baseFov
            Matrix.perspectiveM(projMatrix, 0, effFov, aspect, 0.25f, 520f)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val frameStartNs = System.nanoTime()
        val rawDt = (frameStartNs - lastFrameNs) / 1_000_000_000f
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        lastFrameNs = frameStartNs

        fpsAccumTime += rawDt.coerceIn(0.001f, 0.25f)
        fpsFrameCount++
        if (fpsAccumTime >= 0.45f) {
            measuredFps = (fpsFrameCount / fpsAccumTime).toInt().coerceIn(1, 120)
            fpsAccumTime = 0f
            fpsFrameCount = 0
        }

        updateProjectionIfNeeded()
        rebuildWorldIfNeeded()

        val inGameplay = currentScreen == GameScreen.GAMEPLAY
        physics.step(dt, playerProgress, inGameplay)

        hudAccum += dt
        if (hudAccum >= 0.08f) {
            hudAccum = 0f
            onTick()
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val truck = truckAssets ?: return
        val world = worldAssets ?: return
        val biome = currentBiome

        updateCamera(dt)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Draw atmospheric sky dome
        drawSkyDome(world.skyDomeMesh, biome)

        // 2. Bind PBR-inspired world/truck shader
        GLES20.glUseProgram(worldProgram)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glEnableVertexAttribArray(aMat)

        val skyTopRgb = Math3D.colorToRgb(biome.skyTop)
        val sunRgb = Math3D.colorToRgb(biome.sunColor)
        val ambRgb = Math3D.colorToRgb(biome.ambientColor)
        val fogRgb = Math3D.colorToRgb(biome.fogColor)
        val fogDensity = if (currentScreen == GameScreen.GARAGE) 0.0028f else 0.0042f

        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        GLES20.glUniform3f(uSunDir, biome.sunDirX, biome.sunDirY, biome.sunDirZ)
        GLES20.glUniform3f(uSunColor, sunRgb.first, sunRgb.second, sunRgb.third)
        GLES20.glUniform3f(uSkyColor, skyTopRgb.first, skyTopRgb.second, skyTopRgb.third)
        GLES20.glUniform3f(uAmbientColor, ambRgb.first, ambRgb.second, ambRgb.third)
        GLES20.glUniform3f(uFogColor, fogRgb.first, fogRgb.second, fogRgb.third)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uTime, physics.simTime)

        val tYawRad = Math.toRadians(physics.truckYawDeg.toDouble()).toFloat()
        val hlX = physics.truckX + sin(tYawRad) * 3.4f
        val hlY = physics.truckY + 1.25f
        val hlZ = physics.truckZ + cos(tYawRad) * 3.4f
        GLES20.glUniform3f(uHeadlightPos, hlX, hlY, hlZ)
        GLES20.glUniform3f(uHeadlightDir, sin(tYawRad), -0.14f, cos(tYawRad))
        GLES20.glUniform1f(uHeadlightOn, if (physics.headlightsOn) 1f else 0f)

        val livery = GameCatalog.liveryById(currentLiveryId)
        val paintRgb = Math3D.colorToRgb(livery.primaryColorHex)
        GLES20.glUniform3f(uTintColor, paintRgb.first, paintRgb.second, paintRgb.third)
        GLES20.glUniform1f(uTintMix, 1f)
        GLES20.glUniform1f(uQualityLevel, playerProgress.graphicsQuality.tier.toFloat())
        GLES20.glUniform1f(uReflectionsOn, if (playerProgress.reflectionsEnabled) 1f else 0f)

        if (currentScreen == GameScreen.GARAGE) {
            GLES20.glUniform1f(uOncomingFlash, 0f)
            GLES20.glUniform3f(uTruckShadowPos, 0f, 0f, 0f)
            GLES20.glUniform2f(uTruckShadowSC, 0f, 1f)
            GLES20.glUniform3f(uTrailerShadowPos, 0f, 0f, -6.05f)
            GLES20.glUniform2f(uTrailerShadowSC, 0f, 1f)
            drawMesh(world.garageFloorMesh) { Math3D.setIdentity(it) }
            drawArticulatedTruck(truck, originX = 0f, originY = 0f, originZ = 0f, yawDeg = 0f, trYawDeg = 0f, showCargo = true)
            drawNaser(truck, 2.55f, 0f, 1.55f, -35f, waving = true)
            drawAkbar(truck, -2.55f, 0f, 2.15f, 42f)
        } else {
            // Find closest approaching oncoming car to cast flashing high-beam headlights onto the road
            var bestOncomingDist = Float.MAX_VALUE
            var bestOncomingX = 0f
            var bestOncomingY = 0f
            var bestOncomingZ = 0f
            var bestOncomingYawRad = 0f
            var bestOncomingFlash = 0f
            for ((idx, npc) in physics.npcVehicles.withIndex()) {
                if (npc.baseSpeed < 0f && npc.crashTimer <= 0.1f) {
                    val dz = npc.z - physics.truckZ
                    if (dz in 2f..120f && dz < bestOncomingDist) {
                        val flash = oncomingFlashStrength(physics.simTime, idx, dz)
                        bestOncomingDist = dz
                        bestOncomingX = RoadSpline.centerX(npc.z, physics.biomeSeed) + npc.laneOffset
                        bestOncomingY = RoadSpline.elevationY(npc.z, physics.biomeSeed)
                        bestOncomingZ = npc.z
                        bestOncomingYawRad = Math.toRadians(npc.headingDeg.toDouble()).toFloat()
                        bestOncomingFlash = flash
                    }
                }
            }
            if (bestOncomingDist < 120f) {
                val fx = sin(bestOncomingYawRad)
                val fz = cos(bestOncomingYawRad)
                GLES20.glUniform3f(uOncomingLightPos, bestOncomingX + fx * 2.1f, bestOncomingY + 0.72f, bestOncomingZ + fz * 2.1f)
                GLES20.glUniform3f(uOncomingLightDir, fx, -0.06f, fz)
                GLES20.glUniform1f(uOncomingFlash, bestOncomingFlash)
            } else {
                GLES20.glUniform1f(uOncomingFlash, 0f)
            }

            val trYawRad = Math.toRadians(physics.trailerYawDeg.toDouble()).toFloat()
            val hitchX = physics.truckX - sin(tYawRad) * 1.65f
            val hitchZ = physics.truckZ - cos(tYawRad) * 1.65f
            val trCenterX = hitchX - sin(trYawRad) * 4.4f
            val trCenterZ = hitchZ - cos(trYawRad) * 4.4f
            GLES20.glUniform3f(uTruckShadowPos, physics.truckX, physics.truckY, physics.truckZ)
            GLES20.glUniform2f(uTruckShadowSC, sin(tYawRad), cos(tYawRad))
            GLES20.glUniform3f(uTrailerShadowPos, trCenterX, physics.truckY, trCenterZ)
            GLES20.glUniform2f(uTrailerShadowSC, sin(trYawRad), cos(trYawRad))

            drawMesh(world.staticWorldMesh) { Math3D.setIdentity(it) }

            // Floating 3D fluffy clouds drifting across the sky!
            drawSkyCloudsAndBirds(world)

            // Draw glowing Pickup & Delivery zone beacon rings
            if (inGameplay) {
                if (physics.phase == DrivePhase.APPROACHING_PICKUP) {
                    val pz = 20f
                    val px = RoadSpline.centerX(pz, physics.biomeSeed)
                    val py = RoadSpline.elevationY(pz, physics.biomeSeed) + sin(physics.simTime * 3.5f) * 0.25f
                    drawMesh(world.beaconRingMesh) {
                        Math3D.setIdentity(it)
                        Math3D.translate(it, px, py, pz)
                        Math3D.rotateY(it, physics.simTime * 55f)
                    }
                } else if (physics.phase == DrivePhase.HAULING) {
                    val dz = routeLengthMeters
                    val dx = RoadSpline.centerX(dz, physics.biomeSeed)
                    val dy = RoadSpline.elevationY(dz, physics.biomeSeed) + sin(physics.simTime * 3.5f) * 0.25f
                    drawMesh(world.beaconRingMesh) {
                        Math3D.setIdentity(it)
                        Math3D.translate(it, dx, dy, dz)
                        Math3D.rotateY(it, physics.simTime * 55f)
                    }
                }
            }

            // Draw distinct Iranian NPC cars (Pride, Paykan, Peugeot, Blue Nissan, Police Patrol)
            for (npc in physics.npcVehicles) {
                val nx = RoadSpline.centerX(npc.z, physics.biomeSeed) + npc.laneOffset
                val ny = RoadSpline.elevationY(npc.z, physics.biomeSeed)
                val mesh = world.meshFor(npc.vehicleType)
                drawMesh(mesh) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, nx, ny, npc.z)
                    Math3D.rotateY(it, npc.headingDeg)
                    if (abs(npc.crashRollDeg) > 0.1f) {
                        Math3D.rotateZ(it, npc.crashRollDeg)
                    }
                }
            }

            // Additive volumetric headlight beams + flashing oncoming xenon flares!
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE)
            GLES20.glDepthMask(false)
            for ((idx, npc) in physics.npcVehicles.withIndex()) {
                if (npc.baseSpeed < 0f && npc.crashTimer <= 0.1f) {
                    val dz = npc.z - physics.truckZ
                    if (dz in 2f..125f) {
                        val flash = oncomingFlashStrength(physics.simTime, idx, dz)
                        val nx = RoadSpline.centerX(npc.z, physics.biomeSeed) + npc.laneOffset
                        val ny = RoadSpline.elevationY(npc.z, physics.biomeSeed)
                        val frontZ = if (npc.vehicleType == NpcVehicleType.NISSAN_BLUE) 2.02f else 2.14f
                        val flareScale = if (flash > 0.9f) 1.45f else 0.70f
                        drawMesh(world.headlightGlowMesh) {
                            Math3D.setIdentity(it)
                            Math3D.translate(it, nx, ny, npc.z)
                            Math3D.rotateY(it, npc.headingDeg)
                            Math3D.translate(it, 0f, 0.68f, frontZ)
                            Math3D.scale(it, 1.0f, flareScale, flareScale)
                        }
                    }
                }
            }
            if (physics.headlightsOn && !(inGameplay && physics.cameraMode == CameraMode.CABIN)) {
                drawMesh(world.headlightGlowMesh) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, physics.truckX, physics.truckY + physics.suspBounceY, physics.truckZ)
                    Math3D.rotateY(it, physics.truckYawDeg)
                    Math3D.translate(it, 0f, 1.02f, 3.36f)
                    Math3D.scale(it, 1.38f, 1.05f, 1.35f)
                }
            }
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)

            val inCabinView = inGameplay && physics.cameraMode == CameraMode.CABIN
            val truckStopped = abs(physics.speedMps) < 0.35f
            val naserStandingOutside = currentScreen == GameScreen.MAIN_MENU ||
                (inGameplay && truckStopped && (physics.naserOutOfCab || physics.cameraMode == CameraMode.INSPECTION))

            drawArticulatedTruck(
                truck,
                originX = physics.truckX,
                originY = physics.truckY,
                originZ = physics.truckZ,
                yawDeg = physics.truckYawDeg,
                trYawDeg = physics.trailerYawDeg,
                showCargo = physics.hasCargo || currentScreen == GameScreen.MAIN_MENU ||
                    currentScreen == GameScreen.STORY ||
                    physics.phase == DrivePhase.LOADING,
                skipCabGlass = inCabinView,
                showDriverInCab = !inCabinView && !naserStandingOutside
            )

            if (inCabinView) {
                drawMesh(truck.steeringWheel) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, physics.truckX, physics.truckY + physics.suspBounceY, physics.truckZ)
                    Math3D.rotateY(it, physics.truckYawDeg)
                    Math3D.translate(it, 0.55f, 2.24f, 2.48f)
                    Math3D.rotateX(it, -26f)
                    Math3D.rotateZ(it, -physics.steerVisualDeg * 2.6f)
                }
            }

            if (inGameplay) {
                val originX = RoadSpline.centerX(22f, physics.biomeSeed) - 5.2f
                val originY = RoadSpline.elevationY(22f, physics.biomeSeed)
                drawRahman(truck, originX, originY, 22f, 165f)

                val destX = RoadSpline.centerX(routeLengthMeters, physics.biomeSeed) - 5.2f
                val destY = RoadSpline.elevationY(routeLengthMeters, physics.biomeSeed)
                drawRahman(truck, destX, destY, routeLengthMeters, 165f)

                // Draw animated roadside Police Officers & Tea-House Shopkeepers within camera view
                for (b in world.bystanders) {
                    if (abs(b.z - camZ) > 195f) continue
                    if (b.isPolice) {
                        drawPoliceOfficer(truck, b.x, b.y, b.z, b.yawDeg)
                    } else {
                        drawShopkeeper(truck, b.x, b.y, b.z, b.yawDeg)
                    }
                }
            }

            if (naserStandingOutside) {
                val sideOffset = -2.85f
                val along = if (physics.phase == DrivePhase.LOADING || physics.cameraMode == CameraMode.INSPECTION) -2.8f else 2.2f
                val nx = physics.truckX + sideOffset * cos(tYawRad) + along * sin(tYawRad)
                val nz = physics.truckZ - sideOffset * sin(tYawRad) + along * cos(tYawRad)
                drawNaser(
                    truck,
                    nx, physics.truckY, nz,
                    physics.truckYawDeg + (if (currentScreen == GameScreen.MAIN_MENU) -15f else 85f),
                    waving = physics.naserWaving || currentScreen == GameScreen.MAIN_MENU
                )
            }
        }

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aColor)
        GLES20.glDisableVertexAttribArray(aMat)

        // 3. Draw crisp Persian RTL textured highway & warning signs
        if (currentScreen != GameScreen.GARAGE) {
            drawTexturedSigns(world, fogRgb, fogDensity)
            drawParticles()
        }

        if (playerProgress.targetFps == 30) {
            val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
            val sleepMs = 33L - elapsedMs
            if (sleepMs > 1L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun drawSkyCloudsAndBirds(world: WorldAssets) {
        val baseZ = physics.truckZ
        // Drifting 3D clouds in the sky ahead of & around the truck
        var cz = 40f
        var idx = 0
        while (cz < routeLengthMeters + 160f) {
            if (abs(cz - baseZ) < 290f) {
                val drift = sin(physics.simTime * 0.08f + idx) * 14f
                val cx = RoadSpline.centerX(cz, physics.biomeSeed) + (if (idx % 2 == 0) -38f else 42f) + drift
                val cy = RoadSpline.elevationY(cz, physics.biomeSeed) + 42f + (idx % 3) * 8f
                val s = 1.6f + (idx % 3) * 0.5f
                drawMesh(world.cloudMesh) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, cx, cy, cz)
                    Math3D.scale(it, s, s * 0.8f, s)
                }
            }
            cz += 155f
            idx++
        }

        // Animated flocks of birds soaring above the valley!
        var bz = 85f
        var bIdx = 0
        while (bz < routeLengthMeters + 80f) {
            if (abs(bz - baseZ) < 210f) {
                val roadCx = RoadSpline.centerX(bz, physics.biomeSeed)
                val roadCy = RoadSpline.elevationY(bz, physics.biomeSeed)
                val orbitT = physics.simTime * 0.65f + bIdx * 1.3f
                val flockX = roadCx + sin(orbitT) * 26f
                val flockZ = bz + cos(orbitT) * 18f
                val flockY = roadCy + 20f + sin(orbitT * 1.8f) * 2.5f
                val flockHeading = Math.toDegrees(orbitT.toDouble()).toFloat() + 90f

                for (member in 0..2) {
                    val mx = flockX + (member - 1) * 2.6f
                    val mz = flockZ - abs(member - 1) * 2.0f
                    val flap = sin(physics.simTime * 8.5f + member * 1.4f) * 0.35f
                    drawMesh(world.birdMesh) {
                        Math3D.setIdentity(it)
                        Math3D.translate(it, mx, flockY + flap, mz)
                        Math3D.rotateY(it, flockHeading)
                        Math3D.rotateZ(it, flap * 26f)
                    }
                }
            }
            bz += 210f
            bIdx++
        }
    }

    private fun oncomingFlashStrength(simTime: Float, idx: Int, dist: Float): Float {
        if (dist < 2f || dist > 125f) return 0f
        val cycle = (simTime + idx * 0.73f) % 1.65f
        val doublePulse = (cycle in 0.0f..0.15f) || (cycle in 0.27f..0.42f)
        val proximity = (1f - (dist / 128f)).coerceIn(0.28f, 1f)
        return if (doublePulse) 1.75f * proximity else 0.42f * proximity
    }

    private fun drawTexturedSigns(world: WorldAssets, fogRgb: Triple<Float, Float, Float>, fogDensity: Float) {
        if (world.signs.isEmpty()) return

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(texturedProgram)
        GLES20.glUniform3f(tCamPos, camX, camY, camZ)
        GLES20.glUniform3f(tFogCol, fogRgb.first, fogRgb.second, fogRgb.third)
        GLES20.glUniform1f(tFogDensity, fogDensity)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(tTex, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(tPos)
        GLES20.glEnableVertexAttribArray(tUv)

        val stride = 20
        signQuadBuffer.position(0)
        GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, stride, signQuadBuffer)
        signQuadBuffer.position(3)
        GLES20.glVertexAttribPointer(tUv, 2, GLES20.GL_FLOAT, false, stride, signQuadBuffer)

        val signCullDist = when (playerProgress.graphicsQuality) {
            GraphicsQuality.LOW -> 175f
            GraphicsQuality.MEDIUM -> 225f
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 275f
        }
        for (sign in world.signs) {
            if (abs(sign.z - camZ) > signCullDist) continue
            val texId = signTextureCache.textureFor(sign.kind)
            if (texId == 0) continue

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            Math3D.setIdentity(modelMatrix)
            Math3D.translate(modelMatrix, sign.x, sign.y, sign.z)
            Math3D.rotateY(modelMatrix, sign.yawDeg)
            Math3D.scale(modelMatrix, sign.width, sign.height, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            GLES20.glUniformMatrix4fv(tModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(tMVP, 1, false, mvpMatrix, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glDisableVertexAttribArray(tPos)
        GLES20.glDisableVertexAttribArray(tUv)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSkyDome(skyMesh: GpuMesh, biome: RouteBiome) {
        GLES20.glDepthMask(false)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyProgram)

        val viewNoTrans = viewMatrix.copyOf()
        viewNoTrans[12] = 0f; viewNoTrans[13] = 0f; viewNoTrans[14] = 0f
        Matrix.multiplyMM(vpNoTransMatrix, 0, projMatrix, 0, viewNoTrans, 0)

        val top = Math3D.colorToRgb(biome.skyTop)
        val mid = Math3D.colorToRgb(biome.skyMid)
        val hor = Math3D.colorToRgb(biome.skyHorizon)
        val sun = Math3D.colorToRgb(biome.sunColor)

        GLES20.glUniformMatrix4fv(skyVPNoTrans, 1, false, vpNoTransMatrix, 0)
        GLES20.glUniform3f(skyTop, top.first, top.second, top.third)
        GLES20.glUniform3f(skyMid, mid.first, mid.second, mid.third)
        GLES20.glUniform3f(skyHorizon, hor.first, hor.second, hor.third)
        GLES20.glUniform3f(skySunDir, biome.sunDirX, biome.sunDirY, biome.sunDirZ)
        GLES20.glUniform3f(skySunCol, sun.first, sun.second, sun.third)
        GLES20.glUniform1f(skyTime, physics.simTime)
        GLES20.glUniform1f(skyQualityLevel, playerProgress.graphicsQuality.tier.toFloat())

        GLES20.glEnableVertexAttribArray(skyPos)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyMesh.vboId)
        GLES20.glVertexAttribPointer(skyPos, 3, GLES20.GL_FLOAT, false, GameShaders.STRIDE_BYTES, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyMesh.vertexCount)
        GLES20.glDisableVertexAttribArray(skyPos)

        GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glDepthMask(true)
    }

    private fun drawArticulatedTruck(
        truck: TruckAssets,
        originX: Float, originY: Float, originZ: Float,
        yawDeg: Float, trYawDeg: Float,
        showCargo: Boolean,
        skipCabGlass: Boolean = false,
        showDriverInCab: Boolean = false
    ) {
        val bounce = physics.suspBounceY
        val pitch = physics.bodyPitchDeg
        val roll = physics.bodyRollDeg

        drawMesh(truck.cabBody) {
            Math3D.setIdentity(it)
            Math3D.translate(it, originX, originY + bounce, originZ)
            Math3D.rotateY(it, yawDeg)
            Math3D.rotateX(it, pitch)
            Math3D.rotateZ(it, roll)
        }
        if (showDriverInCab) {
            drawMesh(truck.naserSeatedDriver) {
                Math3D.setIdentity(it)
                Math3D.translate(it, originX, originY + bounce, originZ)
                Math3D.rotateY(it, yawDeg)
                Math3D.rotateX(it, pitch)
                Math3D.rotateZ(it, roll)
                Math3D.translate(it, 0.55f, 1.54f, 1.82f)
                Math3D.rotateY(it, physics.steerVisualDeg * 0.25f)
            }
        }
        if (!skipCabGlass) {
            drawMesh(truck.cabGlass) {
                Math3D.setIdentity(it)
                Math3D.translate(it, originX, originY + bounce, originZ)
                Math3D.rotateY(it, yawDeg)
                Math3D.rotateX(it, pitch)
                Math3D.rotateZ(it, roll)
            }
        }

        for (side in listOf(-1.12f, 1.12f)) {
            drawMesh(truck.wheelSingle) {
                Math3D.setIdentity(it)
                Math3D.translate(it, originX, originY, originZ)
                Math3D.rotateY(it, yawDeg)
                Math3D.translate(it, side, 0.56f, 1.98f)
                Math3D.rotateY(it, physics.steerVisualDeg)
                Math3D.rotateX(it, physics.wheelSpinDeg)
            }
        }
        for (az in listOf(-1.15f, -2.42f)) {
            for (side in listOf(-1.10f, 1.10f)) {
                drawMesh(truck.wheelDual) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, originX, originY, originZ)
                    Math3D.rotateY(it, yawDeg)
                    Math3D.translate(it, side, 0.56f, az)
                    Math3D.rotateX(it, physics.wheelSpinDeg)
                }
            }
        }

        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val hitchX = originX - sin(yawRad) * 1.65f
        val hitchZ = originZ - cos(yawRad) * 1.65f

        drawMesh(truck.trailerChassis) {
            Math3D.setIdentity(it)
            Math3D.translate(it, hitchX, originY + bounce * 0.5f, hitchZ)
            Math3D.rotateY(it, trYawDeg)
        }

        for (az in listOf(-6.55f, -7.85f)) {
            for (side in listOf(-1.10f, 1.10f)) {
                drawMesh(truck.wheelDual) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, hitchX, originY, hitchZ)
                    Math3D.rotateY(it, trYawDeg)
                    Math3D.translate(it, side, 0.56f, az)
                    Math3D.rotateX(it, physics.wheelSpinDeg)
                }
            }
        }

        if (showCargo) {
            val cargoMesh = truck.cargoMeshes[currentCargoType]
            if (cargoMesh != null) {
                val loadLift = if (physics.phase == DrivePhase.LOADING) {
                    (1f - physics.loadingProgress) * 4.5f
                } else 0f
                drawMesh(cargoMesh) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, hitchX, originY + bounce * 0.5f + loadLift, hitchZ)
                    Math3D.rotateY(it, trYawDeg)
                }
            }
        }
    }

    private fun drawCharacterRig(
        shadow: GpuMesh,
        rig: CharacterRig,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        bob: Float,
        swayZ: Float,
        rightArmX: Float,
        rightArmZ: Float = 0f,
        leftArmX: Float,
        leftLegX: Float = 0f,
        rightLegX: Float = 0f
    ) {
        drawMesh(shadow) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y, z)
        }
        drawMesh(rig.torsoHead) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.80f + bob, z)
            Math3D.rotateY(it, yawDeg)
            if (abs(swayZ) > 0.05f) Math3D.rotateZ(it, swayZ)
        }
        drawMesh(rig.rightArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.43f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.36f, 0f, 0f)
            Math3D.rotateX(it, rightArmX)
            if (abs(rightArmZ) > 0.05f) Math3D.rotateZ(it, rightArmZ)
        }
        drawMesh(rig.leftArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.43f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.36f, 0f, 0f)
            Math3D.rotateX(it, leftArmX)
        }
        drawMesh(rig.leftLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.80f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.15f, 0f, 0f)
            if (abs(leftLegX) > 0.05f) Math3D.rotateX(it, leftLegX)
        }
        drawMesh(rig.rightLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.80f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.15f, 0f, 0f)
            if (abs(rightLegX) > 0.05f) Math3D.rotateX(it, rightLegX)
        }
    }

    private fun drawNaser(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float,
        waving: Boolean
    ) {
        val bob = sin(physics.naserWalkTime * 4.2f) * 0.032f
        val armSwing = if (waving) sin(physics.naserWalkTime * 7.2f) * 26f - 135f else sin(physics.naserWalkTime * 2.8f) * 8f
        val legSwing = sin(physics.naserWalkTime * 2.8f) * 3f
        drawCharacterRig(
            shadow = truck.characterShadow,
            rig = truck.naserRig,
            x = x, y = y, z = z,
            yawDeg = yawDeg,
            bob = bob,
            swayZ = sin(physics.naserWalkTime * 2.1f) * 2.6f,
            rightArmX = armSwing,
            rightArmZ = if (waving) 16f else 0f,
            leftArmX = -legSwing,
            leftLegX = legSwing,
            rightLegX = -legSwing
        )
    }

    private fun drawAkbar(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 3.6f + 1.2f) * 0.028f
        val wrenchSwing = sin(physics.naserWalkTime * 5.0f) * 22f - 54f
        drawCharacterRig(
            shadow = truck.characterShadow,
            rig = truck.akbarRig,
            x = x, y = y, z = z,
            yawDeg = yawDeg,
            bob = bob,
            swayZ = sin(physics.naserWalkTime * 1.8f + 0.5f) * 1.8f,
            rightArmX = wrenchSwing,
            leftArmX = 12f
        )
    }

    private fun drawRahman(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 3.2f + 0.6f) * 0.026f
        val waveArm = sin(physics.naserWalkTime * 4.8f) * 22f - 115f
        drawCharacterRig(
            shadow = truck.characterShadow,
            rig = truck.rahmanRig,
            x = x, y = y, z = z,
            yawDeg = yawDeg,
            bob = bob,
            swayZ = sin(physics.naserWalkTime * 1.6f) * 1.5f,
            rightArmX = -46f,
            leftArmX = waveArm
        )
    }

    private fun drawPoliceOfficer(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 2.6f + z * 0.1f) * 0.018f
        val paddleWave = sin(physics.naserWalkTime * 3.8f) * 14f - 78f
        drawCharacterRig(
            shadow = truck.characterShadow,
            rig = truck.policeRig,
            x = x, y = y, z = z,
            yawDeg = yawDeg,
            bob = bob,
            swayZ = 0f,
            rightArmX = paddleWave,
            leftArmX = 8f
        )
    }

    private fun drawShopkeeper(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 3.0f + z * 0.2f) * 0.022f
        val wave = sin(physics.naserWalkTime * 5.2f) * 20f - 122f
        drawCharacterRig(
            shadow = truck.characterShadow,
            rig = truck.shopkeeperRig,
            x = x, y = y, z = z,
            yawDeg = yawDeg,
            bob = bob,
            swayZ = sin(physics.naserWalkTime * 2.0f) * 2.0f,
            rightArmX = wave,
            leftArmX = 6f
        )
    }

    private fun drawParticles() {
        val maxDraw = when (playerProgress.graphicsQuality) {
            GraphicsQuality.LOW -> 20
            GraphicsQuality.MEDIUM -> 40
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 64
        }
        var activeCount = 0
        var idx = 0
        for (p in physics.particles) {
            if (p.life > 0f && activeCount < maxDraw) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f) * 0.65f
                particleFloats[idx++] = p.x
                particleFloats[idx++] = p.y
                particleFloats[idx++] = p.z
                particleFloats[idx++] = p.size * (1.25f - alpha * 0.4f)
                particleFloats[idx++] = p.r
                particleFloats[idx++] = p.g
                particleFloats[idx++] = p.b
                particleFloats[idx++] = alpha
                activeCount++
            }
        }
        if (activeCount == 0) return

        particleBuffer.clear()
        particleBuffer.put(particleFloats, 0, activeCount * 8)
        particleBuffer.position(0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        GLES20.glUseProgram(particleProgram)
        GLES20.glUniformMatrix4fv(pVP, 1, false, vpMatrix, 0)
        GLES20.glEnableVertexAttribArray(pPos)
        GLES20.glEnableVertexAttribArray(pSize)
        GLES20.glEnableVertexAttribArray(pCol)

        val stride = 32
        particleBuffer.position(0)
        GLES20.glVertexAttribPointer(pPos, 3, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer.position(3)
        GLES20.glVertexAttribPointer(pSize, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer.position(4)
        GLES20.glVertexAttribPointer(pCol, 4, GLES20.GL_FLOAT, false, stride, particleBuffer)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, activeCount)

        GLES20.glDisableVertexAttribArray(pPos)
        GLES20.glDisableVertexAttribArray(pSize)
        GLES20.glDisableVertexAttribArray(pCol)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private inline fun drawMesh(mesh: GpuMesh, setupModel: (FloatArray) -> Unit) {
        setupModel(modelMatrix)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        Matrix.invertM(tmpMatrix, 0, modelMatrix, 0)
        Matrix.transposeM(normalMatrix, 0, tmpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uNormalMat, 1, false, normalMatrix, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        mesh.draw(aPos, aNormal, aColor, aMat)
    }

    private fun updateCamera(dt: Float) {
        val yawRad = Math.toRadians(physics.truckYawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val leftX = cos(yawRad)
        val leftZ = -sin(yawRad)
        val rightX = -leftX
        val rightZ = -leftZ

        val targetCamX: Float; val targetCamY: Float; val targetCamZ: Float
        val targetLookX: Float; val targetLookY: Float; val targetLookZ: Float

        when (currentScreen) {
            GameScreen.MAIN_MENU, GameScreen.MARKETPLACE, GameScreen.STORY, GameScreen.SETTINGS -> {
                val angle = Math.toRadians((-32f + sin(physics.simTime * 0.25f) * 14f).toDouble()).toFloat()
                targetCamX = physics.truckX + sin(angle) * 12.5f + rightX * 1.2f
                targetCamY = physics.truckY + 4.4f
                targetCamZ = physics.truckZ + cos(angle) * 12.5f
                targetLookX = physics.truckX
                targetLookY = physics.truckY + 1.9f
                targetLookZ = physics.truckZ - 1.0f
            }
            GameScreen.GARAGE -> {
                val orbit = Math.toRadians((38f + physics.simTime * 11f + garageOrbitOffsetDeg).toDouble()).toFloat()
                targetCamX = sin(orbit) * 13.5f
                targetCamY = 4.6f
                targetCamZ = -2.2f + cos(orbit) * 13.5f
                targetLookX = 0f
                targetLookY = 1.6f
                targetLookZ = -2.2f
            }
            GameScreen.GAMEPLAY -> {
                when (physics.cameraMode) {
                    CameraMode.CHASE -> {
                        val speedPull = (abs(physics.speedMps) / 28f) * 2.8f
                        targetCamX = physics.truckX - fwdX * (15.5f + speedPull)
                        targetCamY = physics.truckY + 6.4f
                        targetCamZ = physics.truckZ - fwdZ * (15.5f + speedPull)
                        targetLookX = physics.truckX + fwdX * 7.5f
                        targetLookY = physics.truckY + 2.0f
                        targetLookZ = physics.truckZ + fwdZ * 7.5f
                    }
                    CameraMode.CINEMATIC -> {
                        val swing = sin(physics.simTime * 0.45f) * 6.5f
                        targetCamX = physics.truckX - fwdX * 11.5f + rightX * (6.2f + swing)
                        targetCamY = physics.truckY + 4.2f
                        targetCamZ = physics.truckZ - fwdZ * 11.5f + rightZ * (6.2f + swing)
                        targetLookX = physics.truckX + fwdX * 1.2f
                        targetLookY = physics.truckY + 2.1f
                        targetLookZ = physics.truckZ + fwdZ * 1.2f
                    }
                    CameraMode.CABIN -> {
                        targetCamX = physics.truckX + leftX * 0.55f + fwdX * 1.92f
                        targetCamY = physics.truckY + 2.66f + physics.suspBounceY
                        targetCamZ = physics.truckZ + leftZ * 0.55f + fwdZ * 1.92f
                        targetLookX = physics.truckX + leftX * 0.38f + fwdX * 26f
                        targetLookY = physics.truckY + 2.18f + physics.suspBounceY * 0.6f
                        targetLookZ = physics.truckZ + leftZ * 0.38f + fwdZ * 26f
                    }
                    CameraMode.INSPECTION -> {
                        val ang = physics.simTime * 0.55f
                        targetCamX = physics.truckX + sin(ang) * 12.2f
                        targetCamY = physics.truckY + 4.8f
                        targetCamZ = physics.truckZ - 4.0f + cos(ang) * 12.2f
                        targetLookX = physics.truckX - fwdX * 3.5f
                        targetLookY = physics.truckY + 2.1f
                        targetLookZ = physics.truckZ - fwdZ * 3.5f
                    }
                }
            }
        }

        if (currentScreen == GameScreen.GAMEPLAY && physics.cameraMode == CameraMode.CABIN) {
            camX = targetCamX
            camY = targetCamY
            camZ = targetCamZ
            lookX = targetLookX
            lookY = targetLookY
            lookZ = targetLookZ
        } else {
            val camSpeed = 6.2f
            camX = Math3D.smoothDamp(camX, targetCamX, camSpeed, dt)
            camY = Math3D.smoothDamp(camY, targetCamY, camSpeed, dt)
            camZ = Math3D.smoothDamp(camZ, targetCamZ, camSpeed, dt)
            lookX = Math3D.smoothDamp(lookX, targetLookX, camSpeed * 1.3f, dt)
            lookY = Math3D.smoothDamp(lookY, targetLookY, camSpeed * 1.3f, dt)
            lookZ = Math3D.smoothDamp(lookZ, targetLookZ, camSpeed * 1.3f, dt)
        }
    }
}
