package com.example.engine

import com.example.data.CameraMode
import com.example.data.CargoContract
import com.example.data.DrivePhase
import com.example.data.GearMode
import com.example.data.HudTelemetry
import com.example.data.PlayerProgress
import com.example.data.RouteBiome
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class NpcVehicleState(
    var z: Float,
    var laneOffset: Float,
    var speed: Float,
    val baseSpeed: Float,
    val vehicleType: NpcVehicleType,
    var headingDeg: Float = 0f,
    var crashRollDeg: Float = 0f,
    var crashTimer: Float = 0f
)

data class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var size: Float = 12f,
    var r: Float = 0.8f,
    var g: Float = 0.75f,
    var b: Float = 0.65f
)

/**
 * Pure simulation engine handling articulated heavy-truck driving physics, solid vehicle-to-vehicle
 * collision resolution & damage, police speed-trap checkpoints, suspension pitch/roll, trailer yaw,
 * NPC traffic, multi-stop fuel stations, and particle emitters.
 */
class TruckPhysicsEngine {

    @Volatile var gasPressed = false
    @Volatile var brakePressed = false
    @Volatile var steerInput = 0f // -1 (right) .. +1 (left) in right-handed +Z forward view
    @Volatile var gearMode = GearMode.DRIVE
    @Volatile var headlightsOn = false
    @Volatile var cameraMode = CameraMode.CHASE
    @Volatile var isPaused = false
    private var manualHeadlightOverride = false

    // Truck transform & dynamics
    var truckX = 0f
    var truckY = 0f
    var truckZ = 0f
    var truckYawDeg = 0f
    var trailerYawDeg = 0f
    var speedMps = 0f
    var wheelSpinDeg = 0f
    var steerVisualDeg = 0f
    var rpmRatio = 0.2f
    var gearNumber = 1
    var bodyPitchDeg = 0f
    var bodyRollDeg = 0f
    var suspBounceY = 0f
    var simTime = 0f
    // Continuous day-night cycle phase (0.0=dawn, 0.25=noon, 0.50=golden sunset, 0.75=midnight)
    var dayNightPhase = 0.40f
    private var prevIsNight = false
    val nightFactor: Float
        get() {
            val sunElev = sin(dayNightPhase * (2f * Math.PI.toFloat()))
            // 0.0 when sunElev >= 0.14 (daylight), 1.0 when sunElev <= -0.22 (deep night)
            val raw = ((0.14f - sunElev) / 0.36f).coerceIn(0f, 1f)
            return raw * raw * (3f - 2f * raw)
        }
    val isNight: Boolean get() = nightFactor > 0.48f

    // Gameplay metrics
    var fuelPct = 1f
    var cargoIntegrity = 1f
    var truckHealthPct = 1f
    var elapsedSec = 0f
    var loadingProgress = 0f
    var phase = DrivePhase.APPROACHING_PICKUP
    var hasCargo = false
    var activeContract: CargoContract? = null
    var activeBiome: RouteBiome = RouteBiome.ZAGROS_PASS
    var totalFinesTomans = 0

    // Animation state for Naser outside the truck
    @Volatile var naserOutOfCab = false
    var naserWalkTime = 0f
    var naserWaving = false

    // Cooldowns & event flags consumed by Renderer/ViewModel
    private var bumpCooldown = 0f
    private var crashFxTimer = 0f
    private var potholeCooldown = 0f
    private var potholeJoltTimer = 0f
    private var refuelNotified = false
    private var lowFuelNotified = false
    private var brakeVoiceCooldown = 0f
    private var tunnelNightNotified = false
    private var highSpeedNotified = false
    private val finedCheckpointIds = mutableSetOf<Int>()

    var lastBumpEvent = false
    var lastVehicleCrashEvent = false
    var lastPoliceFineEvent = false
    var lastPotholeEvent = false
    var lastGearShiftEvent = false
    var lastRefuelEvent = false
    var lastHighSpeedEvent = false
    var lastLowFuelEvent = false
    var lastHardBrakeEvent = false
    var lastTunnelNightEvent = false

    val npcVehicles = mutableListOf<NpcVehicleState>()
    var potholes = emptyList<RoadPothole>()
    var fuelStations = emptyList<Float>()
    var policeCheckpoints = emptyList<PoliceCheckpoint>()
    val particles = Array(128) { Particle() }
    private var particleCursor = 0
    private var exhaustAccum = 0f
    private var dustMoteAccum = 0f

    val biomeSeed: Float get() = activeBiome.ordinal.toFloat() + 1.3f

