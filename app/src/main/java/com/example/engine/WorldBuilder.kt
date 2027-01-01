package com.example.engine

import com.example.data.RouteBiome
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class NpcVehicleType {
    PRIDE,
    PAYKAN,
    PEUGEOT,
    NISSAN_BLUE,
    POLICE
}

data class BystanderPlacement(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val isPolice: Boolean
)

class WorldAssets(
    val staticWorldMesh: GpuMesh,
    val npcMeshes: Map<NpcVehicleType, GpuMesh>,
    val cloudMesh: GpuMesh,
    val birdMesh: GpuMesh,
    val beaconRingMesh: GpuMesh,
    val skyDomeMesh: GpuMesh,
    val garageFloorMesh: GpuMesh,
    val headlightGlowMesh: GpuMesh,
    val signs: List<WorldSignPlacement>,
    val checkpoints: List<PoliceCheckpoint>,
    val bystanders: List<BystanderPlacement>
) {
    fun meshFor(type: NpcVehicleType): GpuMesh =
        npcMeshes[type] ?: npcMeshes.values.first()

    fun release() {
        staticWorldMesh.release()
        npcMeshes.values.forEach { it.release() }
        cloudMesh.release()
        birdMesh.release()
        beaconRingMesh.release()
        skyDomeMesh.release()
        garageFloorMesh.release()
        headlightGlowMesh.release()
    }
}

object WorldBuilder {

