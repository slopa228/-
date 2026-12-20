package com.example.engine3d

import com.example.model.MapId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Purely visual architectural and environmental details added to each map
 * right before mesh compilation. No colliders are added here so doorway
 * clearances, hiding spots, and bot navigation remain untouched.
 */
object MapDetailsBuilder {
    fun addDetails(mapId: MapId, mb: MeshBuilder) {
        when (mapId) {
            MapId.SCHOOL -> addSchoolDetails(mb)
            MapId.HOUSE -> addHouseDetails(mb)
            MapId.CITY -> addCityDetails(mb)
            MapId.FOREST -> addForestDetails(mb)
            MapId.FACTORY -> addFactoryDetails(mb)
            MapId.MALL -> addMallDetails(mb)
            MapId.CASTLE -> addCastleDetails(mb)
            MapId.MUSEUM -> addMuseumDetails(mb)
        }
    }

    private fun addWindowX(mb: MeshBuilder, x: Float, cy: Float, cz: Float, w: Float, h: Float, glassColor: Int, frameColor: Int) {
        mb.addBox(x, cy, cz, 0.10f, h, w, glassColor, shadeSides = false)
        mb.addBox(x, cy + h * 0.5f, cz, 0.16f, 0.12f, w + 0.18f, frameColor)
        mb.addBox(x, cy - h * 0.5f, cz, 0.18f, 0.14f, w + 0.22f, frameColor)
        mb.addBox(x, cy, cz - w * 0.5f, 0.15f, h, 0.12f, frameColor)
        mb.addBox(x, cy, cz + w * 0.5f, 0.15f, h, 0.12f, frameColor)
        mb.addBox(x, cy, cz, 0.14f, h, 0.08f, frameColor)
        mb.addBox(x, cy, cz, 0.14f, 0.08f, w, frameColor)
    }

    private fun addWindowZ(mb: MeshBuilder, cx: Float, cy: Float, z: Float, w: Float, h: Float, glassColor: Int, frameColor: Int) {
        mb.addBox(cx, cy, z, w, h, 0.10f, glassColor, shadeSides = false)
        mb.addBox(cx, cy + h * 0.5f, z, w + 0.18f, 0.12f, 0.16f, frameColor)
        mb.addBox(cx, cy - h * 0.5f, z, w + 0.22f, 0.14f, 0.18f, frameColor)
        mb.addBox(cx - w * 0.5f, cy, z, 0.12f, h, 0.15f, frameColor)
        mb.addBox(cx + w * 0.5f, cy, z, 0.12f, h, 0.15f, frameColor)
        mb.addBox(cx, cy, z, 0.08f, h, 0.14f, frameColor)
        mb.addBox(cx, cy, z, w, 0.08f, 0.14f, frameColor)
    }

    private fun addBanner(mb: MeshBuilder, x: Float, topY: Float, z: Float, width: Float, height: Float, alongX: Boolean, color: Int, trim: Int) {
        if (alongX) {
            mb.addBox(x, topY, z, width + 0.26f, 0.12f, 0.14f, trim)
            mb.addBox(x, topY - height * 0.5f, z, width, height, 0.07f, color, shadeSides = false)
            mb.addBox(x, topY - height * 0.45f, z + 0.04f, width * 0.45f, height * 0.35f, 0.04f, trim, shadeSides = false)
            mb.addBox(x, topY - height - 0.14f, z, width * 0.72f, 0.28f, 0.07f, color, shadeSides = false)
        } else {
            mb.addBox(x, topY, z, 0.14f, 0.12f, width + 0.26f, trim)
            mb.addBox(x, topY - height * 0.5f, z, 0.07f, height, width, color, shadeSides = false)
            mb.addBox(x + 0.04f, topY - height * 0.45f, z, 0.04f, height * 0.35f, width * 0.45f, trim, shadeSides = false)
            mb.addBox(x, topY - height - 0.14f, z, 0.07f, 0.28f, width * 0.72f, color, shadeSides = false)
        }
    }

    private fun addFlowerPatch(mb: MeshBuilder, cx: Float, cz: Float, color: Int) {
        mb.addCylinder(cx, 0f, cz, 0.05f, 0.28f, 0xFF15803D.toInt(), 5)
        mb.addSphere(cx, 0.32f, cz, 0.14f, color, 4, 6)
        mb.addSphere(cx + 0.28f, 0.26f, cz + 0.18f, 0.11f, 0xFFFFFFFF.toInt(), 4, 5)
        mb.addSphere(cx - 0.24f, 0.28f, cz + 0.22f, 0.12f, color, 4, 5)
    }

    private fun addMushroom(mb: MeshBuilder, x: Float, z: Float, scale: Float, capColor: Int) {
        mb.addCylinder(x, 0f, z, 0.11f * scale, 0.38f * scale, 0xFFF5F5DC.toInt(), 6)
        mb.addCone(x, 0.34f * scale, z, 0.34f * scale, 0.28f * scale, capColor, 7)
        mb.addSphere(x + 0.12f * scale, 0.48f * scale, z + 0.1f * scale, 0.06f * scale, 0xFFFFFFFF.toInt(), 3, 5)
        mb.addSphere(x - 0.14f * scale, 0.45f * scale, z - 0.08f * scale, 0.05f * scale, 0xFFFFFFFF.toInt(), 3, 5)
    }

