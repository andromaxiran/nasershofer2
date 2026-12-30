package com.example.engine

import com.example.data.RouteBiome
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class WorldAssets(
    val staticWorldMesh: GpuMesh,
    val npcCarMesh: GpuMesh,
    val npcTruckMesh: GpuMesh,
    val beaconRingMesh: GpuMesh,
    val skyDomeMesh: GpuMesh,
    val garageFloorMesh: GpuMesh
) {
    fun release() {
        staticWorldMesh.release()
        npcCarMesh.release()
        npcTruckMesh.release()
        beaconRingMesh.release()
        skyDomeMesh.release()
        garageFloorMesh.release()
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
            // Main asphalt road surface (CCW from above: +Z cross +X = +Y)
            m.quad(
                Vec3(x0 - hw, y0, z), Vec3(x1 - hw, y1, z1),
                Vec3(x1 + hw, y1, z1), Vec3(x0 + hw, y0, z),
                Math3D.colorToRgb(asphaltColor),
                metallic = if (biome == RouteBiome.CASPIAN_FOREST) 0.35f else 0.08f,
                roughness = if (biome == RouteBiome.CASPIAN_FOREST) 0.32f else 0.78f,
                detailType = 1f,
                customNormal = up
            )

            // Raised gravel/earth shoulders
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
                // Yellow edge line markings
                val lx = x0 + side * (hw - 0.45f)
                val lx1 = x1 + side * (hw - 0.45f)
                m.quad(
                    Vec3(lx - 0.14f, y0 + 0.04f, z), Vec3(lx1 - 0.14f, y1 + 0.04f, z1),
                    Vec3(lx1 + 0.14f, y1 + 0.04f, z1), Vec3(lx + 0.14f, y0 + 0.04f, z),
                    Math3D.colorToRgb(lineYellow), emissive = 0.08f, roughness = 0.55f, customNormal = up
                )
            }

            // Crisp dashed white center line
            if (segIdx % 2 == 0) {
                m.quad(
                    Vec3(x0 - 0.16f, y0 + 0.045f, z + 0.6f), Vec3(x1 - 0.16f, y1 + 0.045f, z1 - 0.6f),
                    Vec3(x1 + 0.16f, y1 + 0.045f, z1 - 0.6f), Vec3(x0 + 0.16f, y0 + 0.045f, z + 0.6f),
                    Math3D.colorToRgb(lineWhite), roughness = 0.5f, customNormal = up
                )
            }

            // Guardrails & reflective chevron posts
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
                    m.addBox(gx0 - side * 0.12f, y0 + 0.78f, z, 0.06f, 0.16f, 0.18f, reflCol, emissive = 0.7f, detailType = 3f)
                }
            }

            // Sculpted flanking Iranian valley terrain ribbons
            val viaduct = RoadSpline.isOnViaduct(z)
            for (side in listOf(-1f, 1f)) {
                val tCol = if (segIdx % 2 == 0) biome.terrainColor else biome.terrainAltColor
                val innerX0 = x0 + side * sw
                val innerX1 = x1 + side * sw
                val midX0 = x0 + side * 38f
                val midX1 = x1 + side * 38f
                val farX0 = x0 + side * 125f
                val farX1 = x1 + side * 125f

                val valleyDrop = if (viaduct) -16f else 0f
                val midY0 = y0 + valleyDrop + sin(z * 0.03f + side) * 2.5f
                val midY1 = y1 + valleyDrop + sin(z1 * 0.03f + side) * 2.5f
                val peakBoost = if (biome == RouteBiome.ZAGROS_PASS || biome == RouteBiome.CASPIAN_FOREST) 34f else 17f
                val farY0 = midY0 + peakBoost + abs(sin(z * 0.017f + side * 1.4f)) * 28f
                val farY1 = midY1 + peakBoost + abs(sin(z1 * 0.017f + side * 1.4f)) * 28f

                if (side > 0) {
                    m.quad(
                        Vec3(innerX0, y0 - 0.3f, z), Vec3(innerX1, y1 - 0.3f, z1),
                        Vec3(midX1, midY1, z1), Vec3(midX0, midY0, z),
                        Math3D.colorToRgb(tCol), roughness = 0.94f, detailType = 2f
                    )
                    m.quad(
                        Vec3(midX0, midY0, z), Vec3(midX1, midY1, z1),
                        Vec3(farX1, farY1, z1), Vec3(farX0, farY0, z),
                        Math3D.colorToRgb(biome.mountainColor), roughness = 0.96f, detailType = 2f
                    )
                } else {
                    m.quad(
                        Vec3(midX0, midY0, z), Vec3(midX1, midY1, z1),
                        Vec3(innerX1, y1 - 0.3f, z1), Vec3(innerX0, y0 - 0.3f, z),
                        Math3D.colorToRgb(tCol), roughness = 0.94f, detailType = 2f
                    )
                    m.quad(
                        Vec3(farX0, farY0, z), Vec3(farX1, farY1, z1),
                        Vec3(midX1, midY1, z1), Vec3(midX0, midY0, z),
                        Math3D.colorToRgb(biome.mountainColor), roughness = 0.96f, detailType = 2f
                    )
                }
            }

            // Scatter scenic trees, canyon boulders, and desert bushes away from asphalt
            if (segIdx % 3 == 0 && !viaduct && !RoadSpline.isInTunnel(z)) {
                val side = if (rng.nextBoolean()) 1f else -1f
                val dist = 12.5f + rng.nextFloat() * 19f
                val tx = x0 + side * dist
                val ty = y0 + (dist - sw) * 0.04f - 0.3f
                when (biome) {
                    RouteBiome.CASPIAN_FOREST -> {
                        addCypressOrPine(m, tx, ty, z, 1.0f + rng.nextFloat() * 0.9f, 0xFF235234.toInt())
                        addCypressOrPine(m, x0 - side * (14f + rng.nextFloat() * 16f), y0 - 0.2f, z + 2f, 1.2f, 0xFF2D6641.toInt())
                    }
                    RouteBiome.SHIRAZ_VILLAGE -> {
                        addCypressOrPine(m, tx, ty, z, 0.9f + rng.nextFloat() * 0.6f, 0xFF3E6E3B.toInt())
                    }
                    RouteBiome.KAVIR_DESERT -> {
                        if (rng.nextFloat() < 0.35f) addDesertBoulder(m, tx, ty, z, 1.8f + rng.nextFloat() * 2.2f, 0xFFB07B4E.toInt())
                        else addDesertShrub(m, tx, ty, z, 0xFF7D8C50.toInt())
                    }
                    else -> {
                        if (rng.nextFloat() < 0.45f) addCypressOrPine(m, tx, ty, z, 0.85f + rng.nextFloat() * 0.65f, 0xFF3D5C38.toInt())
                        else addDesertBoulder(m, tx, ty, z, 1.6f + rng.nextFloat() * 2.5f, 0xFF9C5D43.toInt())
                    }
                }
            }

            // Dramatic stone viaduct arched piers!
            if (viaduct && segIdx % 4 == 0) {
                addViaductPier(m, x0, y0, z)
            }

            // Dramatic overhead Iranian street lights along city/terminal/tunnel zones
            if (segIdx % 8 == 0 && (z < 90f || z > routeLength - 40f || biome == RouteBiome.ISFAHAN_TERMINAL)) {
                addHighwayLampPost(m, x0 + RoadSpline.GUARDRAIL_OFFSET + 0.8f, y0, z, -1f)
                addHighwayLampPost(m, x0 - RoadSpline.GUARDRAIL_OFFSET - 0.8f, y0, z, 1f)
            }

            z = z1
            segIdx++
        }

        // === ICONIC LANDMARKS ===
        // 1. Origin Industrial Cargo Terminal (z ~ 15..55)
        addCargoTerminal(m, RoadSpline.centerX(20f, seed), RoadSpline.elevationY(20f, seed), 20f, isOrigin = true)

        // 2. Overhead Persian green directional highway sign gantries
        for (signZ in listOf(120f, 385f, routeLength - 85f)) {
            if (signZ < routeLength + 40f) {
                addHighwaySignGantry(m, RoadSpline.centerX(signZ, seed), RoadSpline.elevationY(signZ, seed), signZ)
            }
        }

        // 3. Iranian Mudbrick Village with gleaming turquoise mosque dome & badgir windcatchers
        addIranianVillage(m, RoadSpline.centerX(185f, seed) + 26f, RoadSpline.elevationY(185f, seed) + 1.0f, 185f)

        // 4. Roadside Fuel Station (glowing canopy, pumps) around 45% of route
        val fuelZ = (routeLength * 0.44f).coerceIn(190f, 380f)
        addFuelStation(m, RoadSpline.centerX(fuelZ, seed) - 14.5f, RoadSpline.elevationY(fuelZ, seed), fuelZ)

        // 5. Mountain Tunnel Portal (only if route reaches z=510)
        if (routeLength > 520f) {
            addMountainTunnel(m, seed)
        }

        // 6. Destination Warehouse & Delivery Terminal
        addCargoTerminal(m, RoadSpline.centerX(routeLength, seed), RoadSpline.elevationY(routeLength, seed), routeLength, isOrigin = false)

        // 7. Visible cracked asphalt potholes along the route
        val potholes = RoadSpline.potholesForRoute(routeLength, seed)
        for (ph in potholes) {
            val px = RoadSpline.centerX(ph.z, seed) + ph.laneOffset
            val py = RoadSpline.elevationY(ph.z, seed)
            // Outer worn asphalt rim + dark recessed pothole center + yellow/orange subtle hazard crack
            m.addCylinder(px, py + 0.025f, ph.z, ph.radius * 1.18f, ph.radius * 1.12f, 0.05f, 12, 0xFF47434B.toInt(), 'Y', roughness = 0.95f, detailType = 2f)
            m.addCylinder(px, py + 0.032f, ph.z, ph.radius * 0.86f, ph.radius * 0.82f, 0.055f, 12, 0xFF17151B.toInt(), 'Y', roughness = 0.98f)
            m.addCylinder(px, py + 0.042f, ph.z, ph.radius * 0.55f, ph.radius * 0.50f, 0.045f, 10, 0xFF0E0C10.toInt(), 'Y', roughness = 1.0f)
        }

        return WorldAssets(
            staticWorldMesh = m.uploadToGpu(),
            npcCarMesh = buildNpcCar(),
            npcTruckMesh = buildNpcLightTruck(),
            beaconRingMesh = buildBeaconRing(),
            skyDomeMesh = buildSkyDome(),
            garageFloorMesh = buildGarageTurntable()
        )
    }

    private fun addCypressOrPine(m: MeshBuilder, x: Float, y: Float, z: Float, scale: Float, leafCol: Int) {
        m.addCylinder(x, y + 1.1f * scale, z, 0.22f * scale, 0.14f * scale, 2.2f * scale, 6, 0xFF5C3E2A.toInt(), 'Y', roughness = 0.9f)
        m.addCylinder(x, y + 3.2f * scale, z, 1.35f * scale, 0.22f * scale, 3.2f * scale, 8, leafCol, 'Y', roughness = 0.85f)
        m.addCylinder(x, y + 5.2f * scale, z, 0.95f * scale, 0.08f * scale, 2.8f * scale, 8, leafCol, 'Y', roughness = 0.85f)
    }

    private fun addDesertBoulder(m: MeshBuilder, x: Float, y: Float, z: Float, r: Float, col: Int) {
        m.addSphere(x, y + r * 0.45f, z, r * 1.15f, r * 0.72f, r * 0.95f, 6, 7, col, roughness = 0.94f, detailType = 2f)
    }

    private fun addDesertShrub(m: MeshBuilder, x: Float, y: Float, z: Float, col: Int) {
        m.addSphere(x, y + 0.55f, z, 0.95f, 0.65f, 0.95f, 5, 7, col, roughness = 0.9f)
    }

    private fun addViaductPier(m: MeshBuilder, cx: Float, deckY: Float, z: Float) {
        val stone = 0xFFB08D6A.toInt()
        val stoneDark = 0xFF8C6B4E.toInt()
        // Twin masonry bridge piers dropping deep into canyon
        m.addBox(cx - 5.2f, deckY - 12f, z, 2.6f, 24f, 3.2f, stone, roughness = 0.88f, detailType = 2f)
        m.addBox(cx + 5.2f, deckY - 12f, z, 2.6f, 24f, 3.2f, stone, roughness = 0.88f, detailType = 2f)
        // Connecting deck apron & decorative arch rib
        m.addBox(cx, deckY - 1.1f, z, 15.8f, 1.8f, 24.5f, stoneDark, roughness = 0.86f, detailType = 2f)
        m.addBox(cx, deckY - 4.2f, z, 9.0f, 1.2f, 2.6f, stone, roughness = 0.86f)
    }

    private fun addHighwayLampPost(m: MeshBuilder, x: Float, y: Float, z: Float, armDir: Float) {
        m.addCylinder(x, y + 4.2f, z, 0.14f, 0.10f, 8.4f, 6, 0xFF474E5C.toInt(), 'Y', metallic = 0.7f, roughness = 0.4f)
        m.addBox(x + armDir * 1.4f, y + 8.3f, z, 2.8f, 0.16f, 0.22f, 0xFF474E5C.toInt(), metallic = 0.7f, roughness = 0.4f)
        m.addBox(x + armDir * 2.5f, y + 8.18f, z, 0.65f, 0.14f, 0.36f, 0xFFFFE4A3.toInt(), emissive = 1.25f, detailType = 3f)
    }

    private fun addHighwaySignGantry(m: MeshBuilder, cx: Float, cy: Float, z: Float) {
        val steel = 0xFFC0C6CE.toInt()
        val signGreen = 0xFF0E6B47.toInt()
        m.addCylinder(cx - 9.8f, cy + 4.6f, z, 0.28f, 0.24f, 9.2f, 8, steel, 'Y', metallic = 0.8f, roughness = 0.35f)
        m.addCylinder(cx + 9.8f, cy + 4.6f, z, 0.28f, 0.24f, 9.2f, 8, steel, 'Y', metallic = 0.8f, roughness = 0.35f)
        m.addBox(cx, cy + 8.4f, z, 20.4f, 0.42f, 0.42f, steel, metallic = 0.8f, roughness = 0.35f)
        // Iconic Iranian green overhead directional sign boards with white border accents
        m.addBeveledBox(cx - 3.6f, cy + 8.3f, z - 0.32f, 5.4f, 2.2f, 0.16f, 0.05f, signGreen, roughness = 0.42f)
        m.addBeveledBox(cx + 3.6f, cy + 8.3f, z - 0.32f, 5.4f, 2.2f, 0.16f, 0.05f, signGreen, roughness = 0.42f)
        m.addBox(cx - 3.6f, cy + 8.9f, z - 0.42f, 3.6f, 0.22f, 0.04f, 0xFFFFFFFF.toInt(), emissive = 0.4f, detailType = 3f)
        m.addBox(cx + 3.6f, cy + 8.9f, z - 0.42f, 3.6f, 0.22f, 0.04f, 0xFFFFFFFF.toInt(), emissive = 0.4f, detailType = 3f)
        m.addBox(cx - 3.6f, cy + 7.65f, z - 0.42f, 0.65f, 0.65f, 0.04f, 0xFFFFB830.toInt(), emissive = 0.7f, detailType = 3f)
        m.addBox(cx + 3.6f, cy + 7.65f, z - 0.42f, 0.65f, 0.65f, 0.04f, 0xFFFFB830.toInt(), emissive = 0.7f, detailType = 3f)
    }

    private fun addIranianVillage(m: MeshBuilder, vx: Float, vy: Float, vz: Float) {
        val adobe = 0xFFD9AE7E.toInt()
        val adobeShade = 0xFFC29566.toInt()
        val turquoise = 0xFF14B8A6.toInt()
        val gold = 0xFFFFC845.toInt()

        // Mosque base with arched portal + gleaming turquoise dome & minaret!
        m.addBeveledBox(vx, vy + 4.0f, vz, 11f, 8f, 11f, 0.25f, adobe, roughness = 0.88f)
        m.addBeveledBox(vx - 5.6f, vy + 3.5f, vz, 0.8f, 6.2f, 4.2f, 0.1f, turquoise, metallic = 0.35f, roughness = 0.28f)
        m.addCylinder(vx, vy + 8.6f, vz, 3.8f, 3.8f, 2.2f, 16, 0xFFEAE2CF.toInt(), 'Y', roughness = 0.7f)
        m.addSphere(vx, vy + 9.4f, vz, 4.1f, 4.8f, 4.1f, 12, 16, turquoise, metallic = 0.45f, roughness = 0.18f, halfDome = true)
        m.addCylinder(vx, vy + 14.8f, vz, 0.16f, 0.05f, 1.8f, 8, gold, 'Y', metallic = 0.95f, roughness = 0.18f)
        // Minaret tower
        m.addCylinder(vx - 6.2f, vy + 8.5f, vz + 6.5f, 0.95f, 0.72f, 17f, 10, adobeShade, 'Y', roughness = 0.82f)
        m.addCylinder(vx - 6.2f, vy + 15.2f, vz + 6.5f, 1.25f, 1.25f, 1.2f, 10, turquoise, 'Y', metallic = 0.35f, roughness = 0.28f)
        m.addSphere(vx - 6.2f, vy + 17.0f, vz + 6.5f, 0.85f, 1.4f, 0.85f, 8, 10, turquoise, metallic = 0.45f, roughness = 0.18f, halfDome = true)

        // Traditional mudbrick courtyard houses & Yazd-style badgir windcatchers
        val houses = listOf(
            Triple(vx + 12f, vz - 9f, 1.0f),
            Triple(vx + 6f, vz + 14f, 0.85f),
            Triple(vx + 17f, vz + 4f, 1.15f),
            Triple(vx - 4f, vz - 15f, 0.9f)
        )
        for ((hx, hz, hs) in houses) {
            m.addBeveledBox(hx, vy + 2.5f * hs, hz, 6.5f * hs, 5.0f * hs, 7.2f * hs, 0.15f, adobeShade, roughness = 0.9f)
            // Badgir windcatcher tower
            m.addBox(hx + 1.4f, vy + 6.8f * hs, hz, 1.6f, 4.5f * hs, 1.6f, adobe, roughness = 0.85f)
            m.addBox(hx + 1.4f, vy + 7.4f * hs, hz, 1.72f, 1.4f, 0.35f, 0xFF3E3028.toInt())
        }
    }

    private fun addFuelStation(m: MeshBuilder, fx: Float, fy: Float, fz: Float) {
        val red = 0xFFD93B3B.toInt()
        val white = 0xFFF4EFE8.toInt()
        // Asphalt apron
        m.addBox(fx + 2f, fy + 0.05f, fz, 15f, 0.12f, 24f, 0xFF2B2C35.toInt(), roughness = 0.72f)
        // Bright canopy roof
        m.addBeveledBox(fx, fy + 5.6f, fz, 8.8f, 0.85f, 15.5f, 0.12f, white, metallic = 0.3f, roughness = 0.35f)
        m.addBox(fx, fy + 5.6f, fz, 9.0f, 0.38f, 15.7f, red, emissive = 0.45f, detailType = 3f)
        // Pillars
        for (pz in listOf(fz - 5.5f, fz + 5.5f)) {
            m.addBox(fx - 3.2f, fy + 2.8f, pz, 0.55f, 5.6f, 0.55f, white, roughness = 0.45f)
            m.addBox(fx + 3.2f, fy + 2.8f, pz, 0.55f, 5.6f, 0.55f, white, roughness = 0.45f)
            // Fuel dispenser pumps
            m.addBeveledBox(fx, fy + 1.25f, pz, 0.95f, 2.3f, 0.72f, 0.06f, red, metallic = 0.4f, roughness = 0.35f)
            m.addBox(fx + 0.5f, fy + 1.75f, pz, 0.06f, 0.42f, 0.45f, 0xFF22C55E.toInt(), emissive = 1.0f, detailType = 3f)
        }
        // glowing under-canopy strips
        m.addBox(fx, fy + 5.12f, fz, 2.5f, 0.08f, 11.5f, 0xFFFFF1C2.toInt(), emissive = 1.3f, detailType = 3f)
    }

    private fun addCargoTerminal(m: MeshBuilder, cx: Float, cy: Float, cz: Float, isOrigin: Boolean) {
        val brick = 0xFFB86B43.toInt()
        val yellow = 0xFFFFB703.toInt()
        val containerColors = listOf(0xFF0E7C7B.toInt(), 0xFFD95B26.toInt(), 0xFF264653.toInt(), 0xFFE9A03B.toInt())

        // Grand arched brick Iranian terminal gate spanning the highway
        m.addBox(cx - 10.2f, cy + 5.2f, cz, 2.8f, 10.4f, 3.2f, brick, roughness = 0.85f)
        m.addBox(cx + 10.2f, cy + 5.2f, cz, 2.8f, 10.4f, 3.2f, brick, roughness = 0.85f)
        m.addBeveledBox(cx, cy + 9.6f, cz, 23.6f, 2.6f, 3.4f, 0.15f, brick, roughness = 0.85f)
        m.addBox(cx, cy + 9.6f, cz, 14.5f, 1.0f, 3.6f, if (isOrigin) 0xFF14B8A6.toInt() else 0xFFFF8C1A.toInt(), emissive = 0.65f, detailType = 3f)

        // Stacked shipping containers beside terminal
        for (i in 0..3) {
            val side = if (i % 2 == 0) 1f else -1f
            val bx = cx + side * (16f + (i / 2) * 4.5f)
            val bz = cz + (i - 1.5f) * 6.5f
            m.addBeveledBox(bx, cy + 1.5f, bz, 3.0f, 3.0f, 8.8f, 0.08f, containerColors[i], metallic = 0.45f, roughness = 0.48f)
            if (i < 2) {
                m.addBeveledBox(bx, cy + 4.55f, bz, 3.0f, 3.0f, 8.8f, 0.08f, containerColors[(i + 2) % 4], metallic = 0.45f, roughness = 0.48f)
            }
        }

        // Iconic yellow industrial gantry crane towering over terminal
        val gx = cx + if (isOrigin) -19f else 19f
        m.addBox(gx - 5.5f, cy + 8.5f, cz, 1.1f, 17f, 1.1f, yellow, metallic = 0.5f, roughness = 0.35f)
        m.addBox(gx + 5.5f, cy + 8.5f, cz, 1.1f, 17f, 1.1f, yellow, metallic = 0.5f, roughness = 0.35f)
        m.addBox(gx, cy + 16.5f, cz, 16.5f, 1.6f, 2.0f, yellow, metallic = 0.5f, roughness = 0.35f)

        // Concrete cement silos
        for (si in 0..2) {
            m.addCylinder(cx + 22f, cy + 6.5f, cz - 14f + si * 5.2f, 2.1f, 2.1f, 13f, 14, 0xFFD0CEC9.toInt(), 'Y', metallic = 0.2f, roughness = 0.65f)
        }
    }

    private fun addMountainTunnel(m: MeshBuilder, seed: Float) {
        val rock = 0xFF6B473B.toInt()
        val z0 = 455f
        val z1 = 510f
        var z = z0
        while (z < z1) {
            val zNext = z + 5.5f
            val cx = RoadSpline.centerX(z, seed)
            val cy = RoadSpline.elevationY(z, seed)
            // Walls + thick vaulted roof
            m.addBox(cx - 8.8f, cy + 4.2f, z + 2.7f, 2.2f, 8.8f, 5.8f, 0xFF4F4644.toInt(), roughness = 0.9f)
            m.addBox(cx + 8.8f, cy + 4.2f, z + 2.7f, 2.2f, 8.8f, 5.8f, 0xFF4F4644.toInt(), roughness = 0.9f)
            m.addBox(cx, cy + 8.8f, z + 2.7f, 22.0f, 3.2f, 6.2f, rock, roughness = 0.95f, detailType = 2f)
            // Warm glowing amber ceiling lights inside tunnel!
            m.addBox(cx, cy + 7.15f, z + 2.7f, 1.8f, 0.22f, 1.6f, 0xFFFFD080.toInt(), emissive = 1.45f, detailType = 3f)
            z = zNext
        }
    }

    private fun buildNpcCar(): GpuMesh {
        val m = MeshBuilder()
        // Stylish stylized Iranian sedan silhouette (Pride/Peugeot homage!)
        m.addBeveledBox(0f, 0.65f, 0f, 1.75f, 0.58f, 4.1f, 0.12f, 0xFFEAECEF.toInt(), metallic = 0.55f, roughness = 0.28f)
        m.addBeveledBox(0f, 1.18f, -0.2f, 1.52f, 0.52f, 2.1f, 0.14f, 0xFFEAECEF.toInt(), metallic = 0.55f, roughness = 0.28f)
        m.addBox(0f, 1.18f, -0.2f, 1.56f, 0.36f, 1.75f, 0xFF1A3A4A.toInt(), metallic = 0.8f, roughness = 0.1f, detailType = 4f)
        // Wheels
        for (wx in listOf(-0.82f, 0.82f)) {
            for (wz in listOf(-1.25f, 1.25f)) {
                m.addCylinder(wx, 0.34f, wz, 0.34f, 0.34f, 0.22f, 10, 0xFF1E1F26.toInt(), 'X', roughness = 0.85f)
            }
        }
        // Taillights & headlights
        m.addBox(-0.62f, 0.72f, -2.06f, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(0.62f, 0.72f, -2.06f, 0.34f, 0.14f, 0.06f, 0xFFFF3030.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(-0.62f, 0.68f, 2.06f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.2f, detailType = 3f)
        m.addBox(0.62f, 0.68f, 2.06f, 0.34f, 0.14f, 0.06f, 0xFFFFF4CC.toInt(), emissive = 1.2f, detailType = 3f)
        return m.uploadToGpu()
    }

    private fun buildNpcLightTruck(): GpuMesh {
        val m = MeshBuilder()
        // Iconic blue Nissan-style Iranian pickup truck!
        m.addBeveledBox(0f, 0.85f, 1.15f, 1.82f, 1.15f, 1.65f, 0.12f, 0xFF1D4E89.toInt(), metallic = 0.6f, roughness = 0.32f)
        m.addBox(0f, 1.12f, 1.98f, 1.6f, 0.48f, 0.08f, 0xFF1A3A4A.toInt(), detailType = 4f)
        m.addBeveledBox(0f, 0.82f, -0.95f, 1.88f, 0.82f, 2.5f, 0.06f, 0xFF1D4E89.toInt(), metallic = 0.5f, roughness = 0.4f)
        m.addBox(0f, 1.28f, -0.95f, 1.72f, 0.38f, 2.25f, 0xFF22A85B.toInt(), roughness = 0.85f) // watermelon/produce load
        for (wx in listOf(-0.88f, 0.88f)) {
            for (wz in listOf(-1.3f, 1.2f)) {
                m.addCylinder(wx, 0.38f, wz, 0.38f, 0.38f, 0.24f, 10, 0xFF1E1F26.toInt(), 'X', roughness = 0.88f)
            }
        }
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
        // Floating glowing chevron marker above ring
        m.addCylinder(0f, 6.2f, 0f, 0.1f, 1.35f, 2.2f, 4, 0xFF2DD4BF.toInt(), 'Y', emissive = 1.5f, detailType = 3f)
        return m.uploadToGpu()
    }

    private fun buildSkyDome(): GpuMesh {
        val m = MeshBuilder()
        // Inside-out cube directions for Sky Shader
        val s = 1f
        val v = arrayOf(
            Vec3(-s, -s, -s), Vec3(s, -s, -s), Vec3(s, s, -s), Vec3(-s, s, -s),
            Vec3(-s, -s, s), Vec3(s, -s, s), Vec3(s, s, s), Vec3(-s, s, s)
        )
        val n = Vec3(0f, 1f, 0f)
        val rgb = Triple(1f, 1f, 1f)
        m.quad(v[0], v[3], v[2], v[1], rgb, customNormal = n) // back
        m.quad(v[5], v[6], v[7], v[4], rgb, customNormal = n) // front
        m.quad(v[4], v[7], v[3], v[0], rgb, customNormal = n) // left
        m.quad(v[1], v[2], v[6], v[5], rgb, customNormal = n) // right
        m.quad(v[3], v[7], v[6], v[2], rgb, customNormal = n) // top
        m.quad(v[4], v[0], v[1], v[5], rgb, customNormal = n) // bottom
        return m.uploadToGpu()
    }

    private fun buildGarageTurntable(): GpuMesh {
        val m = MeshBuilder()
        // Outer polished garage concrete apron so camera never floats over empty void
        m.addCylinder(0f, -0.34f, -2.2f, 44f, 44f, 0.24f, 40, 0xFF1D1829.toInt(), 'Y', metallic = 0.22f, roughness = 0.55f)
        // Sleek circular polished showroom turntable platform for Garage screen
        m.addCylinder(0f, -0.18f, -2.2f, 10.5f, 10.5f, 0.36f, 36, 0xFF2B263B.toInt(), 'Y', metallic = 0.55f, roughness = 0.26f)
        m.addCylinder(0f, -0.02f, -2.2f, 10.65f, 10.65f, 0.08f, 36, 0xFFFFB830.toInt(), 'Y', emissive = 1.15f, detailType = 3f)
        m.addCylinder(0f, -0.04f, -2.2f, 8.2f, 8.2f, 0.06f, 32, 0xFF14B8A6.toInt(), 'Y', emissive = 0.55f, detailType = 3f)
        // Warm overhead spotlight stand accents & brick workshop pillars
        for (angDeg in listOf(35f, 90f, 145f, 215f, 270f, 325f)) {
            val rad = Math.toRadians(angDeg.toDouble()).toFloat()
            val px = cos(rad) * 14.5f
            val pz = -2.2f + sin(rad) * 14.5f
            m.addCylinder(px, 4.0f, pz, 0.24f, 0.18f, 8.0f, 8, 0xFF473E59.toInt(), 'Y', metallic = 0.65f, roughness = 0.35f)
            m.addSphere(px, 8.1f, pz, 0.52f, 0.36f, 0.52f, 8, 10, 0xFFFFDF99.toInt(), emissive = 1.45f, detailType = 3f)
        }
        // Decorative stacked spare tires & red workshop tool cabinet around perimeter
        for (i in 0..2) {
            m.addCylinder(-9.8f, 0.35f + i * 0.55f, -7.8f, 0.85f, 0.85f, 0.50f, 14, 0xFF1E1F26.toInt(), 'Y', roughness = 0.88f)
        }
        m.addBeveledBox(9.2f, 1.05f, -7.5f, 2.2f, 2.1f, 1.1f, 0.08f, 0xFFB8293D.toInt(), metallic = 0.5f, roughness = 0.35f)
        return m.uploadToGpu()
    }
}