    fun setupMenuShowcase(biome: RouteBiome) {
        activeBiome = biome
        val z = 195f
        truckZ = z
        truckX = RoadSpline.centerX(z, biomeSeed) - 2.6f
        truckY = RoadSpline.elevationY(z, biomeSeed)
        truckYawDeg = RoadSpline.yawDeg(z, biomeSeed)
        trailerYawDeg = truckYawDeg
        speedMps = 0f
        truckHealthPct = 1f
        hasCargo = true
        naserOutOfCab = true
        naserWaving = true
        dayNightPhase = 0.42f // golden late afternoon showcase for God Rays & mountains
        headlightsOn = false
        manualHeadlightOverride = false
        prevIsNight = false
        populateNpcTraffic(1450f)
    }

    fun startContract(contract: CargoContract) {
        activeContract = contract
        activeBiome = contract.biome
        val startZ = 2f
        truckZ = startZ
        truckX = RoadSpline.centerX(startZ, biomeSeed) - 2.8f
        truckY = RoadSpline.elevationY(startZ, biomeSeed)
        truckYawDeg = RoadSpline.yawDeg(startZ, biomeSeed)
        trailerYawDeg = truckYawDeg
        speedMps = 0f
        gearMode = GearMode.DRIVE
        gearNumber = 1
        rpmRatio = 0.22f
        fuelPct = 1f
        cargoIntegrity = 1f
        truckHealthPct = 1f
        totalFinesTomans = 0
        elapsedSec = 0f
        loadingProgress = 0f
        phase = DrivePhase.APPROACHING_PICKUP
        hasCargo = false
        naserOutOfCab = false
        naserWaving = false
        refuelNotified = false
        lowFuelNotified = false
        brakeVoiceCooldown = 0f
        tunnelNightNotified = false
        highSpeedNotified = false
        finedCheckpointIds.clear()
        bodyPitchDeg = 0f
        bodyRollDeg = 0f
        bumpCooldown = 0f
        crashFxTimer = 0f
        potholeCooldown = 0f
        potholeJoltTimer = 0f
        // Start each biome at a fitting sunlit/golden-hour phase so headlights stay OFF in day and turn ON at dusk/night
        dayNightPhase = when (contract.biome) {
            RouteBiome.ZAGROS_PASS -> 0.44f
            RouteBiome.ISFAHAN_TERMINAL -> 0.40f
            RouteBiome.KAVIR_DESERT -> 0.28f
            RouteBiome.SHIRAZ_VILLAGE -> 0.25f
            RouteBiome.CASPIAN_FOREST -> 0.34f
        }
        headlightsOn = false
        manualHeadlightOverride = false
        prevIsNight = false
        potholes = RoadSpline.potholesForRoute(contract.routeLengthMeters, biomeSeed)
        fuelStations = RoadSpline.fuelStationsForRoute(contract.routeLengthMeters)
        policeCheckpoints = RoadSpline.policeCheckpointsForRoute(contract.routeLengthMeters)
        populateNpcTraffic(contract.routeLengthMeters)
    }

    private fun populateNpcTraffic(routeLen: Float) {
        npcVehicles.clear()
        val count = ((routeLen / 115f).toInt()).coerceIn(12, 26)
        val types = listOf(
            NpcVehicleType.PRIDE,
            NpcVehicleType.PAYKAN,
            NpcVehicleType.PEUGEOT,
            NpcVehicleType.NISSAN_BLUE,
            NpcVehicleType.PRIDE,
            NpcVehicleType.PEUGEOT,
            NpcVehicleType.POLICE
        )
        for (i in 0 until count) {
            val z = 75f + i * ((routeLen + 40f) / count)
            val oncoming = i % 2 == 0
            val vType = types[i % types.size]
            val spd = when {
                oncoming -> -(11.5f + (i % 3) * 1.4f)
                vType == NpcVehicleType.NISSAN_BLUE -> 8.2f
                else -> 9.4f + (i % 3) * 1.1f
            }
            // Iranian right-hand traffic: screen RIGHT is -X (going +Z), screen LEFT is +X (oncoming -Z)
            npcVehicles.add(
                NpcVehicleState(
                    z = z,
                    laneOffset = if (oncoming) 3.4f else -3.4f,
                    speed = spd,
                    baseSpeed = spd,
                    vehicleType = vType
                )
            )
        }
    }

    fun triggerStartLoading() {
        if (phase == DrivePhase.APPROACHING_PICKUP) {
            phase = DrivePhase.LOADING
            loadingProgress = 0f
            speedMps = 0f
            naserOutOfCab = true
            naserWaving = false
        }
    }