    // =========================================================================
    // 1. SCHOOL
    // =========================================================================
    private fun addSchoolDetails(mb: MeshBuilder) {
        // Framed sky-blue windows along West, North, and South walls
        listOf(-15f, -9f, 9f, 14f).forEach { wz ->
            addWindowX(mb, -23.1f, 2.7f, wz, 2.8f, 1.5f, 0xFF7DD3FC.toInt(), 0xFFFFFFFF.toInt())
        }
        listOf(-19f, -10f, 11f, 18f).forEach { wx ->
            addWindowZ(mb, wx, 2.8f, -19.1f, 2.8f, 1.4f, 0xFF7DD3FC.toInt(), 0xFFFFFFFF.toInt())
            addWindowZ(mb, wx, 2.8f, 19.1f, 2.8f, 1.4f, 0xFF7DD3FC.toInt(), 0xFFFFFFFF.toInt())
        }
        // Chalkboard trays, chalk sticks, & erasers
        mb.addBox(-4f, 1.12f, -18.75f, 7.6f, 0.12f, 0.26f, 0xFF92400E.toInt())
        mb.addBox(-6.0f, 1.22f, -18.72f, 0.45f, 0.1f, 0.14f, 0xFFFFFFFF.toInt())
        mb.addBox(-5.1f, 1.22f, -18.72f, 0.4f, 0.12f, 0.16f, 0xFFEF4444.toInt())
        mb.addBox(-4f, 1.12f, 18.75f, 7.6f, 0.12f, 0.26f, 0xFF92400E.toInt())
        // Wall clocks in corridor & classroom
        listOf(Triple(-4f, 3.65f, -18.85f), Triple(15f, 3.7f, -18.9f), Triple(-16f, 3.35f, -3.28f)).forEach { (cx, cy, cz) ->
            mb.addBox(cx, cy, cz, 0.62f, 0.62f, 0.12f, 0xFF0F172A.toInt())
            mb.addBox(cx, cy, cz + 0.05f, 0.50f, 0.50f, 0.08f, 0xFFFFFFFF.toInt(), shadeSides = false)
            mb.addBox(cx, cy + 0.08f, cz + 0.09f, 0.05f, 0.18f, 0.05f, 0xFF0F172A.toInt(), shadeSides = false)
            mb.addBox(cx + 0.07f, cy, cz + 0.09f, 0.16f, 0.05f, 0.05f, 0xFFEF4444.toInt(), shadeSides = false)
        }
        // Notice board with colorful notes in corridor
        mb.addBox(-1f, 2.3f, -3.28f, 3.4f, 1.4f, 0.12f, 0xFFB45309.toInt())
        mb.addBox(-1f, 2.3f, -3.20f, 3.1f, 1.15f, 0.06f, 0xFFD97706.toInt())
        listOf(-2.0f to 0xFFFACC15.toInt(), -1.2f to 0xFF38BDF8.toInt(), -0.4f to 0xFFFF4D6D.toInt(), 0.35f to 0xFF4ADE80.toInt()).forEach { (nx, nc) ->
            mb.addBox(nx, 2.4f, -3.14f, 0.42f, 0.42f, 0.04f, nc, shadeSides = false)
        }
        // Books & notebooks resting on classroom desks
        val bookColors = listOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFFACC15.toInt())
        listOf(-7f to -14f, -2f to -14f, 3f to -14f, -7f to -9.5f, -2f to -9.5f, 3f to -9.5f).forEachIndexed { idx, (dx, dz) ->
            mb.addBox(dx - 0.35f, 1.05f, dz, 0.46f, 0.10f, 0.34f, bookColors[idx % bookColors.size])
            mb.addBox(dx + 0.38f, 1.03f, dz + 0.12f, 0.32f, 0.07f, 0.42f, 0xFFFFFFFF.toInt())
        }
        // Golden trophy cups atop showcase (2f, 2.74f, -17.5f)
        listOf(1.5f, 2.0f, 2.5f).forEach { tx ->
            mb.addCylinder(tx, 2.75f, -17.5f, 0.14f, 0.25f, 0xFFFACC15.toInt(), 6)
            mb.addSphere(tx, 3.12f, -17.5f, 0.16f, 0xFFFFEA00.toInt(), 4, 6)
        }
        // Gym floor boundary & half-court lines
        mb.addBox(15.5f, 0.03f, 0f, 0.22f, 0.02f, 31f, 0xFFFFFFFF.toInt(), shadeSides = false)
        mb.addBox(7.2f, 0.03f, 0f, 0.22f, 0.02f, 31f, 0xFFFFFFFF.toInt(), shadeSides = false)
        mb.addBox(22.8f, 0.03f, 0f, 0.22f, 0.02f, 31f, 0xFFFFFFFF.toInt(), shadeSides = false)
        // Festive hanging pennant strings across the gym ceiling
        val penCols = listOf(0xFFEF4444.toInt(), 0xFF38BDF8.toInt(), 0xFFFACC15.toInt(), 0xFF22C55E.toInt(), 0xFFA855F7.toInt())
        listOf(-10f, 0f, 10f).forEach { pz ->
            mb.addBox(15f, 5.1f, pz, 16f, 0.06f, 0.06f, 0xFF475569.toInt())
            for (i in -6..6) {
                mb.addBox(15f + i * 1.15f, 4.78f, pz, 0.55f, 0.55f, 0.06f, penCols[(i + 10) % penCols.size], shadeSides = false)
            }
        }
        // Green EXIT signs over corridor doorways
        listOf(-8f to -3.35f, -10f to 3.35f, 6.3f to 0f).forEach { (ex, ez) ->
            mb.addBox(ex, 4.25f, ez, 1.3f, 0.36f, 0.14f, 0xFF16A34A.toInt(), shadeSides = false)
        }
    }

    // =========================================================================
    // 2. HOUSE
    // =========================================================================
    private fun addHouseDetails(mb: MeshBuilder) {
        // Framed windows with warm curtains along outer walls
        listOf(-15f, 10f, 18f).forEach { wx ->
            addWindowZ(mb, wx, 3.0f, 18.1f, 3.0f, 1.8f, 0xFFBAE6FD.toInt(), 0xFF78350F.toInt())
            mb.addBox(wx - 1.7f, 2.85f, 17.95f, 0.45f, 2.2f, 0.16f, 0xFFFF8FA3.toInt())
            mb.addBox(wx + 1.7f, 2.85f, 17.95f, 0.45f, 2.2f, 0.16f, 0xFFFF8FA3.toInt())
        }
        listOf(-12f, 14f).forEach { wx ->
            addWindowZ(mb, wx, 3.1f, -18.1f, 2.8f, 1.6f, 0xFFFEF3C7.toInt(), 0xFF78350F.toInt())
        }
        listOf(-9f, 9f).forEach { wz ->
            addWindowX(mb, 21.1f, 3.0f, wz, 2.8f, 1.7f, 0xFFBAE6FD.toInt(), 0xFF78350F.toInt())
        }
        // Fireplace glowing hearth & mantle ornaments (x=18.8, z=10)
        mb.addBox(17.85f, 0.72f, 10f, 0.2f, 1.05f, 1.25f, 0xFF1E1B18.toInt())
        mb.addCone(17.8f, 0.35f, 9.8f, 0.24f, 0.65f, 0xFFFF6B00.toInt(), 7)
        mb.addCone(17.8f, 0.35f, 10.2f, 0.22f, 0.52f, 0xFFFFEA00.toInt(), 6)
        mb.addBox(18.7f, 2.98f, 10f, 2.0f, 0.16f, 2.4f, 0xFF78350F.toInt())
        mb.addCylinder(18.6f, 3.06f, 9.3f, 0.14f, 0.35f, 0xFFFACC15.toInt(), 6)
        mb.addCylinder(18.6f, 3.06f, 10.7f, 0.14f, 0.35f, 0xFF38BDF8.toInt(), 6)
        // Framed wall paintings in living room & bedroom
        mb.addBox(10f, 3.1f, 18.0f, 3.2f, 1.5f, 0.12f, 0xFF92400E.toInt())
        mb.addBox(10f, 3.1f, 17.92f, 2.8f, 1.15f, 0.06f, 0xFF38BDF8.toInt(), shadeSides = false)
        mb.addSphere(9.6f, 3.25f, 17.88f, 0.28f, 0xFFFACC15.toInt(), 4, 6)
        mb.addBox(14f, 3.1f, -18.0f, 2.6f, 1.4f, 0.12f, 0xFF7C2D12.toInt())
        mb.addBox(14f, 3.1f, -17.92f, 2.25f, 1.1f, 0.06f, 0xFFEC4899.toInt(), shadeSides = false)
        // Kitchen island props (kettle, fruit bowl) & upper cabinets
        mb.addCylinder(-14.2f, 1.27f, -14f, 0.28f, 0.32f, 0xFFEF4444.toInt(), 7)
        mb.addSphere(-15.9f, 1.42f, -13.9f, 0.28f, 0xFFFACC15.toInt(), 4, 6)
        mb.addBox(-15f, 3.4f, -17.8f, 5.6f, 1.0f, 0.7f, 0xFFFFFFFF.toInt())
        mb.addBox(-15f, 3.4f, -17.42f, 5.6f, 0.08f, 0.08f, 0xFF38BDF8.toInt())
        // Dining table centerpiece & pendant lamp
        mb.addCylinder(14f, 1.0f, -3f, 0.22f, 0.35f, 0xFFFFFFFF.toInt(), 6)
        mb.addSphere(14f, 1.52f, -3f, 0.34f, 0xFFF43F5E.toInt(), 4, 6)
        mb.addCylinder(14f, 3.65f, -3f, 0.06f, 1.55f, 0xFF334155.toInt(), 6)
        mb.addCone(14f, 3.2f, -3f, 0.75f, 0.5f, 0xFFFACC15.toInt(), 9)
        // Attic balcony railing posts & horizontal bar
        for (ax in -20..-10 step 2) {
            mb.addCylinder(ax.toFloat(), 3.2f, -10.15f, 0.08f, 0.95f, 0xFF78350F.toInt(), 6)
        }
        mb.addBox(-15f, 4.12f, -10.15f, 10.6f, 0.12f, 0.18f, 0xFF92400E.toInt())
        // Bedroom nightstand lamp
        mb.addCylinder(11.3f, 0f, -13.4f, 0.32f, 0.65f, 0xFF78350F.toInt(), 7)
        mb.addCone(11.3f, 0.68f, -13.4f, 0.36f, 0.42f, 0xFFFEF08A.toInt(), 7)
        // Cozy floor lamp next to living room sofa
        mb.addCylinder(6.5f, 0f, 6.0f, 0.08f, 2.2f, 0xFF1E293B.toInt(), 6)
        mb.addCone(6.5f, 2.1f, 6.0f, 0.48f, 0.52f, 0xFFFDE68A.toInt(), 8)
    }

    // =========================================================================
    // 3. CITY
    // =========================================================================
    private fun addCityDetails(mb: MeshBuilder) {
        // Multi-story window grids & rooftop AC units on all 6 buildings
        val buildings = listOf(
            Triple(-17f, -15f, Pair(9f, 9f)),
            Triple(17f, -15f, Pair(9f, 9f)),
            Triple(-17f, 15f, Pair(9f, 9f)),
            Triple(17f, 15f, Pair(9f, 9f)),
            Triple(-18f, 0f, Pair(6.5f, 7f)),
            Triple(18f, 0f, Pair(6.5f, 7f))
        )
        buildings.forEachIndexed { idx, (bx, bz, size) ->
            val (sx, sz) = size
            val topY = when (idx) { 0 -> 7.5f; 1 -> 8.5f; 2 -> 6.8f; 3 -> 7.8f; 4 -> 5.5f; else -> 6.0f }
            val faceZ = if (bz <= 0) bz + sz * 0.51f else bz - sz * 0.51f
            // Upper and lower floor windows
            for (row in listOf(topY * 0.38f, topY * 0.80f)) {
                for (col in listOf(-2.4f, 0f, 2.4f)) {
                    mb.addBox(bx + col, row, faceZ, 1.15f, 1.05f, 0.14f, if ((idx + col.toInt()) % 2 == 0) 0xFFFEF08A.toInt() else 0xFF7DD3FC.toInt(), shadeSides = false)
                }
            }
            // Rooftop billboard/sign neon bar & AC unit
            val signColor = listOf(0xFFFF4D6D.toInt(), 0xFF00E5FF.toInt(), 0xFFFACC15.toInt(), 0xFF4ADE80.toInt(), 0xFFD946EF.toInt(), 0xFFFB923C.toInt())[idx]
            mb.addBox(bx, topY + 0.95f, faceZ, sx * 0.62f, 0.65f, 0.22f, signColor, shadeSides = false)
            mb.addBox(bx - 1.2f, topY + 0.9f, bz, 1.6f, 0.9f, 1.4f, 0xFF64748B.toInt())
            mb.addCylinder(bx + 1.6f, topY + 0.5f, bz, 0.75f, 1.3f, 0xFF475569.toInt(), 8)
        }
        // Dashed yellow road lane lines
        for (x in -20..20 step 4) {
            if (x !in -8..8) mb.addBox(x.toFloat(), 0.02f, 0f, 2.0f, 0.02f, 0.28f, 0xFFFACC15.toInt(), shadeSides = false)
            mb.addBox(x.toFloat(), 0.02f, -10.5f, 1.6f, 0.02f, 0.22f, 0xFFFACC15.toInt(), shadeSides = false)
            mb.addBox(x.toFloat(), 0.02f, 10.5f, 1.6f, 0.02f, 0.22f, 0xFFFACC15.toInt(), shadeSides = false)
        }
        // Plaza curb border trim & glowing string lights between the 4 lamps
        mb.addBox(0f, 0.14f, -7.0f, 14.2f, 0.08f, 0.26f, 0xFF94A3B8.toInt())
        mb.addBox(0f, 0.14f, 7.0f, 14.2f, 0.08f, 0.26f, 0xFF94A3B8.toInt())
        mb.addBox(-7.0f, 0.14f, 0f, 0.26f, 0.08f, 14.2f, 0xFF94A3B8.toInt())
        mb.addBox(7.0f, 0.14f, 0f, 0.26f, 0.08f, 14.2f, 0xFF94A3B8.toInt())
        for (i in -5..5) {
            val col = if (i % 2 == 0) 0xFFFEF08A.toInt() else 0xFFFF8FA3.toInt()
            mb.addSphere(i * 1.1f, 4.7f, -6f, 0.16f, col, 3, 5)
            mb.addSphere(i * 1.1f, 4.7f, 6f, 0.16f, col, 3, 5)
        }
        // Traffic light poles at plaza corners
        listOf(-11f to -12f, 11f to 12f).forEach { (tx, tz) ->
            mb.addCylinder(tx, 0f, tz, 0.12f, 4.0f, 0xFF1E293B.toInt(), 6)
            mb.addBox(tx, 3.65f, tz, 0.42f, 1.05f, 0.42f, 0xFF0F172A.toInt())
            mb.addSphere(tx, 3.95f, tz + 0.2f, 0.12f, 0xFFEF4444.toInt(), 3, 5)
            mb.addSphere(tx, 3.65f, tz + 0.2f, 0.12f, 0xFFFACC15.toInt(), 3, 5)
            mb.addSphere(tx, 3.35f, tz + 0.2f, 0.12f, 0xFF22C55E.toInt(), 3, 5)
        }
        // Car headlights & taillights
        listOf(-8f to -7f, 8f to 7f, -9f to 7f, 9f to -8f).forEach { (cx, cz) ->
            mb.addBox(cx + 1.92f, 0.72f, cz - 0.62f, 0.1f, 0.22f, 0.34f, 0xFFFEF08A.toInt(), shadeSides = false)
            mb.addBox(cx + 1.92f, 0.72f, cz + 0.62f, 0.1f, 0.22f, 0.34f, 0xFFFEF08A.toInt(), shadeSides = false)
            mb.addBox(cx - 1.92f, 0.72f, cz - 0.62f, 0.1f, 0.22f, 0.34f, 0xFFEF4444.toInt(), shadeSides = false)
            mb.addBox(cx - 1.92f, 0.72f, cz + 0.62f, 0.1f, 0.22f, 0.34f, 0xFFEF4444.toInt(), shadeSides = false)
        }
        // Bright flowers around the fountain base
        for (k in 0 until 8) {
            val a = k * (2f * PI.toFloat() / 8f)
            addFlowerPatch(mb, cos(a) * 3.8f, sin(a) * 3.8f, if (k % 2 == 0) 0xFFFF4D6D.toInt() else 0xFFFACC15.toInt())
        }
    }

    // =========================================================================
    // 4. FOREST
    // =========================================================================
    private fun addForestDetails(mb: MeshBuilder) {
        // Winding turquoise forest brook curving across south-east
        listOf(
            Triple(-16f, 0.03f, 2f), Triple(-12f, 0.03f, 3.5f), Triple(-8f, 0.03f, 5.2f),
            Triple(-4f, 0.03f, 12.5f), Triple(1f, 0.03f, 13.5f), Triple(6f, 0.03f, 14.5f),
            Triple(11f, 0.03f, 16f), Triple(16f, 0.03f, 17.2f)
        ).forEach { (sx, sy, sz) ->
            mb.addDisc(sx, sy, sz, 2.35f, 0xFF0EA5E9.toInt(), 10)
            mb.addDisc(sx + 0.4f, sy + 0.01f, sz - 0.3f, 1.45f, 0xFF7DD3FC.toInt(), 8)
        }
        // Small wooden plank bridge across the brook at (0f, 13.2f)
        for (i in -3..3) {
            mb.addBox(i * 0.62f, 0.14f, 13.2f, 0.50f, 0.10f, 3.8f, if (i % 2 == 0) 0xFF92400E.toInt() else 0xFFB45309.toInt())
        }
        mb.addBox(0f, 0.58f, 11.4f, 4.4f, 0.10f, 0.12f, 0xFF78350F.toInt())
        mb.addBox(0f, 0.58f, 15.0f, 4.4f, 0.10f, 0.12f, 0xFF78350F.toInt())
        // Campfire stone ring & sitting logs
        for (k in 0 until 10) {
            val a = k * (2f * PI.toFloat() / 10f)
            mb.addSphere(cos(a) * 1.45f, 0.16f, sin(a) * 1.45f, 0.24f, 0xFF94A3B8.toInt(), 4, 5)
        }
        mb.addCylinder(-3.2f, 0f, -1.6f, 0.28f, 0.42f, 0xFF78350F.toInt(), 7)
        mb.addCylinder(3.1f, 0f, -1.4f, 0.28f, 0.42f, 0xFF78350F.toInt(), 7)
        mb.addCylinder(2.5f, 0f, 2.8f, 0.28f, 0.42f, 0xFF78350F.toInt(), 7)
        // Abandoned cabin chimney, glowing window & porch lantern
        mb.addBox(18.5f, 5.1f, -13.5f, 1.1f, 1.8f, 1.1f, 0xFF64748B.toInt())
        mb.addBox(13.5f, 2.1f, -6.92f, 1.2f, 1.1f, 0.12f, 0xFFFEF08A.toInt(), shadeSides = false)
        mb.addCylinder(10.6f, 0f, -6.4f, 0.12f, 2.8f, 0xFF5C3A21.toInt(), 6)
        mb.addSphere(10.6f, 2.9f, -6.4f, 0.24f, 0xFFFFEA00.toInt(), 4, 6)
        // Wooden trail signpost near clearing entrance
        mb.addCylinder(-2.6f, 0f, 6.2f, 0.12f, 2.2f, 0xFF6B4226.toInt(), 6)
        mb.addBox(-2.0f, 1.85f, 6.2f, 1.45f, 0.34f, 0.12f, 0xFFD97706.toInt())
        mb.addBox(-3.15f, 1.42f, 6.2f, 1.35f, 0.34f, 0.12f, 0xFFB45309.toInt())
        // Giant storybook red mushrooms & wildflower clusters
        listOf(
            Triple(-14f, -13f, 1.25f), Triple(-11f, -11f, 0.85f), Triple(13f, -1f, 1.15f),
            Triple(-17f, 14f, 1.3f), Triple(17f, 12f, 1.0f), Triple(3f, -15f, 1.1f)
        ).forEach { (mx, mz, sc) -> addMushroom(mb, mx, mz, sc, 0xFFEF4444.toInt()) }
        listOf(
            -4f to -4f to 0xFFFACC15.toInt(), 5f to 2f to 0xFFF472B6.toInt(),
            -8f to 13f to 0xFFC084FC.toInt(), 10f to 11f to 0xFFFACC15.toInt(),
            -12f to -4f to 0xFFFFFFFF.toInt(), 14f to -2f to 0xFFF472B6.toInt()
        ).forEach { (pos, col) -> addFlowerPatch(mb, pos.first, pos.second, col) }
    }

    // =========================================================================
    // 5. FACTORY
    // =========================================================================
    private fun addFactoryDetails(mb: MeshBuilder) {
        // Overhead steel ceiling trusses spanning the warehouse
        listOf(-12f, 0f, 12f).forEach { tz ->
            mb.addBox(0f, 5.55f, tz, 47f, 0.42f, 0.48f, 0xFF334155.toInt())
            for (x in -18..18 step 6) {
                mb.addBox(x.toFloat(), 5.9f, tz, 0.35f, 0.55f, 0.42f, 0xFFF59E0B.toInt())
            }
        }
        // Overhead industrial pipelines running east-west with flanged collars
        mb.addBox(0f, 4.4f, -19.2f, 45f, 0.36f, 0.36f, 0xFF0EA5E9.toInt())
        mb.addBox(0f, 3.85f, -19.2f, 45f, 0.30f, 0.30f, 0xFFF97316.toInt())
        mb.addBox(0f, 4.4f, 19.2f, 45f, 0.36f, 0.36f, 0xFFEF4444.toInt())
        for (px in -16..16 step 8) {
            mb.addBox(px.toFloat(), 4.4f, -19.2f, 0.22f, 0.58f, 0.58f, 0xFF1E293B.toInt())
            mb.addBox(px.toFloat(), 4.4f, 19.2f, 0.22f, 0.58f, 0.58f, 0xFF1E293B.toInt())
        }
        // Silo flashing amber warning beacons & connecting bridge pipes
        listOf(-18f to -13f, -18f to -7f, 18f to 13f, 18f to 7f).forEach { (sx, sz) ->
            mb.addSphere(sx, 7.0f, sz, 0.32f, 0xFFFFEA00.toInt(), 4, 6)
        }
        mb.addBox(-18f, 4.8f, -10f, 0.45f, 0.45f, 5.2f, 0xFF94A3B8.toInt())
        mb.addBox(18f, 4.8f, 10f, 0.45f, 0.45f, 5.2f, 0xFF94A3B8.toInt())
        // Glowing control room monitor bank above console (18, -16)
        mb.addBox(18f, 2.35f, -19.0f, 5.2f, 1.85f, 0.2f, 0xFF0F172A.toInt())
        listOf(16.3f to 0xFF00E5FF.toInt(), 18.0f to 0xFF22C55E.toInt(), 19.7f to 0xFFFACC15.toInt()).forEach { (mx, mc) ->
            mb.addBox(mx, 2.45f, -18.88f, 1.35f, 1.15f, 0.08f, mc, shadeSides = false)
        }
        // Conveyor side guide rails & warning lights at belt ends
        listOf(-5.5f, 5.5f).forEach { cz ->
            mb.addBox(0f, 1.05f, cz - 1.12f, 22.1f, 0.14f, 0.12f, 0xFFFACC15.toInt())
            mb.addBox(0f, 1.05f, cz + 1.12f, 22.1f, 0.14f, 0.12f, 0xFFFACC15.toInt())
            mb.addSphere(-11.1f, 1.3f, cz, 0.25f, 0xFFEF4444.toInt(), 4, 5)
            mb.addSphere(11.1f, 1.3f, cz, 0.25f, 0xFF22C55E.toInt(), 4, 5)
        }
        // Glowing hanging industrial overhead lamps
        listOf(-12f to -1f, 0f to -1f, 12f to -1f).forEach { (lx, lz) ->
            mb.addCylinder(lx, 5.2f, lz, 0.08f, 0.6f, 0xFF475569.toInt(), 6)
            mb.addCone(lx, 4.7f, lz, 0.65f, 0.45f, 0xFF1E293B.toInt(), 8)
            mb.addSphere(lx, 4.68f, lz, 0.24f, 0xFFFEF08A.toInt(), 4, 6)
        }
    }

    // =========================================================================
    // 6. MALL
    // =========================================================================
    private fun addMallDetails(mb: MeshBuilder) {
        // Grand skylight glass ribs overhead
        listOf(-14f, -7f, 0f, 7f, 14f).forEach { sx ->
            mb.addBox(sx, 6.2f, 0f, 0.36f, 0.42f, 42f, 0xFF9333EA.toInt())
        }
        mb.addBox(0f, 6.38f, 0f, 28.5f, 0.08f, 42f, 0xFFE0F2FE.toInt(), shadeSides = false)
        // Storefront neon marquee signs on all 6 boutiques
        val storeSigns = listOf(
            Triple(-19f, -6f, 0xFF00E5FF.toInt()), Triple(-19f, 5f, 0xFFFF4D6D.toInt()), Triple(-19f, 15f, 0xFF4ADE80.toInt()),
            Triple(19f, -6f, 0xFFFACC15.toInt()), Triple(19f, 5f, 0xFFD946EF.toInt()), Triple(19f, 15f, 0xFFFB923C.toInt())
        )
        for ((sx, sz, col) in storeSigns) {
            val faceX = if (sx < 0) sx + 3.65f else sx - 3.65f
            mb.addBox(faceX, 4.18f, sz, 0.24f, 0.68f, 4.8f, col, shadeSides = false)
            mb.addBox(faceX, 3.7f, sz, 0.30f, 0.14f, 5.2f, 0xFFFFFFFF.toInt())
        }
        // Colorful cafe umbrellas over food court tables
        val umbCols = listOf(0xFFFF4D6D.toInt(), 0xFF38BDF8.toInt(), 0xFFFACC15.toInt(), 0xFF22C55E.toInt(), 0xFFA855F7.toInt())
        listOf(-7f to 10f, 0f to 12f, 7f to 10f, -7f to 16f, 7f to 16f).forEachIndexed { idx, (tx, tz) ->
            mb.addCylinder(tx, 0.9f, tz, 0.07f, 1.85f, 0xFF64748B.toInt(), 6)
            mb.addCone(tx, 2.55f, tz, 1.55f, 0.58f, umbCols[idx], 8)
        }
        // Atrium floor directional tile rings
        mb.addRing(0f, 0.05f, 0f, 5.1f, 5.5f, 0xFFD946EF.toInt(), 24)
        mb.addRing(0f, 0.05f, 0f, 7.2f, 7.45f, 0xFF00E5FF.toInt(), 24)
        // Mezzanine balustrade posts
        for (mx in -22..22 step 4) {
            mb.addCylinder(mx.toFloat(), 3.2f, -13.1f, 0.08f, 0.68f, 0xFF9333EA.toInt(), 6)
        }
        // Suspended promotional banners above the central atrium
        addBanner(mb, -8f, 5.85f, 2f, 2.2f, 2.4f, alongX = true, color = 0xFFFF4D6D.toInt(), trim = 0xFFFACC15.toInt())
        addBanner(mb, 8f, 5.85f, 2f, 2.2f, 2.4f, alongX = true, color = 0xFF00B4D8.toInt(), trim = 0xFFFFFFFF.toInt())
        addBanner(mb, 0f, 5.95f, -7.5f, 3.0f, 1.9f, alongX = true, color = 0xFFA855F7.toInt(), trim = 0xFFFACC15.toInt())
    }

    // =========================================================================
    // 7. CASTLE
    // =========================================================================
    private fun addCastleDetails(mb: MeshBuilder) {
        // Stained-glass royal windows along outer fortress walls & throne hall
        val stained = listOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFFFACC15.toInt(), 0xFF22C55E.toInt())
        listOf(-20f, -10f, 0f, 10f, 20f).forEachIndexed { idx, wx ->
            addWindowZ(mb, wx, 4.3f, -25.1f, 1.8f, 2.2f, stained[idx % stained.size], 0xFFF59E0B.toInt())
        }
        listOf(-12f, 0f, 12f).forEachIndexed { idx, wz ->
            addWindowX(mb, -29.1f, 3.8f, wz, 1.8f, 2.0f, stained[(idx + 1) % stained.size], 0xFF94A3B8.toInt())
            addWindowX(mb, 29.1f, 3.8f, wz, 1.8f, 2.0f, stained[(idx + 2) % stained.size], 0xFF94A3B8.toInt())
        }
        // Royal crimson banners hanging between throne hall pillars & courtyard walls
        listOf(-6.5f to -1f, 6.5f to -1f, 0f to -20.4f).forEach { (bx, bz) ->
            addBanner(mb, bx, 4.9f, bz, 1.5f, 2.6f, alongX = true, color = 0xFFB91C1C.toInt(), trim = 0xFFFACC15.toInt())
        }
        addBanner(mb, -10.15f, 4.6f, -9f, 1.6f, 2.5f, alongX = false, color = 0xFF1E3A8A.toInt(), trim = 0xFFFACC15.toInt())
        addBanner(mb, 10.15f, 4.6f, -9f, 1.6f, 2.5f, alongX = false, color = 0xFF1E3A8A.toInt(), trim = 0xFFFACC15.toInt())
        // Pennant flags waving atop all 4 corner watch towers
        listOf(-27f to -23f, 27f to -23f, -27f to 23f, 27f to 23f).forEach { (tx, tz) ->
            mb.addCylinder(tx, 13.4f, tz, 0.08f, 2.6f, 0xFFFACC15.toInt(), 6)
            mb.addBox(tx + 0.9f, 15.2f, tz, 1.8f, 0.85f, 0.09f, 0xFFEF4444.toInt(), shadeSides = false)
            mb.addBox(tx + 0.7f, 15.2f, tz + 0.05f, 0.55f, 0.42f, 0.04f, 0xFFFACC15.toInt(), shadeSides = false)
        }
        // Stone merlons on East & West outer walls
        for (z in -20..20 step 5) {
            mb.addBox(-29.55f, 6.6f, z.toFloat(), 1.1f, 1.2f, 2.2f, 0xFF94A3B8.toInt())
            mb.addBox(29.55f, 6.6f, z.toFloat(), 1.1f, 1.2f, 2.2f, 0xFF94A3B8.toInt())
        }
        // Iron portcullis gate arch framed on South wall
        mb.addBox(0f, 3.0f, 25.05f, 6.8f, 4.8f, 0.25f, 0xFF1E293B.toInt())
        for (gx in -3..3) {
            mb.addBox(gx * 0.9f, 2.8f, 24.92f, 0.16f, 4.4f, 0.16f, 0xFF64748B.toInt())
        }
        mb.addBox(0f, 5.45f, 24.9f, 7.6f, 0.65f, 0.5f, 0xFF475569.toInt())
        // Royal golden chandelier above the throne
        mb.addCylinder(0f, 5.2f, -13.5f, 0.07f, 1.6f, 0xFFFACC15.toInt(), 6)
        mb.addRing(0f, 5.15f, -13.5f, 1.65f, 1.95f, 0xFFF59E0B.toInt(), 16)
        for (k in 0 until 8) {
            val a = k * (2f * PI.toFloat() / 8f)
            mb.addSphere(cos(a) * 1.8f, 5.4f, -13.5f + sin(a) * 1.8f, 0.16f, 0xFFFFEA00.toInt(), 3, 5)
        }
        // Wall shields on East armory divider
        listOf(18f, 22f, 26f).forEach { sx ->
            mb.addBox(sx, 2.9f, -2.15f, 0.95f, 1.25f, 0.12f, 0xFF475569.toInt())
            mb.addBox(sx, 2.9f, -2.07f, 0.45f, 0.75f, 0.06f, 0xFFFACC15.toInt(), shadeSides = false)
        }
        // Climbing emerald ivy patches & garden flowers
        listOf(-29.0f to -16f, -29.0f to 6f, 29.0f to 10f, 20f to 25.0f).forEach { (ix, iz) ->
            mb.addSphere(ix, 2.8f, iz, 0.9f, 0xFF15803D.toInt(), 4, 6)
            mb.addSphere(ix, 4.1f, iz + 0.5f, 0.7f, 0xFF22C55E.toInt(), 4, 6)
        }
        listOf(12f to 16f, 15f to 10f, 21f to 14f, 18f to 19f).forEachIndexed { idx, (fx, fz) ->
            addFlowerPatch(mb, fx, fz, if (idx % 2 == 0) 0xFFEF4444.toInt() else 0xFFFACC15.toInt())
        }
    }

    // =========================================================================
    // 8. MUSEUM
    // =========================================================================
    private fun addMuseumDetails(mb: MeshBuilder) {
        // Grand teal & gold overhead skylight ribs over the atrium
        listOf(-8f, 0f, 8f).forEach { rx ->
            mb.addBox(rx, 6.45f, 0f, 0.38f, 0.35f, 44f, 0xFF0F766E.toInt())
        }
        mb.addRing(0f, 6.4f, 0f, 5.8f, 6.3f, 0xFFFACC15.toInt(), 20)
        // Egypt Wing: golden frieze bands & small obelisks flanking the pyramid
        mb.addBox(-27.0f, 4.5f, -12f, 0.2f, 0.55f, 14f, 0xFFF59E0B.toInt(), shadeSides = false)
        mb.addBox(-17f, 4.5f, -23.0f, 12f, 0.55f, 0.2f, 0xFFF59E0B.toInt(), shadeSides = false)
        mb.addRing(-19f, 0.08f, -12f, 4.0f, 4.4f, 0xFF0284C7.toInt(), 16)
        // Space Wing: suspended ringed Saturn & glowing cosmic stars overhead!
        mb.addSphere(18f, 5.1f, -9f, 0.85f, 0xFFF59E0B.toInt(), 6, 8)
        mb.addRing(18f, 5.1f, -9f, 1.15f, 1.65f, 0xFF38BDF8.toInt(), 16)
        mb.addRing(19f, 0.07f, -12f, 2.2f, 2.6f, 0xFF00E5FF.toInt(), 18)
        listOf(
            Triple(12f, 5.5f, -15f), Triple(24f, 5.8f, -13f), Triple(15f, 5.2f, -6f),
            Triple(22f, 5.4f, -4f), Triple(19f, 6.1f, -17f)
        ).forEach { (sx, sy, sz) ->
            mb.addSphere(sx, sy, sz, 0.24f, 0xFFFFFFFF.toInt(), 3, 5)
        }
        // Subtle glowing cyan grid stripes on Space Wing floor
        for (gx in 10..24 step 4) {
            mb.addBox(gx.toFloat(), 0.06f, -12f, 0.08f, 0.02f, 15.5f, 0xFF0EA5E9.toInt(), shadeSides = false)
        }
        // Modern Art Wing: framed vibrant gallery canvases on East & South walls
        val artColors = listOf(0xFFFF4D6D.toInt(), 0xFF38BDF8.toInt(), 0xFFFACC15.toInt(), 0xFFA855F7.toInt())
        listOf(6f, 12f, 18f).forEachIndexed { idx, az ->
            mb.addBox(27.05f, 3.0f, az, 0.14f, 2.4f, 3.2f, 0xFF0F172A.toInt())
            mb.addBox(26.95f, 3.0f, az, 0.08f, 1.95f, 2.75f, artColors[idx % artColors.size], shadeSides = false)
            mb.addBox(26.90f, 3.2f, az + 0.4f, 0.05f, 0.8f, 0.8f, 0xFFFFFFFF.toInt(), shadeSides = false)
        }
        mb.addBox(16f, 3.0f, 23.05f, 4.2f, 2.3f, 0.14f, 0xFF0F172A.toInt())
        mb.addBox(16f, 3.0f, 22.95f, 3.6f, 1.85f, 0.08f, 0xFF14B8A6.toInt(), shadeSides = false)
        // Gem Vault overhead laser security beams (visual accent, high above heads)
        listOf(10f, 14f, 18f).forEach { lz ->
            mb.addBox(-19f, 4.2f, lz, 14f, 0.06f, 0.06f, 0xFFFF4D6D.toInt(), shadeSides = false)
        }
        // Mezzanine brass balustrade posts & wing plaque trim
        for (mx in -18..18 step 4) {
            mb.addCylinder(mx.toFloat(), 3.2f, -17.6f, 0.08f, 0.68f, 0xFFF59E0B.toInt(), 6)
        }
        // Atrium emerald perimeter inlay ring
        mb.addRing(0f, 0.05f, 0f, 6.1f, 6.45f, 0xFF0F766E.toInt(), 24)
    }
}