    fun buildForBiome(biome: RouteBiome, routeLength: Float): WorldAssets {
        val seed = biome.ordinal.toFloat() + 1.3f
        val rng = Random(biome.ordinal * 777 + 42)
        val m = MeshBuilder()

        val zStart = -80f
        val zEnd = routeLength + 170f
        val step = 6.0f

        val asphaltColor = if (biome == RouteBiome.CASPIAN_FOREST) 0xFF282D34.toInt() else 0xFF33313A.toInt()
        val shoulderColor = when (biome) {
            RouteBiome.CASPIAN_FOREST -> 0xFF4F4639.toInt()
            RouteBiome.KAVIR_DESERT -> 0xFFB88D56.toInt()
            else -> 0xFF8C6B4A.toInt()
        }
        val guardrailColor = 0xFFC6CCD4.toInt()
        val lineWhite = 0xFFF4F1E8.toInt()
        val lineYellow = 0xFFFFB830.toInt()
        val curbColor = 0xFF474C57.toInt()
        val signs = RoadSpline.signPlacementsForRoute(routeLength, seed)
        val roadsideSignBoxes = signs.filter { it.width <= 6f }

        fun nearRoadsideSign(px: Float, pz: Float): Boolean =
            roadsideSignBoxes.any { abs(pz - it.z) < 9.5f && abs(px - it.x) < 5.5f }

        var z = zStart
        var segIdx = 0
        while (z < zEnd) {
            val z1 = z + step
            val x0 = RoadSpline.centerX(z, seed)
            val y0 = RoadSpline.elevationY(z, seed)
            val x1 = RoadSpline.centerX(z1, seed)
            val y1 = RoadSpline.elevationY(z1, seed)
            val hw = RoadSpline.ROAD_HALF_WIDTH
            val sw = hw + 2.4f

            val up = Vec3(0f, 1f, 0f)
            m.quad(
                Vec3(x0 - hw, y0, z), Vec3(x1 - hw, y1, z1),
                Vec3(x1 + hw, y1, z1), Vec3(x0 + hw, y0, z),
                Math3D.colorToRgb(asphaltColor),
                metallic = if (biome == RouteBiome.CASPIAN_FOREST) 0.35f else 0.08f,
                roughness = if (biome == RouteBiome.CASPIAN_FOREST) 0.32f else 0.78f,
                detailType = 1f,
                customNormal = up
            )

            for (side in listOf(-1f, 1f)) {
                val inner0 = x0 + side * hw
                val outer0 = x0 + side * sw
                val inner1 = x1 + side * hw
                val outer1 = x1 + side * sw
                if (side > 0) {
                    m.quad(
                        Vec3(inner0, y0 - 0.04f, z), Vec3(inner1, y1 - 0.04f, z1),
                        Vec3(outer1, y1 - 0.25f, z1), Vec3(outer0, y0 - 0.25f, z),
                        Math3D.colorToRgb(shoulderColor), roughness = 0.9f, detailType = 2f
                    )
                } else {
                    m.quad(
                        Vec3(outer0, y0 - 0.25f, z), Vec3(outer1, y1 - 0.25f, z1),
                        Vec3(inner1, y1 - 0.04f, z1), Vec3(inner0, y0 - 0.04f, z),
                        Math3D.colorToRgb(shoulderColor), roughness = 0.9f, detailType = 2f
                    )
                }
                val lx = x0 + side * (hw - 0.45f)
                val lx1 = x1 + side * (hw - 0.45f)
                m.quad(
                    Vec3(lx - 0.14f, y0 + 0.04f, z), Vec3(lx1 - 0.14f, y1 + 0.04f, z1),
                    Vec3(lx1 + 0.14f, y1 + 0.04f, z1), Vec3(lx + 0.14f, y0 + 0.04f, z),
                    Math3D.colorToRgb(lineYellow), emissive = 0.08f, roughness = 0.55f, customNormal = up
                )
            }

            if (segIdx % 2 == 0) {
                m.quad(
                    Vec3(x0 - 0.16f, y0 + 0.045f, z + 0.6f), Vec3(x1 - 0.16f, y1 + 0.045f, z1 - 0.6f),
                    Vec3(x1 + 0.16f, y1 + 0.045f, z1 - 0.6f), Vec3(x0 + 0.16f, y0 + 0.045f, z + 0.6f),
                    Math3D.colorToRgb(lineWhite), roughness = 0.5f, customNormal = up
                )
                // Glowing highway cat-eye studs (چشم گربه‌ای) along center & shoulders
                m.addBox(x0, y0 + 0.045f, z + 0.25f, 0.18f, 0.04f, 0.18f, 0xFFFFF0C2.toInt(), emissive = 1.25f, detailType = 3f)
                m.addBox(x0 - hw + 0.45f, y0 + 0.045f, z + 0.25f, 0.15f, 0.04f, 0.15f, 0xFFFFB830.toInt(), emissive = 1.1f, detailType = 3f)
                m.addBox(x0 + hw - 0.45f, y0 + 0.045f, z + 0.25f, 0.15f, 0.04f, 0.15f, 0xFFFF4D4D.toInt(), emissive = 1.1f, detailType = 3f)
            }

            val gr = RoadSpline.GUARDRAIL_OFFSET
            for (side in listOf(-1f, 1f)) {
                val gx0 = x0 + side * gr
                val gx1 = x1 + side * gr
                val railMidX = (gx0 + gx1) * 0.5f
                val railMidY = (y0 + y1) * 0.5f + 0.68f
                m.addBox(railMidX, railMidY, z + step * 0.5f, 0.22f, 0.24f, step + 0.2f, guardrailColor, metallic = 0.72f, roughness = 0.36f)
                if (segIdx % 2 == 0) {
                    m.addBox(gx0, y0 + 0.4f, z, 0.16f, 0.9f, 0.16f, 0xFF4A4F5C.toInt(), metallic = 0.5f, roughness = 0.55f)
                    val reflCol = if (side > 0) 0xFFFF5252.toInt() else 0xFFFFB830.toInt()
                    m.addBox(gx0 - side * 0.12f, y0 + 0.78f, z, 0.06f, 0.16f, 0.18f, reflCol, emissive = 0.85f, detailType = 3f)
                }
            }

            val viaduct = RoadSpline.isOnViaduct(z)
            if (viaduct) {
                // Spline-following bridge deck girder & concrete side parapets (zero road protrusion!)
                val deckSoffitColor = 0xFF8C7258.toInt()
                val parapetColor = 0xFFD0C9BD.toInt()
                val bW = hw + 2.45f
                // Left & right vertical bridge girder side faces
                m.quad(
                    Vec3(x0 + bW, y0 - 0.14f, z), Vec3(x1 + bW, y1 - 0.14f, z1),
                    Vec3(x1 + bW, y1 - 1.05f, z1), Vec3(x0 + bW, y0 - 1.05f, z),
                    Math3D.colorToRgb(deckSoffitColor), roughness = 0.85f, detailType = 2f
                )
                m.quad(
                    Vec3(x0 - bW, y0 - 1.05f, z), Vec3(x1 - bW, y1 - 1.05f, z1),
                    Vec3(x1 - bW, y1 - 0.14f, z1), Vec3(x0 - bW, y0 - 0.14f, z),
                    Math3D.colorToRgb(deckSoffitColor), roughness = 0.85f, detailType = 2f
                )
                // Raised concrete side parapet curbs along viaduct edges
                for (side in listOf(-1f, 1f)) {
                    val px0 = x0 + side * (RoadSpline.GUARDRAIL_OFFSET + 0.55f)
                    val px1 = x1 + side * (RoadSpline.GUARDRAIL_OFFSET + 0.55f)
                    m.quad(
                        Vec3(px0, y0 - 0.05f, z), Vec3(px1, y1 - 0.05f, z1),
                        Vec3(px1, y1 + 0.88f, z1), Vec3(px0, y0 + 0.88f, z),
                        Math3D.colorToRgb(parapetColor), roughness = 0.72f
                    )
                }
            } else {
                // Crisp asphalt curb trim & roadside kilometer posts
                for (side in listOf(-1f, 1f)) {
                    val cx0 = x0 + side * (hw + 0.12f)
                    val cx1 = x1 + side * (hw + 0.12f)
                    m.quad(
                        Vec3(cx0, y0 + 0.03f, z), Vec3(cx1, y1 + 0.03f, z1),
                        Vec3(cx1 + side * 0.22f, y1 - 0.04f, z1), Vec3(cx0 + side * 0.22f, y0 - 0.04f, z),
                        Math3D.colorToRgb(curbColor), roughness = 0.75f
                    )
                }
                if (segIdx % 14 == 0) {
                    val bx = x0 - (RoadSpline.GUARDRAIL_OFFSET + 1.05f)
                    m.addBox(bx, y0 + 0.48f, z, 0.24f, 0.96f, 0.24f, 0xFFF4EFE8.toInt(), roughness = 0.5f)
                    m.addBox(bx, y0 + 0.82f, z, 0.26f, 0.20f, 0.26f, 0xFFFF6D00.toInt(), emissive = 0.55f, detailType = 3f)
                }
            }

            val valleyDrop0 = valleyDropAt(z)
            val valleyDrop1 = valleyDropAt(z1)
            val ridgeBoost = when (biome) {
                RouteBiome.ZAGROS_PASS -> 1.32f
                RouteBiome.CASPIAN_FOREST -> 1.18f
                RouteBiome.ISFAHAN_TERMINAL -> 0.88f
                RouteBiome.SHIRAZ_VILLAGE -> 0.96f
                RouteBiome.KAVIR_DESERT -> 0.72f
            }
            for (side in listOf(-1f, 1f)) {
                val tCol = if (segIdx % 2 == 0) biome.terrainColor else biome.terrainAltColor
                val dists = floatArrayOf(sw, sw + 8.5f, 36f, 80f, 150f, 240f)
                val pts0 = Array(6) { idx ->
                    val d = dists[idx]
                    val px = x0 + side * d
                    val py = terrainSurfaceY(z, y0, d, side, valleyDrop0, seed, ridgeBoost)
                    Vec3(px, py, z)
                }
                val pts1 = Array(6) { idx ->
                    val d = dists[idx]
                    val px = x1 + side * d
                    val py = terrainSurfaceY(z1, y1, d, side, valleyDrop1, seed, ridgeBoost)
                    Vec3(px, py, z1)
                }
                for (strip in 0 until 5) {
                    val col = when {
                        strip <= 1 -> Math3D.colorToRgb(tCol)
                        strip == 2 -> Math3D.colorToRgb(biome.terrainAltColor)
                        else -> Math3D.colorToRgb(biome.mountainColor)
                    }
                    if (side > 0) {
                        m.quad(pts0[strip], pts1[strip], pts1[strip + 1], pts0[strip + 1], col, roughness = 0.95f, detailType = 2f)
                    } else {
                        m.quad(pts0[strip + 1], pts1[strip + 1], pts1[strip], pts0[strip], col, roughness = 0.95f, detailType = 2f)
                    }
                }
            }

            // Lightweight procedural grass blade tufts & bushes cleanly outside the shoulder
            if (!viaduct && !RoadSpline.isInTunnel(z) && (segIdx % 3 == 0 || segIdx % 4 == 1)) {
                for (side in listOf(-1f, 1f)) {
                    val gz = z + rng.nextFloat() * 5.0f
                    val gx = RoadSpline.centerX(gz, seed) + side * (sw + 1.0f + rng.nextFloat() * 5.8f)
                    val gy = RoadSpline.elevationY(gz, seed) - 0.22f
                    val grassCol = when (biome) {
                        RouteBiome.KAVIR_DESERT -> 0xFF8C924E.toInt()
                        RouteBiome.CASPIAN_FOREST -> 0xFF2E6E3B.toInt()
                        else -> 0xFF3E7D44.toInt()
                    }
                    if (!intrudesRoad(gx, gz, 0.9f, 0.9f, seed, RoadSpline.GUARDRAIL_OFFSET + 1.25f) && !nearRoadsideSign(gx, gz)) {
                        if (segIdx % 3 == 0) {
                            addGrassAndFlowers(m, gx, gy, gz, grassCol, biome != RouteBiome.KAVIR_DESERT, rng)
                        } else if (segIdx % 4 == 1 && rng.nextFloat() < 0.72f) {
                            addLushBush(m, gx + side * (1.2f + rng.nextFloat() * 2.5f), gy, gz, 0.75f + rng.nextFloat() * 0.55f, grassCol, biome != RouteBiome.KAVIR_DESERT, rng)
                        }
                    }
                }
            }

            // Lush trees, rounded hills (تپه), mountain peaks (کوه), and canyon rocks — all road & sign clearance checked!
            if (segIdx % 3 == 0 && !viaduct && !RoadSpline.isInTunnel(z)) {
                val side = if (rng.nextBoolean()) 1f else -1f
                val dist = 15.2f + rng.nextFloat() * 18f
                val tx = x0 + side * dist
                val ty = y0 + (dist - sw) * 0.03f - 0.32f
                if (!intrudesRoad(tx, z, 2.6f, 2.6f, seed) && !nearRoadsideSign(tx, z)) {
                    when (biome) {
                        RouteBiome.CASPIAN_FOREST -> {
                            addCypressOrPine(m, tx, ty, z, 1.05f + rng.nextFloat() * 0.95f, 0xFF235234.toInt())
                            val ox = x0 - side * (16.2f + rng.nextFloat() * 16f)
                            if (!intrudesRoad(ox, z + 2f, 2.4f, 2.4f, seed) && !nearRoadsideSign(ox, z + 2f)) {
                                addCypressOrPine(m, ox, y0 - 0.28f, z + 2f, 1.25f, 0xFF2D6641.toInt())
                            }
                        }
                        RouteBiome.SHIRAZ_VILLAGE -> {
                            addCypressOrPine(m, tx, ty, z, 0.95f + rng.nextFloat() * 0.65f, 0xFF3E6E3B.toInt())
                            val ox = x0 - side * (16.2f + rng.nextFloat() * 12f)
                            if (rng.nextFloat() < 0.45f && !intrudesRoad(ox, z + 1.5f, 2.6f, 2.6f, seed) && !nearRoadsideSign(ox, z + 1.5f)) {
                                addBroadLeafTree(m, ox, y0 - 0.28f, z + 1.5f, 1.0f, 0xFF4F8A42.toInt())
                            }
                        }
                        RouteBiome.KAVIR_DESERT -> {
                            if (rng.nextFloat() < 0.35f) addDesertBoulder(m, tx, ty, z, 1.6f + rng.nextFloat() * 2.0f, 0xFFB07B4E.toInt())
                            else addDesertShrub(m, tx, ty, z, 0xFF7D8C50.toInt())
                            val ox = x0 - side * 16.2f
                            if (rng.nextFloat() < 0.25f && !intrudesRoad(ox, z + 2f, 2.2f, 2.2f, seed) && !nearRoadsideSign(ox, z + 2f)) {
                                addCypressOrPine(m, ox, y0 - 0.28f, z + 2f, 0.85f, 0xFF4A6E44.toInt())
                            }
                        }
                        else -> {
                            if (rng.nextFloat() < 0.55f) addCypressOrPine(m, tx, ty, z, 0.9f + rng.nextFloat() * 0.7f, 0xFF3D5C38.toInt())
                            else addBroadLeafTree(m, tx, ty, z, 0.95f, 0xFF547D44.toInt())
                            val ox = x0 - side * (16.2f + rng.nextFloat() * 14f)
                            if (rng.nextFloat() < 0.35f && !intrudesRoad(ox, z, 3.0f, 3.0f, seed) && !nearRoadsideSign(ox, z)) {
                                addDesertBoulder(m, ox, y0 - 0.28f, z, 1.6f + rng.nextFloat() * 2.0f, 0xFF9C5D43.toInt())
                            }
                        }
                    }
                }

                // Sculpted midground hills (تپه) & multi-ridge jagged peaks (کوه) pushed clear of S-curves!
                if (segIdx % 9 == 0) {
                    val hillSide = if (segIdx % 18 == 0) 1f else -1f
                    val hz = z + 10f
                    val hBaseX = RoadSpline.centerX(hz, seed)
                    val hBaseY = RoadSpline.elevationY(hz, seed)
                    val hillRadius = 16f + rng.nextFloat() * 8f
                    val hx = hBaseX + hillSide * (56f + rng.nextFloat() * 20f)
                    if (!intrudesRoad(hx, hz, hillRadius * 1.3f, hillRadius * 1.5f, seed, RoadSpline.GUARDRAIL_OFFSET + 6.0f)) {
                        addRollingHill(m, hx, hBaseY - 2.2f, hz, hillRadius, biome.terrainAltColor)
                    }
                    val mz = z + 15f
                    val mBaseX = RoadSpline.centerX(mz, seed)
                    val mBaseY = RoadSpline.elevationY(mz, seed)
                    val peakH = 38f + rng.nextFloat() * 28f
                    val mx = mBaseX - hillSide * (92f + rng.nextFloat() * 34f)
                    if (!intrudesRoad(mx, mz, peakH * 0.85f, peakH * 0.85f, seed, RoadSpline.GUARDRAIL_OFFSET + 8.0f)) {
                        addMountainPeak(m, mx, mBaseY - 2.8f, mz, peakH, biome.mountainColor)
                    }
                }
            }

            if (z in 262f..338f && segIdx % 4 == 0) {
                addViaductPier(m, x0, y0, z)
            }

            if (segIdx % 8 == 0 && (z < 90f || z > routeLength - 50f || biome == RouteBiome.ISFAHAN_TERMINAL)) {
                addHighwayLampPost(m, x0 + RoadSpline.GUARDRAIL_OFFSET + 1.1f, y0, z, -1f)
                addHighwayLampPost(m, x0 - RoadSpline.GUARDRAIL_OFFSET - 1.1f, y0, z, 1f)
            }

            z = z1
            segIdx++
        }

        // === ICONIC LANDMARKS & ROADSIDE SHOPS ===
        addCargoTerminal(m, RoadSpline.centerX(20f, seed), RoadSpline.elevationY(20f, seed), 20f, isOrigin = true, seed = seed)

        // Overhead highway sign gantry frames + roadside sign poles rotated identically to textured signs
        for (s in signs) {
            if (s.width > 6f) {
                addHighwaySignGantry(m, s.x, RoadSpline.elevationY(s.z, seed), s.z, s.y, s.width, s.height, s.yawDeg)
            } else {
                val groundY = RoadSpline.elevationY(s.z, seed)
                addRoadsideSignStand(m, s.x, groundY, s.z, s.y - groundY, s.width, s.height, s.yawDeg)
            }
        }

        // Iranian villages with turquoise domes along long routes (road-cleared per building)
        val villageZs = if (routeLength > 1500f) listOf(205f, (routeLength * 0.58f)) else listOf(185f)
        villageZs.forEachIndexed { idx, vz ->
            val side = if (idx % 2 == 0) 30f else -30f
            addIranianVillage(m, RoadSpline.centerX(vz, seed) + side, RoadSpline.elevationY(vz, seed) + 0.6f, vz, side > 0f, seed)
        }

        val bystanders = mutableListOf<BystanderPlacement>()

        // Roadside Iranian Tea Houses & Traditional Stores cleanly outside guardrails
        var shopZ = 155f
        var shopIdx = 0
        while (shopZ < routeLength - 130f) {
            if (!RoadSpline.isOnViaduct(shopZ) && !RoadSpline.isInTunnel(shopZ)) {
                val sideDir = if (shopIdx % 2 == 0) -1f else 1f
                val sx = safeOffsetFromRoad(shopZ, sideDir, 19.5f, 5.2f, 6.2f, seed)
                val sy = RoadSpline.elevationY(shopZ, seed)
                addRoadsideShop(
                    m,
                    sx,
                    sy,
                    shopZ,
                    facingLeft = sideDir > 0f,
                    variant = shopIdx % 3
                )
                val dir = if (sideDir > 0f) -1f else 1f
                bystanders.add(
                    BystanderPlacement(
                        x = sx - dir * 1.9f,
                        y = sy - 0.10f,
                        z = shopZ + 1.0f,
                        yawDeg = if (sideDir > 0f) -95f else 95f,
                        isPolice = false
                    )
                )
            }
            shopZ += 360f
            shopIdx++
        }

        // Roadside Fuel Stations cleanly outside the right shoulder
        for (fuelZ in RoadSpline.fuelStationsForRoute(routeLength)) {
            val fx = safeOffsetFromRoad(fuelZ, -1f, 21.2f, 7.2f, 12.5f, seed)
            addFuelStation(m, fx, RoadSpline.elevationY(fuelZ, seed), fuelZ)
        }

        // Iranian Traffic Police Speed-Trap Checkpoints neatly beside shoulder
        val checkpoints = RoadSpline.policeCheckpointsForRoute(routeLength)
        for (cp in checkpoints) {
            val px = safeOffsetFromRoad(cp.z, -1f, 17.2f, 4.2f, 6.5f, seed)
            val py = RoadSpline.elevationY(cp.z, seed)
            addPoliceCheckpointBooth(m, px, py, cp.z)
            bystanders.add(
                BystanderPlacement(
                    x = px + 2.75f,
                    y = py - 0.10f,
                    z = cp.z + 1.4f,
                    yawDeg = 105f,
                    isPolice = true
                )
            )
        }

        if (routeLength > 520f) {
            addMountainTunnel(m, seed)
        }

        addCargoTerminal(m, RoadSpline.centerX(routeLength, seed), RoadSpline.elevationY(routeLength, seed), routeLength, isOrigin = false, seed = seed)

        // Cracked potholes flush on asphalt surface
        val potholes = RoadSpline.potholesForRoute(routeLength, seed)
        for (ph in potholes) {
            val px = RoadSpline.centerX(ph.z, seed) + ph.laneOffset
            val py = RoadSpline.elevationY(ph.z, seed)
            m.addCylinder(px, py + 0.015f, ph.z, ph.radius * 1.15f, ph.radius * 1.10f, 0.025f, 12, 0xFF47434B.toInt(), 'Y', roughness = 0.95f, detailType = 2f)
            m.addCylinder(px, py + 0.020f, ph.z, ph.radius * 0.84f, ph.radius * 0.80f, 0.025f, 12, 0xFF17151B.toInt(), 'Y', roughness = 0.98f)
            m.addCylinder(px, py + 0.025f, ph.z, ph.radius * 0.52f, ph.radius * 0.48f, 0.020f, 10, 0xFF0E0C10.toInt(), 'Y', roughness = 1.0f)
        }

        val npcMeshes = mapOf(
            NpcVehicleType.PRIDE to buildPrideMesh(),
            NpcVehicleType.PAYKAN to buildPaykanMesh(),
            NpcVehicleType.PEUGEOT to buildPeugeotMesh(),
            NpcVehicleType.NISSAN_BLUE to buildNpcLightTruck(),
            NpcVehicleType.POLICE to buildPoliceCarMesh()
        )

        return WorldAssets(
            staticWorldMesh = m.uploadToGpu(),
            npcMeshes = npcMeshes,
            cloudMesh = buildCloudMesh(),
            birdMesh = buildBirdMesh(),
            beaconRingMesh = buildBeaconRing(),
            skyDomeMesh = buildSkyDome(),
            garageFloorMesh = buildGarageTurntable(),
            headlightGlowMesh = buildHeadlightGlowMesh(),
            signs = signs,
            checkpoints = checkpoints,
            bystanders = bystanders
        )
    }

