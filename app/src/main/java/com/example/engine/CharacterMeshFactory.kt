package com.example.engine

/**
 * High-detail sculpted 3D human character factory for Naser, Akbar Mechanic, Rahman,
 * Roadside Police Officers, and Iranian Tea-House Shopkeepers.
 *
 * Uses smooth high-segment heads/limbs, layered clothing (vests, collars, buttons, belts),
 * multi-part expressive faces (eyes with iris & specular catchlights, eyelids, arched brows,
 * sculpted noses, curved handle-bar mustaches, teeth/smile), hands with thumbs, laced boots,
 * subsurface skin material (detailType = 6f), and woven cloth material (detailType = 7f).
 */
class CharacterRig(
    val torsoHead: GpuMesh,
    val leftArm: GpuMesh,
    val rightArm: GpuMesh,
    val leftLeg: GpuMesh,
    val rightLeg: GpuMesh
) {
    fun release() {
        torsoHead.release()
        leftArm.release()
        rightArm.release()
        leftLeg.release()
        rightLeg.release()
    }
}

object CharacterMeshFactory {

    private const val MAT_SKIN = 6f
    private const val MAT_CLOTH = 7f
    private const val CHROME = 0xFFECEFF4.toInt()
    private const val BRASS = 0xFFFFB830.toInt()

    fun buildShadowDisc(): GpuMesh {
        val m = MeshBuilder()
        m.addCylinder(0f, 0.015f, 0f, 0.48f, 0.44f, 0.018f, 16, 0xFF141118.toInt(), 'Y', metallic = 0f, roughness = 1f)
        return m.uploadToGpu()
    }

