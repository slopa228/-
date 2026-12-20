package com.example.engine3d

import com.example.model.CharacterArchetype
import com.example.model.GameCatalog
import com.example.model.GameCharacter

class CharacterRig(
    val headAndDetails: GpuMesh,
    val torso: GpuMesh,
    val arm: GpuMesh,
    val leg: GpuMesh,
    val accessory: GpuMesh?,
    val seekerWand: GpuMesh
)

object CharacterMeshBuilder {
    private val cache = mutableMapOf<String, CharacterRig>()

    fun clearCache() {
        cache.clear()
    }

    fun getRig(charId: String, shirtColorHex: String, accessoryId: String): CharacterRig {
        val key = "$charId|$shirtColorHex|$accessoryId"
        cache[key]?.let { return it }

        val ch = GameCatalog.characterById(charId)
        val shirtColor = GameCatalog.parseColorInt(shirtColorHex, 0xFF00E5FF.toInt())

        val rig = CharacterRig(
            headAndDetails = buildHead(ch),
            torso = buildTorso(ch, shirtColor),
            arm = buildArm(ch, shirtColor),
            leg = buildLeg(ch),
            accessory = buildAccessory(accessoryId),
            seekerWand = buildSeekerWand()
        )
        if (cache.size > 64) cache.clear()
        cache[key] = rig
        return rig
    }

