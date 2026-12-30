package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CameraMode
import com.example.data.CargoType
import com.example.data.GameCatalog
import com.example.data.GameScreen
import com.example.data.PlayerProgress
import com.example.data.RouteBiome
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class NaserGLRenderer(
    val physics: TruckPhysicsEngine,
    private val onTick: () -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var currentScreen: GameScreen = GameScreen.MAIN_MENU
    @Volatile var currentBiome: RouteBiome = RouteBiome.ZAGROS_PASS
    @Volatile var currentCargoType: CargoType = CargoType.SAND
    @Volatile var currentLiveryId: String = "saffron_classic"
    @Volatile var playerProgress: PlayerProgress = PlayerProgress()
    @Volatile var routeLengthMeters: Float = 560f
    @Volatile var garageOrbitOffsetDeg: Float = 0f

    private var worldProgram = 0
    private var skyProgram = 0
    private var particleProgram = 0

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

    // Particle dynamic buffer
    private val particleFloats = FloatArray(48 * 8) // x,y,z,size,r,g,b,a
    private val particleBuffer: FloatBuffer = ByteBuffer.allocateDirect(particleFloats.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    // Cached shader locations
    private var uMVP = 0; private var uModel = 0; private var uNormalMat = 0
    private var uCamPos = 0; private var uSunDir = 0; private var uSunColor = 0
    private var uSkyColor = 0; private var uAmbientColor = 0; private var uFogColor = 0
    private var uFogDensity = 0; private var uTime = 0
    private var uHeadlightPos = 0; private var uHeadlightDir = 0; private var uHeadlightOn = 0
    private var uTintColor = 0; private var uTintMix = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aMat = 0

    private var skyVPNoTrans = 0; private var skyTop = 0; private var skyMid = 0
    private var skyHorizon = 0; private var skySunDir = 0; private var skySunCol = 0; private var skyTime = 0
    private var skyPos = 0

    private var pVP = 0; private var pPos = 0; private var pSize = 0; private var pCol = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glClearColor(0.10f, 0.08f, 0.14f, 1f)

        worldProgram = GameShaders.compileWorldProgram()
        skyProgram = GameShaders.compileSkyProgram()
        particleProgram = GameShaders.compileParticleProgram()

        cacheLocations()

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
        uTintColor = GLES20.glGetUniformLocation(worldProgram, "uTintColor")
        uTintMix = GLES20.glGetUniformLocation(worldProgram, "uTintMix")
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
        skyPos = GLES20.glGetAttribLocation(skyProgram, "aPos")

        pVP = GLES20.glGetUniformLocation(particleProgram, "uVP")
        pPos = GLES20.glGetAttribLocation(particleProgram, "aPos")
        pSize = GLES20.glGetAttribLocation(particleProgram, "aSize")
        pCol = GLES20.glGetAttribLocation(particleProgram, "aColor")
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
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, if (aspect < 0.8f) 60f else 54f, aspect, 0.25f, 520f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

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

        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        GLES20.glUniform3f(uSunDir, biome.sunDirX, biome.sunDirY, biome.sunDirZ)
        GLES20.glUniform3f(uSunColor, sunRgb.first, sunRgb.second, sunRgb.third)
        GLES20.glUniform3f(uSkyColor, skyTopRgb.first, skyTopRgb.second, skyTopRgb.third)
        GLES20.glUniform3f(uAmbientColor, ambRgb.first, ambRgb.second, ambRgb.third)
        GLES20.glUniform3f(uFogColor, fogRgb.first, fogRgb.second, fogRgb.third)
        GLES20.glUniform1f(uFogDensity, if (currentScreen == GameScreen.GARAGE) 0.0028f else 0.0046f)
        GLES20.glUniform1f(uTime, physics.simTime)

        // Headlight spotlight world origin & forward direction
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

        if (currentScreen == GameScreen.GARAGE) {
            // Sleek rotating garage showroom turntable
            drawMesh(world.garageFloorMesh) { Math3D.setIdentity(it) }
            drawArticulatedTruck(truck, originX = 0f, originY = 0f, originZ = 0f, yawDeg = 0f, trYawDeg = 0f, showCargo = true)
            drawNaser(truck, 2.55f, 0f, 1.55f, -35f, waving = true)
            drawAkbar(truck, -2.55f, 0f, 2.15f, 42f)
        } else {
            // Full living Iranian 3D world!
            drawMesh(world.staticWorldMesh) { Math3D.setIdentity(it) }

            // Draw glowing Pickup & Delivery zone beacon rings
            if (inGameplay) {
                if (physics.phase == com.example.data.DrivePhase.APPROACHING_PICKUP) {
                    val pz = 20f
                    val px = RoadSpline.centerX(pz, physics.biomeSeed)
                    val py = RoadSpline.elevationY(pz, physics.biomeSeed) + sin(physics.simTime * 3.5f) * 0.25f
                    drawMesh(world.beaconRingMesh) {
                        Math3D.setIdentity(it)
                        Math3D.translate(it, px, py, pz)
                        Math3D.rotateY(it, physics.simTime * 55f)
                    }
                } else if (physics.phase == com.example.data.DrivePhase.HAULING) {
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

            // Draw animated NPC traffic cars & pickups
            for (npc in physics.npcVehicles) {
                val nx = RoadSpline.centerX(npc.z, physics.biomeSeed) + npc.laneOffset
                val ny = RoadSpline.elevationY(npc.z, physics.biomeSeed)
                val mesh = if (npc.isTruck) world.npcTruckMesh else world.npcCarMesh
                drawMesh(mesh) {
                    Math3D.setIdentity(it)
                    Math3D.translate(it, nx, ny, npc.z)
                    Math3D.rotateY(it, npc.headingDeg)
                }
            }

            // Draw centerpiece articulated Iranian truck + trailer + cargo
            val inCabinView = inGameplay && physics.cameraMode == CameraMode.CABIN
            drawArticulatedTruck(
                truck,
                originX = physics.truckX,
                originY = physics.truckY,
                originZ = physics.truckZ,
                yawDeg = physics.truckYawDeg,
                trYawDeg = physics.trailerYawDeg,
                showCargo = physics.hasCargo || currentScreen == GameScreen.MAIN_MENU ||
                    physics.phase == com.example.data.DrivePhase.LOADING,
                skipCabGlass = inCabinView
            )

            // Draw steering wheel inside cabin view (Left-Hand Drive at +0.55f)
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

            // Draw Rahman cargo foreman at pickup & delivery terminals
            if (inGameplay) {
                val originX = RoadSpline.centerX(22f, physics.biomeSeed) - 5.2f
                val originY = RoadSpline.elevationY(22f, physics.biomeSeed)
                drawRahman(truck, originX, originY, 22f, 165f)

                val destX = RoadSpline.centerX(routeLengthMeters, physics.biomeSeed) - 5.2f
                val destY = RoadSpline.elevationY(routeLengthMeters, physics.biomeSeed)
                drawRahman(truck, destX, destY, routeLengthMeters, 165f)
            }

            // Draw expressive 3D Naser character outside cab ONLY when truck is stationary (menu, loading, parked inspection)
            val truckStopped = kotlin.math.abs(physics.speedMps) < 0.35f
            if (currentScreen == GameScreen.MAIN_MENU ||
                (inGameplay && truckStopped && (physics.naserOutOfCab || physics.cameraMode == CameraMode.INSPECTION))
            ) {
                val sideOffset = -2.85f
                val along = if (physics.phase == com.example.data.DrivePhase.LOADING || physics.cameraMode == CameraMode.INSPECTION) -2.8f else 2.2f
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

        // 3. Draw soft exhaust smoke & desert dust particles
        if (currentScreen != GameScreen.GARAGE) {
            drawParticles()
        }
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
        skipCabGlass: Boolean = false
    ) {
        val bounce = physics.suspBounceY
        val pitch = physics.bodyPitchDeg
        val roll = physics.bodyRollDeg

        // Tractor cab + chassis
        drawMesh(truck.cabBody) {
            Math3D.setIdentity(it)
            Math3D.translate(it, originX, originY + bounce, originZ)
            Math3D.rotateY(it, yawDeg)
            Math3D.rotateX(it, pitch)
            Math3D.rotateZ(it, roll)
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

        // Front steerable wheels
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
        // Rear dual drive axles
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

        // Articulated trailer pivoted at fifth-wheel kingpin
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val hitchX = originX - sin(yawRad) * 1.65f
        val hitchZ = originZ - cos(yawRad) * 1.65f

        drawMesh(truck.trailerChassis) {
            Math3D.setIdentity(it)
            Math3D.translate(it, hitchX, originY + bounce * 0.5f, hitchZ)
            Math3D.rotateY(it, trYawDeg)
        }

        // Trailer tandem axles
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

        // Current cargo load sitting on trailer
        if (showCargo) {
            val cargoMesh = truck.cargoMeshes[currentCargoType]
            if (cargoMesh != null) {
                val loadLift = if (physics.phase == com.example.data.DrivePhase.LOADING) {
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

    private fun drawNaser(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float,
        waving: Boolean
    ) {
        val bob = sin(physics.naserWalkTime * 4.5f) * 0.04f
        val armSwing = if (waving) sin(physics.naserWalkTime * 7.5f) * 28f - 140f else sin(physics.naserWalkTime * 3.0f) * 10f
        val legSwing = sin(physics.naserWalkTime * 3.0f) * 4f

        drawMesh(truck.naserTorsoHead) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.78f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.rotateZ(it, sin(physics.naserWalkTime * 2.2f) * 3f)
        }
        drawMesh(truck.naserRightArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.42f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.36f, 0f, 0f)
            Math3D.rotateX(it, armSwing)
        }
        drawMesh(truck.naserLeftArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.42f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.36f, 0f, 0f)
            Math3D.rotateX(it, -legSwing)
        }
        drawMesh(truck.naserLeftLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.78f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.15f, 0f, 0f)
            Math3D.rotateX(it, legSwing)
        }
        drawMesh(truck.naserRightLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.78f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.15f, 0f, 0f)
            Math3D.rotateX(it, -legSwing)
        }
    }

    private fun drawAkbar(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 3.8f + 1.2f) * 0.03f
        val wrenchSwing = sin(physics.naserWalkTime * 5.2f) * 24f - 52f
        drawMesh(truck.akbarTorsoHead) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f + bob, z)
            Math3D.rotateY(it, yawDeg)
        }
        drawMesh(truck.akbarRightArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.38f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.36f, 0f, 0f)
            Math3D.rotateX(it, wrenchSwing)
        }
        drawMesh(truck.akbarLeftArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.38f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.36f, 0f, 0f)
            Math3D.rotateX(it, 12f)
        }
        drawMesh(truck.akbarLeftLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.15f, 0f, 0f)
        }
        drawMesh(truck.akbarRightLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.15f, 0f, 0f)
        }
    }

    private fun drawRahman(
        truck: TruckAssets,
        x: Float, y: Float, z: Float, yawDeg: Float
    ) {
        val bob = sin(physics.naserWalkTime * 3.4f + 0.6f) * 0.03f
        val waveArm = sin(physics.naserWalkTime * 5.0f) * 20f - 115f
        drawMesh(truck.rahmanTorsoHead) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f + bob, z)
            Math3D.rotateY(it, yawDeg)
        }
        drawMesh(truck.rahmanRightArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.38f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.35f, 0f, 0f)
            Math3D.rotateX(it, -42f)
        }
        drawMesh(truck.rahmanLeftArm) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 1.38f + bob, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.35f, 0f, 0f)
            Math3D.rotateX(it, waveArm)
        }
        drawMesh(truck.rahmanLeftLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, -0.15f, 0f, 0f)
        }
        drawMesh(truck.rahmanRightLeg) {
            Math3D.setIdentity(it)
            Math3D.translate(it, x, y + 0.74f, z)
            Math3D.rotateY(it, yawDeg)
            Math3D.translate(it, 0.15f, 0f, 0f)
        }
    }

    private fun drawParticles() {
        var activeCount = 0
        var idx = 0
        for (p in physics.particles) {
            if (p.life > 0f) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f) * 0.55f
                particleFloats[idx++] = p.x
                particleFloats[idx++] = p.y
                particleFloats[idx++] = p.z
                particleFloats[idx++] = p.size * (1.25f - alpha * 0.5f)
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
        // In OpenGL right-handed coordinates (+Y up, +Z forward): screen LEFT is +X, screen RIGHT is -X
        val leftX = cos(yawRad)
        val leftZ = -sin(yawRad)
        val rightX = -leftX
        val rightZ = -leftZ

        val targetCamX: Float; val targetCamY: Float; val targetCamZ: Float
        val targetLookX: Float; val targetLookY: Float; val targetLookZ: Float

        when (currentScreen) {
            GameScreen.MAIN_MENU, GameScreen.MARKETPLACE -> {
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
                        val speedPull = (kotlin.math.abs(physics.speedMps) / 28f) * 2.8f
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
                        // Left-Hand-Drive inside cab seat looking out clearly past steering wheel & mirrors!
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
            // Direct lock inside cab so chassis walls never clip camera during rapid braking or steering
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