    private fun valleyDropAt(z: Float): Float {
        if (z !in 232f..368f) return 0f
        val inT = ((z - 232f) / 28f).coerceIn(0f, 1f)
        val outT = ((368f - z) / 28f).coerceIn(0f, 1f)
        val inS = inT * inT * (3f - 2f * inT)
        val outS = outT * outT * (3f - 2f * outT)
        return -16.5f * inS * outS
    }

    private fun terrainSurfaceY(
        z: Float,
        roadY: Float,
        distFromRoad: Float,
        side: Float,
        valleyDrop: Float,
        seed: Float,
        ridgeBoost: Float
    ): Float {
        val sw = RoadSpline.ROAD_HALF_WIDTH + 2.4f
        if (distFromRoad <= sw + 0.1f) {
            return roadY - 0.25f + valleyDrop * 0.12f
        }
        val d = distFromRoad - sw
        val foothill = (sin(z * 0.028f + side * 1.4f + seed) * 0.6f + cos(z * 0.013f - side * 0.9f) * 0.4f) *
            (d * 0.12f).coerceAtMost(9.5f)
        val ridgeWave = abs(sin(z * 0.017f + side * 1.8f + seed * 0.6f)) * 0.62f +
            abs(cos(z * 0.031f - side * 0.7f + seed * 1.3f)) * 0.38f
        val canyonSwell = (sin(z * 0.0085f + side * 2.1f) * 0.5f + 0.5f)
        return when {
            distFromRoad < 22f -> roadY - 0.36f + valleyDrop * 0.48f + foothill * 0.32f
            distFromRoad < 42f -> roadY + valleyDrop * 0.92f + foothill + (ridgeWave * 4.5f)
            distFromRoad < 90f -> roadY + valleyDrop * 0.5f + (16f + ridgeWave * 24f + canyonSwell * 12f) * ridgeBoost
            distFromRoad < 165f -> roadY + (36f + ridgeWave * 46f + canyonSwell * 22f) * ridgeBoost
            else -> roadY + (58f + ridgeWave * 68f + canyonSwell * 32f) * ridgeBoost
        }
    }