    private fun buildHead(ch: GameCharacter): GpuMesh {
        val mb = MeshBuilder()
        val skin = ch.skinColor
        val accent = ch.accentColor

        // Chunky rounded cartoon head
        mb.addSphere(0f, 0f, 0f, 0.44f, skin, 8, 12)

        // Layered cartoon eyes (+Z is forward)
        val hasVisorHead = ch.archetype in listOf(
            CharacterArchetype.ROBOT,
            CharacterArchetype.ASTRONAUT,
            CharacterArchetype.CYBERPUNK,
            CharacterArchetype.KNIGHT,
            CharacterArchetype.CELESTIAL
        )
        if (!hasVisorHead) {
            val scleraColor = 0xFFF8FAFC.toInt()
            val irisColor = when (ch.archetype) {
                CharacterArchetype.ALIEN -> 0xFF050816.toInt()
                CharacterArchetype.DEMON -> 0xFFFACC15.toInt()
                CharacterArchetype.GHOST -> 0xFF0284C7.toInt()
                CharacterArchetype.ANGEL -> 0xFF38BDF8.toInt()
                else -> 0xFF111827.toInt()
            }
            if (ch.archetype != CharacterArchetype.NINJA && ch.archetype != CharacterArchetype.ALIEN) {
                mb.addSphere(-0.155f, 0.065f, 0.355f, 0.088f, scleraColor, 5, 7)
                mb.addSphere(0.155f, 0.065f, 0.355f, 0.088f, scleraColor, 5, 7)
            }
            val eyeRadius = if (ch.archetype == CharacterArchetype.ALIEN) 0.115f else 0.062f
            val eyeZ = if (ch.archetype == CharacterArchetype.ALIEN) 0.37f else 0.398f
            mb.addSphere(-0.155f, 0.065f, eyeZ, eyeRadius, irisColor, 5, 7)
            mb.addSphere(0.155f, 0.065f, eyeZ, eyeRadius, irisColor, 5, 7)

            if (ch.archetype != CharacterArchetype.NINJA) {
                val shineZ = eyeZ + eyeRadius * 0.78f
                mb.addSphere(-0.132f, 0.095f, shineZ, 0.024f, 0xFFFFFFFF.toInt(), 3, 5)
                mb.addSphere(0.178f, 0.095f, shineZ, 0.024f, 0xFFFFFFFF.toInt(), 3, 5)
            }

            // Cute rosy blush cheeks for expressive silhouettes
            if (ch.archetype !in listOf(CharacterArchetype.NINJA, CharacterArchetype.DEMON, CharacterArchetype.ALIEN, CharacterArchetype.GHOST)) {
                mb.addSphere(-0.27f, -0.05f, 0.33f, 0.065f, 0xFFFF8FA3.toInt(), 3, 5)
                mb.addSphere(0.27f, -0.05f, 0.33f, 0.065f, 0xFFFF8FA3.toInt(), 3, 5)
            }

            // Expressive eyebrows
            if (ch.archetype !in listOf(CharacterArchetype.NINJA, CharacterArchetype.ALIEN, CharacterArchetype.GHOST, CharacterArchetype.FROG)) {
                val browColor = if (ch.archetype == CharacterArchetype.DEMON) 0xFF450A0A.toInt() else 0xFF334155.toInt()
                mb.addBox(-0.155f, 0.175f, 0.375f, 0.14f, 0.032f, 0.04f, browColor)
                mb.addBox(0.155f, 0.175f, 0.375f, 0.14f, 0.032f, 0.04f, browColor)
            }
        }

        // Cute nose / mouth accent
        if (ch.archetype !in listOf(CharacterArchetype.ROBOT, CharacterArchetype.KNIGHT, CharacterArchetype.NINJA, CharacterArchetype.ASTRONAUT, CharacterArchetype.PENGUIN, CharacterArchetype.GHOST, CharacterArchetype.CELESTIAL)) {
            mb.addBox(0f, -0.045f, 0.415f, 0.10f, 0.06f, 0.08f, 0xFF1F2937.toInt())
        }

        when (ch.archetype) {
            CharacterArchetype.FOX -> {
                mb.addCone(-0.27f, 0.28f, 0.0f, 0.16f, 0.39f, skin, 6)
                mb.addCone(0.27f, 0.28f, 0.0f, 0.16f, 0.39f, skin, 6)
                mb.addCone(-0.27f, 0.30f, 0.05f, 0.09f, 0.26f, accent, 5)
                mb.addCone(0.27f, 0.30f, 0.05f, 0.09f, 0.26f, accent, 5)
                mb.addBox(0f, -0.10f, 0.35f, 0.38f, 0.22f, 0.18f, accent)
            }
            CharacterArchetype.CAT -> {
                mb.addCone(-0.28f, 0.28f, 0.02f, 0.14f, 0.30f, skin, 6)
                mb.addCone(0.28f, 0.28f, 0.02f, 0.14f, 0.30f, skin, 6)
                mb.addCone(-0.28f, 0.30f, 0.06f, 0.08f, 0.20f, accent, 5)
                mb.addCone(0.28f, 0.30f, 0.06f, 0.08f, 0.20f, accent, 5)
                mb.addBox(-0.34f, -0.04f, 0.32f, 0.20f, 0.024f, 0.024f, 0xFF1E293B.toInt())
                mb.addBox(0.34f, -0.04f, 0.32f, 0.20f, 0.024f, 0.024f, 0xFF1E293B.toInt())
                mb.addBox(-0.34f, -0.09f, 0.32f, 0.18f, 0.022f, 0.022f, 0xFF1E293B.toInt())
                mb.addBox(0.34f, -0.09f, 0.32f, 0.18f, 0.022f, 0.022f, 0xFF1E293B.toInt())
            }
            CharacterArchetype.BUNNY -> {
                mb.addBox(-0.18f, 0.62f, -0.02f, 0.15f, 0.64f, 0.11f, skin)
                mb.addBox(0.18f, 0.62f, -0.02f, 0.15f, 0.64f, 0.11f, skin)
                mb.addBox(-0.18f, 0.62f, 0.04f, 0.08f, 0.46f, 0.04f, accent)
                mb.addBox(0.18f, 0.62f, 0.04f, 0.08f, 0.46f, 0.04f, accent)
            }
            CharacterArchetype.BEAR -> {
                mb.addSphere(-0.30f, 0.34f, 0f, 0.16f, skin, 5, 7)
                mb.addSphere(0.30f, 0.34f, 0f, 0.16f, skin, 5, 7)
                mb.addSphere(-0.30f, 0.34f, 0.08f, 0.09f, accent, 4, 6)
                mb.addSphere(0.30f, 0.34f, 0.08f, 0.09f, accent, 4, 6)
                mb.addSphere(0f, -0.10f, 0.36f, 0.19f, accent, 5, 7)
            }
            CharacterArchetype.PANDA -> {
                mb.addSphere(-0.31f, 0.34f, 0f, 0.16f, accent, 5, 7)
                mb.addSphere(0.31f, 0.34f, 0f, 0.16f, accent, 5, 7)
                mb.addBox(-0.15f, 0.06f, 0.33f, 0.21f, 0.18f, 0.09f, accent)
                mb.addBox(0.15f, 0.06f, 0.33f, 0.21f, 0.18f, 0.09f, accent)
            }
            CharacterArchetype.FROG -> {
                mb.addSphere(-0.24f, 0.36f, 0.12f, 0.16f, skin, 5, 7)
                mb.addSphere(0.24f, 0.36f, 0.12f, 0.16f, skin, 5, 7)
                mb.addSphere(-0.24f, 0.38f, 0.22f, 0.09f, 0xFFFFFFFF.toInt(), 4, 6)
                mb.addSphere(0.24f, 0.38f, 0.22f, 0.09f, 0xFFFFFFFF.toInt(), 4, 6)
                mb.addSphere(-0.24f, 0.38f, 0.28f, 0.055f, 0xFF0F172A.toInt(), 3, 5)
                mb.addSphere(0.24f, 0.38f, 0.28f, 0.055f, 0xFF0F172A.toInt(), 3, 5)
            }
            CharacterArchetype.PENGUIN -> {
                mb.addCone(0f, -0.06f, 0.42f, 0.11f, 0.26f, accent, 6)
                mb.addSphere(0f, -0.02f, 0.19f, 0.30f, 0xFFFFFFFF.toInt(), 5, 8)
                mb.addBox(0f, 0.38f, 0.0f, 0.56f, 0.08f, 0.56f, 0xFF0EA5E9.toInt())
            }
            CharacterArchetype.ROBOT -> {
                mb.addBox(0f, 0.05f, 0.33f, 0.60f, 0.24f, 0.18f, 0xFF0F172A.toInt())
                mb.addBox(-0.15f, 0.06f, 0.43f, 0.16f, 0.09f, 0.04f, accent)
                mb.addBox(0.15f, 0.06f, 0.43f, 0.16f, 0.09f, 0.04f, accent)
                mb.addBox(-0.46f, 0.04f, 0f, 0.12f, 0.26f, 0.26f, accent)
                mb.addBox(0.46f, 0.04f, 0f, 0.12f, 0.26f, 0.26f, accent)
                mb.addCylinder(0f, 0.40f, 0f, 0.04f, 0.32f, accent, 6)
                mb.addSphere(0f, 0.74f, 0f, 0.10f, 0xFFFF4D6D.toInt(), 5, 6)
            }
            CharacterArchetype.NINJA -> {
                mb.addBox(0f, 0.17f, 0f, 0.90f, 0.14f, 0.90f, accent)
                mb.addBox(0f, 0.17f, -0.49f, 0.24f, 0.26f, 0.08f, accent) // ribbon tails
                mb.addBox(0f, 0.05f, 0.33f, 0.58f, 0.17f, 0.14f, 0xFFF5CBA7.toInt())
                mb.addBox(-0.15f, 0.06f, 0.41f, 0.10f, 0.06f, 0.04f, 0xFF0F172A.toInt())
                mb.addBox(0.15f, 0.06f, 0.41f, 0.10f, 0.06f, 0.04f, 0xFF0F172A.toInt())
            }
            CharacterArchetype.ASTRONAUT -> {
                mb.addSphere(0f, 0f, 0f, 0.51f, 0xFFFFFFFF.toInt(), 7, 10)
                mb.addBox(0f, 0.03f, 0.36f, 0.60f, 0.38f, 0.22f, accent)
                mb.addBox(-0.14f, 0.14f, 0.48f, 0.16f, 0.06f, 0.03f, 0xFFFFFFFF.toInt())
                mb.addRing(0f, -0.35f, 0f, 0.32f, 0.42f, 0xFF94A3B8.toInt(), 12)
            }
            CharacterArchetype.PIRATE -> {
                mb.addBox(0f, 0.28f, 0f, 0.98f, 0.24f, 0.74f, 0xFF111827.toInt())
                mb.addBox(0f, 0.36f, 0.33f, 0.24f, 0.16f, 0.10f, accent)
                mb.addBox(-0.155f, 0.065f, 0.42f, 0.19f, 0.15f, 0.06f, 0xFF111827.toInt())
                mb.addBox(0f, 0.17f, 0.0f, 0.90f, 0.08f, 0.88f, 0xFFE11D48.toInt())
            }
            CharacterArchetype.WIZARD -> {
                mb.addCylinder(0f, 0.30f, 0f, 0.64f, 0.09f, 0xFF5B21B6.toInt(), 12)
                mb.addCone(0f, 0.36f, 0f, 0.38f, 0.88f, 0xFF7C3AED.toInt(), 10)
                mb.addRing(0f, 0.39f, 0f, 0.35f, 0.42f, accent, 12)
                mb.addBox(0f, -0.28f, 0.28f, 0.36f, 0.34f, 0.18f, 0xFFF8FAFC.toInt())
            }
            CharacterArchetype.DRAGON -> {
                mb.addCone(-0.22f, 0.30f, -0.05f, 0.10f, 0.38f, accent, 6)
                mb.addCone(0.22f, 0.30f, -0.05f, 0.10f, 0.38f, accent, 6)
                mb.addBox(0f, 0.18f, -0.45f, 0.14f, 0.36f, 0.18f, accent)
                mb.addBox(0f, -0.09f, 0.38f, 0.32f, 0.16f, 0.18f, 0xFF059669.toInt())
            }
            CharacterArchetype.UNICORN -> {
                mb.addCone(0f, 0.36f, 0.20f, 0.095f, 0.56f, 0xFFFFC107.toInt(), 8)
                mb.addBox(0f, 0.18f, -0.42f, 0.28f, 0.50f, 0.20f, accent)
                mb.addBox(0f, 0.36f, -0.18f, 0.22f, 0.16f, 0.32f, 0xFFF472B6.toInt())
                mb.addCone(-0.26f, 0.26f, 0f, 0.11f, 0.28f, skin, 6)
                mb.addCone(0.26f, 0.26f, 0f, 0.11f, 0.28f, skin, 6)
            }
            CharacterArchetype.ALIEN -> {
                mb.addCylinder(-0.22f, 0.36f, 0f, 0.045f, 0.36f, skin, 6)
                mb.addCylinder(0.22f, 0.36f, 0f, 0.045f, 0.36f, skin, 6)
                mb.addSphere(-0.22f, 0.74f, 0f, 0.095f, accent, 5, 6)
                mb.addSphere(0.22f, 0.74f, 0f, 0.095f, accent, 5, 6)
                mb.addRing(0f, 0.22f, 0.02f, 0.40f, 0.46f, accent, 12)
            }
            CharacterArchetype.KNIGHT -> {
                // Steel helmet with T-visor and crimson crest
                mb.addSphere(0f, 0.03f, 0f, 0.49f, 0xFF94A3B8.toInt(), 7, 10)
                mb.addBox(0f, 0.03f, 0.40f, 0.48f, 0.12f, 0.14f, 0xFF0F172A.toInt())
                mb.addBox(0f, -0.10f, 0.41f, 0.12f, 0.28f, 0.14f, 0xFF0F172A.toInt())
                mb.addBox(0f, 0.46f, -0.02f, 0.14f, 0.26f, 0.62f, accent)
                mb.addBox(0f, 0.38f, 0.18f, 0.20f, 0.16f, 0.26f, 0xFFE2E8F0.toInt())
            }
            CharacterArchetype.SAMURAI -> {
                // Kabuto helmet with golden crescent maedate
                mb.addBox(0f, 0.26f, -0.04f, 0.96f, 0.26f, 0.92f, 0xFF1C1917.toInt())
                mb.addBox(0f, 0.18f, -0.34f, 1.02f, 0.22f, 0.38f, 0xFF991B1B.toInt())
                mb.addCone(-0.22f, 0.36f, 0.42f, 0.06f, 0.38f, accent, 6)
                mb.addCone(0.22f, 0.36f, 0.42f, 0.06f, 0.38f, accent, 6)
                mb.addBox(0f, 0.32f, 0.42f, 0.30f, 0.10f, 0.08f, accent)
                mb.addBox(0f, -0.18f, 0.36f, 0.44f, 0.20f, 0.16f, 0xFF1C1917.toInt()) // menpo mask
            }
            CharacterArchetype.ANGEL -> {
                // Soft golden hair crown + floating halo
                mb.addSphere(0f, 0.18f, -0.06f, 0.43f, 0xFFFDE047.toInt(), 6, 8)
                mb.addRing(0f, 0.64f, 0f, 0.25f, 0.36f, accent, 16)
                mb.addBox(-0.42f, 0.06f, -0.08f, 0.14f, 0.34f, 0.24f, 0xFFFDE047.toInt())
                mb.addBox(0.42f, 0.06f, -0.08f, 0.14f, 0.34f, 0.24f, 0xFFFDE047.toInt())
            }
            CharacterArchetype.DEMON -> {
                // Curved fiery horns + dark mane
                mb.addCone(-0.26f, 0.32f, 0.08f, 0.11f, 0.44f, 0xFF111827.toInt(), 7)
                mb.addCone(0.26f, 0.32f, 0.08f, 0.11f, 0.44f, 0xFF111827.toInt(), 7)
                mb.addCone(-0.28f, 0.56f, 0.14f, 0.06f, 0.22f, accent, 6)
                mb.addCone(0.28f, 0.56f, 0.14f, 0.06f, 0.22f, accent, 6)
                mb.addBox(0f, 0.24f, -0.18f, 0.82f, 0.32f, 0.42f, 0xFF450A0A.toInt())
            }
            CharacterArchetype.CHEF -> {
                // Tall puffy white chef toque
                mb.addCylinder(0f, 0.32f, 0f, 0.38f, 0.26f, 0xFFFFFFFF.toInt(), 12)
                mb.addSphere(0f, 0.66f, 0f, 0.40f, 0xFFFFFFFF.toInt(), 6, 9)
                mb.addSphere(-0.22f, 0.62f, 0f, 0.24f, 0xFFF8FAFC.toInt(), 5, 7)
                mb.addSphere(0.22f, 0.62f, 0f, 0.24f, 0xFFF8FAFC.toInt(), 5, 7)
                // Stylish curled mustache
                mb.addBox(0f, -0.14f, 0.40f, 0.38f, 0.08f, 0.09f, 0xFF451A03.toInt())
            }
            CharacterArchetype.DETECTIVE -> {
                // Fedora hat + golden band + monocle accent
                mb.addCylinder(0f, 0.30f, 0f, 0.62f, 0.08f, 0xFF451A03.toInt(), 12)
                mb.addCylinder(0f, 0.35f, 0f, 0.38f, 0.30f, 0xFF78350F.toInt(), 10)
                mb.addRing(0f, 0.39f, 0f, 0.37f, 0.41f, accent, 12)
                mb.addRing(0.155f, 0.065f, 0.44f, 0.09f, 0.12f, accent, 10)
            }
            CharacterArchetype.VIKING -> {
                // Horned iron helm + thick braided beard
                mb.addSphere(0f, 0.14f, 0f, 0.46f, 0xFF64748B.toInt(), 6, 9)
                mb.addRing(0f, 0.22f, 0f, 0.42f, 0.49f, 0xFF334155.toInt(), 12)
                mb.addCone(-0.46f, 0.26f, 0f, 0.11f, 0.42f, 0xFFF8FAFC.toInt(), 7)
                mb.addCone(0.46f, 0.26f, 0f, 0.11f, 0.42f, 0xFFF8FAFC.toInt(), 7)
                mb.addBox(0f, -0.26f, 0.26f, 0.56f, 0.36f, 0.26f, 0xFFEA580C.toInt())
            }
            CharacterArchetype.GHOST -> {
                // Glowing cyan spirit hood & floating wisps
                mb.addSphere(0f, 0.02f, -0.02f, 0.47f, 0xFFE0F2FE.toInt(), 7, 10)
                mb.addCone(0f, 0.32f, -0.32f, 0.28f, 0.38f, 0xFFBAE6FD.toInt(), 7)
                mb.addRing(0f, 0.56f, 0f, 0.18f, 0.25f, accent, 12)
            }
            CharacterArchetype.CYBERPUNK -> {
                // Neon pink visor + glowing mohawk
                mb.addBox(0f, 0.06f, 0.34f, 0.72f, 0.22f, 0.18f, 0xFF0F172A.toInt())
                mb.addBox(0f, 0.06f, 0.44f, 0.62f, 0.10f, 0.04f, accent)
                mb.addBox(0f, 0.46f, 0.02f, 0.16f, 0.34f, 0.66f, 0xFF00E5FF.toInt())
                mb.addBox(0f, 0.54f, 0.10f, 0.14f, 0.20f, 0.38f, accent)
                mb.addBox(-0.46f, 0.04f, 0f, 0.10f, 0.22f, 0.22f, 0xFF00E5FF.toInt())
                mb.addBox(0.46f, 0.04f, 0f, 0.10f, 0.22f, 0.22f, 0xFF00E5FF.toInt())
            }
            CharacterArchetype.KING -> {
                // Majestic jeweled golden crown + royal beard
                mb.addCylinder(0f, 0.32f, 0f, 0.40f, 0.20f, accent, 10)
                mb.addCone(-0.26f, 0.48f, 0.22f, 0.09f, 0.26f, 0xFFFFEA00.toInt(), 6)
                mb.addCone(0.26f, 0.48f, 0.22f, 0.09f, 0.26f, 0xFFFFEA00.toInt(), 6)
                mb.addCone(0f, 0.50f, 0.34f, 0.10f, 0.30f, 0xFFFFEA00.toInt(), 6)
                mb.addCone(0f, 0.48f, -0.34f, 0.09f, 0.24f, 0xFFFFEA00.toInt(), 6)
                mb.addSphere(0f, 0.42f, 0.40f, 0.07f, 0xFFEF4444.toInt(), 4, 6)
                mb.addBox(0f, -0.26f, 0.28f, 0.42f, 0.26f, 0.18f, 0xFFF8FAFC.toInt())
            }
            CharacterArchetype.CELESTIAL -> {
                val gold = 0xFFFFD700.toInt()
                val cyan = 0xFF00F5FF.toInt()
                val magenta = 0xFFFF2EE6.toInt()
                val obsidian = 0xFF0B1026.toInt()
                // Radiant astral faceplate & piercing galaxy eyes
                mb.addSphere(0f, 0f, 0f, 0.46f, obsidian, 8, 12)
                mb.addBox(0f, 0.05f, 0.36f, 0.64f, 0.24f, 0.16f, 0xFF050816.toInt())
                mb.addBox(-0.16f, 0.06f, 0.45f, 0.19f, 0.07f, 0.04f, cyan)
                mb.addBox(0.16f, 0.06f, 0.45f, 0.19f, 0.07f, 0.04f, cyan)
                // Third-eye star crystal
                mb.addCone(0f, 0.19f, 0.42f, 0.065f, 0.15f, magenta, 5)
                // Gold celestial cheek crests
                mb.addBox(-0.42f, 0.06f, 0.12f, 0.12f, 0.32f, 0.30f, gold)
                mb.addBox(0.42f, 0.06f, 0.12f, 0.12f, 0.32f, 0.30f, gold)
                // Multi-tiered Starburst Archon Crown (8 radiant spikes + jewels)
                mb.addRing(0f, 0.34f, 0f, 0.35f, 0.46f, gold, 16)
                mb.addCone(0f, 0.56f, 0.36f, 0.095f, 0.42f, gold, 6)
                mb.addCone(-0.26f, 0.52f, 0.26f, 0.08f, 0.32f, cyan, 6)
                mb.addCone(0.26f, 0.52f, 0.26f, 0.08f, 0.32f, cyan, 6)
                mb.addCone(-0.38f, 0.49f, 0f, 0.08f, 0.28f, gold, 5)
                mb.addCone(0.38f, 0.49f, 0f, 0.08f, 0.28f, gold, 5)
                mb.addCone(-0.26f, 0.52f, -0.26f, 0.08f, 0.30f, magenta, 5)
                mb.addCone(0.26f, 0.52f, -0.26f, 0.08f, 0.30f, magenta, 5)
                mb.addCone(0f, 0.54f, -0.36f, 0.09f, 0.36f, gold, 6)
                mb.addSphere(0f, 0.42f, 0.44f, 0.085f, magenta, 5, 7)
                // Double floating astral halos
                mb.addRing(0f, 0.86f, 0f, 0.34f, 0.44f, gold, 18)
                mb.addRing(0f, 0.96f, 0f, 0.52f, 0.60f, cyan, 20)
                // Sun-ray spire behind crown
                mb.addSphere(0f, 0.92f, -0.25f, 0.14f, magenta, 5, 7)
            }
        }
        return mb.build()
    }