    fun setManualHeadlights(on: Boolean) {
        headlightsOn = on
        manualHeadlightOverride = true
    }

    fun triggerStartUnloading() {
        if (phase == DrivePhase.HAULING) {
            phase = DrivePhase.UNLOADING
            loadingProgress = 0f
            speedMps = 0f
            naserOutOfCab = true
            naserWaving = true
        }
    }

    fun step(
        dtRaw: Float,
        progress: PlayerProgress,
        isGameplayActive: Boolean
    ) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt
        naserWalkTime += dt
        lastBumpEvent = false
        lastVehicleCrashEvent = false
        lastPoliceFineEvent = false
        lastPotholeEvent = false
        lastGearShiftEvent = false
        lastRefuelEvent = false
        lastHighSpeedEvent = false
        lastLowFuelEvent = false
        lastHardBrakeEvent = false
        lastTunnelNightEvent = false

        if (bumpCooldown > 0f) bumpCooldown -= dt
        if (crashFxTimer > 0f) crashFxTimer = (crashFxTimer - dt).coerceAtLeast(0f)
        if (potholeCooldown > 0f) potholeCooldown -= dt
        if (potholeJoltTimer > 0f) potholeJoltTimer = (potholeJoltTimer - dt).coerceAtLeast(0f)
        if (brakeVoiceCooldown > 0f) brakeVoiceCooldown -= dt

