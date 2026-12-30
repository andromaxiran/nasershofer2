package com.example.engine

import com.example.data.CargoType
import kotlin.math.cos
import kotlin.math.sin

class TruckAssets(
    val cabBody: GpuMesh,
    val cabGlass: GpuMesh,
    val wheelSingle: GpuMesh,
    val wheelDual: GpuMesh,
    val trailerChassis: GpuMesh,
    val steeringWheel: GpuMesh,
    val cargoMeshes: Map<CargoType, GpuMesh>,
    val naserTorsoHead: GpuMesh,
    val naserLeftArm: GpuMesh,
    val naserRightArm: GpuMesh,
    val naserLeftLeg: GpuMesh,
    val naserRightLeg: GpuMesh,
    val akbarTorsoHead: GpuMesh,
    val akbarLeftArm: GpuMesh,
    val akbarRightArm: GpuMesh,
    val akbarLeftLeg: GpuMesh,
    val akbarRightLeg: GpuMesh,
    val rahmanTorsoHead: GpuMesh,
    val rahmanLeftArm: GpuMesh,
    val rahmanRightArm: GpuMesh,
    val rahmanLeftLeg: GpuMesh,
    val rahmanRightLeg: GpuMesh
) {
    fun release() {
        cabBody.release()
        cabGlass.release()
        wheelSingle.release()
        wheelDual.release()
        trailerChassis.release()
        steeringWheel.release()
        cargoMeshes.values.forEach { it.release() }
        naserTorsoHead.release()
        naserLeftArm.release()
        naserRightArm.release()
        naserLeftLeg.release()
        naserRightLeg.release()
        akbarTorsoHead.release()
        akbarLeftArm.release()
        akbarRightArm.release()
        akbarLeftLeg.release()
        akbarRightLeg.release()
        rahmanTorsoHead.release()
        rahmanLeftArm.release()
        rahmanRightArm.release()
        rahmanLeftLeg.release()
        rahmanRightLeg.release()
    }
}

object TruckMeshFactory {

    private const val CHASSIS_DARK = 0xFF21222B.toInt()
    private const val CHROME = 0xFFECEFF4.toInt()
    private const val GLASS = 0xFF1A3A4A.toInt()
    private const val PAINT_PLACEHOLDER = 0xFFE87A14.toInt() // tinted dynamically via uTintColor (detailType = 5)
    private const val CREAM = 0xFFF5E6C8.toInt()
    private const val TEAL_STRIPE = 0xFF14B8A6.toInt()
    private const val AMBER_GLOW = 0xFFFFB42B.toInt()
    private const val HEADLIGHT_GLOW = 0xFFFFF4CC.toInt()
    private const val TAILLIGHT_RED = 0xFFFF2E2E.toInt()

    fun buildAll(): TruckAssets {
        val cargoMap = CargoType.entries.associateWith { buildCargoMesh(it) }
        return TruckAssets(
            cabBody = buildIranianCabTractor(),
            cabGlass = buildCabGlass(),
            wheelSingle = MeshBuilder().apply { addDetailedWheel(0.56f, 0.34f, dual = false) }.uploadToGpu(),
            wheelDual = MeshBuilder().apply { addDetailedWheel(0.56f, 0.30f, dual = true) }.uploadToGpu(),
            trailerChassis = buildTrailerChassis(),
            steeringWheel = buildSteeringWheel(),
            cargoMeshes = cargoMap,
            naserTorsoHead = buildNaserBodyAndHead(),
            naserLeftArm = buildNaserLimb(0.11f, 0.62f, 0xFF14B8A6.toInt(), 0xFFD99E76.toInt(), isArm = true),
            naserRightArm = buildNaserLimb(0.11f, 0.62f, 0xFF14B8A6.toInt(), 0xFFD99E76.toInt(), isArm = true),
            naserLeftLeg = buildNaserLimb(0.13f, 0.72f, 0xFF2D3340.toInt(), 0xFF4A3123.toInt(), isArm = false),
            naserRightLeg = buildNaserLimb(0.13f, 0.72f, 0xFF2D3340.toInt(), 0xFF4A3123.toInt(), isArm = false),
            akbarTorsoHead = buildAkbarBodyAndHead(),
            akbarLeftArm = buildNaserLimb(0.11f, 0.60f, 0xFF1E4E79.toInt(), 0xFFD99E76.toInt(), isArm = true),
            akbarRightArm = buildAkbarWrenchArm(),
            akbarLeftLeg = buildNaserLimb(0.13f, 0.70f, 0xFF1B3A5C.toInt(), 0xFF2B2420.toInt(), isArm = false),
            akbarRightLeg = buildNaserLimb(0.13f, 0.70f, 0xFF1B3A5C.toInt(), 0xFF2B2420.toInt(), isArm = false),
            rahmanTorsoHead = buildRahmanBodyAndHead(),
            rahmanLeftArm = buildNaserLimb(0.11f, 0.60f, 0xFF2E5A44.toInt(), 0xFFD99E76.toInt(), isArm = true),
            rahmanRightArm = buildRahmanClipboardArm(),
            rahmanLeftLeg = buildNaserLimb(0.13f, 0.70f, 0xFF3E3A34.toInt(), 0xFF2B2420.toInt(), isArm = false),
            rahmanRightLeg = buildNaserLimb(0.13f, 0.70f, 0xFF3E3A34.toInt(), 0xFF2B2420.toInt(), isArm = false)
        )
    }