    private fun buildTorso(ch: GameCharacter, shirtColor: Int): GpuMesh {
        val mb = MeshBuilder()
        // Slightly tapered chunky cartoon body
        mb.addBox(0f, 0f, 0f, 0.68f, 0.70f, 0.44f, shirtColor)
        // Collar / shoulder trim
        mb.addBox(0f, 0.30f, 0f, 0.72f, 0.12f, 0.48f, ch.accentColor)
        // Belt / waist stripe
        mb.addBox(0f, -0.26f, 0f, 0.70f, 0.14f, 0.47f, ch.pantsColor)
        // Belt buckle
        mb.addBox(0f, -0.26f, 0.24f, 0.16f, 0.10f, 0.05f, 0xFFFACC15.toInt())
        // Belly patch / emblem
        mb.addBox(0f, 0.04f, 0.23f, 0.32f, 0.26f, 0.05f, ch.accentColor)

        // Archetype-specific torso extras (capes, wings, jetpack, tails)
        when (ch.archetype) {
            CharacterArchetype.FOX, CharacterArchetype.CAT, CharacterArchetype.DRAGON, CharacterArchetype.BUNNY -> {
                val tailSize = if (ch.archetype == CharacterArchetype.BUNNY) 0.22f else 0.18f
                mb.addSphere(0f, -0.18f, -0.34f, tailSize, ch.skinColor, 4, 6)
                if (ch.archetype == CharacterArchetype.FOX) {
                    mb.addSphere(0f, -0.18f, -0.44f, 0.11f, ch.accentColor, 4, 5)
                }
            }
            CharacterArchetype.ASTRONAUT -> {
                mb.addBox(0f, 0.02f, -0.30f, 0.50f, 0.54f, 0.24f, 0xFFE2E8F0.toInt())
                mb.addBox(0f, 0.02f, -0.43f, 0.32f, 0.18f, 0.05f, ch.accentColor)
            }
            CharacterArchetype.KING, CharacterArchetype.KNIGHT, CharacterArchetype.SAMURAI -> {
                // Royal/warrior cape
                mb.addBox(0f, -0.06f, -0.28f, 0.62f, 0.72f, 0.08f, ch.accentColor)
            }
            CharacterArchetype.ANGEL -> {
                // Built-in angel wings
                mb.addBox(-0.62f, 0.10f, -0.28f, 0.68f, 0.44f, 0.09f, 0xFFFFFFFF.toInt())
                mb.addBox(0.62f, 0.10f, -0.28f, 0.68f, 0.44f, 0.09f, 0xFFFFFFFF.toInt())
            }
            CharacterArchetype.DEMON -> {
                // Built-in bat wings
                mb.addBox(-0.62f, 0.10f, -0.28f, 0.68f, 0.42f, 0.09f, 0xFF450A0A.toInt())
                mb.addBox(0.62f, 0.10f, -0.28f, 0.68f, 0.42f, 0.09f, 0xFF450A0A.toInt())
            }
            CharacterArchetype.CYBERPUNK -> {
                mb.addBox(0f, 0.04f, -0.25f, 0.52f, 0.50f, 0.06f, 0xFF00E5FF.toInt())
            }
            CharacterArchetype.GHOST -> {
                mb.addCone(0f, -0.42f, 0f, 0.36f, 0.38f, 0xFFBAE6FD.toInt(), 8)
            }
            CharacterArchetype.CELESTIAL -> {
                val gold = 0xFFFFD700.toInt()
                val cyan = 0xFF00F5FF.toInt()
                val magenta = 0xFFFF2EE6.toInt()
                val nebula = 0xFF312E81.toInt()
                // Ornate gold & obsidian shoulder pauldrons
                mb.addBox(-0.44f, 0.30f, 0f, 0.34f, 0.22f, 0.46f, gold)
                mb.addBox(0.44f, 0.30f, 0f, 0.34f, 0.22f, 0.46f, gold)
                mb.addCone(-0.56f, 0.40f, 0f, 0.11f, 0.26f, cyan, 6)
                mb.addCone(0.56f, 0.40f, 0f, 0.11f, 0.26f, cyan, 6)
                // Glowing star-core crystal embedded on chest
                mb.addSphere(0f, 0.05f, 0.27f, 0.14f, cyan, 5, 7)
                mb.addRing(0f, 0.05f, 0.25f, 0.16f, 0.22f, gold, 12)
                // Flowing royal nebula cape with gold hem
                mb.addBox(0f, -0.14f, -0.31f, 0.78f, 0.96f, 0.08f, nebula)
                mb.addBox(0f, -0.60f, -0.32f, 0.84f, 0.10f, 0.10f, gold)
                // 6-wing Celestial Seraph Array! (3 fanned layers per side)
                // Upper majestic gold-and-cyan wings
                mb.addBox(-0.74f, 0.38f, -0.34f, 0.96f, 0.30f, 0.09f, gold)
                mb.addBox(0.74f, 0.38f, -0.34f, 0.96f, 0.30f, 0.09f, gold)
                mb.addBox(-1.18f, 0.50f, -0.38f, 0.56f, 0.22f, 0.08f, cyan)
                mb.addBox(1.18f, 0.50f, -0.38f, 0.56f, 0.22f, 0.08f, cyan)
                // Middle energy wings
                mb.addBox(-0.68f, 0.06f, -0.36f, 0.82f, 0.24f, 0.08f, magenta)
                mb.addBox(0.68f, 0.06f, -0.36f, 0.82f, 0.24f, 0.08f, magenta)
                mb.addBox(-1.02f, 0.08f, -0.40f, 0.44f, 0.16f, 0.07f, 0xFFFFFFFF.toInt())
                mb.addBox(1.02f, 0.08f, -0.40f, 0.44f, 0.16f, 0.07f, 0xFFFFFFFF.toInt())
                // Lower radiant pinions
                mb.addBox(-0.54f, -0.22f, -0.38f, 0.60f, 0.18f, 0.07f, cyan)
                mb.addBox(0.54f, -0.22f, -0.38f, 0.60f, 0.18f, 0.07f, cyan)
            }
            else -> Unit
        }
        return mb.build()
    }

