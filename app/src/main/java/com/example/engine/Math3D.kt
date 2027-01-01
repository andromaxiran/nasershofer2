package com.example.engine

import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
}

object Math3D {
    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    fun smoothDamp(current: Float, target: Float, factor: Float, dt: Float): Float {
        val alpha = 1f - kotlin.math.exp((-factor * dt).toDouble()).toFloat()
        return current + (target - current) * alpha
    }

    fun angleDiffRad(from: Float, to: Float): Float {
        var d = (to - from) % (2f * Math.PI.toFloat())
        if (d > Math.PI.toFloat()) d -= 2f * Math.PI.toFloat()
        if (d < -Math.PI.toFloat()) d += 2f * Math.PI.toFloat()
        return d
    }

    fun colorToRgb(argb: Int): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return Triple(r, g, b)
    }

    fun setIdentity(m: FloatArray) = Matrix.setIdentityM(m, 0)

    fun translate(m: FloatArray, x: Float, y: Float, z: Float) =
        Matrix.translateM(m, 0, x, y, z)

    fun rotateY(m: FloatArray, deg: Float) =
        Matrix.rotateM(m, 0, deg, 0f, 1f, 0f)

    fun rotateX(m: FloatArray, deg: Float) =
        Matrix.rotateM(m, 0, deg, 1f, 0f, 0f)

    fun rotateZ(m: FloatArray, deg: Float) =
        Matrix.rotateM(m, 0, deg, 0f, 0f, 1f)

    fun scale(m: FloatArray, sx: Float, sy: Float, sz: Float) =
        Matrix.scaleM(m, 0, sx, sy, sz)
}

/**
 * Deterministic spline highway math shared identically between WorldBuilder,
 * TruckPhysicsEngine, NPC traffic, and camera look-ahead.
 * Road travels predominantly along +Z with gentle scenic Iranian S-curves and elevation waves.
 */
object RoadSpline {
    const val ROAD_HALF_WIDTH = 8.8f
    const val GUARDRAIL_OFFSET = 10.2f

    fun centerX(z: Float, biomeSeed: Float = 1f): Float {
        val s = z * 0.0068f
        return sin(s + biomeSeed * 0.7f) * 26f +
            sin(s * 2.15f + biomeSeed * 1.9f) * 9.5f
    }

    fun elevationY(z: Float, biomeSeed: Float = 1f): Float {
        val s = z * 0.0052f
        val baseHill = (sin(s - 0.5f + biomeSeed * 0.4f) + 1f) * 3.8f
        if (z in 240f..360f) {
            // Smooth S-curve transition onto and off the elevated viaduct deck
            val flatY = 9.5f
            val rawBlend = when {
                z < 264f -> (z - 240f) / 24f
                z > 336f -> (360f - z) / 24f
                else -> 1f
            }.coerceIn(0f, 1f)
            val smooth = rawBlend * rawBlend * (3f - 2f * rawBlend)
            return lerpSimple(baseHill, flatY, smooth)
        }
        return baseHill
    }

    private fun lerpSimple(a: Float, b: Float, t: Float) = a + (b - a) * t.coerceIn(0f, 1f)

    fun tangent(z: Float, biomeSeed: Float = 1f): Vec3 {
        val dz = 1.0f
        val dx = centerX(z + dz, biomeSeed) - centerX(z - dz, biomeSeed)
        val dy = elevationY(z + dz, biomeSeed) - elevationY(z - dz, biomeSeed)
        return Vec3(dx, dy, 2f * dz).normalized()
    }

    fun yawDeg(z: Float, biomeSeed: Float = 1f): Float {
        val t = tangent(z, biomeSeed)
        return Math.toDegrees(atan2(t.x.toDouble(), t.z.toDouble())).toFloat()
    }

    fun isOnViaduct(z: Float): Boolean = z in 246f..354f
    fun isInTunnel(z: Float): Boolean = z in 455f..510f

    fun distanceToRoad(x: Float, z: Float, biomeSeed: Float = 1f): Float =
        abs(x - centerX(z, biomeSeed))

    fun potholesForRoute(routeLength: Float, biomeSeed: Float): List<RoadPothole> {
        val list = mutableListOf<RoadPothole>()
        var z = 68f
        var idx = 0
        while (z < routeLength - 45f) {
            if (!isOnViaduct(z) && !isInTunnel(z)) {
                val pattern = sin(z * 0.137f + biomeSeed * 2.1f)
                val lane = when {
                    pattern > 0.35f -> 3.6f + (idx % 3) * 0.65f
                    pattern < -0.35f -> -3.6f - (idx % 3) * 0.65f
                    else -> if (idx % 2 == 0) 1.0f else -1.0f
                }
                val radius = 1.15f + (idx % 3) * 0.22f
                list.add(RoadPothole(z = z, laneOffset = lane, radius = radius))
            }
            z += 72f + ((idx * 19) % 31)
            idx++
        }
        return list
    }