    /**
     * Centerpiece stylized Iranian cab-over heavy tractor truck.
     * Forward = +Z, Ground = Y=0, Axle center Y=0.56.
     */
    private fun buildIranianCabTractor(): GpuMesh {
        val m = MeshBuilder()

        // Heavy steel chassis frame rails
        m.addBox(-0.48f, 0.78f, 0.1f, 0.18f, 0.28f, 6.2f, CHASSIS_DARK, metallic = 0.5f, roughness = 0.55f)
        m.addBox(0.48f, 0.78f, 0.1f, 0.18f, 0.28f, 6.2f, CHASSIS_DARK, metallic = 0.5f, roughness = 0.55f)
        // Crossmembers
        for (cz in listOf(-2.5f, -1.2f, 0.2f, 1.5f, 2.7f)) {
            m.addBox(0f, 0.76f, cz, 0.96f, 0.16f, 0.16f, 0xFF2B2D3A.toInt(), metallic = 0.4f, roughness = 0.6f)
        }
        // Rear axle differentials & drive shafts
        m.addCylinder(0f, 0.56f, -1.15f, 0.14f, 0.14f, 2.15f, 10, CHASSIS_DARK, 'X', metallic = 0.5f, roughness = 0.55f)
        m.addCylinder(0f, 0.56f, -2.42f, 0.14f, 0.14f, 2.15f, 10, CHASSIS_DARK, 'X', metallic = 0.5f, roughness = 0.55f)
        m.addSphere(0f, 0.56f, -1.15f, 0.28f, 0.26f, 0.28f, 8, 10, 0xFF2D2F3B.toInt(), metallic = 0.6f, roughness = 0.5f)
        m.addSphere(0f, 0.56f, -2.42f, 0.28f, 0.26f, 0.28f, 8, 10, 0xFF2D2F3B.toInt(), metallic = 0.6f, roughness = 0.5f)

        // Fifth-wheel hitch plate
        m.addCylinder(0f, 1.04f, -1.65f, 0.56f, 0.54f, 0.16f, 14, 0xFF343744.toInt(), 'Y', metallic = 0.7f, roughness = 0.42f)
        m.addBox(0f, 0.96f, -1.65f, 0.95f, 0.10f, 0.90f, CHASSIS_DARK, metallic = 0.5f, roughness = 0.55f)

        // Metallic cylindrical side fuel tanks (classic Iranian chrome look!)
        m.addCylinder(-1.05f, 0.78f, 0.18f, 0.31f, 0.31f, 1.48f, 14, CHROME, 'Z', metallic = 0.92f, roughness = 0.18f)
        m.addCylinder(1.05f, 0.78f, 0.18f, 0.31f, 0.31f, 1.48f, 14, CHROME, 'Z', metallic = 0.92f, roughness = 0.18f)
        // Fuel tank straps
        for (sx in listOf(-1.05f, 1.05f)) {
            m.addCylinder(sx, 0.78f, -0.22f, 0.325f, 0.325f, 0.08f, 14, CHASSIS_DARK, 'Z', metallic = 0.4f, roughness = 0.6f)
            m.addCylinder(sx, 0.78f, 0.58f, 0.325f, 0.325f, 0.08f, 14, CHASSIS_DARK, 'Z', metallic = 0.4f, roughness = 0.6f)
        }

        // Rear fenders over dual axles
        for (side in listOf(-1f, 1f)) {
            m.addBeveledBox(side * 1.12f, 1.18f, -1.78f, 0.62f, 0.12f, 2.75f, 0.05f, 0xFF282A35.toInt(), metallic = 0.35f, roughness = 0.55f)
            m.addBox(side * 1.12f, 0.62f, -3.12f, 0.58f, 0.62f, 0.06f, 0xFF191B22.toInt(), metallic = 0.05f, roughness = 0.9f)
            // Rear LED taillight bars
            m.addBox(side * 0.78f, 0.78f, -3.02f, 0.52f, 0.16f, 0.08f, TAILLIGHT_RED, emissive = 1.0f, detailType = 3f)
            m.addBox(side * 0.58f, 0.78f, -3.03f, 0.12f, 0.12f, 0.08f, AMBER_GLOW, emissive = 0.9f, detailType = 3f)
        }

        // === SCULPTED HOLLOW METALLIC CAB (detailType = 5 responds to player's paint livery!) ===
        // Lower cab skirt & wheel arch housing (below driver eye level)
        m.addBeveledBox(0f, 1.48f, 2.02f, 2.48f, 1.18f, 2.24f, 0.14f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
        // Hollow upper cab greenhouse so CameraMode.CABIN looks straight out the windshield!
        // Roof shell
        m.addBeveledBox(0f, 3.04f, 1.92f, 2.38f, 0.14f, 2.02f, 0.06f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
        // Rear sleeper wall
        m.addBeveledBox(0f, 2.52f, 1.00f, 2.38f, 1.14f, 0.18f, 0.06f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
        // Left & right rear cab pillars + A-pillars + lower door window sills
        for (side in listOf(-1f, 1f)) {
            m.addBeveledBox(side * 1.12f, 2.52f, 1.34f, 0.14f, 1.12f, 0.56f, 0.04f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
            m.addBeveledBox(side * 1.13f, 2.54f, 2.86f, 0.13f, 1.08f, 0.16f, 0.04f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
            m.addBox(side * 1.14f, 2.06f, 2.18f, 0.10f, 0.24f, 1.30f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
        }
        // Front cowl under windshield
        m.addBox(0f, 2.06f, 2.94f, 2.36f, 0.24f, 0.18f, PAINT_PLACEHOLDER, metallic = 0.72f, roughness = 0.24f, detailType = 5f)
        // Classic cream two-tone accent side panel stripes
        m.addBox(-1.25f, 1.88f, 1.96f, 0.04f, 0.22f, 1.96f, CREAM, metallic = 0.45f, roughness = 0.35f)
        m.addBox(1.25f, 1.88f, 1.96f, 0.04f, 0.22f, 1.96f, CREAM, metallic = 0.45f, roughness = 0.35f)
        // Aerodynamic sleeper roof fairing / spoiler
        m.addBeveledBox(0f, 3.36f, 1.66f, 2.18f, 0.58f, 1.48f, 0.18f, PAINT_PLACEHOLDER, metallic = 0.74f, roughness = 0.22f, detailType = 5f)

        // Wrap-around sun visor above windshield
        m.addBeveledBox(0f, 3.04f, 2.98f, 2.36f, 0.16f, 0.42f, 0.05f, 0xFF2B2430.toInt(), metallic = 0.55f, roughness = 0.3f)
        // 5 warm glowing roof clearance marker lights
        for (lx in listOf(-0.82f, -0.41f, 0f, 0.41f, 0.82f)) {
            m.addSphere(lx, 3.16f, 2.96f, 0.08f, 0.06f, 0.08f, 6, 8, AMBER_GLOW, emissive = 1.15f, detailType = 3f)
        }
        // Chrome air horns on roof
        for (hx in listOf(-0.78f, 0.78f)) {
            m.addCylinder(hx, 3.68f, 1.98f, 0.05f, 0.11f, 0.68f, 10, CHROME, 'Z', metallic = 0.96f, roughness = 0.14f)
        }

        // Center windshield pillar & wipers
        m.addBox(0f, 2.58f, 2.98f, 0.06f, 0.86f, 0.05f, CHASSIS_DARK, metallic = 0.3f, roughness = 0.6f)
        m.addBox(-0.46f, 2.18f, 3.01f, 0.52f, 0.04f, 0.04f, 0xFF14151C.toInt())
        m.addBox(0.36f, 2.18f, 3.01f, 0.52f, 0.04f, 0.04f, 0xFF14151C.toInt())
        // Traditional Iranian red & saffron gold cab curtain fringe along top windshield
        m.addBox(0f, 2.93f, 2.86f, 2.04f, 0.13f, 0.05f, 0xFF9B1C2E.toInt(), roughness = 0.85f)
        for (tx in listOf(-0.88f, -0.58f, -0.28f, 0f, 0.28f, 0.58f, 0.88f)) {
            m.addSphere(tx, 2.84f, 2.86f, 0.055f, 0.045f, 0.03f, 5, 6, AMBER_GLOW, emissive = 0.25f)
        }

        // Cab interior dark dashboard & Left-Hand-Drive (+X) illuminated cluster
        m.addBox(0f, 2.02f, 2.68f, 2.08f, 0.32f, 0.42f, 0xFF232028.toInt(), metallic = 0.12f, roughness = 0.78f)
        m.addBox(0.55f, 2.18f, 2.60f, 0.52f, 0.16f, 0.12f, 0xFF0E3B3E.toInt(), emissive = 0.65f, detailType = 3f)
        m.addBox(0.42f, 2.19f, 2.53f, 0.14f, 0.11f, 0.03f, 0xFF2DD4BF.toInt(), emissive = 1.0f, detailType = 3f)
        m.addBox(0.66f, 2.19f, 2.53f, 0.14f, 0.11f, 0.03f, 0xFFFFB830.toInt(), emissive = 1.0f, detailType = 3f)
        // Driver seat (left +X) & passenger seat (right -X)
        m.addBox(0.62f, 1.88f, 1.72f, 0.52f, 0.65f, 0.45f, 0xFF4A3628.toInt(), metallic = 0.05f, roughness = 0.85f)
        m.addBox(-0.62f, 1.88f, 1.72f, 0.52f, 0.65f, 0.45f, 0xFF4A3628.toInt(), metallic = 0.05f, roughness = 0.85f)

        // Bold sculpted chrome radiator grille
        m.addBeveledBox(0f, 1.50f, 3.16f, 1.18f, 0.82f, 0.10f, 0.04f, CHROME, metallic = 0.96f, roughness = 0.14f)
        m.addBox(0f, 1.50f, 3.20f, 1.04f, 0.70f, 0.06f, 0xFF17181E.toInt(), metallic = 0.3f, roughness = 0.6f)
        for (gy in listOf(1.25f, 1.38f, 1.51f, 1.64f, 1.77f)) {
            m.addBox(0f, gy, 3.23f, 1.02f, 0.05f, 0.04f, CHROME, metallic = 0.98f, roughness = 0.12f)
        }
        // Subtle Persian tricolor heritage emblem bar above grille
        m.addBox(-0.28f, 1.98f, 3.19f, 0.28f, 0.06f, 0.04f, 0xFF22A85B.toInt())
        m.addBox(0f, 1.98f, 3.19f, 0.28f, 0.06f, 0.04f, 0xFFF7F7F7.toInt())
        m.addBox(0.28f, 1.98f, 3.19f, 0.28f, 0.06f, 0.04f, 0xFFD93B3B.toInt())

        // Heavy chrome bumper with signature Persian turquoise decorative stripe!
        m.addBeveledBox(0f, 0.80f, 3.14f, 2.54f, 0.44f, 0.38f, 0.08f, CHROME, metallic = 0.92f, roughness = 0.18f)
        m.addBox(0f, 0.80f, 3.34f, 2.40f, 0.11f, 0.04f, TEAL_STRIPE, metallic = 0.5f, roughness = 0.28f)
        // License plate
        m.addBox(0f, 0.65f, 3.34f, 0.68f, 0.15f, 0.03f, 0xFFF7F7F2.toInt(), metallic = 0.1f, roughness = 0.5f)
        m.addBox(-0.28f, 0.65f, 3.35f, 0.11f, 0.14f, 0.03f, 0xFF1E56A0.toInt())

        // Twin glowing headlights + warm amber corner signals
        for (side in listOf(-1f, 1f)) {
            m.addBox(side * 0.92f, 1.24f, 3.17f, 0.46f, 0.24f, 0.10f, 0xFF1F222A.toInt(), metallic = 0.8f, roughness = 0.25f)
            m.addSphere(side * 0.84f, 1.24f, 3.22f, 0.12f, 0.10f, 0.06f, 8, 10, HEADLIGHT_GLOW, emissive = 1.4f, detailType = 3f)
            m.addSphere(side * 1.04f, 1.24f, 3.21f, 0.08f, 0.08f, 0.05f, 6, 8, AMBER_GLOW, emissive = 1.2f, detailType = 3f)
            // Fog lights in bumper
            m.addSphere(side * 0.94f, 0.78f, 3.33f, 0.09f, 0.07f, 0.05f, 6, 8, HEADLIGHT_GLOW, emissive = 1.15f, detailType = 3f)
            // Chrome boarding steps & wheel arch flares
            m.addBox(side * 1.24f, 0.96f, 2.28f, 0.18f, 0.06f, 0.62f, CHROME, metallic = 0.9f, roughness = 0.2f)
            m.addBox(side * 1.24f, 1.22f, 2.28f, 0.18f, 0.06f, 0.62f, CHROME, metallic = 0.9f, roughness = 0.2f)
            // Door chrome handles
            m.addBox(side * 1.26f, 1.98f, 1.72f, 0.05f, 0.06f, 0.22f, CHROME, metallic = 0.95f, roughness = 0.15f)
            // Side wing mirrors on tubular chrome arms
            m.addBox(side * 1.38f, 2.78f, 2.66f, 0.36f, 0.05f, 0.05f, CHROME, metallic = 0.95f, roughness = 0.15f)
            m.addBox(side * 1.38f, 2.28f, 2.66f, 0.36f, 0.05f, 0.05f, CHROME, metallic = 0.95f, roughness = 0.15f)
            m.addBeveledBox(side * 1.54f, 2.54f, 2.66f, 0.16f, 0.56f, 0.22f, 0.04f, CHROME, metallic = 0.92f, roughness = 0.18f)
            m.addBox(side * 1.54f, 2.54f, 2.54f, 0.12f, 0.48f, 0.04f, GLASS, metallic = 0.9f, roughness = 0.06f, detailType = 4f)
            // Twin gleaming vertical chrome exhaust stacks behind cab!
            m.addCylinder(side * 1.18f, 2.42f, 0.72f, 0.09f, 0.09f, 2.65f, 12, CHROME, 'Y', metallic = 0.97f, roughness = 0.14f)
            m.addCylinder(side * 1.18f, 3.82f, 0.68f, 0.09f, 0.12f, 0.32f, 12, CHROME, 'Y', metallic = 0.97f, roughness = 0.14f)
            // Heat shield sleeve
            m.addCylinder(side * 1.18f, 2.15f, 0.72f, 0.115f, 0.115f, 1.35f, 12, 0xFFCFD6DE.toInt(), 'Y', metallic = 0.9f, roughness = 0.28f)
        }

        // Front axle beam under bumper
        m.addCylinder(0f, 0.56f, 1.98f, 0.12f, 0.12f, 2.18f, 8, CHASSIS_DARK, 'X', metallic = 0.5f, roughness = 0.55f)

        return m.uploadToGpu()
    }

    /** Articulated semi-trailer chassis pivoted around kingpin origin (0,0,0), extending backwards along -Z */
    private fun buildTrailerChassis(): GpuMesh {
        val m = MeshBuilder()

        // Heavy flatbed deck & perimeter frame rails
        m.addBeveledBox(0f, 1.18f, -4.4f, 2.54f, 0.24f, 9.8f, 0.06f, 0xFF3E3532.toInt(), metallic = 0.35f, roughness = 0.62f)
        // Side rub rails with safety stripes
        for (side in listOf(-1f, 1f)) {
            m.addBox(side * 1.28f, 1.18f, -4.4f, 0.06f, 0.20f, 9.75f, 0xFFD97706.toInt(), metallic = 0.5f, roughness = 0.4f)
            // Amber side marker LEDs
            for (mz in listOf(-0.6f, -2.5f, -4.4f, -6.3f, -8.2f)) {
                m.addBox(side * 1.31f, 1.16f, mz, 0.04f, 0.08f, 0.14f, AMBER_GLOW, emissive = 1.1f, detailType = 3f)
            }
            // Retracted landing legs near front
            m.addBox(side * 0.85f, 0.80f, -1.6f, 0.14f, 0.62f, 0.14f, CHASSIS_DARK, metallic = 0.5f, roughness = 0.55f)
            // Rear mudflaps & axle mudguards
            m.addBox(side * 1.12f, 1.04f, -7.2f, 0.60f, 0.08f, 2.85f, 0xFF262832.toInt(), metallic = 0.3f, roughness = 0.6f)
            m.addBox(side * 1.12f, 0.56f, -8.68f, 0.58f, 0.64f, 0.06f, 0xFF1A1C22.toInt(), metallic = 0.05f, roughness = 0.9f)
            // Rear trailer brake lights
            m.addBox(side * 0.84f, 0.96f, -9.28f, 0.54f, 0.18f, 0.08f, TAILLIGHT_RED, emissive = 1.15f, detailType = 3f)
        }
        // Front headboard bulkhead wall
        m.addBeveledBox(0f, 2.10f, 0.42f, 2.48f, 1.72f, 0.16f, 0.05f, 0xFF4A4E5D.toInt(), metallic = 0.55f, roughness = 0.42f)
        // Rear chrome underride bumper bar
        m.addBox(0f, 0.68f, -9.22f, 2.38f, 0.22f, 0.14f, CHROME, metallic = 0.9f, roughness = 0.2f)
        // Tandem rear axle beams
        m.addCylinder(0f, 0.56f, -6.55f, 0.12f, 0.12f, 2.15f, 8, CHASSIS_DARK, 'X', metallic = 0.5f, roughness = 0.55f)
        m.addCylinder(0f, 0.56f, -7.85f, 0.12f, 0.12f, 2.15f, 8, CHASSIS_DARK, 'X', metallic = 0.5f, roughness = 0.55f)
        // Kingpin support under deck front
        m.addCylinder(0f, 0.96f, 0f, 0.18f, 0.18f, 0.24f, 10, CHASSIS_DARK, 'Y', metallic = 0.6f, roughness = 0.45f)
        // Side stainless steel toolbox & mounted spare wheel under flatbed
        m.addBeveledBox(-0.88f, 0.78f, -3.6f, 0.65f, 0.48f, 1.35f, 0.04f, CHROME, metallic = 0.88f, roughness = 0.22f)
        m.addCylinder(0.45f, 0.74f, -4.4f, 0.48f, 0.48f, 0.28f, 14, 0xFF1D1E24.toInt(), 'Y', roughness = 0.88f)
        m.addCylinder(0.45f, 0.74f, -4.4f, 0.24f, 0.24f, 0.30f, 10, CHROME, 'Y', metallic = 0.9f, roughness = 0.2f)

        return m.uploadToGpu()
    }

    /** Detailed steering wheel mesh used in cabin camera */
    private fun buildSteeringWheel(): GpuMesh {
        val m = MeshBuilder()
        val segs = 20
        val r = 0.28f
        for (i in 0 until segs) {
            val a0 = i * (2f * Math.PI.toFloat() / segs)
            val a1 = (i + 1) * (2f * Math.PI.toFloat() / segs)
            val x = (cos(a0) + cos(a1)) * 0.5f * r
            val y = (sin(a0) + sin(a1)) * 0.5f * r
            m.addSphere(x, y, 0f, 0.048f, 0.048f, 0.042f, 6, 8, 0xFF1E1F28.toInt(), metallic = 0.2f, roughness = 0.6f)
        }
        m.addCylinder(0f, 0f, 0f, 0.075f, 0.075f, 0.05f, 12, 0xFF333645.toInt(), 'Z', metallic = 0.6f, roughness = 0.35f)
        m.addBox(0f, -0.14f, 0f, 0.05f, 0.26f, 0.03f, 0xFFD97706.toInt(), metallic = 0.8f, roughness = 0.25f)
        m.addBox(-0.14f, 0f, 0f, 0.26f, 0.05f, 0.03f, 0xFF3A3D4C.toInt(), metallic = 0.6f, roughness = 0.4f)
        m.addBox(0.14f, 0f, 0f, 0.26f, 0.05f, 0.03f, 0xFF3A3D4C.toInt(), metallic = 0.6f, roughness = 0.4f)
        return m.uploadToGpu()
    }

    /** 9 distinct richly modeled 3D cargo loads sitting on trailer deck (Y >= 1.30, Z in [-9.0, 0.1]) */
    private fun buildCargoMesh(type: CargoType): GpuMesh {
        val m = MeshBuilder()
        when (type) {
            CargoType.SAND -> {
                buildDumpWalls(m, 0xFFC2592B.toInt())
                // Sculpted golden sand dunes piled inside the dump bed
                m.addSphere(0f, 2.02f, -2.5f, 1.12f, 0.92f, 2.0f, 10, 12, 0xFFE3B162.toInt(), roughness = 0.92f, detailType = 2f)
                m.addSphere(0f, 2.28f, -4.6f, 1.16f, 1.10f, 2.2f, 10, 12, 0xFFDDA453.toInt(), roughness = 0.92f, detailType = 2f)
                m.addSphere(0f, 1.98f, -6.9f, 1.10f, 0.88f, 1.9f, 10, 12, 0xFFE6BB72.toInt(), roughness = 0.92f, detailType = 2f)
            }
            CargoType.GRAVEL -> {
                buildDumpWalls(m, 0xFF3B6E8C.toInt())
                m.addSphere(0f, 2.08f, -2.6f, 1.14f, 0.98f, 2.1f, 8, 10, 0xFF8C8D94.toInt(), roughness = 0.95f, detailType = 2f)
                m.addSphere(0f, 2.34f, -4.7f, 1.16f, 1.18f, 2.1f, 8, 10, 0xFF72737A.toInt(), roughness = 0.95f, detailType = 2f)
                m.addSphere(0f, 2.02f, -6.8f, 1.10f, 0.92f, 1.9f, 8, 10, 0xFF9A9AA0.toInt(), roughness = 0.95f, detailType = 2f)
            }
            CargoType.STEEL -> {
                // Heavy bundled I-beams with orange ratchet straps!
                for (row in 0..2) {
                    for (col in 0..2) {
                        val bx = (col - 1) * 0.72f
                        val by = 1.62f + row * 0.44f
                        m.addBox(bx, by, -4.45f, 0.54f, 0.34f, 8.6f, 0xFF6B7785.toInt(), metallic = 0.86f, roughness = 0.32f)
                        m.addBox(bx, by + 0.14f, -4.45f, 0.58f, 0.08f, 8.62f, 0xFF9BA6B2.toInt(), metallic = 0.92f, roughness = 0.24f)
                    }
                }
                for (sz in listOf(-1.6f, -4.4f, -7.2f)) {
                    m.addBox(0f, 2.06f, sz, 2.38f, 1.48f, 0.12f, 0xFFFF6D00.toInt(), roughness = 0.55f)
                }
            }
            CargoType.CEMENT -> {
                // Wooden pallets loaded with white/teal stacked cement bags
                for (pz in listOf(-1.8f, -4.4f, -7.0f)) {
                    m.addBox(0f, 1.38f, pz, 2.24f, 0.16f, 2.15f, 0xFF9E7043.toInt(), roughness = 0.85f)
                    for (layer in 0..4) {
                        val ly = 1.56f + layer * 0.24f
                        val bagCol = if (layer % 2 == 0) 0xFFE8E4DA.toInt() else 0xFFD9D5CB.toInt()
                        m.addBeveledBox(-0.55f, ly, pz - 0.48f, 1.0f, 0.22f, 0.96f, 0.04f, bagCol, roughness = 0.9f)
                        m.addBeveledBox(0.55f, ly, pz - 0.48f, 1.0f, 0.22f, 0.96f, 0.04f, bagCol, roughness = 0.9f)
                        m.addBeveledBox(-0.55f, ly, pz + 0.48f, 1.0f, 0.22f, 0.96f, 0.04f, bagCol, roughness = 0.9f)
                        m.addBeveledBox(0.55f, ly, pz + 0.48f, 1.0f, 0.22f, 0.96f, 0.04f, bagCol, roughness = 0.9f)
                    }
                    m.addBox(0f, 2.08f, pz, 2.30f, 0.16f, 2.22f, 0xFF14B8A6.toInt(), roughness = 0.55f)
                }
            }
            CargoType.CONTAINER -> {
                // Iconic corrugated Persian-teal 40ft shipping container
                val cMain = 0xFF0E7C7B.toInt()
                val cRib = 0xFF0A5C5B.toInt()
                m.addBeveledBox(0f, 2.66f, -4.45f, 2.48f, 2.68f, 9.05f, 0.06f, cMain, metallic = 0.52f, roughness = 0.45f)
                for (i in 0 until 16) {
                    val rz = -0.35f - i * 0.54f
                    m.addBox(-1.25f, 2.66f, rz, 0.05f, 2.45f, 0.22f, cRib, metallic = 0.55f, roughness = 0.48f)
                    m.addBox(1.25f, 2.66f, rz, 0.05f, 2.45f, 0.22f, cRib, metallic = 0.55f, roughness = 0.48f)
                }
                // Warm saffron emblem stripe down sides
                m.addBox(-1.26f, 2.66f, -4.45f, 0.04f, 0.48f, 6.2f, 0xFFFFB42B.toInt(), metallic = 0.4f, roughness = 0.38f)
                m.addBox(1.26f, 2.66f, -4.45f, 0.04f, 0.48f, 6.2f, 0xFFFFB42B.toInt(), metallic = 0.4f, roughness = 0.38f)
                // Chrome lock bars on rear doors
                m.addCylinder(-0.36f, 2.66f, -9.02f, 0.03f, 0.03f, 2.3f, 6, CHROME, 'Y', metallic = 0.95f, roughness = 0.2f)
                m.addCylinder(0.36f, 2.66f, -9.02f, 0.03f, 0.03f, 2.3f, 6, CHROME, 'Y', metallic = 0.95f, roughness = 0.2f)
            }
            CargoType.CONSTRUCTION -> {
                // Yellow cement mixer drum + orange industrial generator unit
                m.addBeveledBox(0f, 1.98f, -2.4f, 1.92f, 1.32f, 2.6f, 0.08f, 0xFFE86A14.toInt(), metallic = 0.55f, roughness = 0.38f)
                m.addBox(0f, 2.10f, -2.4f, 1.98f, 0.42f, 1.4f, 0xFF282B36.toInt(), metallic = 0.4f, roughness = 0.55f)
                m.addCylinder(0f, 2.38f, -6.25f, 0.98f, 0.68f, 3.1f, 16, 0xFFFFB703.toInt(), 'Z', metallic = 0.65f, roughness = 0.30f)
                m.addCylinder(0f, 2.38f, -6.25f, 1.02f, 1.02f, 0.24f, 16, 0xFF262A34.toInt(), 'Z', metallic = 0.5f, roughness = 0.5f)
                m.addBox(0f, 1.62f, -6.25f, 1.65f, 0.62f, 2.8f, 0xFF343844.toInt(), metallic = 0.5f, roughness = 0.5f)
            }
            CargoType.AGRICULTURAL -> {
                // Wooden crates brimming with bright saffron oranges and striped green watermelons!
                for (pz in listOf(-1.6f, -4.4f, -7.2f)) {
                    for (side in listOf(-0.58f, 0.58f)) {
                        m.addBox(side, 1.82f, pz, 1.05f, 1.02f, 2.25f, 0xFFA67541.toInt(), roughness = 0.85f)
                        val fruitCol = if (pz == -4.4f) 0xFF2D8A4E.toInt() else 0xFFFF8C14.toInt()
                        for (fx in listOf(-0.28f, 0.28f)) {
                            for (fz in listOf(-0.65f, 0f, 0.65f)) {
                                m.addSphere(side + fx, 2.38f, pz + fz, 0.24f, 0.22f, 0.26f, 6, 8, fruitCol, roughness = 0.5f)
                            }
                        }
                    }
                }
            }
            CargoType.TIMBER -> {
                // Stacked heavy cedar logs clamped by steel side stanchions
                for (sz in listOf(-1.6f, -4.4f, -7.2f)) {
                    m.addBox(-1.22f, 2.38f, sz, 0.14f, 2.15f, 0.16f, 0xFF2A2E3A.toInt(), metallic = 0.7f, roughness = 0.4f)
                    m.addBox(1.22f, 2.38f, sz, 0.14f, 2.15f, 0.16f, 0xFF2A2E3A.toInt(), metallic = 0.7f, roughness = 0.4f)
                }
                val logColors = listOf(0xFF8C5A34.toInt(), 0xFF734526.toInt(), 0xFF9C6941.toInt())
                var idx = 0
                for (row in 0..2) {
                    val count = 4 - row
                    for (c in 0 until count) {
                        val lx = (c - (count - 1) * 0.5f) * 0.58f
                        val ly = 1.59f + row * 0.49f
                        m.addCylinder(lx, ly, -4.45f, 0.27f, 0.26f, 8.75f, 10, logColors[idx++ % logColors.size], 'Z', roughness = 0.88f)
                        m.addCylinder(lx, ly, -0.06f, 0.22f, 0.22f, 0.04f, 10, 0xFFD9AE7E.toInt(), 'Z', roughness = 0.82f)
                        m.addCylinder(lx, ly, -8.84f, 0.22f, 0.22f, 0.04f, 10, 0xFFD9AE7E.toInt(), 'Z', roughness = 0.82f)
                    }
                }
            }
            CargoType.MACHINERY -> {
                // Massive industrial turbine + precision blue control unit
                m.addBeveledBox(0f, 1.52f, -4.45f, 2.28f, 0.44f, 8.2f, 0.05f, 0xFF323746.toInt(), metallic = 0.65f, roughness = 0.45f)
                m.addCylinder(0f, 2.55f, -3.5f, 0.96f, 0.96f, 3.8f, 16, 0xFFCFD8E3.toInt(), 'Z', metallic = 0.92f, roughness = 0.22f)
                for (rz in listOf(-2.0f, -3.5f, -5.0f)) {
                    m.addCylinder(0f, 2.55f, rz, 1.08f, 1.08f, 0.22f, 16, 0xFFE65100.toInt(), 'Z', metallic = 0.7f, roughness = 0.35f)
                }
                m.addBeveledBox(0f, 2.42f, -7.0f, 2.08f, 1.62f, 2.1f, 0.08f, 0xFF1D4E89.toInt(), metallic = 0.72f, roughness = 0.3f)
                m.addBox(0f, 2.85f, -8.08f, 0.65f, 0.45f, 0.06f, 0xFF22C55E.toInt(), emissive = 0.85f, detailType = 3f)
            }
        }
        return m.uploadToGpu()
    }

    private fun buildDumpWalls(m: MeshBuilder, wallColor: Int) {
        m.addBox(-1.22f, 1.98f, -4.45f, 0.14f, 1.38f, 8.95f, wallColor, metallic = 0.45f, roughness = 0.48f)
        m.addBox(1.22f, 1.98f, -4.45f, 0.14f, 1.38f, 8.95f, wallColor, metallic = 0.45f, roughness = 0.48f)
        m.addBox(0f, 1.98f, -8.88f, 2.54f, 1.38f, 0.14f, wallColor, metallic = 0.45f, roughness = 0.48f)
        for (rz in listOf(-1.2f, -3.2f, -5.2f, -7.2f)) {
            m.addBox(-1.30f, 1.98f, rz, 0.08f, 1.34f, 0.16f, 0xFF262A34.toInt(), metallic = 0.5f, roughness = 0.5f)
            m.addBox(1.30f, 1.98f, rz, 0.08f, 1.34f, 0.16f, 0xFF262A34.toInt(), metallic = 0.5f, roughness = 0.5f)
        }
    }

    /**
     * Expressive stylized 3D Naser character!
     * Origin at hip level (Y=0.75 above ground).
     */
    private fun buildNaserBodyAndHead(): GpuMesh {
        val m = MeshBuilder()
        val skin = 0xFFD99E76.toInt()
        val shirt = 0xFF14B8A6.toInt()
        val vest = 0xFF4B382A.toInt()
        val mustache = 0xFF141114.toInt()
        val cap = 0xFF262B38.toInt()

        // Torso with quilted vest over turquoise collared shirt
        m.addBeveledBox(0f, 0.36f, 0f, 0.62f, 0.72f, 0.42f, 0.10f, vest, roughness = 0.85f)
        m.addBox(0f, 0.44f, 0.20f, 0.20f, 0.54f, 0.06f, shirt, roughness = 0.72f)
        // Gold belt buckle
        m.addBox(0f, 0.04f, 0.21f, 0.14f, 0.09f, 0.04f, 0xFFFFB830.toInt(), metallic = 0.85f, roughness = 0.25f)
        // Neck
        m.addCylinder(0f, 0.78f, 0f, 0.11f, 0.11f, 0.16f, 10, skin, 'Y', roughness = 0.72f)

        // Large expressive cartoon head
        m.addSphere(0f, 1.08f, 0f, 0.28f, 0.31f, 0.28f, 12, 14, skin, roughness = 0.62f)
        // Ears
        m.addSphere(-0.27f, 1.06f, 0f, 0.06f, 0.08f, 0.05f, 6, 8, skin, roughness = 0.65f)
        m.addSphere(0.27f, 1.06f, 0f, 0.06f, 0.08f, 0.05f, 6, 8, skin, roughness = 0.65f)
        // Prominent friendly nose
        m.addSphere(0f, 1.04f, 0.28f, 0.07f, 0.09f, 0.08f, 8, 10, 0xFFCE8F66.toInt(), roughness = 0.6f)
        // Expressive eyes (white + glossy dark pupil)
        for (sx in listOf(-0.11f, 0.11f)) {
            m.addSphere(sx, 1.14f, 0.23f, 0.062f, 0.068f, 0.035f, 8, 10, 0xFFFFFAF0.toInt(), roughness = 0.25f)
            m.addSphere(sx, 1.14f, 0.26f, 0.034f, 0.038f, 0.02f, 6, 8, 0xFF141114.toInt(), metallic = 0.4f, roughness = 0.12f)
            // Thick expressive eyebrows
            m.addBox(sx, 1.24f, 0.24f, 0.11f, 0.038f, 0.04f, mustache, roughness = 0.9f)
        }
        // Signature huge curved black Iranian mustache!
        m.addBeveledBox(0f, 0.97f, 0.27f, 0.28f, 0.085f, 0.09f, 0.03f, mustache, roughness = 0.92f)
        m.addSphere(-0.16f, 0.96f, 0.25f, 0.08f, 0.052f, 0.055f, 6, 8, mustache, roughness = 0.92f)
        m.addSphere(0.16f, 0.96f, 0.25f, 0.08f, 0.052f, 0.055f, 6, 8, mustache, roughness = 0.92f)
        // Cheeky white smile peeking below mustache
        m.addBox(0f, 0.91f, 0.24f, 0.16f, 0.045f, 0.04f, 0xFFFFFAF0.toInt(), roughness = 0.35f)

        // Classic dark peaked Iranian driver cap
        m.addSphere(0f, 1.24f, -0.02f, 0.30f, 0.18f, 0.30f, 10, 12, cap, halfDome = true, roughness = 0.78f)
        m.addBox(0f, 1.23f, 0.22f, 0.40f, 0.04f, 0.28f, 0xFF1B1F29.toInt(), roughness = 0.72f)
        m.addBox(0f, 1.28f, 0.27f, 0.10f, 0.05f, 0.03f, 0xFFFFB830.toInt(), metallic = 0.8f, roughness = 0.3f)

        return m.uploadToGpu()
    }

    private fun buildNaserLimb(radius: Float, length: Float, mainCol: Int, tipCol: Int, isArm: Boolean): GpuMesh {
        val m = MeshBuilder()
        m.addCylinder(0f, -length * 0.5f, 0f, radius * 0.88f, radius, length, 10, mainCol, 'Y', roughness = 0.82f)
        if (isArm) {
            m.addSphere(0f, -length, 0f, radius * 0.9f, radius * 0.9f, radius * 0.9f, 8, 8, tipCol, roughness = 0.65f)
        } else {
            // Boot at bottom of leg
            m.addBeveledBox(0f, -length - 0.06f, 0.08f, radius * 1.9f, 0.16f, 0.32f, 0.03f, tipCol, roughness = 0.7f)
        }
        return m.uploadToGpu()
    }

    /** Stylized Akbar Mechanic in blue workshop coveralls, orange cap, beard, and wrench! */
    private fun buildAkbarBodyAndHead(): GpuMesh {
        val m = MeshBuilder()
        val skin = 0xFFD2936B.toInt()
        val overalls = 0xFF1E4E79.toInt()
        val shirt = 0xFFE87A14.toInt()
        val beard = 0xFF3E3A3D.toInt()
        val cap = 0xFFD95B26.toInt()

        m.addBeveledBox(0f, 0.35f, 0f, 0.64f, 0.70f, 0.42f, 0.10f, overalls, roughness = 0.86f)
        m.addBox(0f, 0.56f, 0.20f, 0.24f, 0.26f, 0.06f, shirt, roughness = 0.75f)
        m.addBox(0f, 0.16f, 0.21f, 0.34f, 0.22f, 0.05f, 0xFF173A5A.toInt(), roughness = 0.8f) // chest tool pocket
        m.addBox(-0.08f, 0.28f, 0.23f, 0.04f, 0.14f, 0.03f, 0xFFFFB830.toInt(), metallic = 0.8f, roughness = 0.25f)
        m.addCylinder(0f, 0.76f, 0f, 0.11f, 0.11f, 0.16f, 10, skin, 'Y', roughness = 0.72f)

        m.addSphere(0f, 1.06f, 0f, 0.27f, 0.30f, 0.27f, 12, 14, skin, roughness = 0.62f)
        m.addSphere(0f, 1.02f, 0.27f, 0.065f, 0.085f, 0.075f, 8, 10, 0xFFC8835B.toInt(), roughness = 0.6f)
        for (sx in listOf(-0.10f, 0.10f)) {
            m.addSphere(sx, 1.12f, 0.22f, 0.058f, 0.062f, 0.035f, 8, 10, 0xFFFFFAF0.toInt(), roughness = 0.25f)
            m.addSphere(sx, 1.12f, 0.25f, 0.032f, 0.035f, 0.02f, 6, 8, 0xFF141114.toInt(), metallic = 0.4f, roughness = 0.12f)
            m.addBox(sx, 1.21f, 0.23f, 0.11f, 0.035f, 0.04f, beard, roughness = 0.9f)
        }
        // Mechanic mustache & short beard
        m.addBeveledBox(0f, 0.93f, 0.23f, 0.30f, 0.14f, 0.11f, 0.04f, beard, roughness = 0.92f)
        m.addBox(0f, 0.91f, 0.25f, 0.14f, 0.04f, 0.04f, 0xFFFFFAF0.toInt(), roughness = 0.35f)
        // Orange mechanic cap
        m.addSphere(0f, 1.22f, -0.02f, 0.29f, 0.18f, 0.29f, 10, 12, cap, halfDome = true, roughness = 0.76f)
        m.addBox(0f, 1.21f, 0.22f, 0.38f, 0.04f, 0.26f, 0xFF262A34.toInt(), roughness = 0.72f)
        return m.uploadToGpu()
    }

    private fun buildAkbarWrenchArm(): GpuMesh {
        val m = MeshBuilder()
        m.addCylinder(0f, -0.30f, 0f, 0.10f, 0.11f, 0.60f, 10, 0xFF1E4E79.toInt(), 'Y', roughness = 0.82f)
        m.addSphere(0f, -0.60f, 0f, 0.095f, 0.095f, 0.095f, 8, 8, 0xFFD2936B.toInt(), roughness = 0.65f)
        // Shiny chrome spanner wrench in hand!
        m.addBox(0f, -0.64f, 0.18f, 0.05f, 0.05f, 0.48f, CHROME, metallic = 0.95f, roughness = 0.18f)
        m.addBox(0f, -0.64f, 0.43f, 0.14f, 0.06f, 0.11f, CHROME, metallic = 0.95f, roughness = 0.18f)
        return m.uploadToGpu()
    }

    /** Exterior glossy cab glass separated so CameraMode.CABIN can hide opaque panes for clear driving view */
    private fun buildCabGlass(): GpuMesh {
        val m = MeshBuilder()
        // Front wrap-around windshield
        m.addBox(0f, 2.56f, 2.94f, 2.12f, 0.84f, 0.06f, GLASS, metallic = 0.82f, roughness = 0.08f, detailType = 4f)
        // Side door windows
        m.addBox(-1.17f, 2.56f, 2.18f, 0.05f, 0.76f, 1.16f, GLASS, metallic = 0.82f, roughness = 0.08f, detailType = 4f)
        m.addBox(1.17f, 2.56f, 2.18f, 0.05f, 0.76f, 1.16f, GLASS, metallic = 0.82f, roughness = 0.08f, detailType = 4f)
        // Roof skylights
        m.addBox(-0.42f, 3.38f, 2.34f, 0.62f, 0.22f, 0.18f, GLASS, metallic = 0.8f, roughness = 0.12f, detailType = 4f)
        m.addBox(0.42f, 3.38f, 2.34f, 0.62f, 0.22f, 0.18f, GLASS, metallic = 0.8f, roughness = 0.12f, detailType = 4f)
        return m.uploadToGpu()
    }

    /** Friendly Rahman cargo terminal foreman in olive shirt, saffron safety vest, and clipboard */
    private fun buildRahmanBodyAndHead(): GpuMesh {
        val m = MeshBuilder()
        val skin = 0xFFD99E76.toInt()
        val shirt = 0xFF2E5A44.toInt()
        val vest = 0xFFF59E0B.toInt()
        val hair = 0xFF2A2628.toInt()

        m.addBeveledBox(0f, 0.35f, 0f, 0.60f, 0.68f, 0.40f, 0.10f, vest, roughness = 0.78f)
        m.addBox(0f, 0.44f, 0.19f, 0.22f, 0.50f, 0.06f, shirt, roughness = 0.75f)
        m.addBox(0f, 0.20f, 0.21f, 0.58f, 0.07f, 0.04f, 0xFFE2E8F0.toInt(), emissive = 0.35f, detailType = 3f) // reflective vest stripe
        m.addCylinder(0f, 0.75f, 0f, 0.11f, 0.11f, 0.15f, 10, skin, 'Y', roughness = 0.72f)

        m.addSphere(0f, 1.05f, 0f, 0.26f, 0.29f, 0.26f, 12, 14, skin, roughness = 0.62f)
        m.addSphere(0f, 1.01f, 0.26f, 0.065f, 0.08f, 0.07f, 8, 10, 0xFFCE8F66.toInt(), roughness = 0.6f)
        for (sx in listOf(-0.10f, 0.10f)) {
            m.addSphere(sx, 1.11f, 0.21f, 0.056f, 0.060f, 0.032f, 8, 10, 0xFFFFFAF0.toInt(), roughness = 0.25f)
            m.addSphere(sx, 1.11f, 0.24f, 0.032f, 0.035f, 0.02f, 6, 8, 0xFF141114.toInt(), metallic = 0.4f, roughness = 0.12f)
            m.addBox(sx, 1.19f, 0.22f, 0.10f, 0.032f, 0.04f, hair, roughness = 0.9f)
        }
        m.addBeveledBox(0f, 0.95f, 0.25f, 0.22f, 0.065f, 0.07f, 0.025f, hair, roughness = 0.9f)
        m.addBox(0f, 0.90f, 0.24f, 0.14f, 0.04f, 0.04f, 0xFFFFFAF0.toInt(), roughness = 0.35f)
        // Yellow cargo terminal hard hat
        m.addSphere(0f, 1.22f, 0f, 0.29f, 0.18f, 0.30f, 10, 12, 0xFFFFC845.toInt(), halfDome = true, metallic = 0.25f, roughness = 0.35f)
        m.addBox(0f, 1.21f, 0.22f, 0.38f, 0.04f, 0.22f, 0xFFFFC845.toInt(), roughness = 0.35f)
        return m.uploadToGpu()
    }

    private fun buildRahmanClipboardArm(): GpuMesh {
        val m = MeshBuilder()
        m.addCylinder(0f, -0.30f, 0f, 0.10f, 0.11f, 0.60f, 10, 0xFF2E5A44.toInt(), 'Y', roughness = 0.82f)
        m.addSphere(0f, -0.60f, 0f, 0.095f, 0.095f, 0.095f, 8, 8, 0xFFD99E76.toInt(), roughness = 0.65f)
        // Cargo delivery clipboard + manifest paper
        m.addBox(0f, -0.62f, 0.18f, 0.24f, 0.03f, 0.32f, 0xFF8C5A34.toInt(), roughness = 0.7f)
        m.addBox(0f, -0.60f, 0.18f, 0.20f, 0.02f, 0.26f, 0xFFF8FAFC.toInt(), roughness = 0.45f)
        return m.uploadToGpu()
    }
}