    private fun buildArm(ch: GameCharacter, shirtColor: Int): GpuMesh {
        val mb = MeshBuilder()
        // Pivot at shoulder (0, 0, 0), hanging down to -0.58
        mb.addBox(0f, -0.18f, 0f, 0.21f, 0.38f, 0.21f, shirtColor)
        mb.addBox(0f, -0.35f, 0f, 0.23f, 0.07f, 0.23f, ch.accentColor) // cuff trim
        mb.addSphere(0f, -0.47f, 0f, 0.115f, ch.skinColor, 4, 6)
        if (ch.archetype == CharacterArchetype.CELESTIAL) {
            mb.addRing(0f, -0.32f, 0f, 0.13f, 0.19f, 0xFFFFD700.toInt(), 10)
            mb.addSphere(0f, -0.49f, 0f, 0.125f, 0xFF00F5FF.toInt(), 4, 6)
        }
        return mb.build()
    }

    private fun buildLeg(ch: GameCharacter): GpuMesh {
        val mb = MeshBuilder()
        // Pivot at hip (0, 0, 0), hanging down to -0.55
        mb.addBox(0f, -0.21f, 0f, 0.24f, 0.40f, 0.24f, ch.pantsColor)
        mb.addBox(0f, -0.45f, 0.05f, 0.27f, 0.15f, 0.35f, ch.accentColor)
        mb.addBox(0f, -0.53f, 0.05f, 0.28f, 0.05f, 0.37f, if (ch.archetype == CharacterArchetype.CELESTIAL) 0xFFFFD700.toInt() else 0xFFF8FAFC.toInt())
        if (ch.archetype == CharacterArchetype.CELESTIAL) {
            mb.addBox(0f, -0.22f, 0.12f, 0.16f, 0.28f, 0.06f, 0xFFFFD700.toInt()) // gold greave plate
        }
        return mb.build()
    }