    private fun terrainSurfaceNormal(
        z: Float,
        roadY: Float,
        distFromRoad: Float,
        side: Float,
        valleyDrop: Float,
        seed: Float,
        ridgeBoost: Float
    ): Vec3 {
        val hC = terrainSurfaceY(z, roadY, distFromRoad, side, valleyDrop, seed, ridgeBoost)
        val hD = terrainSurfaceY(z, roadY, distFromRoad + 4.0f, side, valleyDrop, seed, ridgeBoost)
        val hZ = terrainSurfaceY(z + 4.0f, roadY, distFromRoad, side, valleyDropAt(z + 4.0f), seed, ridgeBoost)
        val dx = side * 4.0f
        val vD = Vec3(dx, hD - hC, 0f)
        val vZ = Vec3(0f, hZ - hC, 4.0f)
        val n = if (side > 0f) vZ.cross(vD) else vD.cross(vZ)
        return if (n.y < 0f) Vec3(-n.x, -n.y, -n.z).normalized() else n.normalized()
    }

    private fun intrudesRoad(
        cx: Float,
        cz: Float,
        halfX: Float,
        halfZ: Float,
        seed: Float,
        minClearance: Float = RoadSpline.GUARDRAIL_OFFSET + 1.2f
    ): Boolean {
        val samples = 6
        for (i in 0..samples) {
            val sz = cz - halfZ + (2f * halfZ) * (i.toFloat() / samples)
            val rx = RoadSpline.centerX(sz, seed)
            if (abs(cx - rx) - halfX < minClearance) return true
        }
        return false
    }

    private fun safeOffsetFromRoad(
        cz: Float,
        sideDir: Float,
        baseDist: Float,
        halfX: Float,
        halfZ: Float,
        seed: Float
    ): Float {
        var cx = RoadSpline.centerX(cz, seed) + sideDir * baseDist
        var tries = 0
        while (intrudesRoad(cx, cz, halfX, halfZ, seed, RoadSpline.GUARDRAIL_OFFSET + 1.0f) && tries < 10) {
            cx += sideDir * 1.4f
            tries++
        }
        return cx
    }

    private fun inner1X(v: Float) = v

    private fun addGrassAndFlowers(
        m: MeshBuilder,
        x: Float,
        y: Float,
        z: Float,
        grassCol: Int,
        withFlowers: Boolean,
        rng: Random
    ) {
        val lightBlade = 0xFF5FA348.toInt()
        val rgbDark = Math3D.colorToRgb(grassCol)
        val rgbLight = Math3D.colorToRgb(lightBlade)
        // Crossed multi-blade procedural grass tufts with GPU wind sway (detailType = 9)
        for (i in 0..1) {
            val ox = x + (rng.nextFloat() - 0.5f) * 1.2f
            val oz = z + (rng.nextFloat() - 0.5f) * 1.2f
            val h = 0.58f + rng.nextFloat() * 0.45f
            val w = 0.28f + rng.nextFloat() * 0.14f
            val ang = rng.nextFloat() * 3.14f
            val ca = cos(ang)
            val sa = sin(ang)
            val col = if (i % 2 == 0) rgbDark else rgbLight
            m.tri(
                Vec3(ox - ca * w, y, oz - sa * w),
                Vec3(ox + ca * w, y, oz + sa * w),
                Vec3(ox + sa * 0.08f, y + h, oz - ca * 0.08f),
                col, roughness = 0.78f, detailType = 9f, customNormal = Vec3(0f, 1f, 0f)
            )
            m.tri(
                Vec3(ox + sa * w, y, oz - ca * w),
                Vec3(ox - sa * w, y, oz + ca * w),
                Vec3(ox - ca * 0.06f, y + h * 0.9f, oz + sa * 0.06f),
                col, roughness = 0.78f, detailType = 9f, customNormal = Vec3(0f, 1f, 0f)
            )
        }
        if (withFlowers && rng.nextFloat() < 0.78f) {
            val flowerColors = listOf(0xFFFF4B5C.toInt(), 0xFFFFD140.toInt(), 0xFFD96BFF.toInt(), 0xFFFF8C42.toInt())
            val fc = flowerColors[rng.nextInt(flowerColors.size)]
            m.addSphere(x + 0.25f, y + 0.52f, z + 0.18f, 0.18f, 0.14f, 0.18f, 4, 4, fc, emissive = 0.16f, roughness = 0.6f, detailType = 9f)
            m.addSphere(x - 0.22f, y + 0.44f, z - 0.20f, 0.15f, 0.12f, 0.15f, 4, 4, 0xFFFFE066.toInt(), emissive = 0.16f, roughness = 0.6f, detailType = 9f)
        }
    }

    private fun addLushBush(
        m: MeshBuilder,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        baseCol: Int,
        withFlowers: Boolean,
        rng: Random
    ) {
        val altLeaf = 0xFF4F8A42.toInt()
        m.addSphere(x, y + 0.48f * scale, z, 1.00f * scale, 0.70f * scale, 0.95f * scale, 4, 5, baseCol, roughness = 0.84f, detailType = 9f)
        m.addSphere(x + 0.46f * scale, y + 0.36f * scale, z + 0.28f * scale, 0.74f * scale, 0.54f * scale, 0.72f * scale, 4, 4, altLeaf, roughness = 0.84f, detailType = 9f)
        if (withFlowers && rng.nextFloat() < 0.55f) {
            m.addSphere(x + 0.18f * scale, y + 0.88f * scale, z + 0.12f * scale, 0.16f * scale, 0.14f * scale, 0.16f * scale, 3, 4, 0xFFFF7043.toInt(), roughness = 0.65f, detailType = 9f)
        }
    }

    private fun addRollingHill(m: MeshBuilder, x: Float, y: Float, z: Float, radius: Float, col: Int) {
        m.addSphere(x, y, z, radius * 1.35f, radius * 0.72f, radius * 1.55f, 6, 7, col, roughness = 0.95f, detailType = 2f, halfDome = false)
    }

    private fun addMountainPeak(m: MeshBuilder, x: Float, y: Float, z: Float, height: Float, col: Int) {
        // Multi-ridge sculpted mountain massif (primary summit + offset buttress spur)
        m.addCylinder(x, y + height * 0.44f, z, height * 0.88f, height * 0.08f, height, 6, col, 'Y', roughness = 0.96f, detailType = 2f)
        m.addCylinder(x + height * 0.34f, y + height * 0.28f, z + height * 0.20f, height * 0.58f, height * 0.07f, height * 0.66f, 6, col, 'Y', roughness = 0.96f, detailType = 2f)
    }

    private fun addCypressOrPine(m: MeshBuilder, x: Float, y: Float, z: Float, scale: Float, leafCol: Int) {
        m.addCylinder(x, y + 1.1f * scale, z, 0.22f * scale, 0.14f * scale, 2.2f * scale, 5, 0xFF5C3E2A.toInt(), 'Y', roughness = 0.9f)
        m.addCylinder(x, y + 3.2f * scale, z, 1.35f * scale, 0.22f * scale, 3.2f * scale, 6, leafCol, 'Y', roughness = 0.85f, detailType = 9f)
        m.addCylinder(x, y + 5.2f * scale, z, 0.95f * scale, 0.08f * scale, 2.8f * scale, 6, leafCol, 'Y', roughness = 0.85f, detailType = 9f)
    }

    private fun addBroadLeafTree(m: MeshBuilder, x: Float, y: Float, z: Float, scale: Float, leafCol: Int) {
        m.addCylinder(x, y + 1.2f * scale, z, 0.24f * scale, 0.16f * scale, 2.4f * scale, 5, 0xFF6B462C.toInt(), 'Y', roughness = 0.9f)
        m.addSphere(x, y + 3.4f * scale, z, 1.9f * scale, 1.55f * scale, 1.85f * scale, 5, 6, leafCol, roughness = 0.86f, detailType = 9f)
        m.addSphere(x + 0.9f * scale, y + 2.9f * scale, z + 0.5f, 1.25f * scale, 1.1f * scale, 1.25f * scale, 4, 5, 0xFF679C4E.toInt(), roughness = 0.86f, detailType = 9f)
    }