    fun buildNaserRig(): CharacterRig {
        val skin = 0xFFDF9E74.toInt()
        val shirt = 0xFF14B8A6.toInt()
        val shirtLight = 0xFF5EEAD4.toInt()
        val vest = 0xFF5C3A24.toInt()
        val hair = 0xFF181418.toInt()
        val cap = 0xFF232836.toInt()
        val trousers = 0xFF2A3140.toInt()
        val boot = 0xFF42291A.toInt()

        val m = MeshBuilder()
        // Sculpted athletic/stocky trucker torso with broad shoulders & waist taper
        m.addBeveledBox(0f, 0.40f, 0f, 0.66f, 0.56f, 0.42f, 0.12f, vest, roughness = 0.65f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.12f, 0f, 0.58f, 0.24f, 0.38f, 0.08f, trousers, roughness = 0.85f, detailType = MAT_CLOTH)
        // Quilted vest vertical stitching panels & collar lapels
        for (sx in listOf(-0.22f, 0.22f)) {
            m.addBeveledBox(sx, 0.42f, 0.19f, 0.19f, 0.48f, 0.08f, 0.03f, 0xFF4A2E1B.toInt(), roughness = 0.58f, detailType = MAT_CLOTH)
            // Chest pockets + brass snap buttons
            m.addBox(sx, 0.36f, 0.23f, 0.13f, 0.14f, 0.03f, 0xFF3E2414.toInt(), roughness = 0.62f, detailType = MAT_CLOTH)
            m.addSphere(sx, 0.41f, 0.25f, 0.018f, 0.018f, 0.015f, 6, 6, BRASS, metallic = 0.85f, roughness = 0.25f)
        }
        // Turquoise collared Iranian shirt center + folded V-neck collar + buttons
        m.addBeveledBox(0f, 0.45f, 0.18f, 0.22f, 0.50f, 0.07f, 0.03f, shirt, roughness = 0.72f, detailType = MAT_CLOTH)
        m.addBox(0f, 0.45f, 0.22f, 0.04f, 0.42f, 0.02f, shirtLight, roughness = 0.7f, detailType = MAT_CLOTH)
        for (by in listOf(0.56f, 0.43f, 0.30f)) {
            m.addSphere(0f, by, 0.23f, 0.018f, 0.018f, 0.014f, 6, 6, 0xFFF8FAFC.toInt(), roughness = 0.3f)
        }
        // Folded collar around neck
        m.addCylinder(0f, 0.71f, 0.01f, 0.16f, 0.14f, 0.10f, 14, shirt, 'Y', roughness = 0.72f, detailType = MAT_CLOTH)
        // Leather belt + shiny gold Khavar buckle
        m.addBeveledBox(0f, 0.12f, 0f, 0.61f, 0.085f, 0.41f, 0.02f, 0xFF1E1612.toInt(), roughness = 0.45f)
        m.addBeveledBox(0f, 0.12f, 0.21f, 0.13f, 0.095f, 0.04f, 0.015f, BRASS, metallic = 0.9f, roughness = 0.2f)

        // Sculpted neck & detailed Iranian hero head
        addSculptedHead(
            m = m,
            skinColor = skin,
            hairColor = hair,
            irisColor = 0xFF3E2723.toInt(),
            mustacheScale = 1.35f,
            hasBeard = false,
            hasGlasses = false,
            hasEarCigarette = true
        )

        // Peaked Iranian trucker cap with gold emblem + side hair bangs
        m.addSphere(0f, 1.24f, -0.02f, 0.305f, 0.185f, 0.31f, 14, 18, cap, halfDome = true, roughness = 0.74f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 1.21f, 0.23f, 0.38f, 0.042f, 0.26f, 0.018f, 0xFF141822.toInt(), roughness = 0.55f)
        m.addBox(0f, 1.29f, 0.28f, 0.11f, 0.055f, 0.03f, BRASS, metallic = 0.9f, roughness = 0.22f)
        // Hair tufts at temples & nape
        m.addSphere(-0.24f, 1.15f, -0.04f, 0.06f, 0.10f, 0.14f, 8, 10, hair, roughness = 0.9f)
        m.addSphere(0.24f, 1.15f, -0.04f, 0.06f, 0.10f, 0.14f, 8, 10, hair, roughness = 0.9f)
        m.addSphere(0f, 1.07f, -0.22f, 0.22f, 0.14f, 0.10f, 10, 12, hair, roughness = 0.9f)

        return CharacterRig(
            torsoHead = m.uploadToGpu(),
            leftArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin, hasWatch = true),
            rightArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin, hasWatch = false),
            leftLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot),
            rightLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot)
        )
    }

    /** Seated upper-body Naser mesh placed inside the Khavar cab when driving */
    fun buildNaserSeatedDriver(): GpuMesh {
        val skin = 0xFFDF9E74.toInt()
        val shirt = 0xFF14B8A6.toInt()
        val vest = 0xFF5C3A24.toInt()
        val hair = 0xFF181418.toInt()
        val cap = 0xFF232836.toInt()

        val m = MeshBuilder()
        // Torso & vest
        m.addBeveledBox(0f, 0.40f, 0f, 0.58f, 0.54f, 0.36f, 0.10f, vest, roughness = 0.65f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.44f, 0.16f, 0.20f, 0.44f, 0.06f, 0.02f, shirt, roughness = 0.72f, detailType = MAT_CLOTH)
        m.addCylinder(0f, 0.70f, 0f, 0.15f, 0.13f, 0.09f, 12, shirt, 'Y', roughness = 0.72f, detailType = MAT_CLOTH)
        // Left & right arms reaching forward toward the steering wheel
        for (side in listOf(-1f, 1f)) {
            m.addSphere(side * 0.31f, 0.56f, 0.02f, 0.11f, 0.11f, 0.11f, 8, 10, shirt, roughness = 0.75f, detailType = MAT_CLOTH)
            m.addCylinder(side * 0.28f, 0.48f, 0.24f, 0.085f, 0.095f, 0.46f, 10, shirt, 'Z', roughness = 0.75f, detailType = MAT_CLOTH)
            m.addSphere(side * 0.24f, 0.45f, 0.48f, 0.075f, 0.075f, 0.075f, 8, 10, skin, roughness = 0.5f, detailType = MAT_SKIN)
        }
        addSculptedHead(m, skin, hair, 0xFF3E2723.toInt(), mustacheScale = 1.32f, hasBeard = false, hasGlasses = false, hasEarCigarette = true)
        m.addSphere(0f, 1.24f, -0.02f, 0.30f, 0.18f, 0.30f, 12, 16, cap, halfDome = true, roughness = 0.74f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 1.21f, 0.22f, 0.37f, 0.04f, 0.24f, 0.015f, 0xFF141822.toInt(), roughness = 0.55f)
        m.addBox(0f, 1.28f, 0.27f, 0.10f, 0.05f, 0.03f, BRASS, metallic = 0.9f, roughness = 0.22f)
        return m.uploadToGpu()
    }

    fun buildAkbarRig(): CharacterRig {
        val skin = 0xFFD49268.toInt()
        val overalls = 0xFF1E4E79.toInt()
        val overallsDark = 0xFF163A5C.toInt()
        val shirt = 0xFFE87A14.toInt()
        val beard = 0xFF3A3538.toInt()
        val cap = 0xFFD95B26.toInt()
        val boot = 0xFF28221F.toInt()

        val m = MeshBuilder()
        // Heavy workshop coveralls + orange shirt underneath
        m.addBeveledBox(0f, 0.38f, 0f, 0.68f, 0.56f, 0.44f, 0.11f, overalls, roughness = 0.84f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.11f, 0f, 0.62f, 0.22f, 0.40f, 0.08f, overallsDark, roughness = 0.86f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.56f, 0.19f, 0.26f, 0.28f, 0.07f, 0.02f, shirt, roughness = 0.75f, detailType = MAT_CLOTH)
        m.addCylinder(0f, 0.70f, 0f, 0.16f, 0.14f, 0.09f, 12, shirt, 'Y', roughness = 0.75f, detailType = MAT_CLOTH)
        // Overalls shoulder straps + brass clasps
        for (sx in listOf(-0.18f, 0.18f)) {
            m.addBox(sx, 0.54f, 0.21f, 0.08f, 0.34f, 0.04f, overallsDark, roughness = 0.82f, detailType = MAT_CLOTH)
            m.addBox(sx, 0.41f, 0.23f, 0.07f, 0.05f, 0.03f, BRASS, metallic = 0.9f, roughness = 0.22f)
        }
        // Front bib tool pocket + protruding screwdriver & wrench handle
        m.addBeveledBox(0f, 0.24f, 0.22f, 0.34f, 0.22f, 0.05f, 0.02f, overallsDark, roughness = 0.82f, detailType = MAT_CLOTH)
        m.addCylinder(-0.08f, 0.36f, 0.24f, 0.022f, 0.022f, 0.14f, 8, 0xFFFFB830.toInt(), 'Y', roughness = 0.35f)
        m.addCylinder(0.08f, 0.35f, 0.24f, 0.018f, 0.018f, 0.12f, 8, CHROME, 'Y', metallic = 0.95f, roughness = 0.18f)
        // Red shop rag hanging from waist pocket
        m.addBeveledBox(0.32f, 0.06f, 0.12f, 0.08f, 0.22f, 0.12f, 0.02f, 0xFFC82828.toInt(), roughness = 0.9f, detailType = MAT_CLOTH)

        addSculptedHead(
            m = m,
            skinColor = skin,
            hairColor = beard,
            irisColor = 0xFF4E342E.toInt(),
            mustacheScale = 1.05f,
            hasBeard = true,
            hasGlasses = false,
            hasEarCigarette = false
        )
        // Grease smudge on cheek
        m.addSphere(-0.14f, 1.01f, 0.24f, 0.045f, 0.025f, 0.02f, 6, 6, 0xFF4B423D.toInt(), roughness = 0.9f)

        // Orange workshop cap with charcoal brim & front patch
        m.addSphere(0f, 1.24f, -0.02f, 0.30f, 0.185f, 0.30f, 14, 18, cap, halfDome = true, roughness = 0.74f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 1.21f, 0.22f, 0.38f, 0.042f, 0.25f, 0.018f, 0xFF262A34.toInt(), roughness = 0.65f)
        m.addBox(0f, 1.29f, 0.27f, 0.14f, 0.065f, 0.03f, 0xFFF8FAFC.toInt(), roughness = 0.5f)

        return CharacterRig(
            torsoHead = m.uploadToGpu(),
            leftArm = buildSculptedArm(sleeveColor = overalls, skinColor = skin, shortSleeve = true),
            rightArm = buildSculptedArm(sleeveColor = overalls, skinColor = skin, shortSleeve = true, holdProp = PropType.WRENCH),
            leftLeg = buildSculptedLeg(trouserColor = overallsDark, bootColor = boot),
            rightLeg = buildSculptedLeg(trouserColor = overallsDark, bootColor = boot)
        )
    }

    fun buildRahmanRig(): CharacterRig {
        val skin = 0xFFDF9E74.toInt()
        val shirt = 0xFF2E5A44.toInt()
        val vest = 0xFFF59E0B.toInt()
        val hair = 0xFF2B2628.toInt()
        val trousers = 0xFF3E3A34.toInt()
        val boot = 0xFF28221E.toInt()

        val m = MeshBuilder()
        m.addBeveledBox(0f, 0.39f, 0f, 0.64f, 0.55f, 0.40f, 0.11f, vest, roughness = 0.68f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.12f, 0f, 0.56f, 0.22f, 0.36f, 0.08f, trousers, roughness = 0.86f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.44f, 0.17f, 0.22f, 0.48f, 0.07f, 0.02f, shirt, roughness = 0.72f, detailType = MAT_CLOTH)
        m.addCylinder(0f, 0.70f, 0f, 0.15f, 0.13f, 0.09f, 12, shirt, 'Y', roughness = 0.72f, detailType = MAT_CLOTH)
        // Double horizontal + vertical high-visibility reflective safety strips
        m.addBox(0f, 0.24f, 0f, 0.65f, 0.06f, 0.415f, 0xFFE2E8F0.toInt(), emissive = 0.40f, detailType = 3f)
        m.addBox(0f, 0.38f, 0f, 0.65f, 0.06f, 0.415f, 0xFFE2E8F0.toInt(), emissive = 0.40f, detailType = 3f)
        for (sx in listOf(-0.20f, 0.20f)) {
            m.addBox(sx, 0.52f, 0.20f, 0.07f, 0.26f, 0.03f, 0xFFE2E8F0.toInt(), emissive = 0.40f, detailType = 3f)
        }
        // Terminal staff ID card badge on chest
        m.addBox(-0.18f, 0.49f, 0.22f, 0.09f, 0.12f, 0.02f, 0xFFF8FAFC.toInt(), roughness = 0.4f)
        m.addBox(-0.18f, 0.53f, 0.232f, 0.07f, 0.03f, 0.01f, 0xFF0E9F9A.toInt())

        addSculptedHead(
            m = m,
            skinColor = skin,
            hairColor = hair,
            irisColor = 0xFF3E2723.toInt(),
            mustacheScale = 0.95f,
            hasBeard = false,
            hasGlasses = false,
            hasEarCigarette = false
        )
        // Ribbed yellow cargo terminal safety hard hat
        m.addSphere(0f, 1.24f, 0f, 0.305f, 0.19f, 0.315f, 14, 18, 0xFFFFC845.toInt(), halfDome = true, metallic = 0.28f, roughness = 0.32f)
        m.addBeveledBox(0f, 1.21f, 0.23f, 0.39f, 0.038f, 0.23f, 0.015f, 0xFFFFC845.toInt(), metallic = 0.28f, roughness = 0.32f)
        m.addBeveledBox(0f, 1.38f, 0f, 0.08f, 0.08f, 0.44f, 0.02f, 0xFFFFDF7E.toInt(), metallic = 0.3f, roughness = 0.3f)

        return CharacterRig(
            torsoHead = m.uploadToGpu(),
            leftArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin, hasWatch = true),
            rightArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin, holdProp = PropType.CLIPBOARD),
            leftLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot),
            rightLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot)
        )
    }

    fun buildPoliceOfficerRig(): CharacterRig {
        val skin = 0xFFDC9C72.toInt()
        val shirt = 0xFF5D9CEC.toInt()
        val vest = 0xFF145DA0.toInt()
        val trousers = 0xFF162C4E.toInt()
        val hair = 0xFF1B191C.toInt()
        val boot = 0xFF15161B.toInt()

        val m = MeshBuilder()
        // Crisp highway patrol uniform shirt + tactical reflective vest + Sam Browne belt
        m.addBeveledBox(0f, 0.39f, 0f, 0.62f, 0.55f, 0.39f, 0.10f, shirt, roughness = 0.72f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.12f, 0f, 0.56f, 0.22f, 0.36f, 0.08f, trousers, roughness = 0.8f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.38f, 0f, 0.64f, 0.36f, 0.41f, 0.06f, vest, roughness = 0.62f, detailType = MAT_CLOTH)
        // Neon reflective safety X-straps & silver badge
        m.addBox(0f, 0.36f, 0f, 0.65f, 0.07f, 0.425f, 0xFFD9FF38.toInt(), emissive = 0.45f, detailType = 3f)
        m.addSphere(0.16f, 0.48f, 0.21f, 0.042f, 0.048f, 0.02f, 6, 8, BRASS, metallic = 0.92f, roughness = 0.2f)
        // Shoulder rank epaulets
        for (sx in listOf(-0.24f, 0.24f)) {
            m.addBox(sx, 0.67f, 0f, 0.14f, 0.04f, 0.10f, trousers, roughness = 0.65f)
        }
        m.addCylinder(0f, 0.70f, 0f, 0.15f, 0.13f, 0.09f, 12, shirt, 'Y', roughness = 0.7f, detailType = MAT_CLOTH)
        // Duty belt + silver buckle
        m.addBeveledBox(0f, 0.13f, 0f, 0.60f, 0.085f, 0.40f, 0.02f, 0xFF14151B.toInt(), roughness = 0.4f)
        m.addBox(0f, 0.13f, 0.21f, 0.11f, 0.085f, 0.03f, CHROME, metallic = 0.92f, roughness = 0.18f)

        addSculptedHead(
            m = m,
            skinColor = skin,
            hairColor = hair,
            irisColor = 0xFF261D1A.toInt(),
            mustacheScale = 0.9f,
            hasBeard = false,
            hasGlasses = true,
            hasEarCigarette = false
        )
        // Peaked Iranian traffic police cap (white crown + navy band + black visor + gold emblem)
        m.addCylinder(0f, 1.32f, 0f, 0.30f, 0.34f, 0.14f, 16, 0xFFF8FAFC.toInt(), 'Y', roughness = 0.55f)
        m.addCylinder(0f, 1.24f, 0f, 0.295f, 0.295f, 0.08f, 16, trousers, 'Y', roughness = 0.65f)
        m.addBeveledBox(0f, 1.20f, 0.23f, 0.38f, 0.04f, 0.24f, 0.015f, 0xFF111318.toInt(), metallic = 0.4f, roughness = 0.28f)
        m.addSphere(0f, 1.30f, 0.31f, 0.045f, 0.055f, 0.02f, 6, 8, BRASS, metallic = 0.92f, roughness = 0.2f)

        return CharacterRig(
            torsoHead = m.uploadToGpu(),
            leftArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin),
            rightArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin, holdProp = PropType.STOP_PADDLE),
            leftLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot),
            rightLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot)
        )
    }

    fun buildShopkeeperRig(): CharacterRig {
        val skin = 0xFFDF9E74.toInt()
        val shirt = 0xFFF5EFE6.toInt()
        val apron = 0xFF0E9F9A.toInt()
        val vest = 0xFF6B3E26.toInt()
        val hair = 0xFF474246.toInt()
        val trousers = 0xFF333642.toInt()
        val boot = 0xFF3A281E.toInt()

        val m = MeshBuilder()
        m.addBeveledBox(0f, 0.39f, 0f, 0.64f, 0.55f, 0.40f, 0.11f, vest, roughness = 0.8f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.12f, 0f, 0.58f, 0.22f, 0.36f, 0.08f, trousers, roughness = 0.86f, detailType = MAT_CLOTH)
        m.addBeveledBox(0f, 0.45f, 0.17f, 0.22f, 0.48f, 0.07f, 0.02f, shirt, roughness = 0.78f, detailType = MAT_CLOTH)
        // Turquoise tea-house apron over lower torso
        m.addBeveledBox(0f, 0.18f, 0.20f, 0.46f, 0.38f, 0.06f, 0.02f, apron, roughness = 0.78f, detailType = MAT_CLOTH)
        m.addCylinder(0f, 0.70f, 0f, 0.15f, 0.13f, 0.09f, 12, shirt, 'Y', roughness = 0.78f, detailType = MAT_CLOTH)

        addSculptedHead(
            m = m,
            skinColor = skin,
            hairColor = hair,
            irisColor = 0xFF3E2723.toInt(),
            mustacheScale = 1.1f,
            hasBeard = false,
            hasGlasses = false,
            hasEarCigarette = false
        )
        // Salt-and-pepper hair & traditional knit skullcap
        m.addSphere(0f, 1.22f, -0.01f, 0.28f, 0.18f, 0.29f, 12, 16, hair, halfDome = true, roughness = 0.9f)
        m.addSphere(0f, 1.26f, -0.01f, 0.26f, 0.16f, 0.27f, 12, 16, 0xFFF3E5AB.toInt(), halfDome = true, roughness = 0.88f, detailType = MAT_CLOTH)

        return CharacterRig(
            torsoHead = m.uploadToGpu(),
            leftArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin),
            rightArm = buildSculptedArm(sleeveColor = shirt, skinColor = skin),
            leftLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot),
            rightLeg = buildSculptedLeg(trouserColor = trousers, bootColor = boot)
        )
    }

    private fun addSculptedHead(
        m: MeshBuilder,
        skinColor: Int,
        hairColor: Int,
        irisColor: Int,
        mustacheScale: Float,
        hasBeard: Boolean,
        hasGlasses: Boolean,
        hasEarCigarette: Boolean
    ) {
        // Neck with smooth muscle cylinder
        m.addCylinder(0f, 0.79f, 0f, 0.115f, 0.105f, 0.18f, 14, skinColor, 'Y', roughness = 0.52f, detailType = MAT_SKIN)

        // Smooth high-poly cranium + sculpted jaw/chin + warm cheekbones
        m.addSphere(0f, 1.09f, 0f, 0.275f, 0.305f, 0.275f, 18, 22, skinColor, roughness = 0.50f, detailType = MAT_SKIN)
        m.addSphere(0f, 0.94f, 0.05f, 0.22f, 0.15f, 0.22f, 12, 16, skinColor, roughness = 0.50f, detailType = MAT_SKIN)
        for (sx in listOf(-1f, 1f)) {
            m.addSphere(sx * 0.15f, 1.04f, 0.19f, 0.09f, 0.075f, 0.07f, 10, 12, 0xFFE59878.toInt(), roughness = 0.52f, detailType = MAT_SKIN)
            // Sculpted two-layer ears (outer lobe + inner shadow)
            m.addSphere(sx * 0.275f, 1.07f, -0.01f, 0.055f, 0.088f, 0.055f, 8, 10, skinColor, roughness = 0.55f, detailType = MAT_SKIN)
            m.addSphere(sx * 0.295f, 1.07f, 0.00f, 0.025f, 0.052f, 0.032f, 6, 8, 0xFFB87854.toInt(), roughness = 0.65f, detailType = MAT_SKIN)
        }

        // Optional cigarette tucked behind left ear (Naser's signature detail!)
        if (hasEarCigarette) {
            m.addCylinder(0.285f, 1.15f, 0.05f, 0.014f, 0.014f, 0.16f, 8, 0xFFF8FAFC.toInt(), 'Z', roughness = 0.7f)
            m.addCylinder(0.285f, 1.15f, -0.01f, 0.015f, 0.015f, 0.045f, 8, 0xFFD99342.toInt(), 'Z', roughness = 0.7f)
        }

        // Sculpted nose bridge + round friendly tip
        m.addSphere(0f, 1.09f, 0.255f, 0.042f, 0.07f, 0.055f, 8, 10, skinColor, roughness = 0.5f, detailType = MAT_SKIN)
        m.addSphere(0f, 1.035f, 0.285f, 0.068f, 0.060f, 0.072f, 10, 12, 0xFFD48866.toInt(), roughness = 0.48f, detailType = MAT_SKIN)

        // Multi-part expressive eyes OR dark aviator sunglasses for traffic police
        if (hasGlasses) {
            for (sx in listOf(-0.11f, 0.11f)) {
                m.addBeveledBox(sx, 1.135f, 0.255f, 0.155f, 0.095f, 0.035f, 0.015f, 0xFF0E131D.toInt(), metallic = 0.85f, roughness = 0.08f, detailType = 4f)
            }
            m.addBox(0f, 1.15f, 0.26f, 0.09f, 0.022f, 0.025f, CHROME, metallic = 0.92f, roughness = 0.16f)
        } else {
            for (sx in listOf(-0.11f, 0.11f)) {
                // Eye sclera
                m.addSphere(sx, 1.14f, 0.228f, 0.064f, 0.068f, 0.042f, 10, 12, 0xFFFFFBF4.toInt(), roughness = 0.22f)
                // Colored iris
                m.addSphere(sx, 1.14f, 0.256f, 0.038f, 0.042f, 0.024f, 8, 10, irisColor, roughness = 0.15f)
                // Glossy black pupil
                m.addSphere(sx, 1.14f, 0.270f, 0.021f, 0.024f, 0.016f, 6, 8, 0xFF0B0A0D.toInt(), metallic = 0.35f, roughness = 0.08f)
                // Bright eye specular catchlight dot!
                m.addSphere(sx + 0.014f, 1.156f, 0.279f, 0.010f, 0.010f, 0.008f, 5, 6, 0xFFFFFFFF.toInt(), emissive = 0.65f, detailType = 3f)
                // Upper eyelid fold
                m.addBox(sx, 1.192f, 0.238f, 0.105f, 0.020f, 0.032f, 0xFFB87854.toInt(), roughness = 0.6f, detailType = MAT_SKIN)
            }
        }

        // Arched expressive 2-segment eyebrows
        for (sx in listOf(-1f, 1f)) {
            m.addBeveledBox(sx * 0.092f, 1.238f, 0.242f, 0.085f, 0.036f, 0.042f, 0.012f, hairColor, roughness = 0.9f)
            m.addBeveledBox(sx * 0.152f, 1.224f, 0.226f, 0.055f, 0.030f, 0.038f, 0.010f, hairColor, roughness = 0.9f)
        }

        // Sculpted curved Iranian mustache (5-part arch)
        val ms = mustacheScale
        m.addSphere(0f, 0.978f, 0.276f, 0.095f * ms, 0.048f * ms, 0.052f, 8, 10, hairColor, roughness = 0.9f)
        for (sx in listOf(-1f, 1f)) {
            m.addSphere(sx * 0.095f * ms, 0.968f, 0.262f, 0.075f * ms, 0.044f * ms, 0.048f, 8, 10, hairColor, roughness = 0.9f)
            m.addSphere(sx * 0.165f * ms, 0.946f, 0.236f, 0.054f * ms, 0.038f * ms, 0.044f, 6, 8, hairColor, roughness = 0.9f)
        }

        // Full beard (if enabled, e.g. Akbar) + cheerful smile & teeth
        if (hasBeard) {
            m.addSphere(0f, 0.895f, 0.14f, 0.235f, 0.135f, 0.19f, 12, 14, hairColor, roughness = 0.92f)
            m.addSphere(0f, 0.845f, 0.17f, 0.14f, 0.09f, 0.14f, 10, 12, hairColor, roughness = 0.92f)
        }
        m.addBeveledBox(0f, 0.905f, 0.242f, 0.13f, 0.042f, 0.04f, 0.015f, 0xFFFFFAF0.toInt(), roughness = 0.3f)
        m.addBox(0f, 0.882f, 0.238f, 0.11f, 0.020f, 0.03f, 0xFFB8544E.toInt(), roughness = 0.55f)
    }

    private enum class PropType { NONE, WRENCH, CLIPBOARD, STOP_PADDLE }

    private fun buildSculptedArm(
        sleeveColor: Int,
        skinColor: Int,
        shortSleeve: Boolean = false,
        hasWatch: Boolean = false,
        holdProp: PropType = PropType.NONE
    ): GpuMesh {
        val m = MeshBuilder()
        // Shoulder deltoid cap
        m.addSphere(0f, -0.02f, 0f, 0.115f, 0.115f, 0.115f, 10, 12, sleeveColor, roughness = 0.78f, detailType = MAT_CLOTH)
        // Upper arm sleeve
        m.addCylinder(0f, -0.17f, 0f, 0.092f, 0.105f, 0.28f, 12, sleeveColor, 'Y', roughness = 0.78f, detailType = MAT_CLOTH)
        // Rolled sleeve cuff ring
        m.addCylinder(0f, -0.30f, 0f, 0.098f, 0.098f, 0.045f, 12, sleeveColor, 'Y', roughness = 0.75f, detailType = MAT_CLOTH)
        // Forearm (exposed tanned skin if short/rolled sleeve)
        val foreCol = if (shortSleeve) skinColor else sleeveColor
        val foreMat = if (shortSleeve) MAT_SKIN else MAT_CLOTH
        m.addCylinder(0f, -0.44f, 0f, 0.072f, 0.088f, 0.28f, 12, foreCol, 'Y', roughness = 0.58f, detailType = foreMat)

        // Optional metallic wristwatch
        if (hasWatch) {
            m.addCylinder(0f, -0.54f, 0f, 0.078f, 0.078f, 0.036f, 12, 0xFF1D222B.toInt(), 'Y', roughness = 0.4f)
            m.addBox(0f, -0.54f, 0.076f, 0.045f, 0.038f, 0.02f, CHROME, metallic = 0.92f, roughness = 0.18f)
        }

        // Sculpted hand: palm + 4 curled fingers + thumb
        m.addBeveledBox(0f, -0.60f, 0.01f, 0.095f, 0.11f, 0.075f, 0.025f, skinColor, roughness = 0.55f, detailType = MAT_SKIN)
        m.addBeveledBox(0f, -0.66f, 0.02f, 0.082f, 0.07f, 0.055f, 0.02f, skinColor, roughness = 0.55f, detailType = MAT_SKIN)
        m.addSphere(0f, -0.59f, 0.068f, 0.028f, 0.048f, 0.028f, 6, 8, skinColor, roughness = 0.55f, detailType = MAT_SKIN)

        when (holdProp) {
            PropType.WRENCH -> {
                // Realistic chrome double-ended spanner wrench
                m.addBeveledBox(0f, -0.64f, 0.22f, 0.042f, 0.032f, 0.46f, 0.008f, CHROME, metallic = 0.95f, roughness = 0.16f)
                m.addCylinder(0f, -0.64f, 0.46f, 0.078f, 0.078f, 0.035f, 12, CHROME, 'Y', metallic = 0.95f, roughness = 0.16f)
                m.addBox(0f, -0.64f, 0.51f, 0.055f, 0.045f, 0.07f, 0xFF1F222A.toInt())
                m.addCylinder(0f, -0.64f, -0.02f, 0.065f, 0.065f, 0.032f, 10, CHROME, 'Y', metallic = 0.95f, roughness = 0.16f)
            }
            PropType.CLIPBOARD -> {
                // Cargo terminal clipboard + manifest paper + brass clip + pen
                m.addBeveledBox(0f, -0.62f, 0.20f, 0.25f, 0.032f, 0.34f, 0.01f, 0xFF8C5A34.toInt(), roughness = 0.65f)
                m.addBox(0f, -0.602f, 0.20f, 0.21f, 0.018f, 0.28f, 0xFFF8FAFC.toInt(), roughness = 0.45f)
                m.addBox(0f, -0.592f, 0.34f, 0.10f, 0.024f, 0.04f, CHROME, metallic = 0.9f, roughness = 0.2f)
                m.addBox(0f, -0.590f, 0.22f, 0.14f, 0.006f, 0.018f, 0xFF334155.toInt())
                m.addBox(0f, -0.590f, 0.16f, 0.14f, 0.006f, 0.018f, 0xFF334155.toInt())
            }
            PropType.STOP_PADDLE -> {
                // Red & white traffic police stop paddle
                m.addCylinder(0f, -0.62f, 0.16f, 0.022f, 0.022f, 0.28f, 8, 0xFF2B2D36.toInt(), 'Z', roughness = 0.5f)
                m.addCylinder(0f, -0.62f, 0.38f, 0.15f, 0.15f, 0.03f, 16, 0xFFE2E8F0.toInt(), 'Y', roughness = 0.4f)
                m.addCylinder(0f, -0.62f, 0.38f, 0.11f, 0.11f, 0.036f, 16, 0xFFD92B2B.toInt(), 'Y', emissive = 0.25f)
            }
            PropType.NONE -> Unit
        }
        return m.uploadToGpu()
    }

    private fun buildSculptedLeg(trouserColor: Int, bootColor: Int): GpuMesh {
        val m = MeshBuilder()
        // Hip + tapered thigh
        m.addSphere(0f, -0.02f, 0f, 0.13f, 0.12f, 0.13f, 10, 12, trouserColor, roughness = 0.85f, detailType = MAT_CLOTH)
        m.addCylinder(0f, -0.19f, 0f, 0.112f, 0.128f, 0.34f, 12, trouserColor, 'Y', roughness = 0.85f, detailType = MAT_CLOTH)
        // Knee fold
        m.addSphere(0f, -0.36f, 0.01f, 0.114f, 0.09f, 0.114f, 10, 10, trouserColor, roughness = 0.85f, detailType = MAT_CLOTH)
        // Lower shin trouser
        m.addCylinder(0f, -0.52f, 0f, 0.098f, 0.112f, 0.32f, 12, trouserColor, 'Y', roughness = 0.85f, detailType = MAT_CLOTH)
        // Heavy work boot: ankle collar, leather upper, rounded toe box, thick lug sole & heel
        m.addCylinder(0f, -0.66f, 0f, 0.105f, 0.102f, 0.12f, 12, bootColor, 'Y', roughness = 0.58f)
        m.addBeveledBox(0f, -0.71f, 0.06f, 0.21f, 0.13f, 0.30f, 0.04f, bootColor, roughness = 0.55f)
        m.addSphere(0f, -0.71f, 0.18f, 0.102f, 0.065f, 0.09f, 8, 10, bootColor, roughness = 0.52f)
        // Boot rubber tread sole
        m.addBeveledBox(0f, -0.77f, 0.07f, 0.225f, 0.045f, 0.33f, 0.015f, 0xFF15161B.toInt(), roughness = 0.92f)
        return m.uploadToGpu()
    }
}