    private fun buildAccessory(accessoryId: String): GpuMesh? {
        if (accessoryId == "none" || GameCatalog.isGadgetId(accessoryId)) return null
        val mb = MeshBuilder()
        when (accessoryId) {
            "cap" -> {
                mb.addBox(0f, 0.36f, 0.0f, 0.72f, 0.20f, 0.72f, 0xFFFF4D6D.toInt())
                mb.addBox(0f, 0.29f, 0.42f, 0.62f, 0.07f, 0.34f, 0xFFD92B4B.toInt())
            }
            "glasses" -> {
                mb.addBox(-0.17f, 0.08f, 0.44f, 0.24f, 0.16f, 0.07f, 0xFF0F172A.toInt())
                mb.addBox(0.17f, 0.08f, 0.44f, 0.24f, 0.16f, 0.07f, 0xFF0F172A.toInt())
                mb.addBox(0f, 0.10f, 0.45f, 0.14f, 0.05f, 0.05f, 0xFF00E5FF.toInt())
            }
            "headphones" -> {
                mb.addBox(0f, 0.46f, 0f, 0.86f, 0.09f, 0.14f, 0xFF00E5FF.toInt())
                mb.addBox(-0.46f, 0.06f, 0f, 0.16f, 0.34f, 0.26f, 0xFF00E5FF.toInt())
                mb.addBox(0.46f, 0.06f, 0f, 0.16f, 0.34f, 0.26f, 0xFF00E5FF.toInt())
            }
            "backpack" -> {
                mb.addBox(0f, -0.70f, -0.34f, 0.50f, 0.52f, 0.24f, 0xFFFF9800.toInt())
                mb.addBox(0f, -0.78f, -0.47f, 0.34f, 0.24f, 0.08f, 0xFFFACC15.toInt())
            }
            "crown" -> {
                mb.addCylinder(0f, 0.38f, 0f, 0.26f, 0.16f, 0xFFFFC107.toInt(), 8)
                mb.addCone(-0.16f, 0.52f, 0.12f, 0.08f, 0.18f, 0xFFFFEA00.toInt(), 5)
                mb.addCone(0.16f, 0.52f, 0.12f, 0.08f, 0.18f, 0xFFFFEA00.toInt(), 5)
                mb.addCone(0f, 0.52f, -0.18f, 0.08f, 0.18f, 0xFFFFEA00.toInt(), 5)
            }
            "halo" -> {
                mb.addRing(0f, 0.66f, 0f, 0.24f, 0.34f, 0xFFFFF59D.toInt(), 16)
            }
            "wings" -> {
                mb.addBox(-0.56f, -0.62f, -0.28f, 0.62f, 0.42f, 0.08f, 0xFF7DD3FC.toInt())
                mb.addBox(0.56f, -0.62f, -0.28f, 0.62f, 0.42f, 0.08f, 0xFF7DD3FC.toInt())
            }
            else -> return null
        }
        return mb.build()
    }

    private fun buildSeekerWand(): GpuMesh {
        val mb = MeshBuilder()
        mb.addCylinder(0f, -0.45f, 0.18f, 0.045f, 0.65f, 0xFFFFC107.toInt(), 6)
        mb.addSphere(0f, 0.25f, 0.18f, 0.16f, 0xFFFF4D6D.toInt(), 5, 7)
        mb.addRing(0f, 0.25f, 0.18f, 0.19f, 0.24f, 0xFFFFEA00.toInt(), 10)
        return mb.build()
    }
}