    private fun addDesertBoulder(m: MeshBuilder, x: Float, y: Float, z: Float, r: Float, col: Int) {
        m.addSphere(x, y + r * 0.45f, z, r * 1.15f, r * 0.72f, r * 0.95f, 5, 5, col, roughness = 0.94f, detailType = 2f)
    }

    private fun addDesertShrub(m: MeshBuilder, x: Float, y: Float, z: Float, col: Int) {
        m.addSphere(x, y + 0.45f, z, 0.92f, 0.58f, 0.88f, 4, 5, col, roughness = 0.88f, detailType = 9f)
        m.addSphere(x + 0.45f, y + 0.34f, z - 0.2f, 0.58f, 0.42f, 0.58f, 4, 4, 0xFF949E5A.toInt(), roughness = 0.88f, detailType = 9f)
    }

    private fun addRoadsideShop(m: MeshBuilder, x: Float, y: Float, z: Float, facingLeft: Boolean, variant: Int) {
        val dir = if (facingLeft) -1f else 1f
        val wallCol = when (variant) {
            0 -> 0xFFF3E5AB.toInt()
            1 -> 0xFFDCEEF2.toInt()
            else -> 0xFFE6C29F.toInt()
        }
        val awningCol = when (variant) {
            0 -> 0xFFD93B3B.toInt()
            1 -> 0xFF0E9F9A.toInt()
            else -> 0xFFE87A14.toInt()
        }
        // Flush gravel forecourt well outside guardrail
        m.addBox(x - dir * 1.0f, y - 0.14f, z, 7.6f, 0.08f, 11.0f, 0xFF5A524C.toInt(), roughness = 0.85f)
        m.addBeveledBox(x + dir * 1.6f, y + 2.0f, z, 4.8f, 4.0f, 8.2f, 0.10f, wallCol, roughness = 0.82f)
        m.addBeveledBox(x - dir * 1.4f, y + 2.8f, z, 2.6f, 0.25f, 8.4f, 0.04f, awningCol, roughness = 0.55f)
        m.addBox(x - dir * 2.5f, y + 1.4f, z - 3.6f, 0.16f, 2.8f, 0.16f, 0xFF343A40.toInt(), metallic = 0.6f)
        m.addBox(x - dir * 2.5f, y + 1.4f, z + 3.6f, 0.16f, 2.8f, 0.16f, 0xFF343A40.toInt(), metallic = 0.6f)
        m.addBox(x - dir * 0.82f, y + 1.6f, z, 0.08f, 1.5f, 4.2f, 0xFFFFE59E.toInt(), emissive = 0.95f, detailType = 3f)
        m.addBox(x - dir * 0.82f, y + 3.65f, z, 0.14f, 0.72f, 5.6f, awningCol, emissive = 0.45f, detailType = 3f)
        m.addBox(x - dir * 1.8f, y + 0.55f, z - 2.2f, 1.1f, 0.9f, 1.8f, 0xFF9E6B3B.toInt(), roughness = 0.85f)
        m.addSphere(x - dir * 1.8f, y + 1.12f, z - 2.0f, 0.26f, 0.22f, 0.26f, 6, 7, 0xFF2D8A4E.toInt(), roughness = 0.5f)
        m.addSphere(x - dir * 1.8f, y + 1.12f, z - 2.5f, 0.26f, 0.22f, 0.26f, 6, 7, 0xFFFF8C14.toInt(), roughness = 0.5f)
        m.addCylinder(x - dir * 2.0f, y + 0.45f, z + 2.0f, 0.65f, 0.65f, 0.08f, 10, 0xFFF4EFE6.toInt())
        m.addCylinder(x - dir * 2.0f, y + 0.22f, z + 2.0f, 0.08f, 0.08f, 0.45f, 6, 0xFF343A40.toInt())
    }

    private fun addPoliceCheckpointBooth(m: MeshBuilder, x: Float, y: Float, z: Float) {
        // Kiosk + parked police car + safety cones safely outside the guardrail
        m.addBox(x + 0.4f, y - 0.14f, z, 6.2f, 0.08f, 10.5f, 0xFF2D313B.toInt(), roughness = 0.78f)
        m.addBeveledBox(x - 0.8f, y + 1.6f, z, 2.8f, 3.2f, 3.0f, 0.08f, 0xFFF8FAFC.toInt(), roughness = 0.45f)
        m.addBox(x - 0.8f, y + 2.4f, z, 2.92f, 0.42f, 3.12f, 0xFF145DA0.toInt(), roughness = 0.35f)
        m.addBox(x - 0.8f, y + 2.85f, z, 2.92f, 0.25f, 3.12f, 0xFF1B8A5A.toInt(), roughness = 0.35f)
        m.addSphere(x - 0.8f, y + 3.38f, z - 0.45f, 0.18f, 0.18f, 0.18f, 6, 8, 0xFFFF2B2B.toInt(), emissive = 1.6f, detailType = 3f)
        m.addSphere(x - 0.8f, y + 3.38f, z + 0.45f, 0.18f, 0.18f, 0.18f, 6, 8, 0xFF2B88FF.toInt(), emissive = 1.6f, detailType = 3f)
        addPoliceCarGeometry(m, x + 2.0f, y - 0.08f, z - 2.6f)
        for (cz in listOf(z - 6f, z - 2f, z + 2f, z + 6f)) {
            m.addCylinder(x + 3.5f, y + 0.26f, cz, 0.24f, 0.07f, 0.72f, 8, 0xFFFF6D00.toInt(), 'Y', emissive = 0.35f)
        }
    }

    private fun addRoadsideSignStand(
        m: MeshBuilder,
        x: Float,
        groundY: Float,
        z: Float,
        relHeight: Float,
        w: Float,
        h: Float,
        yawDeg: Float
    ) {
        val steel = 0xFFC0C6CE.toInt()
        val start = m.currentFloatCount()
        val postH = relHeight + h * 0.45f
        val backZ = z + 0.14f
        m.addCylinder(x - w * 0.30f, groundY + postH * 0.5f, backZ, 0.08f, 0.08f, postH, 6, steel, 'Y', metallic = 0.7f)
        m.addCylinder(x + w * 0.30f, groundY + postH * 0.5f, backZ, 0.08f, 0.08f, postH, 6, steel, 'Y', metallic = 0.7f)
        m.addBeveledBox(x, groundY + relHeight, backZ, w + 0.14f, h + 0.14f, 0.10f, 0.03f, 0xFF2B313B.toInt(), metallic = 0.5f)
        m.rotateRangeY(start, x, z, yawDeg)
    }

    private fun addViaductPier(m: MeshBuilder, cx: Float, deckY: Float, z: Float) {
        val stone = 0xFFB08D6A.toInt()
        val stoneDark = 0xFF8C6B4E.toInt()
        // Sculpted twin piers + compact cap beam strictly below the asphalt deck (top at deckY - 1.0m)
        m.addBox(cx - 6.6f, deckY - 12.6f, z, 2.5f, 23.2f, 3.0f, stone, roughness = 0.88f, detailType = 2f)
        m.addBox(cx + 6.6f, deckY - 12.6f, z, 2.5f, 23.2f, 3.0f, stone, roughness = 0.88f, detailType = 2f)
        m.addBox(cx, deckY - 1.60f, z, 18.4f, 1.2f, 3.2f, stoneDark, roughness = 0.86f, detailType = 2f)
        m.addBox(cx, deckY - 4.4f, z, 11.2f, 1.1f, 2.4f, stone, roughness = 0.86f)
    }

    private fun addHighwayLampPost(m: MeshBuilder, x: Float, y: Float, z: Float, armDir: Float) {
        m.addCylinder(x, y + 4.2f, z, 0.14f, 0.10f, 8.4f, 6, 0xFF474E5C.toInt(), 'Y', metallic = 0.7f, roughness = 0.4f)
        m.addBox(x + armDir * 1.4f, y + 8.3f, z, 2.8f, 0.16f, 0.22f, 0xFF474E5C.toInt(), metallic = 0.7f, roughness = 0.4f)
        m.addBox(x + armDir * 2.5f, y + 8.18f, z, 0.65f, 0.14f, 0.36f, 0xFFFFE4A3.toInt(), emissive = 1.45f, detailType = 11f)
    }

