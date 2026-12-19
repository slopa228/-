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
        if (cache.size > 48) cache.clear()
        cache[key] = rig
        return rig
    }

    private fun buildHead(ch: GameCharacter): GpuMesh {
        val mb = MeshBuilder()
        val skin = ch.skinColor
        val accent = ch.accentColor

        // Chunky rounded cartoon head
        mb.addSphere(0f, 0f, 0f, 0.44f, skin, 7, 10)
        // Eyes (+Z is forward!)
        val eyeColor = if (ch.archetype == CharacterArchetype.ROBOT) 0xFF00E5FF.toInt()
        else if (ch.archetype == CharacterArchetype.ALIEN) 0xFF050816.toInt()
        else 0xFF111827.toInt()
        val eyeRadius = if (ch.archetype == CharacterArchetype.ALIEN) 0.105f else 0.068f
        mb.addSphere(-0.15f, 0.06f, 0.37f, eyeRadius, eyeColor, 4, 6)
        mb.addSphere(0.15f, 0.06f, 0.37f, eyeRadius, eyeColor, 4, 6)
        // Eye shine
        if (ch.archetype != CharacterArchetype.NINJA) {
            mb.addSphere(-0.13f, 0.09f, 0.425f, 0.024f, 0xFFFFFFFF.toInt(), 3, 4)
            mb.addSphere(0.17f, 0.09f, 0.425f, 0.024f, 0xFFFFFFFF.toInt(), 3, 4)
        }
        // Cute blush / nose
        mb.addBox(0f, -0.04f, 0.41f, 0.11f, 0.07f, 0.09f, 0xFF1F2937.toInt())

        when (ch.archetype) {
            CharacterArchetype.FOX -> {
                mb.addCone(-0.27f, 0.28f, 0.0f, 0.16f, 0.38f, skin, 6)
                mb.addCone(0.27f, 0.28f, 0.0f, 0.16f, 0.38f, skin, 6)
                mb.addBox(0f, -0.10f, 0.36f, 0.36f, 0.22f, 0.18f, accent)
            }
            CharacterArchetype.CAT -> {
                mb.addCone(-0.28f, 0.28f, 0.02f, 0.14f, 0.28f, skin, 6)
                mb.addCone(0.28f, 0.28f, 0.02f, 0.14f, 0.28f, skin, 6)
                mb.addBox(-0.34f, -0.04f, 0.32f, 0.18f, 0.025f, 0.025f, 0xFF1E293B.toInt())
                mb.addBox(0.34f, -0.04f, 0.32f, 0.18f, 0.025f, 0.025f, 0xFF1E293B.toInt())
            }
            CharacterArchetype.BUNNY -> {
                mb.addBox(-0.18f, 0.62f, -0.02f, 0.15f, 0.62f, 0.11f, skin)
                mb.addBox(0.18f, 0.62f, -0.02f, 0.15f, 0.62f, 0.11f, skin)
                mb.addBox(-0.18f, 0.62f, 0.04f, 0.08f, 0.45f, 0.04f, accent)
                mb.addBox(0.18f, 0.62f, 0.04f, 0.08f, 0.45f, 0.04f, accent)
            }
            CharacterArchetype.BEAR -> {
                mb.addSphere(-0.30f, 0.34f, 0f, 0.15f, skin, 4, 6)
                mb.addSphere(0.30f, 0.34f, 0f, 0.15f, skin, 4, 6)
                mb.addSphere(0f, -0.10f, 0.36f, 0.18f, accent, 4, 6)
            }
            CharacterArchetype.PANDA -> {
                mb.addSphere(-0.31f, 0.34f, 0f, 0.15f, accent, 4, 6)
                mb.addSphere(0.31f, 0.34f, 0f, 0.15f, accent, 4, 6)
                mb.addBox(-0.15f, 0.06f, 0.34f, 0.19f, 0.17f, 0.09f, accent)
                mb.addBox(0.15f, 0.06f, 0.34f, 0.19f, 0.17f, 0.09f, accent)
            }
            CharacterArchetype.FROG -> {
                mb.addSphere(-0.24f, 0.36f, 0.12f, 0.15f, skin, 4, 6)
                mb.addSphere(0.24f, 0.36f, 0.12f, 0.15f, skin, 4, 6)
                mb.addSphere(-0.24f, 0.38f, 0.23f, 0.06f, 0xFF0F172A.toInt(), 3, 5)
                mb.addSphere(0.24f, 0.38f, 0.23f, 0.06f, 0xFF0F172A.toInt(), 3, 5)
            }
            CharacterArchetype.PENGUIN -> {
                mb.addCone(0f, -0.06f, 0.42f, 0.11f, 0.24f, accent, 6)
                mb.addSphere(0f, -0.02f, 0.20f, 0.28f, 0xFFFFFFFF.toInt(), 5, 7)
            }
            CharacterArchetype.ROBOT -> {
                mb.addBox(0f, 0.04f, 0.34f, 0.56f, 0.22f, 0.16f, 0xFF0F172A.toInt())
                mb.addCylinder(0f, 0.40f, 0f, 0.04f, 0.30f, accent, 6)
                mb.addSphere(0f, 0.72f, 0f, 0.09f, 0xFFFF4D6D.toInt(), 4, 5)
            }
            CharacterArchetype.NINJA -> {
                mb.addBox(0f, 0.17f, 0f, 0.90f, 0.14f, 0.90f, accent)
                mb.addBox(0f, 0.05f, 0.33f, 0.56f, 0.16f, 0.14f, 0xFFF5CBA7.toInt())
                mb.addBox(-0.15f, 0.06f, 0.41f, 0.09f, 0.07f, 0.04f, 0xFF0F172A.toInt())
                mb.addBox(0.15f, 0.06f, 0.41f, 0.09f, 0.07f, 0.04f, 0xFF0F172A.toInt())
            }
            CharacterArchetype.ASTRONAUT -> {
                mb.addSphere(0f, 0f, 0f, 0.50f, 0xFFFFFFFF.toInt(), 6, 9)
                mb.addBox(0f, 0.03f, 0.36f, 0.58f, 0.36f, 0.22f, accent)
            }
            CharacterArchetype.PIRATE -> {
                mb.addBox(0f, 0.28f, 0f, 0.96f, 0.24f, 0.72f, 0xFF111827.toInt())
                mb.addBox(0f, 0.36f, 0.32f, 0.20f, 0.16f, 0.10f, accent)
                mb.addBox(-0.15f, 0.06f, 0.41f, 0.17f, 0.14f, 0.06f, 0xFF111827.toInt())
            }
            CharacterArchetype.WIZARD -> {
                mb.addCylinder(0f, 0.30f, 0f, 0.62f, 0.08f, 0xFF5B21B6.toInt(), 10)
                mb.addCone(0f, 0.36f, 0f, 0.36f, 0.85f, 0xFF7C3AED.toInt(), 9)
                mb.addBox(0f, -0.28f, 0.28f, 0.34f, 0.32f, 0.18f, 0xFFF8FAFC.toInt())
            }
            CharacterArchetype.DRAGON -> {
                mb.addCone(-0.22f, 0.30f, -0.05f, 0.10f, 0.36f, accent, 6)
                mb.addCone(0.22f, 0.30f, -0.05f, 0.10f, 0.36f, accent, 6)
                mb.addBox(0f, 0.18f, -0.44f, 0.14f, 0.32f, 0.18f, accent)
            }
            CharacterArchetype.UNICORN -> {
                mb.addCone(0f, 0.36f, 0.20f, 0.09f, 0.52f, 0xFFFFC107.toInt(), 7)
                mb.addBox(0f, 0.16f, -0.42f, 0.28f, 0.48f, 0.18f, accent)
                mb.addCone(-0.26f, 0.26f, 0f, 0.11f, 0.26f, skin, 6)
                mb.addCone(0.26f, 0.26f, 0f, 0.11f, 0.26f, skin, 6)
            }
            CharacterArchetype.ALIEN -> {
                mb.addCylinder(-0.22f, 0.36f, 0f, 0.04f, 0.34f, skin, 6)
                mb.addCylinder(0.22f, 0.36f, 0f, 0.04f, 0.34f, skin, 6)
                mb.addSphere(-0.22f, 0.72f, 0f, 0.09f, accent, 4, 5)
                mb.addSphere(0.22f, 0.72f, 0f, 0.09f, accent, 4, 5)
            }
        }
        return mb.build()
    }

    private fun buildTorso(ch: GameCharacter, shirtColor: Int): GpuMesh {
        val mb = MeshBuilder()
        // Slightly tapered chunky cartoon body
        mb.addBox(0f, 0f, 0f, 0.66f, 0.70f, 0.44f, shirtColor)
        // Belt / accent stripe
        mb.addBox(0f, -0.26f, 0f, 0.69f, 0.14f, 0.47f, ch.pantsColor)
        // Belly patch / emblem
        mb.addBox(0f, 0.04f, 0.23f, 0.30f, 0.28f, 0.05f, ch.accentColor)
        // Cute tail for animals
        if (ch.archetype in listOf(CharacterArchetype.FOX, CharacterArchetype.CAT, CharacterArchetype.DRAGON, CharacterArchetype.BUNNY)) {
            val tailSize = if (ch.archetype == CharacterArchetype.BUNNY) 0.22f else 0.18f
            mb.addSphere(0f, -0.18f, -0.34f, tailSize, ch.skinColor, 4, 6)
        }
        return mb.build()
    }

    private fun buildArm(ch: GameCharacter, shirtColor: Int): GpuMesh {
        val mb = MeshBuilder()
        // Pivot at shoulder (0, 0, 0), hanging down to -0.58
        mb.addBox(0f, -0.20f, 0f, 0.20f, 0.40f, 0.20f, shirtColor)
        mb.addSphere(0f, -0.46f, 0f, 0.115f, ch.skinColor, 4, 6)
        return mb.build()
    }

    private fun buildLeg(ch: GameCharacter): GpuMesh {
        val mb = MeshBuilder()
        // Pivot at hip (0, 0, 0), hanging down to -0.55
        mb.addBox(0f, -0.22f, 0f, 0.23f, 0.42f, 0.23f, ch.pantsColor)
        mb.addBox(0f, -0.48f, 0.06f, 0.26f, 0.16f, 0.34f, ch.accentColor)
        return mb.build()
    }

    private fun buildAccessory(accessoryId: String): GpuMesh? {
        if (accessoryId == "none") return null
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
                // Offset relative to torso center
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