        for (p in particles) {
            if (p.life > 0f) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                // Keep small dust motes floating lightly while sparks/exhaust rise
                if (p.size > 10f) p.vy += 0.45f * dt
                p.life -= dt
            }
        }

        if (!isGameplayActive) {
            suspBounceY = sin(simTime * 5.2f) * 0.014f
            // Spawn gentle sunlit drifting dust motes in the showcase vista
            dustMoteAccum += dt * 10f
            while (dustMoteAccum >= 1f) {
                dustMoteAccum -= 1f
                emitAmbientDustMote(yawRad = Math.toRadians(truckYawDeg.toDouble()).toFloat())
            }
            return
        }

        if (isPaused || phase == DrivePhase.COMPLETED || phase == DrivePhase.FAILED) return

        if (phase == DrivePhase.LOADING) {
            loadingProgress += dt * 0.42f
            suspBounceY = sin(simTime * 9f) * 0.03f
            if (loadingProgress >= 1f) {
                loadingProgress = 1f
                hasCargo = true
                phase = DrivePhase.HAULING
                naserOutOfCab = false
                cameraMode = CameraMode.CHASE
            }
            return
        }
        if (phase == DrivePhase.UNLOADING) {
            loadingProgress += dt * 0.45f
            suspBounceY = sin(simTime * 7f) * 0.025f
            if (loadingProgress >= 1f) {
                loadingProgress = 1f
                hasCargo = false
                phase = DrivePhase.COMPLETED
            }
            return
        }

        elapsedSec += dt
        // Gentle full day-night cycle (~180 seconds per full 24h cycle)
        dayNightPhase = (dayNightPhase + dt / 180f) % 1f
        if (abs(speedMps) > 0.35f) {
            naserOutOfCab = false
        }

        val contract = activeContract ?: return
        val weightFactor = if (hasCargo) (1f + contract.weightTons / 95f) else 1f
        val damageSpeedScale = 0.68f + 0.32f * truckHealthPct
        val enginePower = (1.0f + (progress.engineLevel - 1) * 0.16f) * damageSpeedScale / weightFactor
        val brakePower = 1.0f + (progress.brakesLevel - 1) * 0.22f
        val suspProtection = 1.0f - (progress.suspensionLevel - 1) * 0.14f
        val fuelEfficiency = 1.0f - (progress.fuelLevel - 1) * 0.13f

        val maxForwardMps = (28.5f + (progress.engineLevel - 1) * 3.2f) * damageSpeedScale
        val maxReverseMps = 9.5f

        var accel = 0f
        if (gasPressed && fuelPct > 0.001f) {
            when (gearMode) {
                GearMode.DRIVE -> accel = 10.0f * enginePower
                GearMode.REVERSE -> accel = -6.2f * enginePower
                GearMode.NEUTRAL -> accel = 0f
            }
            fuelPct = (fuelPct - dt * 0.0036f * fuelEfficiency * weightFactor).coerceAtLeast(0f)
        } else {
            fuelPct = (fuelPct - dt * 0.00045f * fuelEfficiency).coerceAtLeast(0f)
        }

        if (brakePressed) {
            val decel = 15.8f * brakePower
            speedMps = when {
                speedMps > 0.25f -> (speedMps - decel * dt).coerceAtLeast(0f)
                speedMps < -0.25f -> (speedMps + decel * dt).coerceAtMost(0f)
                else -> 0f
            }
        } else {
            val drag = 0.22f * speedMps + (if (!gasPressed) 1.35f * kotlin.math.sign(speedMps) else 0f)
            val prevSign = kotlin.math.sign(speedMps)
            speedMps += (accel - drag) * dt
            if (!gasPressed && abs(speedMps) < 0.12f && prevSign != 0f) speedMps = 0f
        }

        speedMps = speedMps.coerceIn(-maxReverseMps, maxForwardMps)

        val steerTarget = steerInput * 30f
        steerVisualDeg = Math3D.smoothDamp(steerVisualDeg, steerTarget, 10f, dt)
        val speedRatio = (abs(speedMps) / 14f).coerceIn(0f, 1.0f)
        val sensitivity = progress.steerSensitivity.coerceIn(0.6f, 1.6f)
        val turnRate = steerInput * sensitivity * (34f - speedRatio * 14f) * (if (speedMps >= -0.1f) 1f else -1f) *
            (abs(speedMps) / 5.5f).coerceIn(0f, 1f)
        truckYawDeg += turnRate * dt

        val yawRad = Math.toRadians(truckYawDeg.toDouble()).toFloat()
        truckX += sin(yawRad) * speedMps * dt
        truckZ += cos(yawRad) * speedMps * dt
        truckZ = truckZ.coerceIn(-12f, contract.routeLengthMeters + 35f)

        val targetY = RoadSpline.elevationY(truckZ, biomeSeed)
        truckY = Math3D.smoothDamp(truckY, targetY, 12f, dt)

        val trailerFollowRate = 2.4f + abs(speedMps) * 0.16f
        val diffRad = Math3D.angleDiffRad(
            Math.toRadians(trailerYawDeg.toDouble()).toFloat(),
            yawRad
        )
        trailerYawDeg += Math.toDegrees((diffRad * (trailerFollowRate * dt).coerceAtMost(0.45f)).toDouble()).toFloat()

        val roadCenter = RoadSpline.centerX(truckZ, biomeSeed)
        val maxOffset = RoadSpline.GUARDRAIL_OFFSET - 1.55f
        val offset = truckX - roadCenter
        if (abs(offset) > maxOffset) {
            truckX = roadCenter + maxOffset * kotlin.math.sign(offset)
            val roadYaw = RoadSpline.yawDeg(truckZ, biomeSeed)
            truckYawDeg = Math3D.smoothDamp(truckYawDeg, roadYaw, 5f, dt)
            if (abs(speedMps) > 4.5f && bumpCooldown <= 0f) {
                speedMps *= 0.65f
                truckHealthPct = (truckHealthPct - 0.045f * suspProtection).coerceAtLeast(0f)
                if (hasCargo) {
                    cargoIntegrity = (cargoIntegrity - 0.05f * suspProtection).coerceAtLeast(0.08f)
                }
                emitCrashSparks(truckX, truckY + 1.1f, truckZ)
                lastBumpEvent = true
                bumpCooldown = 0.7f
            }
        }

        // === REAL SOLID NPC TRAFFIC MOVEMENT + VEHICLE-TO-VEHICLE COLLISIONS ===
        val maxRoadZ = contract.routeLengthMeters + 90f
        for (npc in npcVehicles) {
            if (npc.crashTimer > 0f) {
                npc.crashTimer -= dt
                npc.crashRollDeg = sin(npc.crashTimer * 24f) * (npc.crashTimer * 12f)
                npc.speed = Math3D.smoothDamp(npc.speed, 0f, 3.2f, dt)
            } else {
                npc.crashRollDeg = Math3D.smoothDamp(npc.crashRollDeg, 0f, 6f, dt)
                npc.speed = Math3D.smoothDamp(npc.speed, npc.baseSpeed, 1.4f, dt)
            }
            npc.z += npc.speed * dt
            if (npc.z > maxRoadZ) npc.z = -30f
            if (npc.z < -40f) npc.z = maxRoadZ
            npc.headingDeg = RoadSpline.yawDeg(npc.z, biomeSeed) + (if (npc.baseSpeed < 0f) 180f else 0f)
        }

        // Keep same-lane NPCs from passing through each other
        for (i in 0 until npcVehicles.size) {
            for (j in i + 1 until npcVehicles.size) {
                val a = npcVehicles[i]
                val b = npcVehicles[j]
                if (abs(a.laneOffset - b.laneOffset) < 1.6f) {
                    val dz = b.z - a.z
                    val minSep = 7.2f
                    if (abs(dz) < minSep) {
                        val push = (minSep - abs(dz)) * 0.5f
                        if (dz >= 0f) {
                            a.z -= push
                            b.z += push
                        } else {
                            a.z += push
                            b.z -= push
                        }
                    }
                }
            }
        }

        // Solid collision check between Player (Tractor + Trailer) and every NPC vehicle!
        val trYawRad = Math.toRadians(trailerYawDeg.toDouble()).toFloat()
        val hitchX = truckX - sin(yawRad) * 1.65f
        val hitchZ = truckZ - cos(yawRad) * 1.65f
        val trailerCenterX = hitchX - sin(trYawRad) * 4.4f
        val trailerCenterZ = hitchZ - cos(trYawRad) * 4.4f

        for (npc in npcVehicles) {
            val nx = RoadSpline.centerX(npc.z, biomeSeed) + npc.laneOffset
            val halfNpcW = 1.05f
            val halfNpcL = if (npc.vehicleType == NpcVehicleType.NISSAN_BLUE) 2.2f else 2.15f

            // Check both Tractor (center around truckX, truckZ, halfW=1.30, halfL=3.1) and Trailer (halfW=1.30, halfL=4.6)
            val tractorHit = resolveBoxCollision(
                bodyX = truckX, bodyZ = truckZ, halfBodyW = 1.32f, halfBodyL = 3.15f,
                npc = npc, npcX = nx, halfNpcW = halfNpcW, halfNpcL = halfNpcL,
                yawRad = yawRad, dt = dt, suspProtection = suspProtection
            )
            if (!tractorHit) {
                resolveBoxCollision(
                    bodyX = trailerCenterX, bodyZ = trailerCenterZ, halfBodyW = 1.32f, halfBodyL = 4.55f,
                    npc = npc, npcX = nx, halfNpcW = halfNpcW, halfNpcL = halfNpcL,
                    yawRad = trYawRad, dt = dt, suspProtection = suspProtection
                )
            }
        }

        // Pothole wheel hit detection
        if (potholeCooldown <= 0f && abs(speedMps) > 2.4f) {
            for (ph in potholes) {
                val dz = abs(truckZ - ph.z)
                if (dz < ph.radius + 0.9f) {
                    val px = RoadSpline.centerX(ph.z, biomeSeed) + ph.laneOffset
                    val leftWheelDist = abs((truckX - 1.1f) - px)
                    val rightWheelDist = abs((truckX + 1.1f) - px)
                    if (leftWheelDist < ph.radius + 0.45f || rightWheelDist < ph.radius + 0.45f) {
                        potholeCooldown = 3.2f
                        potholeJoltTimer = 0.55f
                        speedMps *= 0.88f
                        truckHealthPct = (truckHealthPct - 0.025f * suspProtection).coerceAtLeast(0f)
                        if (hasCargo) {
                            cargoIntegrity = (cargoIntegrity - 0.03f * suspProtection).coerceAtLeast(0.08f)
                        }
                        lastPotholeEvent = true
                        break
                    }
                }
            }
        }

        // Police speed-trap checkpoint detection
        val kmh = abs(speedMps) * 3.6f
        for (cp in policeCheckpoints) {
            if (cp.id !in finedCheckpointIds && abs(truckZ - cp.z) < 12f) {
                if (kmh > cp.speedLimitKmh) {
                    finedCheckpointIds.add(cp.id)
                    totalFinesTomans += 450000
                    lastPoliceFineEvent = true
                }
            }
        }

        val joltKick = if (potholeJoltTimer > 0f) sin(potholeJoltTimer * 34f) * (potholeJoltTimer / 0.55f) else 0f
        val crashKick = if (crashFxTimer > 0f) sin(crashFxTimer * 38f) * (crashFxTimer / 0.45f) else 0f
        val targetPitch = (if (gasPressed && speedMps > 0.5f) -1.6f else if (brakePressed && speedMps > 1f) 2.4f else 0f) + joltKick * 3.8f + crashKick * 4.2f
        val targetRoll = (-steerInput * (abs(speedMps) / 22f).coerceIn(0f, 1f) * 3.8f) + joltKick * 4.5f + crashKick * 5.0f
        bodyPitchDeg = Math3D.smoothDamp(bodyPitchDeg, targetPitch, 9f, dt)
        bodyRollDeg = Math3D.smoothDamp(bodyRollDeg, targetRoll, 9f, dt)
        suspBounceY = sin(simTime * (5f + abs(speedMps) * 0.6f)) * (0.015f + abs(speedMps) * 0.0018f) + joltKick * 0.18f + crashKick * 0.14f

        wheelSpinDeg = (wheelSpinDeg + (speedMps / 0.56f) * 57.2958f * dt) % 360f

        val newGear = when {
            gearMode == GearMode.REVERSE -> 1
            kmh < 18f -> 1
            kmh < 34f -> 2
            kmh < 52f -> 3
            kmh < 70f -> 4
            kmh < 88f -> 5
            else -> 6
        }
        if (newGear != gearNumber && gearMode == GearMode.DRIVE) {
            gearNumber = newGear
            lastGearShiftEvent = true
        }
        val gearBase = (newGear - 1) * 16f
        rpmRatio = ((kmh - gearBase) / 26f + (if (gasPressed) 0.25f else 0.08f)).coerceIn(0.18f, 1.0f)

        if (kmh > 84f && !highSpeedNotified) {
            highSpeedNotified = true
            lastHighSpeedEvent = true
        }
        if (brakePressed && speedMps > 14.5f && brakeVoiceCooldown <= 0f) {
            brakeVoiceCooldown = 14f
            lastHardBrakeEvent = true
        }
        if (fuelPct < 0.24f && !lowFuelNotified) {
            lowFuelNotified = true
            lastLowFuelEvent = true
        } else if (fuelPct > 0.42f) {
            lowFuelNotified = false
        }
        val currentlyNight = isNight
        val inTunnel = RoadSpline.isInTunnel(truckZ)
        if (currentlyNight != prevIsNight) {
            prevIsNight = currentlyNight
            manualHeadlightOverride = false
            if (currentlyNight && !tunnelNightNotified) {
                tunnelNightNotified = true
                lastTunnelNightEvent = true
            }
        }
        if (inTunnel) {
            if (progress.autoHeadlights && !headlightsOn) {
                headlightsOn = true
            }
            if (!tunnelNightNotified) {
                tunnelNightNotified = true
                lastTunnelNightEvent = true
            }
        } else if (progress.autoHeadlights && !manualHeadlightOverride) {
            // Headlights ON strictly at night, OFF in broad daylight
            headlightsOn = currentlyNight
        }

        // Roadside fuel stations auto-refuel zone
        if (isInFuelZone()) {
            if (fuelPct < 0.98f) {
                fuelPct = (fuelPct + dt * 0.48f).coerceAtMost(1f)
                if (!refuelNotified) {
                    refuelNotified = true
                    lastRefuelEvent = true
                }
            }
        } else {
            refuelNotified = false
        }

        // Fail states: Wrecked, Out of fuel, or Time expired
        if (truckHealthPct <= 0.04f) {
            phase = DrivePhase.FAILED
        } else if (fuelPct <= 0f && abs(speedMps) < 0.2f) {
            phase = DrivePhase.FAILED
        } else if (elapsedSec >= contract.timeLimitSec) {
            phase = DrivePhase.FAILED
        }

        // Emit diesel exhaust, tire dust, and dark engine damage smoke if damaged!
        exhaustAccum += dt * (if (gasPressed) 14f else 5f)
        while (exhaustAccum >= 1f) {
            exhaustAccum -= 1f
            emitExhaustPuff(yawRad)
            if (truckHealthPct < 0.70f) {
                emitEngineDamageSmoke(yawRad)
            }
            if (abs(speedMps) > 3.5f) {
                emitTireDust(yawRad)
            }
        }
        // Ambient drifting sunlit desert/valley dust motes
        dustMoteAccum += dt * (if (activeBiome == RouteBiome.KAVIR_DESERT) 18f else 11f)
        while (dustMoteAccum >= 1f) {
            dustMoteAccum -= 1f
            emitAmbientDustMote(yawRad)
        }
    }

    private fun resolveBoxCollision(
        bodyX: Float,
        bodyZ: Float,
        halfBodyW: Float,
        halfBodyL: Float,
        npc: NpcVehicleState,
        npcX: Float,
        halfNpcW: Float,
        halfNpcL: Float,
        yawRad: Float,
        dt: Float,
        suspProtection: Float
    ): Boolean {
        val dx = bodyX - npcX
        val dz = bodyZ - npc.z
        val overlapX = (halfBodyW + halfNpcW) - abs(dx)
        val overlapZ = (halfBodyL + halfNpcL) - abs(dz)
        if (overlapX <= 0f || overlapZ <= 0f) return false

        // Non-penetrating solid separation along minimum penetration axis!
        if (overlapX < overlapZ * 0.85f) {
            val dirX = if (dx >= 0f) 1f else -1f
            truckX += dirX * overlapX * 0.65f
            npc.laneOffset = (npc.laneOffset - dirX * overlapX * 0.45f).coerceIn(-5.6f, 5.6f)
            truckYawDeg += dirX * 1.8f
        } else {
            val dirZ = if (dz >= 0f) 1f else -1f
            truckZ += dirZ * overlapZ * 0.35f
            npc.z -= dirZ * overlapZ * 0.75f
        }

        val relSpeed = abs(speedMps - npc.speed)
        // Impulse exchange & rebound
        if (dz < 0f && speedMps > npc.speed) {
            // Player rear-ended or head-on bumped NPC
            val rebound = if (npc.speed < 0f) -3.5f else npc.speed * 0.5f
            speedMps = Math3D.lerp(speedMps, rebound, 0.72f)
            npc.speed += if (npc.speed < 0f) 6.5f else 5.5f
        } else {
            speedMps *= 0.68f
        }

        npc.crashTimer = 1.6f

        if (bumpCooldown <= 0f && relSpeed > 3.2f) {
            val impactScale = (relSpeed / 18f).coerceIn(0.4f, 1.5f)
            truckHealthPct = (truckHealthPct - 0.11f * impactScale * suspProtection).coerceAtLeast(0f)
            if (hasCargo) {
                cargoIntegrity = (cargoIntegrity - 0.10f * impactScale * suspProtection).coerceAtLeast(0.08f)
            }
            val contactX = (bodyX + npcX) * 0.5f
            val contactZ = (bodyZ + npc.z) * 0.5f
            emitCrashSparks(contactX + sin(yawRad) * 0.5f, truckY + 1.1f, contactZ)
            crashFxTimer = 0.45f
            lastVehicleCrashEvent = true
            lastBumpEvent = true
            bumpCooldown = 0.85f
        }
        if (dt < 0f) return false
        return true
    }

    private fun emitCrashSparks(x: Float, y: Float, z: Float) {
        repeat(10) { i ->
            val p = particles[particleCursor]
            particleCursor = (particleCursor + 1) % particles.size
            p.x = x + (Math.random().toFloat() - 0.5f) * 1.4f
            p.y = y + Math.random().toFloat() * 0.8f
            p.z = z + (Math.random().toFloat() - 0.5f) * 1.4f
            p.vx = (Math.random().toFloat() - 0.5f) * 6.5f
            p.vy = 2.0f + Math.random().toFloat() * 4.5f
            p.vz = (Math.random().toFloat() - 0.5f) * 6.5f
            p.maxLife = 0.65f + Math.random().toFloat() * 0.4f
            p.life = p.maxLife
            if (i % 2 == 0) {
                p.size = 24f
                p.r = 1.0f; p.g = 0.72f; p.b = 0.18f // bright sparks
            } else {
                p.size = 38f
                p.r = 0.22f; p.g = 0.20f; p.b = 0.22f // impact smoke puff
            }
        }
    }

    private fun emitEngineDamageSmoke(yawRad: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        val lz = 2.75f
        p.x = truckX + sin(yawRad) * lz
        p.y = truckY + 2.2f
        p.z = truckZ + cos(yawRad) * lz
        p.vx = (Math.random().toFloat() - 0.5f) * 0.6f
        p.vy = 1.9f + Math.random().toFloat() * 0.9f
        p.vz = (Math.random().toFloat() - 0.5f) * 0.6f
        p.maxLife = 1.05f
        p.life = p.maxLife
        p.size = 26f + (1f - truckHealthPct) * 24f
        val darkness = 0.15f + truckHealthPct * 0.22f
        p.r = darkness; p.g = darkness; p.b = darkness
    }

    private fun emitExhaustPuff(yawRad: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        val side = if (particleCursor % 2 == 0) 1.18f else -1.18f
        val lz = 0.72f
        p.x = truckX + side * cos(yawRad) + lz * sin(yawRad)
        p.y = truckY + 3.95f
        p.z = truckZ - side * sin(yawRad) + lz * cos(yawRad)
        p.vx = (Math.random().toFloat() - 0.5f) * 0.4f
        p.vy = 1.6f + Math.random().toFloat() * 0.8f
        p.vz = (Math.random().toFloat() - 0.5f) * 0.4f
        p.maxLife = if (gasPressed) 1.15f else 0.75f
        p.life = p.maxLife
        p.size = if (gasPressed) 22f else 12f
        p.r = 0.28f; p.g = 0.27f; p.b = 0.30f
    }

    private fun emitTireDust(yawRad: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        val side = if (particleCursor % 2 == 0) 1.12f else -1.12f
        val lz = -2.4f
        p.x = truckX + side * cos(yawRad) + lz * sin(yawRad)
        p.y = truckY + 0.25f
        p.z = truckZ - side * sin(yawRad) + lz * cos(yawRad)
        p.vx = (Math.random().toFloat() - 0.5f) * 0.8f
        p.vy = 0.5f + Math.random().toFloat() * 0.5f
        p.vz = -speedMps * 0.1f
        p.maxLife = 1.05f
        p.life = p.maxLife
        p.size = 26f + (abs(speedMps) / 22f).coerceIn(0f, 1f) * 26f
        p.r = 0.86f; p.g = 0.69f; p.b = 0.48f
    }

    private fun emitAmbientDustMote(yawRad: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        val fwd = 4f + Math.random().toFloat() * 36f
        val lat = (Math.random().toFloat() - 0.5f) * 34f
        val h = 0.35f + Math.random().toFloat() * 4.8f
        p.x = truckX + sin(yawRad) * fwd + cos(yawRad) * lat
        p.y = truckY + h
        p.z = truckZ + cos(yawRad) * fwd - sin(yawRad) * lat
        p.vx = 0.9f + (Math.random().toFloat() - 0.3f) * 1.4f
        p.vy = (Math.random().toFloat() - 0.45f) * 0.35f
        p.vz = -0.5f + (Math.random().toFloat() - 0.5f) * 0.9f
        p.maxLife = 2.4f + Math.random().toFloat() * 1.8f
        p.life = p.maxLife
        p.size = 5.5f + Math.random().toFloat() * 4.0f
        when (activeBiome) {
            RouteBiome.CASPIAN_FOREST -> { p.r = 0.82f; p.g = 0.90f; p.b = 0.84f }
            RouteBiome.KAVIR_DESERT -> { p.r = 0.95f; p.g = 0.80f; p.b = 0.56f }
            else -> { p.r = 0.92f; p.g = 0.78f; p.b = 0.58f }
        }
    }

    fun isInPickupZone(): Boolean =
        phase == DrivePhase.APPROACHING_PICKUP && abs(truckZ - 20f) < 16f

    fun isInDeliveryZone(): Boolean {
        val len = activeContract?.routeLengthMeters ?: 1450f
        return phase == DrivePhase.HAULING && abs(truckZ - len) < 18f
    }

    fun isInFuelZone(): Boolean =
        fuelStations.any { abs(truckZ - it) < 15f }

    fun isNearPoliceCheckpoint(): Boolean =
        policeCheckpoints.any { truckZ in (it.z - 80f)..(it.z + 12f) }

    fun snapshotHud(): HudTelemetry {
        val contract = activeContract
        val len = contract?.routeLengthMeters ?: 1450f
        val limit = contract?.timeLimitSec ?: 230
        val distRem = if (phase == DrivePhase.APPROACHING_PICKUP) {
            (20f - truckZ).coerceAtLeast(0f).toInt()
        } else {
            (len - truckZ).coerceAtLeast(0f).toInt()
        }
        val prog = (truckZ / len).coerceIn(0f, 1f)
        return HudTelemetry(
            speedKmh = (abs(speedMps) * 3.6f).toInt(),
            rpmRatio = rpmRatio,
            gearNumber = gearNumber,
            gearMode = gearMode,
            fuelPct = fuelPct,
            cargoIntegrityPct = cargoIntegrity,
            truckHealthPct = truckHealthPct,
            distanceRemainingMeters = distRem,
            routeProgress = prog,
            elapsedSec = elapsedSec.toInt(),
            timeRemainingSec = (limit - elapsedSec.toInt()).coerceAtLeast(0),
            headlightsOn = headlightsOn,
            inPickupZone = isInPickupZone(),
            inDeliveryZone = isInDeliveryZone(),
            inFuelZone = isInFuelZone(),
            nearPoliceCheckpoint = isNearPoliceCheckpoint(),
            loadingProgress = loadingProgress,
            phase = phase,
            cameraMode = cameraMode
        )
    }
}