    private fun addHighwaySignGantry(
        m: MeshBuilder,
        cx: Float,
        groundY: Float,
        z: Float,
        signY: Float,
        w: Float,
        h: Float,
        yawDeg: Float
    ) {
        val steel = 0xFFC0C6CE.toInt()
        val signGreen = 0xFF0E6B47.toInt()
        val start = m.currentFloatCount()
        val frameZ = z + 0.18f
        m.addCylinder(cx - 11.8f, groundY + 4.8f, frameZ, 0.26f, 0.22f, 9.6f, 8, steel, 'Y', metallic = 0.8f, roughness = 0.35f)
        m.addCylinder(cx + 11.8f, groundY + 4.8f, frameZ, 0.26f, 0.22f, 9.6f, 8, steel, 'Y', metallic = 0.8f, roughness = 0.35f)
        m.addBox(cx, signY + 0.15f, frameZ + 0.12f, 24.4f, 0.42f, 0.42f, steel, metallic = 0.8f, roughness = 0.35f)
        m.addBeveledBox(cx, signY, frameZ, w + 0.22f, h + 0.18f, 0.16f, 0.05f, signGreen, roughness = 0.42f)
        m.rotateRangeY(start, cx, z, yawDeg)
    }

    private fun addIranianVillage(m: MeshBuilder, vx: Float, vy: Float, vz: Float, onRight: Boolean, seed: Float) {
        val adobe = 0xFFD9AE7E.toInt()
        val adobeShade = 0xFFC29566.toInt()
        val turquoise = 0xFF14B8A6.toInt()
        val gold = 0xFFFFC845.toInt()
        val dir = if (onRight) 1f else -1f

        val mx = safeOffsetFromRoad(vz, dir, 28f, 7.5f, 8.5f, seed)
        m.addBeveledBox(mx, vy + 4.0f, vz, 11f, 8f, 11f, 0.25f, adobe, roughness = 0.88f)
        m.addBeveledBox(mx - dir * 5.6f, vy + 3.5f, vz, 0.8f, 6.2f, 4.2f, 0.1f, turquoise, metallic = 0.35f, roughness = 0.28f)
        m.addCylinder(mx, vy + 8.6f, vz, 3.8f, 3.8f, 2.2f, 16, 0xFFEAE2CF.toInt(), 'Y', roughness = 0.7f)
        m.addSphere(mx, vy + 9.4f, vz, 4.1f, 4.8f, 4.1f, 12, 16, turquoise, metallic = 0.45f, roughness = 0.18f, halfDome = true)
        m.addCylinder(mx, vy + 14.8f, vz, 0.16f, 0.05f, 1.8f, 8, gold, 'Y', metallic = 0.95f, roughness = 0.18f)
        m.addCylinder(mx - dir * 6.2f, vy + 8.5f, vz + 6.5f, 0.95f, 0.72f, 17f, 10, adobeShade, 'Y', roughness = 0.82f)
        m.addCylinder(mx - dir * 6.2f, vy + 15.2f, vz + 6.5f, 1.25f, 1.25f, 1.2f, 10, turquoise, 'Y', metallic = 0.35f, roughness = 0.28f)
        m.addSphere(mx - dir * 6.2f, vy + 17.0f, vz + 6.5f, 0.85f, 1.4f, 0.85f, 8, 10, turquoise, metallic = 0.45f, roughness = 0.18f, halfDome = true)

        val houses = listOf(
            Triple(mx + dir * 12f, vz - 9f, 1.0f),
            Triple(mx + dir * 6f, vz + 14f, 0.85f),
            Triple(mx + dir * 17f, vz + 4f, 1.15f),
            Triple(mx - dir * 3f, vz - 15f, 0.9f)
        )
        for ((hxRaw, hz, hs) in houses) {
            val hx = if (intrudesRoad(hxRaw, hz, 3.8f * hs, 4.2f * hs, seed, RoadSpline.GUARDRAIL_OFFSET + 3.5f)) {
                safeOffsetFromRoad(hz, dir, 22f, 3.8f * hs, 4.2f * hs, seed)
            } else hxRaw
            m.addBeveledBox(hx, vy + 2.5f * hs, hz, 6.5f * hs, 5.0f * hs, 7.2f * hs, 0.15f, adobeShade, roughness = 0.9f)
            m.addBox(hx + dir * 1.4f, vy + 6.8f * hs, hz, 1.6f, 4.5f * hs, 1.6f, adobe, roughness = 0.85f)
            m.addBox(hx + dir * 1.4f, vy + 7.4f * hs, hz, 1.72f, 1.4f, 0.35f, 0xFF3E3028.toInt())
        }
    }

    private fun addFuelStation(m: MeshBuilder, fx: Float, fy: Float, fz: Float) {
        val red = 0xFFD93B3B.toInt()
        val white = 0xFFF4EFE8.toInt()
        // Station pad stays strictly outside guardrail (-8.4f) and flush with shoulder
        m.addBox(fx + 1.0f, fy - 0.14f, fz, 13.0f, 0.08f, 22.0f, 0xFF2B2C35.toInt(), roughness = 0.72f)
        m.addBeveledBox(fx, fy + 5.6f, fz, 8.2f, 0.85f, 15.0f, 0.12f, white, metallic = 0.3f, roughness = 0.35f)
        m.addBox(fx, fy + 5.6f, fz, 8.4f, 0.38f, 15.2f, red, emissive = 0.45f, detailType = 3f)
        for (pz in listOf(fz - 5.5f, fz + 5.5f)) {
            m.addBox(fx - 3.0f, fy + 2.8f, pz, 0.55f, 5.6f, 0.55f, white, roughness = 0.45f)
            m.addBox(fx + 3.0f, fy + 2.8f, pz, 0.55f, 5.6f, 0.55f, white, roughness = 0.45f)
            m.addBeveledBox(fx, fy + 1.25f, pz, 0.95f, 2.3f, 0.72f, 0.06f, red, metallic = 0.4f, roughness = 0.35f)
            m.addBox(fx + 0.5f, fy + 1.75f, pz, 0.06f, 0.42f, 0.45f, 0xFF22C55E.toInt(), emissive = 1.0f, detailType = 3f)
        }
        m.addBox(fx, fy + 5.12f, fz, 2.5f, 0.08f, 11.5f, 0xFFFFF1C2.toInt(), emissive = 1.3f, detailType = 3f)
    }

    private fun addCargoTerminal(m: MeshBuilder, cx: Float, cy: Float, cz: Float, isOrigin: Boolean, seed: Float) {
        val brick = 0xFFB86B43.toInt()
        val yellow = 0xFFFFB703.toInt()
        val containerColors = listOf(0xFF0E7C7B.toInt(), 0xFFD95B26.toInt(), 0xFF264653.toInt(), 0xFFE9A03B.toInt())

        m.addBox(cx - 12.6f, cy + 5.2f, cz, 2.6f, 10.4f, 3.2f, brick, roughness = 0.85f, detailType = 10f)
        m.addBox(cx + 12.6f, cy + 5.2f, cz, 2.6f, 10.4f, 3.2f, brick, roughness = 0.85f, detailType = 10f)
        m.addBeveledBox(cx, cy + 9.6f, cz, 28.4f, 2.6f, 3.4f, 0.15f, brick, roughness = 0.85f, detailType = 10f)
        m.addBox(cx, cy + 9.6f, cz, 14.5f, 1.0f, 3.6f, if (isOrigin) 0xFF14B8A6.toInt() else 0xFFFF8C1A.toInt(), emissive = 0.65f, detailType = 3f)

        for (i in 0..3) {
            val sideDir = if (i % 2 == 0) 1f else -1f
            val bz = cz + (i - 1.5f) * 6.5f
            val bx = safeOffsetFromRoad(bz, sideDir, 19f + (i / 2) * 4.5f, 2.0f, 4.8f, seed)
            val by = RoadSpline.elevationY(bz, seed)
            m.addBeveledBox(bx, by + 1.5f, bz, 3.0f, 3.0f, 8.8f, 0.08f, containerColors[i], metallic = 0.45f, roughness = 0.48f)
            if (i < 2) {
                m.addBeveledBox(bx, by + 4.55f, bz, 3.0f, 3.0f, 8.8f, 0.08f, containerColors[(i + 2) % 4], metallic = 0.45f, roughness = 0.48f)
            }
        }

        val gDir = if (isOrigin) -1f else 1f
        val gx = safeOffsetFromRoad(cz, gDir, 23f, 6.2f, 1.5f, seed)
        m.addBox(gx - 5.5f, cy + 8.5f, cz, 1.1f, 17f, 1.1f, yellow, metallic = 0.5f, roughness = 0.35f)
        m.addBox(gx + 5.5f, cy + 8.5f, cz, 1.1f, 17f, 1.1f, yellow, metallic = 0.5f, roughness = 0.35f)
        m.addBox(gx, cy + 16.5f, cz, 16.5f, 1.6f, 2.0f, yellow, metallic = 0.5f, roughness = 0.35f)

        for (si in 0..2) {
            val sz = cz - 14f + si * 5.2f
            val sx = safeOffsetFromRoad(sz, 1f, 26f, 2.5f, 2.5f, seed)
            m.addCylinder(sx, cy + 6.5f, sz, 2.1f, 2.1f, 13f, 14, 0xFFD0CEC9.toInt(), 'Y', metallic = 0.2f, roughness = 0.65f)
        }
    }

