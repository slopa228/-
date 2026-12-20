package com.example.engine3d

import com.example.model.MapId

object ExtraMapsBuilder {
    private fun MeshBuilder.addWall(
        colliders: MutableList<ColliderBox>,
        x0: Float, z0: Float, x1: Float, z1: Float, height: Float, color: Int, trimColor: Int? = null
    ) {
        val minX = minOf(x0, x1); val maxX = maxOf(x0, x1)
        val minZ = minOf(z0, z1); val maxZ = maxOf(z0, z1)
        addBoxMinMax(minX, 0f, minZ, maxX, height, maxZ, color)
        if (trimColor != null) {
            addBoxMinMax(minX - 0.04f, 0f, minZ - 0.04f, maxX + 0.04f, 0.35f, maxZ + 0.04f, trimColor)
            addBoxMinMax(minX - 0.04f, height - 0.25f, minZ - 0.04f, maxX + 0.04f, height + 0.05f, maxZ + 0.04f, trimColor)
        }
        colliders += ColliderBox(minX, 0f, minZ, maxX, height, maxZ)
    }

    private fun MeshBuilder.addSolidBox(
        colliders: MutableList<ColliderBox>,
        cx: Float, baseY: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: Int
    ) {
        addBox(cx, baseY + sy * 0.5f, cz, sx, sy, sz, color)
        colliders += ColliderBox(cx - sx * 0.5f, baseY, cz - sz * 0.5f, cx + sx * 0.5f, baseY + sy, cz + sz * 0.5f)
    }

    private fun MeshBuilder.addPerimeter(
        colliders: MutableList<ColliderBox>,
        hw: Float, hd: Float, height: Float, wallColor: Int, trimColor: Int
    ) {
        val t = 0.9f
        addWall(colliders, -hw, -hd, hw, -hd + t, height, wallColor, trimColor)
        addWall(colliders, -hw, hd - t, hw, hd, height, wallColor, trimColor)
        addWall(colliders, -hw, -hd, -hw + t, hd, height, wallColor, trimColor)
        addWall(colliders, hw - t, -hd, hw, hd, height, wallColor, trimColor)
    }

    private fun MeshBuilder.addSpotMarker(x: Float, y: Float, z: Float, color: Int = 0xFF00E5FF.toInt()) {
        addDisc(x, y + 0.04f, z, 0.72f, color, 12)
    }

