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
import kotlin.math.sqrt

data class NpcVehicleState(
    var z: Float,
    var laneOffset: Float,
    var speed: Float,
    val isTruck: Boolean,
    var headingDeg: Float = 0f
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
 * Pure simulation engine handling articulated heavy-truck driving physics, suspension roll/pitch,
 * trailer kingpin yaw, NPC traffic, pickup/delivery zones, fuel consumption, and particle emitters.
 */
class TruckPhysicsEngine {

    // Live control inputs written from Compose touch UI
    @Volatile var gasPressed = false
    @Volatile var brakePressed = false
    @Volatile var steerInput = 0f // -1 (right) .. +1 (left) in right-handed +Z forward view
    @Volatile var gearMode = GearMode.DRIVE
    @Volatile var headlightsOn = true
    @Volatile var cameraMode = CameraMode.CHASE
    @Volatile var isPaused = false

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

    // Gameplay metrics
    var fuelPct = 1f
    var cargoIntegrity = 1f
    var elapsedSec = 0f
    var loadingProgress = 0f
    var phase = DrivePhase.APPROACHING_PICKUP
    var hasCargo = false
    var activeContract: CargoContract? = null
    var activeBiome: RouteBiome = RouteBiome.ZAGROS_PASS

    // Animation state for Naser outside the truck
    @Volatile var naserOutOfCab = false
    var naserWalkTime = 0f
    var naserWaving = false

    // Cooldowns & event flags consumed by Renderer/ViewModel
    private var bumpCooldown = 0f
    private var potholeCooldown = 0f
    private var potholeJoltTimer = 0f
    private var refuelNotified = false
    private var lowFuelNotified = false
    private var brakeVoiceCooldown = 0f
    private var tunnelNightNotified = false
    var lastBumpEvent = false
    var lastPotholeEvent = false
    var lastGearShiftEvent = false
    var lastRefuelEvent = false
    var lastHighSpeedEvent = false
    var lastLowFuelEvent = false
    var lastHardBrakeEvent = false
    var lastTunnelNightEvent = false
    private var highSpeedNotified = false

    val npcVehicles = mutableListOf<NpcVehicleState>()
    var potholes = emptyList<RoadPothole>()
    val particles = Array(48) { Particle() }
    private var particleCursor = 0
    private var exhaustAccum = 0f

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
        hasCargo = true
        naserOutOfCab = true
        naserWaving = true
        populateNpcTraffic(560f)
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
        bodyPitchDeg = 0f
        bodyRollDeg = 0f
        potholeCooldown = 0f
        potholeJoltTimer = 0f
        potholes = RoadSpline.potholesForRoute(contract.routeLengthMeters, biomeSeed)
        populateNpcTraffic(contract.routeLengthMeters)
    }

    private fun populateNpcTraffic(routeLen: Float) {
        npcVehicles.clear()
        val count = 10
        for (i in 0 until count) {
            val z = 70f + i * ((routeLen + 40f) / count)
            val oncoming = i % 2 == 0
            // Iranian right-hand traffic: screen RIGHT is -X (going +Z), screen LEFT is +X (oncoming -Z)
            npcVehicles.add(
                NpcVehicleState(
                    z = z,
                    laneOffset = if (oncoming) 3.4f else -3.4f,
                    speed = if (oncoming) -12.5f else 9.0f,
                    isTruck = i % 3 == 0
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
        lastPotholeEvent = false
        lastGearShiftEvent = false
        lastRefuelEvent = false
        lastHighSpeedEvent = false
        lastLowFuelEvent = false
        lastHardBrakeEvent = false
        lastTunnelNightEvent = false

        if (bumpCooldown > 0f) bumpCooldown -= dt
        if (potholeCooldown > 0f) potholeCooldown -= dt
        if (potholeJoltTimer > 0f) potholeJoltTimer = (potholeJoltTimer - dt).coerceAtLeast(0f)
        if (brakeVoiceCooldown > 0f) brakeVoiceCooldown -= dt

        // Update ambient particles
        for (p in particles) {
            if (p.life > 0f) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                p.vy += 0.45f * dt
                p.life -= dt
            }
        }

        if (!isGameplayActive) {
            // Subtle idle engine breathing in showcase/garage
            suspBounceY = sin(simTime * 5.2f) * 0.014f
            return
        }

        if (isPaused || phase == DrivePhase.COMPLETED || phase == DrivePhase.FAILED) return

        // Handle animated loading / unloading sequences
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
        if (abs(speedMps) > 0.35f) {
            naserOutOfCab = false
        }

        val contract = activeContract ?: return
        val weightFactor = if (hasCargo) (1f + contract.weightTons / 90f) else 1f
        val enginePower = (1.0f + (progress.engineLevel - 1) * 0.16f) / weightFactor
        val brakePower = 1.0f + (progress.brakesLevel - 1) * 0.22f
        val suspProtection = 1.0f - (progress.suspensionLevel - 1) * 0.14f
        val fuelEfficiency = 1.0f - (progress.fuelLevel - 1) * 0.13f

        val maxForwardMps = 27.5f + (progress.engineLevel - 1) * 3.2f
        val maxReverseMps = 9.5f

        var accel = 0f
        if (gasPressed && fuelPct > 0.001f) {
            when (gearMode) {
                GearMode.DRIVE -> accel = 9.8f * enginePower
                GearMode.REVERSE -> accel = -6.2f * enginePower
                GearMode.NEUTRAL -> accel = 0f
            }
            fuelPct = (fuelPct - dt * 0.0062f * fuelEfficiency * weightFactor).coerceAtLeast(0f)
        } else {
            fuelPct = (fuelPct - dt * 0.0007f * fuelEfficiency).coerceAtLeast(0f)
        }

        if (brakePressed) {
            val decel = 15.5f * brakePower
            speedMps = when {
                speedMps > 0.25f -> (speedMps - decel * dt).coerceAtLeast(0f)
                speedMps < -0.25f -> (speedMps + decel * dt).coerceAtMost(0f)
                else -> 0f
            }
        } else {
            // Natural rolling drag + engine braking
            val drag = 0.22f * speedMps + (if (!gasPressed) 1.35f * kotlin.math.sign(speedMps) else 0f)
            val prevSign = kotlin.math.sign(speedMps)
            speedMps += (accel - drag) * dt
            if (!gasPressed && abs(speedMps) < 0.12f && prevSign != 0f) speedMps = 0f
        }

        speedMps = speedMps.coerceIn(-maxReverseMps, maxForwardMps)

        // Speed-sensitive smooth steering
        val steerTarget = steerInput * 30f
        steerVisualDeg = Math3D.smoothDamp(steerVisualDeg, steerTarget, 10f, dt)
        val speedRatio = (abs(speedMps) / 14f).coerceIn(0f, 1.0f)
        val turnRate = steerInput * (34f - speedRatio * 14f) * (if (speedMps >= -0.1f) 1f else -1f) *
            (abs(speedMps) / 5.5f).coerceIn(0f, 1f)
        truckYawDeg += turnRate * dt

        // Move tractor forward
        val yawRad = Math.toRadians(truckYawDeg.toDouble()).toFloat()
        truckX += sin(yawRad) * speedMps * dt
        truckZ += cos(yawRad) * speedMps * dt
        truckZ = truckZ.coerceIn(-12f, contract.routeLengthMeters + 35f)

        // Follow spline road elevation smoothly
        val targetY = RoadSpline.elevationY(truckZ, biomeSeed)
        truckY = Math3D.smoothDamp(truckY, targetY, 12f, dt)

        // Articulated trailer hitch yaw smoothly follows tractor yaw
        val trailerFollowRate = 2.4f + abs(speedMps) * 0.16f
        val diffRad = Math3D.angleDiffRad(
            Math.toRadians(trailerYawDeg.toDouble()).toFloat(),
            yawRad
        )
        trailerYawDeg += Math.toDegrees((diffRad * (trailerFollowRate * dt).coerceAtMost(0.45f)).toDouble()).toFloat()

        // Guardrail boundary collision & cargo integrity feedback
        val roadCenter = RoadSpline.centerX(truckZ, biomeSeed)
        val maxOffset = RoadSpline.GUARDRAIL_OFFSET - 1.55f
        val offset = truckX - roadCenter
        if (abs(offset) > maxOffset) {
            truckX = roadCenter + maxOffset * kotlin.math.sign(offset)
            val roadYaw = RoadSpline.yawDeg(truckZ, biomeSeed)
            truckYawDeg = Math3D.smoothDamp(truckYawDeg, roadYaw, 5f, dt)
            if (abs(speedMps) > 4f && bumpCooldown <= 0f) {
                speedMps *= 0.68f
                if (hasCargo) {
                    cargoIntegrity = (cargoIntegrity - 0.06f * suspProtection).coerceAtLeast(0.1f)
                }
                lastBumpEvent = true
                bumpCooldown = 0.7f
            }
        }

        // NPC Traffic update & collision check
        val maxRoadZ = contract.routeLengthMeters + 90f
        for (npc in npcVehicles) {
            npc.z += npc.speed * dt
            if (npc.z > maxRoadZ) npc.z = -30f
            if (npc.z < -40f) npc.z = maxRoadZ
            npc.headingDeg = RoadSpline.yawDeg(npc.z, biomeSeed) + (if (npc.speed < 0) 180f else 0f)

            val nx = RoadSpline.centerX(npc.z, biomeSeed) + npc.laneOffset
            val dx = truckX - nx
            val dz = truckZ - npc.z
            val hitDist = if (npc.isTruck) 3.8f else 3.1f
            if (abs(dx) < 2.2f && abs(dz) < hitDist && bumpCooldown <= 0f) {
                speedMps *= 0.42f
                truckX += (if (dx >= 0f) 1.2f else -1.2f)
                if (hasCargo) {
                    cargoIntegrity = (cargoIntegrity - 0.11f * suspProtection).coerceAtLeast(0.08f)
                }
                lastBumpEvent = true
                bumpCooldown = 1.0f
            }
        }

        // Pothole wheel hit detection!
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
                        if (hasCargo) {
                            cargoIntegrity = (cargoIntegrity - 0.03f * suspProtection).coerceAtLeast(0.1f)
                        }
                        lastPotholeEvent = true
                        break
                    }
                }
            }
        }

        // Suspension pitch/roll & diesel engine bounce feel!
        val joltKick = if (potholeJoltTimer > 0f) sin(potholeJoltTimer * 34f) * (potholeJoltTimer / 0.55f) else 0f
        val targetPitch = (if (gasPressed && speedMps > 0.5f) -1.6f else if (brakePressed && speedMps > 1f) 2.4f else 0f) + joltKick * 3.8f
        val targetRoll = (-steerInput * (abs(speedMps) / 22f).coerceIn(0f, 1f) * 3.8f) + joltKick * 4.5f
        bodyPitchDeg = Math3D.smoothDamp(bodyPitchDeg, targetPitch, 9f, dt)
        bodyRollDeg = Math3D.smoothDamp(bodyRollDeg, targetRoll, 9f, dt)
        suspBounceY = sin(simTime * (5f + abs(speedMps) * 0.6f)) * (0.015f + abs(speedMps) * 0.0018f) + joltKick * 0.18f

        // Wheel spin angle
        wheelSpinDeg = (wheelSpinDeg + (speedMps / 0.56f) * 57.2958f * dt) % 360f

        // Gear & RPM curve
        val kmh = abs(speedMps) * 3.6f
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
        if (!tunnelNightNotified && RoadSpline.isInTunnel(truckZ)) {
            tunnelNightNotified = true
            lastTunnelNightEvent = true
        }

        // Roadside fuel station auto-refuel zone
        val fuelZ = (contract.routeLengthMeters * 0.44f).coerceIn(190f, 380f)
        if (abs(truckZ - fuelZ) < 12f && fuelPct < 0.96f) {
            fuelPct = (fuelPct + dt * 0.45f).coerceAtMost(1f)
            if (!refuelNotified) {
                refuelNotified = true
                lastRefuelEvent = true
            }
        }

        // Fail states: Out of fuel or Time expired
        if (fuelPct <= 0f && abs(speedMps) < 0.2f) {
            phase = DrivePhase.FAILED
        } else if (elapsedSec >= contract.timeLimitSec) {
            phase = DrivePhase.FAILED
        }

        // Emit diesel exhaust puffs & warm road dust particles
        exhaustAccum += dt * (if (gasPressed) 14f else 4f)
        while (exhaustAccum >= 1f) {
            exhaustAccum -= 1f
            emitExhaustPuff(yawRad)
            if (abs(speedMps) > 5f) {
                emitTireDust(yawRad)
            }
        }
    }

    private fun emitExhaustPuff(yawRad: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        val side = if (particleCursor % 2 == 0) 1.18f else -1.18f
        val lx = side
        val lz = 0.72f
        p.x = truckX + lx * cos(yawRad) + lz * sin(yawRad)
        p.y = truckY + 3.95f
        p.z = truckZ - lx * sin(yawRad) + lz * cos(yawRad)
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
        p.maxLife = 0.85f
        p.life = p.maxLife
        p.size = 28f
        p.r = 0.86f; p.g = 0.68f; p.b = 0.46f
    }

    fun isInPickupZone(): Boolean =
        phase == DrivePhase.APPROACHING_PICKUP && abs(truckZ - 20f) < 16f

    fun isInDeliveryZone(): Boolean {
        val len = activeContract?.routeLengthMeters ?: 520f
        return phase == DrivePhase.HAULING && abs(truckZ - len) < 18f
    }

    fun isInFuelZone(): Boolean {
        val len = activeContract?.routeLengthMeters ?: 520f
        val fuelZ = (len * 0.44f).coerceIn(190f, 380f)
        return abs(truckZ - fuelZ) < 14f
    }

    fun snapshotHud(): HudTelemetry {
        val contract = activeContract
        val len = contract?.routeLengthMeters ?: 520f
        val limit = contract?.timeLimitSec ?: 150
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
            distanceRemainingMeters = distRem,
            routeProgress = prog,
            elapsedSec = elapsedSec.toInt(),
            timeRemainingSec = (limit - elapsedSec.toInt()).coerceAtLeast(0),
            headlightsOn = headlightsOn,
            inPickupZone = isInPickupZone(),
            inDeliveryZone = isInDeliveryZone(),
            inFuelZone = isInFuelZone(),
            loadingProgress = loadingProgress,
            phase = phase,
            cameraMode = cameraMode
        )
    }
}