    private fun addMountainTunnel(m: MeshBuilder, seed: Float) {
        val rock = 0xFF6B473B.toInt()
        val wallCol = 0xFF4F4644.toInt()
        val z0 = 455f
        val z1 = 510f
        var z = z0
        val step = 5.0f
        while (z < z1) {
            val zNext = z + step
            val x0 = RoadSpline.centerX(z, seed)
            val y0 = RoadSpline.elevationY(z, seed)
            val x1 = RoadSpline.centerX(zNext, seed)
            val y1 = RoadSpline.elevationY(zNext, seed)
            val midZ = z + step * 0.5f
            val midX = RoadSpline.centerX(midZ, seed)
            val midY = RoadSpline.elevationY(midZ, seed)
            // Spline-following inner walls positioned outside widened guardrails (10.2m) so tunnel walls never touch road
            for (side in listOf(-1f, 1f)) {
                val wx0 = x0 + side * 11.6f
                val wx1 = x1 + side * 11.6f
                val inDir = -side
                val n = Vec3(inDir, 0f, 0f)
                m.quad(
                    Vec3(wx0, y0 - 0.2f, z), Vec3(wx1, y1 - 0.2f, zNext),
                    Vec3(wx1, y1 + 8.6f, zNext), Vec3(wx0, y0 + 8.6f, z),
                    Math3D.colorToRgb(wallCol), roughness = 0.9f, detailType = 10f, customNormal = n
                )
            }
            m.addBox(midX, midY + 9.2f, midZ, 27.6f, 3.0f, step + 0.8f, rock, roughness = 0.95f, detailType = 2f)
            m.addBox(midX, midY + 7.55f, midZ, 1.8f, 0.22f, 1.6f, 0xFFFFD080.toInt(), emissive = 1.45f, detailType = 3f)
            z = zNext
        }
    }

    // === 5 DISTINCT IRANIAN VEHICLES ===
    private fun buildPrideMesh(): GpuMesh {
        val m = MeshBuilder()
        val white = 0xFFF3F5F7.toInt()
        val bumper = 0xFF1F222A.toInt()
        m.addBeveledBox(0f, 0.62f, 0f, 1.68f, 0.56f, 3.85f, 0.09f, white, metallic = 0.68f, roughness = 0.20f)
        m.addBeveledBox(0f, 1.15f, -0.15f, 1.46f, 0.52f, 1.95f, 0.08f, white, metallic = 0.68f, roughness = 0.20f)
        m.addBox(0f, 1.15f, -0.15f, 1.50f, 0.38f, 1.68f, 0xFF1A3A4A.toInt(), metallic = 0.88f, roughness = 0.08f, detailType = 4f)
        m.addBox(0f, 0.46f, 1.94f, 1.68f, 0.22f, 0.14f, bumper)
        m.addBox(0f, 0.46f, -1.94f, 1.68f, 0.22f, 0.14f, bumper)
        addCarWheelsAndLights(m, 0.78f, 1.18f, 1.95f)
        return m.uploadToGpu()
    }

    private fun buildPaykanMesh(): GpuMesh {
        val m = MeshBuilder()
        val cream = 0xFFF2E2BA.toInt()
        val chrome = 0xFFE6ECF2.toInt()
        m.addBeveledBox(0f, 0.65f, 0f, 1.72f, 0.58f, 4.15f, 0.07f, cream, metallic = 0.72f, roughness = 0.18f)
        m.addBeveledBox(0f, 1.18f, -0.1f, 1.48f, 0.52f, 1.85f, 0.07f, cream, metallic = 0.72f, roughness = 0.18f)
        m.addBox(0f, 1.18f, -0.1f, 1.52f, 0.36f, 1.55f, 0xFF1A3A4A.toInt(), metallic = 0.88f, roughness = 0.08f, detailType = 4f)
        m.addBox(0f, 0.46f, 2.10f, 1.74f, 0.20f, 0.14f, chrome, metallic = 0.96f, roughness = 0.12f)
        m.addBox(0f, 0.46f, -2.10f, 1.74f, 0.20f, 0.14f, chrome, metallic = 0.96f, roughness = 0.12f)
        m.addBox(0f, 0.70f, 2.09f, 0.82f, 0.22f, 0.06f, 0xFF282B34.toInt(), metallic = 0.6f)
        addCarWheelsAndLights(m, 0.80f, 1.24f, 2.09f)
        return m.uploadToGpu()
    }

    private fun buildPeugeotMesh(): GpuMesh {
        val m = MeshBuilder()
        val silver = 0xFFB8C2CC.toInt()
        m.addBeveledBox(0f, 0.64f, 0f, 1.82f, 0.56f, 4.35f, 0.13f, silver, metallic = 0.86f, roughness = 0.15f)
        m.addBeveledBox(0f, 1.16f, -0.22f, 1.56f, 0.48f, 2.25f, 0.16f, silver, metallic = 0.86f, roughness = 0.15f)
        m.addBox(0f, 1.16f, -0.22f, 1.60f, 0.34f, 1.92f, 0xFF142A36.toInt(), metallic = 0.90f, roughness = 0.07f, detailType = 4f)
        m.addBox(0f, 0.66f, 2.19f, 0.78f, 0.18f, 0.06f, 0xFF1D1F26.toInt())
        addCarWheelsAndLights(m, 0.86f, 1.32f, 2.18f)
        return m.uploadToGpu()
    }

    private fun buildPoliceCarMesh(): GpuMesh {
        val m = MeshBuilder()
        addPoliceCarGeometry(m, 0f, 0f, 0f)
        return m.uploadToGpu()
    }