    // =========================================================================
    // 7. 🏰 СРЕДНЕВЕКОВЫЙ ЗАМОК (30x26 полуширина -> очень большая карта!)
    // =========================================================================
    fun buildCastle(): WorldMap {
        val hw = 30f; val hd = 26f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val ramps = mutableListOf<RampSurface>()
        val spots = mutableListOf<HidingSpot>()

        // Cobblestone courtyard floor + emerald garden strip
        mb.addCheckerFloor(hw, hd, 0f, 4.5f, 0xFF9C9588.toInt(), 0xFF878074.toInt())
        // Royal red carpet running into the Throne Hall (-Z)
        mb.addBox(0f, 0.04f, -12f, 5.2f, 0.05f, 18f, 0xFFB91C1C.toInt())
        mb.addBox(0f, 0.05f, -12f, 3.8f, 0.05f, 17f, 0xFFDC2626.toInt())
        // Garden patch in lower-right courtyard
        mb.addBox(16f, 0.03f, 14f, 14f, 0.04f, 12f, 0xFF22C55E.toInt())

        // Outer fortress walls with battlements
        mb.addPerimeter(cols, hw, hd, 6.0f, 0xFF64748B.toInt(), 0xFF475569.toInt())
        // Battlement merlons along north & south walls
        for (x in -26..26 step 5) {
            mb.addBox(x.toFloat(), 6.6f, -hd + 0.45f, 2.2f, 1.2f, 1.1f, 0xFF94A3B8.toInt())
            mb.addBox(x.toFloat(), 6.6f, hd - 0.45f, 2.2f, 1.2f, 1.1f, 0xFF94A3B8.toInt())
        }

        // Four Corner Watch Towers
        listOf(-27f to -23f, 27f to -23f, -27f to 23f, 27f to 23f).forEach { (tx, tz) ->
            mb.addCylinder(tx, 0f, tz, 3.4f, 9.5f, 0xFF475569.toInt(), 10)
            mb.addCone(tx, 9.5f, tz, 4.1f, 4.2f, 0xFF1E3A8A.toInt(), 10)
            cols += ColliderBox(tx - 3.3f, 0f, tz - 3.3f, tx + 3.3f, 9.5f, tz + 3.3f)
        }

        // Courtyard Fountain Centerpiece
        mb.addCylinder(0f, 0f, 8f, 3.2f, 0.85f, 0xFFCBD5E1.toInt(), 14)
        mb.addCylinder(0f, 0.8f, 8f, 2.6f, 0.16f, 0xFF38BDF8.toInt(), 14)
        mb.addCylinder(0f, 0.85f, 8f, 0.6f, 2.4f, 0xFF94A3B8.toInt(), 10)
        mb.addSphere(0f, 3.3f, 8f, 0.72f, 0xFF7DD3FC.toInt(), 5, 8)
        cols += ColliderBox(-3.2f, 0f, 4.8f, 3.2f, 1.2f, 11.2f)

        // Elevated Battlements Walkway on North side (+Y = 3.2f) with ramp access
        mb.addBoxMinMax(-22f, 2.9f, -25.1f, 22f, 3.2f, -20.5f, 0xFF78716C.toInt())
        cols += ColliderBox(-22f, 2.9f, -25.1f, 22f, 3.2f, -20.5f)
        mb.addRampZ(-16.5f, -13.0f, -11.5f, -20.5f, 0f, 3.2f, 0xFF92400E.toInt())
        ramps += RampSurface(-16.5f, -13.0f, -11.5f, -20.5f, 0f, 3.2f)
        mb.addRampZ(13.0f, 16.5f, -11.5f, -20.5f, 0f, 3.2f, 0xFF92400E.toInt())
        ramps += RampSurface(13.0f, 16.5f, -11.5f, -20.5f, 0f, 3.2f)

        // Throne Room partition walls with secret passage gap behind the throne!
        mb.addWall(cols, -11f, -18f, -10.2f, -1f, 5.2f, 0xFF78716C.toInt(), 0xFFF59E0B.toInt())
        mb.addWall(cols, 10.2f, -18f, 11f, -1f, 5.2f, 0xFF78716C.toInt(), 0xFFF59E0B.toInt())
        mb.addWall(cols, -11f, -1.6f, -3.5f, -0.8f, 5.2f, 0xFF78716C.toInt(), 0xFFF59E0B.toInt())
        mb.addWall(cols, 3.5f, -1.6f, 11f, -0.8f, 5.2f, 0xFF78716C.toInt(), 0xFFF59E0B.toInt())

        // Golden Throne (with a secret corridor hiding spot right behind it!)
        mb.addSolidBox(cols, 0f, 0f, -15.5f, 3.4f, 0.7f, 2.4f, 0xFF78350F.toInt())
        mb.addSolidBox(cols, 0f, 0.7f, -16.1f, 2.2f, 2.5f, 0.9f, 0xFFF59E0B.toInt())
        mb.addBox(-1.2f, 1.4f, -15.3f, 0.4f, 1.0f, 1.3f, 0xFFD97706.toInt())
        mb.addBox(1.2f, 1.4f, -15.3f, 0.4f, 1.0f, 1.3f, 0xFFD97706.toInt())
        mb.addSpotMarker(0f, 0f, -18.2f, 0xFFFACC15.toInt())
        spots += HidingSpot(spots.size, 0f, 0f, -18.2f, "Тайник за троном")

        // Stone Pillars along Throne Hall
        listOf(-6.5f to -5f, 6.5f to -5f, -6.5f to -11f, 6.5f to -11f).forEach { (px, pz) ->
            mb.addCylinder(px, 0f, pz, 0.8f, 5.2f, 0xFF94A3B8.toInt(), 8)
            cols += ColliderBox(px - 0.8f, 0f, pz - 0.8f, px + 0.8f, 5.2f, pz + 0.8f)
            spots += HidingSpot(spots.size, px, 0f, pz, "Колонна")
        }

        // West Wing: Royal Library (tall bookshelves creating maze lanes!)
        mb.addWall(cols, -29.1f, 2f, -16f, 2.8f, 4.6f, 0xFF57534E.toInt(), 0xFFB45309.toInt())
        val shelves = listOf(
            Triple(-24f, -6f, 0xFF7C2D12.toInt()),
            Triple(-24f, -11f, 0xFF9A3412.toInt()),
            Triple(-20f, -2f, 0xFF78350F.toInt()),
            Triple(-24f, 10f, 0xFF92400E.toInt()),
            Triple(-19f, 14f, 0xFF7C2D12.toInt()),
            Triple(-24f, 18f, 0xFF451A03.toInt())
        )
        for ((sx, sz, col) in shelves) {
            mb.addSolidBox(cols, sx, 0f, sz, 4.4f, 3.0f, 1.3f, col)
            // Colorful book spines stripe
            mb.addBox(sx, 2.0f, sz + 0.68f, 3.8f, 0.35f, 0.08f, 0xFF38BDF8.toInt())
            mb.addBox(sx, 1.2f, sz + 0.68f, 3.8f, 0.35f, 0.08f, 0xFFFACC15.toInt())
            spots += HidingSpot(spots.size, sx, 0f, sz, "Стеллаж")
        }

        // East Wing: Armory, Barracks & Dungeon Alcoves
        mb.addWall(cols, 16f, -3f, 29.1f, -2.2f, 4.6f, 0xFF57534E.toInt(), 0xFF334155.toInt())
        // Dungeon bars alcove on far east
        listOf(20f to -14f, 24f to -10f, 20f to -6f).forEach { (cx, cz) ->
            mb.addSolidBox(cols, cx, 0f, cz, 2.0f, 2.0f, 2.0f, 0xFF475569.toInt())
            spots += HidingSpot(spots.size, cx, 0f, cz, "Оружейная")
        }
        // Knight armor pedestals / hiding chests
        listOf(18f to 4f, 24f to 4f, -12f to 16f, -12f to 10f, 8f to 20f, -6f to 21f).forEachIndexed { idx, (hx, hz) ->
            val c = if (idx % 2 == 0) 0xFFB45309.toInt() else 0xFF64748B.toInt()
            mb.addSolidBox(cols, hx, 0f, hz, 2.1f, 1.6f, 1.5f, c)
            spots += HidingSpot(spots.size, hx, 0f, hz, if (idx % 2 == 0) "Сундук" else "Бочки")
        }
        // Garden hedges for hiding
        listOf(13f to 12f, 19f to 12f, 16f to 17f, 22f to 16f).forEach { (bx, bz) ->
            mb.addSolidBox(cols, bx, 0f, bz, 2.6f, 1.8f, 1.4f, 0xFF15803D.toInt())
            spots += HidingSpot(spots.size, bx, 0f, bz, "Живая изгородь")
        }
        // Upper battlements hiding crates
        listOf(-8f to -23f, 8f to -23f, 0f to -23f).forEach { (ux, uz) ->
            mb.addSolidBox(cols, ux, 3.2f, uz, 2.0f, 1.7f, 2.0f, 0xFFD97706.toInt())
            mb.addSpotMarker(ux, 3.2f, uz + 1.15f, 0xFFFACC15.toInt())
            spots += HidingSpot(spots.size, ux, 3.2f, uz, "Башня")
        }
        // Extra guard booth & royal tapestry alcove
        mb.addSolidBox(cols, -18f, 0f, 21f, 2.2f, 2.5f, 1.8f, 0xFF334155.toInt())
        mb.addSpotMarker(-18f, 0f, 22.1f, 0xFF38BDF8.toInt())
        spots += HidingSpot(spots.size, -18f, 0f, 21f, "Будка стражи")
        mb.addSolidBox(cols, 24f, 0f, -19f, 2.4f, 2.3f, 1.9f, 0xFF1E293B.toInt())
        mb.addSpotMarker(24f, 0f, -17.9f, 0xFFFF4D6D.toInt())
        spots += HidingSpot(spots.size, 24f, 0f, -19f, "Темница")

        // Warm castle torches
        listOf(-4f to -1f, 4f to -1f, -11f to 8f, 11f to 8f).forEach { (lx, lz) ->
            mb.addCylinder(lx, 0f, lz, 0.16f, 2.6f, 0xFF1E293B.toInt(), 6)
            mb.addCone(lx, 2.6f, lz, 0.34f, 0.72f, 0xFFFF6B00.toInt(), 7)
            mb.addCone(lx, 2.65f, lz, 0.2f, 0.48f, 0xFFFFEA00.toInt(), 6)
        }

        val hiderSpawns = listOf(
            SpawnPoint(0f, 0f, -18.5f), SpawnPoint(-23f, 0f, -16f), SpawnPoint(23f, 0f, -16f),
            SpawnPoint(-22f, 0f, 16f), SpawnPoint(18f, 0f, 19f), SpawnPoint(-9f, 3.2f, -22.5f),
            SpawnPoint(9f, 3.2f, -22.5f), SpawnPoint(22f, 0f, 8f), SpawnPoint(-16f, 0f, 8f),
            SpawnPoint(0f, 0f, 21f), SpawnPoint(16f, 0f, -8f)
        )
        MapDetailsBuilder.addDetails(MapId.CASTLE, mb)
        return WorldMap(
            mapId = MapId.CASTLE,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = ramps, hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 14f, 180f),
            menuTargetX = 0f, menuTargetY = 2.6f, menuTargetZ = -4f, menuOrbitRadius = 26f
        )
    }

    // =========================================================================
    // 8. 🏛️ МУЗЕЙ ТАЙН (28x24 полуширина -> 4 тематических крыла + мезонин)
    // =========================================================================
    fun buildMuseum(): WorldMap {
        val hw = 28f; val hd = 24f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val ramps = mutableListOf<RampSurface>()
        val spots = mutableListOf<HidingSpot>()

        // Glossy museum marble floor
        mb.addCheckerFloor(hw, hd, 0f, 4f, 0xFFF1F5F9.toInt(), 0xFFE2E8F0.toInt())
        // Egypt Wing sandy floor (-X, -Z)
        mb.addBox(-16f, 0.03f, -12f, 18f, 0.04f, 16f, 0xFFFDE68A.toInt())
        // Space Wing deep cosmic floor (+X, -Z)
        mb.addBox(16f, 0.03f, -12f, 18f, 0.04f, 16f, 0xFF0F172A.toInt())
        // Modern Art carpet (+X, +Z)
        mb.addBox(16f, 0.03f, 12f, 18f, 0.04f, 16f, 0xFFFCE7F3.toInt())
        // Grand Atrium Emerald Circle
        mb.addDisc(0f, 0.04f, 0f, 6.2f, 0xFF99F6E4.toInt(), 22)

        mb.addPerimeter(cols, hw, hd, 5.8f, 0xFFF8FAFC.toInt(), 0xFF0F766E.toInt())

        // Central Atrium Sculpture (golden dinosaur fossil / abstract globe!)
        mb.addCylinder(0f, 0f, 0f, 2.2f, 1.0f, 0xFF0F766E.toInt(), 12)
        mb.addSphere(0f, 2.8f, 0f, 1.45f, 0xFFFACC15.toInt(), 7, 10)
        mb.addRing(0f, 2.8f, 0f, 1.8f, 2.2f, 0xFF2DD4BF.toInt(), 16)
        cols += ColliderBox(-2.2f, 0f, -2.2f, 2.2f, 1.8f, 2.2f)

        // Elevated Observation Mezzanine across back (-Z) with dual ramps
        mb.addBoxMinMax(-20f, 2.9f, -23.1f, 20f, 3.2f, -17.5f, 0xFFCCFBF1.toInt())
        cols += ColliderBox(-20f, 2.9f, -23.1f, 20f, 3.2f, -17.5f)
        mb.addBox(0f, 3.85f, -17.6f, 28f, 0.16f, 0.16f, 0xFF14B8A6.toInt())
        mb.addRampZ(-13.5f, -10.5f, -9.5f, -17.5f, 0f, 3.2f, 0xFF0D9488.toInt())
        ramps += RampSurface(-13.5f, -10.5f, -9.5f, -17.5f, 0f, 3.2f)
        mb.addRampZ(10.5f, 13.5f, -9.5f, -17.5f, 0f, 3.2f, 0xFF0D9488.toInt())
        ramps += RampSurface(10.5f, 13.5f, -9.5f, -17.5f, 0f, 3.2f)

        // Wing dividing walls with wide arches
        mb.addWall(cols, -9f, -15f, -8.3f, -4f, 4.8f, 0xFFF5F5F4.toInt(), 0xFFD97706.toInt())
        mb.addWall(cols, 8.3f, -15f, 9f, -4f, 4.8f, 0xFF1E293B.toInt(), 0xFF38BDF8.toInt())
        mb.addWall(cols, -9f, 5f, -8.3f, 19f, 4.8f, 0xFFE2E8F0.toInt(), 0xFF0F766E.toInt())
        mb.addWall(cols, 8.3f, 5f, 9f, 19f, 4.8f, 0xFFFCE7F3.toInt(), 0xFFEC4899.toInt())

        // Egypt Wing (-X, -Z): mini pyramid & golden sarcophagi
        mb.addCone(-19f, 0f, -12f, 3.6f, 4.6f, 0xFFF59E0B.toInt(), 4)
        cols += ColliderBox(-22.2f, 0f, -15.2f, -15.8f, 4.6f, -8.8f)
        listOf(-23f to -6f, -14f to -6f, -24f to -16f).forEach { (sx, sz) ->
            mb.addSolidBox(cols, sx, 0f, sz, 1.8f, 2.4f, 1.8f, 0xFFD97706.toInt())
            mb.addBox(sx, 2.5f, sz, 1.4f, 0.35f, 1.4f, 0xFF0284C7.toInt())
            spots += HidingSpot(spots.size, sx, 0f, sz, "Саркофаг")
        }

        // Space Wing (+X, -Z): planets & rocket exhibit
        mb.addCylinder(19f, 0f, -12f, 1.4f, 4.8f, 0xFFF8FAFC.toInt(), 10)
        mb.addCone(19f, 4.8f, -12f, 1.55f, 2.2f, 0xFFEF4444.toInt(), 10)
        cols += ColliderBox(17.5f, 0f, -13.5f, 20.5f, 5.2f, -10.5f)
        spots += HidingSpot(spots.size, 19f, 0f, -12f, "Ракета")
        listOf(14f to -6f to 0xFF38BDF8.toInt(), 23f to -6f to 0xFFA855F7.toInt(), 23f to -16f to 0xFF34D399.toInt()).forEach { (pos, col) ->
            val (px, pz) = pos
            mb.addCylinder(px, 0f, pz, 0.9f, 1.0f, 0xFF334155.toInt(), 10)
            mb.addSphere(px, 2.2f, pz, 1.15f, col, 6, 8)
            cols += ColliderBox(px - 1.0f, 0f, pz - 1.0f, px + 1.0f, 2.2f, pz + 1.0f)
            spots += HidingSpot(spots.size, px, 0f, pz, "Планета")
        }

        // Gem Vault & Secret Corridor (-X, +Z)
        mb.addWall(cols, -23f, 12f, -14f, 12.6f, 4.4f, 0xFF475569.toInt(), 0xFF00E5FF.toInt())
        listOf(-18f to 16f, -24f to 19f, -13f to 18f, -22f to 8f).forEachIndexed { idx, (vx, vz) ->
            val c = if (idx == 0) 0xFF00E5FF.toInt() else 0xFF64748B.toInt()
            mb.addSolidBox(cols, vx, 0f, vz, 2.0f, 2.0f, 2.0f, c)
            spots += HidingSpot(spots.size, vx, 0f, vz, if (idx == 0) "Витрина с алмазом" else "Тайный зал")
        }

        // Modern Art Wing (+X, +Z): vivid giant blocks & frames
        val artBlocks = listOf(
            Triple(16f, 10f, 0xFFFF4D6D.toInt()),
            Triple(22f, 10f, 0xFF38BDF8.toInt()),
            Triple(16f, 17f, 0xFFFACC15.toInt()),
            Triple(23f, 17f, 0xFFA855F7.toInt()),
            Triple(0f, 15f, 0xFF14B8A6.toInt())
        )
        for ((ax, az, col) in artBlocks) {
            mb.addSolidBox(cols, ax, 0f, az, 2.4f, 2.2f, 2.4f, col)
            spots += HidingSpot(spots.size, ax, 0f, az, "Инсталляция")
        }

        // Mezzanine hiding display cases
        listOf(-15f to -20.5f, 0f to -21f, 15f to -20.5f).forEach { (mx, mz) ->
            mb.addSolidBox(cols, mx, 3.2f, mz, 2.2f, 2.0f, 2.0f, 0xFF0F766E.toInt())
            spots += HidingSpot(spots.size, mx, 3.2f, mz, "Балкон")
        }

        // Soft velvet benches in atrium
        listOf(-5f to 8f, 5f to 8f).forEach { (bx, bz) ->
            mb.addSolidBox(cols, bx, 0f, bz, 3.2f, 0.8f, 1.1f, 0xFFBE185D.toInt())
            mb.addSpotMarker(bx, 0f, bz + 0.8f, 0xFFF472B6.toInt())
            spots += HidingSpot(spots.size, bx, 0f, bz, "Скамья")
        }
        // Extra museum hiding exhibits: medieval armor stand, ancient urns, observatory telescope
        mb.addSolidBox(cols, -5f, 0f, -11f, 1.9f, 2.5f, 1.6f, 0xFF94A3B8.toInt())
        mb.addSpotMarker(-5f, 0f, -10.0f, 0xFF00E5FF.toInt())
        spots += HidingSpot(spots.size, -5f, 0f, -11f, "Доспехи рыцаря")
        mb.addSolidBox(cols, 5f, 0f, -11f, 1.9f, 2.1f, 1.7f, 0xFFB45309.toInt())
        mb.addSpotMarker(5f, 0f, -10.0f, 0xFFFACC15.toInt())
        spots += HidingSpot(spots.size, 5f, 0f, -11f, "Древняя амфора")
        mb.addSolidBox(cols, 23f, 0f, 1f, 2.2f, 2.6f, 2.0f, 0xFF1E3A8A.toInt())
        mb.addSpotMarker(23f, 0f, 2.2f, 0xFF38BDF8.toInt())
        spots += HidingSpot(spots.size, 23f, 0f, 1f, "Телескоп")

        val hiderSpawns = listOf(
            SpawnPoint(-22f, 0f, -18f), SpawnPoint(22f, 0f, -18f), SpawnPoint(-20f, 0f, 18f),
            SpawnPoint(20f, 0f, 18f), SpawnPoint(0f, 3.2f, -19.5f), SpawnPoint(-11f, 3.2f, -20.5f),
            SpawnPoint(11f, 3.2f, -20.5f), SpawnPoint(-14f, 0f, 3f), SpawnPoint(14f, 0f, 3f),
            SpawnPoint(0f, 0f, 19f), SpawnPoint(-24f, 0f, 0f)
        )
        MapDetailsBuilder.addDetails(MapId.MUSEUM, mb)
        return WorldMap(
            mapId = MapId.MUSEUM,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = ramps, hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 7f, 180f),
            menuTargetX = 0f, menuTargetY = 2.4f, menuTargetZ = -2f, menuOrbitRadius = 24f
        )
    }
}