    fun fuelStationsForRoute(routeLength: Float): List<Float> {
        val list = mutableListOf<Float>()
        val z1 = (routeLength * 0.34f).coerceIn(220f, routeLength - 220f)
        list.add(z1)
        if (routeLength > 1400f) {
            val z2 = (routeLength * 0.69f).coerceIn(z1 + 350f, routeLength - 180f)
            list.add(z2)
        }
        return list
    }

    fun policeCheckpointsForRoute(routeLength: Float): List<PoliceCheckpoint> {
        val list = mutableListOf<PoliceCheckpoint>()
        val ratios = if (routeLength > 2100f) listOf(0.24f, 0.56f, 0.84f) else listOf(0.28f, 0.68f)
        ratios.forEachIndexed { idx, r ->
            val z = (routeLength * r).coerceIn(160f, routeLength - 130f)
            if (!isOnViaduct(z) && !isInTunnel(z)) {
                list.add(PoliceCheckpoint(id = idx, z = z, speedLimitKmh = 78))
            }
        }
        return list
    }

    fun signPlacementsForRoute(routeLength: Float, biomeSeed: Float): List<WorldSignPlacement> {
        val signs = mutableListOf<WorldSignPlacement>()

        // Overhead highway gantries with Persian directional boards
        val gantryKinds = listOf(
            SignKind.HIGHWAY_TEHRAN,
            SignKind.ZAGROS_HEAVY_GEAR,
            SignKind.TERMINAL_WELCOME
        )
        val gantryZs = listOf(
            135f,
            (routeLength * 0.48f).coerceAtLeast(385f),
            (routeLength - 95f).coerceAtLeast(520f)
        )
        gantryZs.forEachIndexed { idx, gz ->
            if (gz < routeLength + 30f) {
                val gx = centerX(gz, biomeSeed)
                val gy = elevationY(gz, biomeSeed)
                val yaw = yawDeg(gz, biomeSeed)
                signs.add(
                    WorldSignPlacement(
                        z = gz,
                        x = gx,
                        y = gy + 8.3f,
                        width = 8.4f,
                        height = 3.0f,
                        kind = gantryKinds[idx % gantryKinds.size],
                        yawDeg = yaw
                    )
                )
            }
        }

        // Roadside speed & caution signs on the right shoulder (-X), slightly angled toward traffic
        val roadsideZs = listOf(95f, 310f, 640f, 960f, 1320f, 1740f, 2240f, 2720f)
        roadsideZs.forEachIndexed { idx, rz ->
            if (rz < routeLength - 120f && !isOnViaduct(rz) && !isInTunnel(rz)) {
                val rx = centerX(rz, biomeSeed) - 12.0f
                val ry = elevationY(rz, biomeSeed) + 3.05f
                val kind = if (idx % 2 == 0) SignKind.SLOW_DOWN_CURVE else SignKind.SPEED_LIMIT_75
                signs.add(
                    WorldSignPlacement(
                        z = rz,
                        x = rx,
                        y = ry,
                        width = 3.5f,
                        height = 1.75f,
                        kind = kind,
                        yawDeg = yawDeg(rz, biomeSeed) - 8f
                    )
                )
            }
        }

        // Fuel ahead signs 75m before each fuel station
        for (fz in fuelStationsForRoute(routeLength)) {
            val sz = fz - 75f
            if (sz > 60f) {
                signs.add(
                    WorldSignPlacement(
                        z = sz,
                        x = centerX(sz, biomeSeed) - 12.0f,
                        y = elevationY(sz, biomeSeed) + 3.05f,
                        width = 3.6f,
                        height = 1.8f,
                        kind = SignKind.FUEL_AHEAD,
                        yawDeg = yawDeg(sz, biomeSeed) - 8f
                    )
                )
            }
        }

        // Police speed check warning signs 65m before each checkpoint
        for (cp in policeCheckpointsForRoute(routeLength)) {
            val sz = cp.z - 65f
            if (sz > 60f) {
                signs.add(
                    WorldSignPlacement(
                        z = sz,
                        x = centerX(sz, biomeSeed) - 12.0f,
                        y = elevationY(sz, biomeSeed) + 3.10f,
                        width = 3.6f,
                        height = 1.8f,
                        kind = SignKind.POLICE_RADAR,
                        yawDeg = yawDeg(sz, biomeSeed) - 8f
                    )
                )
            }
        }

        return signs
    }
}

data class RoadPothole(
    val z: Float,
    val laneOffset: Float,
    val radius: Float
)

data class PoliceCheckpoint(
    val id: Int,
    val z: Float,
    val speedLimitKmh: Int = 78
)