    private fun addPoliceCarGeometry(m: MeshBuilder, ox: Float, oy: Float, oz: Float) {
        val white = 0xFFF8FAFC.toInt()
        val policeGreen = 0xFF117A53.toInt()
        val policeBlue = 0xFF16529A.toInt()
        m.addBeveledBox(ox, oy + 0.64f, oz, 1.82f, 0.56f, 4.30f, 0.12f, white, metallic = 0.74f, roughness = 0.18f)
        // Iconic Iranian Police green + blue side & hood stripes
        m.addBox(ox, oy + 0.68f, oz, 1.85f, 0.18f, 3.1f, policeGreen, metallic = 0.55f, roughness = 0.24f)
        m.addBox(ox, oy + 0.56f, oz + 1.55f, 1.45f, 0.16f, 0.9f, policeBlue, metallic = 0.55f, roughness = 0.24f)
        m.addBeveledBox(ox, oy + 1.16f, oz - 0.18f, 1.56f, 0.48f, 2.15f, 0.14f, white, metallic = 0.74f, roughness = 0.18f)
        m.addBox(ox, oy + 1.16f, oz - 0.18f, 1.60f, 0.34f, 1.82f, 0xFF142A36.toInt(), metallic = 0.90f, roughness = 0.07f, detailType = 4f)
        // Roof flashing lightbar (red + white + blue)
        m.addBox(ox - 0.38f, oy + 1.48f, oz - 0.18f, 0.42f, 0.16f, 0.28f, 0xFFFF2424.toInt(), emissive = 1.6f, detailType = 3f)
        m.addBox(ox, oy + 1.48f, oz - 0.18f, 0.34f, 0.14f, 0.28f, white, emissive = 0.8f, detailType = 3f)
        m.addBox(ox + 0.38f, oy + 1.48f, oz - 0.18f, 0.42f, 0.16f, 0.28f, 0xFF2484FF.toInt(), emissive = 1.6f, detailType = 3f)
        for (wx in listOf(-0.86f, 0.86f)) {
            for (wz in listOf(-1.30f, 1.30f)) {
                m.addCylinder(ox + wx, oy + 0.34f, oz + wz, 0.34f, 0.34f, 0.22f, 10, 0xFF1E1F26.toInt(), 'X', roughness = 0.85f)
            }
        }
        m.addBox(ox - 0.62f, oy + 0.72f, oz - 2.16f, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(ox + 0.62f, oy + 0.72f, oz - 2.16f, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(ox - 0.62f, oy + 0.68f, oz + 2.16f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
        m.addBox(ox + 0.62f, oy + 0.68f, oz + 2.16f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
    }

    private fun addCarWheelsAndLights(m: MeshBuilder, wxOff: Float, wzOff: Float, lightZ: Float) {
        for (wx in listOf(-wxOff, wxOff)) {
            for (wz in listOf(-wzOff, wzOff)) {
                m.addCylinder(wx, 0.34f, wz, 0.34f, 0.34f, 0.22f, 10, 0xFF1E1F26.toInt(), 'X', roughness = 0.85f)
                m.addCylinder(wx * 1.02f, 0.34f, wz, 0.18f, 0.18f, 0.23f, 8, 0xFFD0D6DE.toInt(), 'X', metallic = 0.8f)
            }
        }
        m.addBox(-0.62f, 0.72f, -lightZ, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(0.62f, 0.72f, -lightZ, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(-0.62f, 0.68f, lightZ, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
        m.addBox(0.62f, 0.68f, lightZ, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
    }

    private fun buildNpcLightTruck(): GpuMesh {
        val m = MeshBuilder()
        // Iconic blue Nissan-style Iranian pickup truck (نیسان آبی)!
        m.addBeveledBox(0f, 0.85f, 1.15f, 1.82f, 1.15f, 1.65f, 0.12f, 0xFF164A88.toInt(), metallic = 0.6f, roughness = 0.32f)
        m.addBox(0f, 1.12f, 1.98f, 1.6f, 0.48f, 0.08f, 0xFF1A3A4A.toInt(), detailType = 4f)
        m.addBeveledBox(0f, 0.82f, -0.95f, 1.88f, 0.82f, 2.5f, 0.06f, 0xFF164A88.toInt(), metallic = 0.5f, roughness = 0.4f)
        m.addBox(0f, 1.28f, -0.95f, 1.72f, 0.38f, 2.25f, 0xFF22A85B.toInt(), roughness = 0.85f)
        m.addBox(-0.62f, 0.68f, 2.0f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
        m.addBox(0.62f, 0.68f, 2.0f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.4f, detailType = 11f)
        for (wx in listOf(-0.88f, 0.88f)) {
            for (wz in listOf(-1.3f, 1.2f)) {
                m.addCylinder(wx, 0.38f, wz, 0.38f, 0.38f, 0.24f, 10, 0xFF1E1F26.toInt(), 'X', roughness = 0.88f)
            }
        }
        return m.uploadToGpu()
    }

    private fun buildCloudMesh(): GpuMesh {
        val m = MeshBuilder()
        val cloudCol = 0xFFFFFBF4.toInt()
        m.addSphere(0f, 0f, 0f, 5.2f, 2.2f, 3.8f, 7, 8, cloudCol, emissive = 0.28f, roughness = 0.95f)
        m.addSphere(-3.8f, -0.4f, 0.8f, 3.6f, 1.8f, 3.0f, 6, 7, cloudCol, emissive = 0.25f, roughness = 0.95f)
        m.addSphere(4.1f, -0.3f, -0.6f, 3.8f, 1.9f, 3.1f, 6, 7, cloudCol, emissive = 0.25f, roughness = 0.95f)
        m.addSphere(1.2f, 1.2f, 0.2f, 3.2f, 1.8f, 2.6f, 6, 7, 0xFFFFFFFF.toInt(), emissive = 0.30f, roughness = 0.95f)
        return m.uploadToGpu()
    }

    private fun buildBirdMesh(): GpuMesh {
        val m = MeshBuilder()
        val darkWing = 0xFF282634.toInt()
        val belly = 0xFFE8E2D8.toInt()
        m.addSphere(0f, 0f, 0f, 0.16f, 0.14f, 0.48f, 6, 6, belly, roughness = 0.7f)
        // Spread V-shape glider wings
        m.addBox(-0.62f, 0.14f, -0.04f, 1.1f, 0.05f, 0.34f, darkWing, roughness = 0.7f)
        m.addBox(0.62f, 0.14f, -0.04f, 1.1f, 0.05f, 0.34f, darkWing, roughness = 0.7f)
        return m.uploadToGpu()
    }

    private fun buildBeaconRing(): GpuMesh {
        val m = MeshBuilder()
        val segs = 28
        val r = 4.6f
        for (i in 0 until segs) {
            val a0 = i * (2f * Math.PI.toFloat() / segs)
            val a1 = (i + 1) * (2f * Math.PI.toFloat() / segs)
            val x = (cos(a0) + cos(a1)) * 0.5f * r
            val z = (sin(a0) + sin(a1)) * 0.5f * r
            m.addCylinder(x, 0.18f, z, 0.22f, 0.22f, 0.9f, 6, 0xFFFFB830.toInt(), 'Y', emissive = 1.45f, detailType = 3f)
        }
        m.addCylinder(0f, 6.2f, 0f, 0.1f, 1.35f, 2.2f, 4, 0xFF2DD4BF.toInt(), 'Y', emissive = 1.5f, detailType = 3f)
        return m.uploadToGpu()
    }

    fun buildSkyDome(): GpuMesh {
        val m = MeshBuilder()
        val s = 1f
        val v = arrayOf(
            Vec3(-s, -s, -s), Vec3(s, -s, -s), Vec3(s, s, -s), Vec3(-s, s, -s),
            Vec3(-s, -s, s), Vec3(s, -s, s), Vec3(s, s, s), Vec3(-s, s, s)
        )
        val n = Vec3(0f, 1f, 0f)
        val rgb = Triple(1f, 1f, 1f)
        m.quad(v[0], v[3], v[2], v[1], rgb, customNormal = n)
        m.quad(v[5], v[6], v[7], v[4], rgb, customNormal = n)
        m.quad(v[4], v[7], v[3], v[0], rgb, customNormal = n)
        m.quad(v[1], v[2], v[6], v[5], rgb, customNormal = n)
        m.quad(v[3], v[7], v[6], v[2], rgb, customNormal = n)
        m.quad(v[4], v[0], v[1], v[5], rgb, customNormal = n)
        return m.uploadToGpu()
    }

    private fun buildGarageTurntable(): GpuMesh {
        val m = MeshBuilder()
        m.addCylinder(0f, -0.34f, -2.2f, 44f, 44f, 0.24f, 40, 0xFF1D1829.toInt(), 'Y', metallic = 0.55f, roughness = 0.26f, detailType = 8f)
        m.addCylinder(0f, -0.18f, -2.2f, 10.5f, 10.5f, 0.36f, 36, 0xFF2B263B.toInt(), 'Y', metallic = 0.78f, roughness = 0.14f, detailType = 8f)
        m.addCylinder(0f, -0.02f, -2.2f, 10.65f, 10.65f, 0.08f, 36, 0xFFFFB830.toInt(), 'Y', emissive = 1.15f, detailType = 3f)
        m.addCylinder(0f, -0.04f, -2.2f, 8.2f, 8.2f, 0.06f, 32, 0xFF14B8A6.toInt(), 'Y', emissive = 0.55f, detailType = 3f)
        for (angDeg in listOf(35f, 90f, 145f, 215f, 270f, 325f)) {
            val rad = Math.toRadians(angDeg.toDouble()).toFloat()
            val px = cos(rad) * 14.5f
            val pz = -2.2f + sin(rad) * 14.5f
            m.addCylinder(px, 4.0f, pz, 0.24f, 0.18f, 8.0f, 8, 0xFF473E59.toInt(), 'Y', metallic = 0.65f, roughness = 0.35f)
            m.addSphere(px, 8.1f, pz, 0.52f, 0.36f, 0.52f, 8, 10, 0xFFFFDF99.toInt(), emissive = 1.45f, detailType = 3f)
        }
        for (i in 0..2) {
            m.addCylinder(-9.8f, 0.35f + i * 0.55f, -7.8f, 0.85f, 0.85f, 0.50f, 14, 0xFF1E1F26.toInt(), 'Y', roughness = 0.88f)
        }
        m.addBeveledBox(9.2f, 1.05f, -7.5f, 2.2f, 2.1f, 1.1f, 0.08f, 0xFFB8293D.toInt(), metallic = 0.5f, roughness = 0.35f)
        return m.uploadToGpu()
    }

    /**
     * Additive-friendly dual xenon headlight flare + forward volumetric light cones
     * used for flashing oncoming cars and player high-beam glow.
     */
    private fun buildHeadlightGlowMesh(): GpuMesh {
        val m = MeshBuilder()
        val warmBeam = 0xFF6E5C38.toInt()
        val brightLens = 0xFFFFF8DC.toInt()
        for (side in listOf(-0.62f, 0.62f)) {
            m.addSphere(side, 0f, 0.04f, 0.30f, 0.24f, 0.16f, 6, 8, brightLens, emissive = 1.70f, detailType = 3f)
            m.addCylinder(side, -0.10f, 3.10f, 0.14f, 1.38f, 6.0f, 8, warmBeam, 'Z', emissive = 0.78f, detailType = 3f, capEnds = false)
        }
        return m.uploadToGpu()
    }
}
