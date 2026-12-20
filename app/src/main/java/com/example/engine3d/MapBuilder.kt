package com.example.engine3d

import com.example.model.MapId

object MapBuilder {
    fun build(mapId: MapId): WorldMap = when (mapId) {
        MapId.SCHOOL -> buildSchool()
        MapId.HOUSE -> buildHouse()
        MapId.CITY -> buildCity()
        MapId.FOREST -> buildForest()
        MapId.FACTORY -> buildFactory()
        MapId.MALL -> buildMall()
        MapId.CASTLE -> ExtraMapsBuilder.buildCastle()
        MapId.MUSEUM -> ExtraMapsBuilder.buildMuseum()
    }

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
        val t = 0.8f
        addWall(colliders, -hw, -hd, hw, -hd + t, height, wallColor, trimColor)
        addWall(colliders, -hw, hd - t, hw, hd, height, wallColor, trimColor)
        addWall(colliders, -hw, -hd, -hw + t, hd, height, wallColor, trimColor)
        addWall(colliders, hw - t, -hd, hw, hd, height, wallColor, trimColor)
    }

    private fun MeshBuilder.addLocker(
        colliders: MutableList<ColliderBox>,
        spots: MutableList<HidingSpot>,
        x: Float, z: Float, color: Int, rotZ: Boolean = false
    ) {
        val sx = if (rotZ) 0.9f else 1.3f
        val sz = if (rotZ) 1.3f else 0.9f
        addSolidBox(colliders, x, 0f, z, sx, 2.7f, sz, color)
        // Locker door vents
        addBox(x, 2.15f, z + (if (rotZ) 0f else sz * 0.52f), if (rotZ) sx * 1.04f else 0.7f, 0.12f, if (rotZ) 0.7f else 0.08f, 0xFF1E293B.toInt())
        addBox(x, 1.95f, z + (if (rotZ) 0f else sz * 0.52f), if (rotZ) sx * 1.04f else 0.7f, 0.12f, if (rotZ) 0.7f else 0.08f, 0xFF1E293B.toInt())
        addDisc(x, 0.04f, z + (if (rotZ) 0f else sz * 0.95f), 0.75f, 0xFF00E5FF.toInt(), 12)
        spots += HidingSpot(spots.size, x, 0f, z, "Шкафчик")
    }

    private fun MeshBuilder.addCoverSpot(
        colliders: MutableList<ColliderBox>,
        spots: MutableList<HidingSpot>,
        x: Float, baseY: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        color: Int, label: String, markerColor: Int = 0xFF00E5FF.toInt(),
        withRoofTrim: Boolean = false
    ) {
        addSolidBox(colliders, x, baseY, z, sx, sy, sz, color)
        if (withRoofTrim) {
            addBox(x, baseY + sy + 0.08f, z, sx + 0.2f, 0.14f, sz + 0.2f, 0xFF1E293B.toInt())
        }
        addDisc(x, baseY + 0.03f, z + sz * 0.55f, 0.62f, markerColor, 10)
        spots += HidingSpot(spots.size, x, baseY, z, label)
    }

    private fun MeshBuilder.addDesk(colliders: MutableList<ColliderBox>, x: Float, z: Float, topColor: Int = 0xFFD99B66.toInt()) {
        addSolidBox(colliders, x, 0.85f, z, 1.8f, 0.14f, 1.0f, topColor)
        addBox(x - 0.75f, 0.42f, z - 0.35f, 0.12f, 0.85f, 0.12f, 0xFF475569.toInt())
        addBox(x + 0.75f, 0.42f, z - 0.35f, 0.12f, 0.85f, 0.12f, 0xFF475569.toInt())
        addBox(x - 0.75f, 0.42f, z + 0.35f, 0.12f, 0.85f, 0.12f, 0xFF475569.toInt())
        addBox(x + 0.75f, 0.42f, z + 0.35f, 0.12f, 0.85f, 0.12f, 0xFF475569.toInt())
        // Chair behind desk
        addBox(x, 0.48f, z + 0.95f, 0.75f, 0.1f, 0.7f, 0xFF38BDF8.toInt())
        addBox(x, 0.88f, z + 1.25f, 0.75f, 0.75f, 0.1f, 0xFF0284C7.toInt())
    }

    // =========================================================================
    // 1. 🏫 ШКОЛА
    // =========================================================================
    private fun buildSchool(): WorldMap {
        val hw = 24f; val hd = 20f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val spots = mutableListOf<HidingSpot>()

        mb.addCheckerFloor(hw, hd, 0f, 4f, 0xFFF3EFE6.toInt(), 0xFFE2DACB.toInt())
        // Gym parquet zone on right (+X)
        mb.addCheckerFloor(9.5f, 16f, 0.02f, 3.2f, 0xFFE6B373.toInt(), 0xFFD99E59.toInt())
        // Perimeter
        mb.addPerimeter(cols, hw, hd, 4.4f, 0xFFE0F2FE.toInt(), 0xFF0284C7.toInt())

        // Corridor dividing walls with wide doors
        mb.addWall(cols, -23.2f, -4f, -10f, -3.4f, 4.0f, 0xFFBAE6FD.toInt(), 0xFF0369A1.toInt())
        mb.addWall(cols, -6f, -4f, 6f, -3.4f, 4.0f, 0xFFBAE6FD.toInt(), 0xFF0369A1.toInt())
        mb.addWall(cols, -23.2f, 3.4f, -12f, 4f, 4.0f, 0xFFBAE6FD.toInt(), 0xFF0369A1.toInt())
        mb.addWall(cols, -8f, 3.4f, 6f, 4f, 4.0f, 0xFFBAE6FD.toInt(), 0xFF0369A1.toInt())
        // Gym partition wall
        mb.addWall(cols, 6f, -19.2f, 6.6f, -3.5f, 4.2f, 0xFFFDE68A.toInt(), 0xFFD97706.toInt())
        mb.addWall(cols, 6f, 3.5f, 6.6f, 19.2f, 4.2f, 0xFFFDE68A.toInt(), 0xFFD97706.toInt())
        // Secret teacher lounge wall in far-left corner
        mb.addWall(cols, -14f, -19.2f, -13.4f, -10.5f, 4.0f, 0xFFE0F2FE.toInt(), 0xFF0284C7.toInt())

        // Classroom 1 (top-left) desks & green chalkboard
        mb.addBox(-4f, 2.2f, -18.9f, 7.5f, 2.1f, 0.2f, 0xFF14532D.toInt())
        mb.addBox(-4f, 2.2f, -18.98f, 7.9f, 2.4f, 0.14f, 0xFFB45309.toInt())
        listOf(-7f to -14f, -2f to -14f, 3f to -14f, -7f to -9.5f, -2f to -9.5f, 3f to -9.5f).forEach { (dx, dz) ->
            mb.addDesk(cols, dx, dz)
        }
        // Classroom 2 (bottom-left) desks & chalkboard
        mb.addBox(-4f, 2.2f, 18.9f, 7.5f, 2.1f, 0.2f, 0xFF14532D.toInt())
        listOf(-18f to 10f, -12f to 10f, -6f to 10f, 0f to 10f, -18f to 15f, -12f to 15f).forEach { (dx, dz) ->
            mb.addDesk(cols, dx, dz, 0xFFFDE047.toInt())
        }

        // Colorful Lockers along central corridor
        val lockerColors = listOf(0xFF38BDF8.toInt(), 0xFF0EA5E9.toInt(), 0xFFF43F5E.toInt(), 0xFF22C55E.toInt())
        for (i in 0 until 6) {
            mb.addLocker(cols, spots, -20f + i * 2.2f, -2.5f, lockerColors[i % lockerColors.size])
        }
        for (i in 0 until 4) {
            mb.addLocker(cols, spots, -18f + i * 3.0f, 2.5f, lockerColors[(i + 1) % lockerColors.size])
        }
        // Secret Teacher Lounge hiding cabinet
        mb.addLocker(cols, spots, -20.5f, -17f, 0xFFA855F7.toInt())
        mb.addDesk(cols, -18f, -12f, 0xFFC084FC.toInt())

        // Gym hoops, center circle, bleachers & vaulting box
        mb.addRing(15.5f, 0.05f, 0f, 2.8f, 3.2f, 0xFFFF4D6D.toInt(), 22)
        mb.addCylinder(22f, 0f, 0f, 0.25f, 4.2f, 0xFF475569.toInt(), 8)
        mb.addBox(21.3f, 3.8f, 0f, 0.16f, 1.5f, 2.4f, 0xFFFFFFFF.toInt())
        mb.addRing(20.6f, 3.2f, 0f, 0.4f, 0.55f, 0xFFFF6B35.toInt(), 12)
        // Bleachers (stepped)
        mb.addSolidBox(cols, 15f, 0f, -17.5f, 12f, 0.7f, 2.8f, 0xFFFB923C.toInt())
        mb.addSolidBox(cols, 15f, 0.7f, -18.2f, 12f, 0.7f, 1.5f, 0xFFF97316.toInt())
        mb.addSolidBox(cols, 15f, 0f, 17.5f, 12f, 0.7f, 2.8f, 0xFFFB923C.toInt())
        // Gym equipment hiding box
        mb.addSolidBox(cols, 12f, 0f, 9f, 2.2f, 1.4f, 1.6f, 0xFFEF4444.toInt())
        spots += HidingSpot(spots.size, 12f, 0f, 9f, "Мат")
        mb.addSolidBox(cols, 18f, 0f, -10f, 2.0f, 1.5f, 2.0f, 0xFF3B82F6.toInt())
        spots += HidingSpot(spots.size, 18f, 0f, -10f, "Ящик с мячами")
        // Extra trophy cabinet & gym corner alcove
        mb.addCoverSpot(cols, spots, 2f, 0f, -17.5f, 2.2f, 2.6f, 1.3f, 0xFFF59E0B.toInt(), "Витрина кубков", 0xFFFACC15.toInt(), true)
        mb.addCoverSpot(cols, spots, 20.5f, 0f, 15.5f, 2.0f, 1.8f, 1.6f, 0xFFA855F7.toInt(), "Под трибуной", 0xFFC084FC.toInt())
        // More secret school hiding spots: library bookcase, stage curtain, boiler cabinet
        mb.addCoverSpot(cols, spots, -21f, 0f, 15.5f, 2.4f, 2.8f, 1.4f, 0xFF92400E.toInt(), "Книжный шкаф", 0xFF38BDF8.toInt(), true)
        mb.addCoverSpot(cols, spots, 10f, 0f, -17.5f, 2.2f, 2.4f, 1.4f, 0xFFB91C1C.toInt(), "За кулисами", 0xFFFF4D6D.toInt(), true)
        mb.addCoverSpot(cols, spots, -2f, 0f, 17.5f, 2.2f, 1.9f, 1.5f, 0xFF475569.toInt(), "Стол учителя", 0xFF22C55E.toInt())
        // Potted plants
        listOf(-22f to 0f, 5f to 0f, 21f to -14f, 21f to 14f).forEach { (px, pz) ->
            mb.addCylinder(px, 0f, pz, 0.55f, 0.7f, 0xFFB45309.toInt(), 8)
            mb.addSphere(px, 1.25f, pz, 0.8f, 0xFF22C55E.toInt(), 5, 7)
        }

        val hiderSpawns = listOf(
            SpawnPoint(-18f, 0f, -14f), SpawnPoint(-2f, 0f, -12f), SpawnPoint(16f, 0f, 12f),
            SpawnPoint(18f, 0f, -12f), SpawnPoint(-16f, 0f, 12f), SpawnPoint(-4f, 0f, 13f),
            SpawnPoint(10f, 0f, 0f), SpawnPoint(-15f, 0f, 0f), SpawnPoint(2f, 0f, 14f),
            SpawnPoint(20f, 0f, 6f), SpawnPoint(-20f, 0f, 16f)
        )
        MapDetailsBuilder.addDetails(MapId.SCHOOL, mb)
        return WorldMap(
            mapId = MapId.SCHOOL,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = emptyList(), hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(-2f, 0f, 0f, 90f),
            menuTargetX = 0f, menuTargetY = 1.6f, menuTargetZ = 0f, menuOrbitRadius = 18f
        )
    }

    // =========================================================================
    // 2. 🏠 БОЛЬШОЙ ДОМ
    // =========================================================================
    private fun buildHouse(): WorldMap {
        val hw = 22f; val hd = 19f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val ramps = mutableListOf<RampSurface>()
        val spots = mutableListOf<HidingSpot>()

        mb.addCheckerFloor(hw, hd, 0f, 3.6f, 0xFFEED3B1.toInt(), 0xFFDAB68C.toInt())
        // Kitchen tile corner (-X, -Z)
        mb.addCheckerFloor(8f, 8f, 0.02f, 2f, 0xFFF8FAFC.toInt(), 0xFF94A3B8.toInt())
        // Living room rug
        mb.addBox(8f, 0.03f, 8f, 9f, 0.05f, 6.5f, 0xFFFF4D6D.toInt())
        mb.addBox(8f, 0.04f, 8f, 7.6f, 0.05f, 5.2f, 0xFFFF8FA3.toInt())
        // Attic elevated mezzanine (+Y = 3.2f)
        mb.addBoxMinMax(-21f, 2.9f, -18f, -6f, 3.2f, -10f, 0xFF92400E.toInt())
        cols += ColliderBox(-21f, 2.9f, -18f, -6f, 3.2f, -10f)
        // Ramp stairs up to attic
        mb.addRampZ(-9.5f, -6.2f, -1.5f, -10f, 0f, 3.2f, 0xFFB45309.toInt())
        ramps += RampSurface(-9.5f, -6.2f, -1.5f, -10f, 0f, 3.2f)

        // Outer walls
        mb.addPerimeter(cols, hw, hd, 5.2f, 0xFFFFEDD5.toInt(), 0xFF9A3412.toInt())
        // Room dividers
        mb.addWall(cols, 0f, -18.2f, 0.6f, -6f, 4.6f, 0xFFFED7AA.toInt(), 0xFFC2410C.toInt())
        mb.addWall(cols, 0f, 2f, 0.6f, 18.2f, 4.6f, 0xFFFED7AA.toInt(), 0xFFC2410C.toInt())
        mb.addWall(cols, -21.2f, 1f, -10.5f, 1.6f, 4.4f, 0xFFCBD5E1.toInt(), 0xFF475569.toInt()) // basement wall

        // Kitchen island & fridge
        mb.addSolidBox(cols, -15f, 0f, -14f, 4.2f, 1.15f, 1.8f, 0xFFFFFFFF.toInt())
        mb.addBox(-15f, 1.2f, -14f, 4.4f, 0.14f, 2.0f, 0xFF38BDF8.toInt())
        mb.addSolidBox(cols, -19.5f, 0f, -6f, 1.8f, 3.1f, 1.8f, 0xFFE2E8F0.toInt())
        spots += HidingSpot(spots.size, -19.5f, 0f, -6f, "Кладовка")

        // Living room sofa, coffee table & TV
        mb.addSolidBox(cols, 10f, 0f, 6f, 5.2f, 1.0f, 1.8f, 0xFF3B82F6.toInt())
        mb.addSolidBox(cols, 10f, 1.0f, 5.3f, 5.2f, 0.9f, 0.5f, 0xFF2563EB.toInt())
        mb.addSolidBox(cols, 10f, 0f, 9.5f, 2.6f, 0.65f, 1.4f, 0xFFB45309.toInt())
        mb.addSolidBox(cols, 10f, 0f, 14f, 4.0f, 0.9f, 1.0f, 0xFF475569.toInt())
        mb.addBox(10f, 1.9f, 14f, 3.4f, 1.8f, 0.18f, 0xFF0F172A.toInt())
        spots += HidingSpot(spots.size, 14.5f, 0f, 6f, "За диваном")

        // Bedroom (top-right) bed & wardrobe
        mb.addSolidBox(cols, 14f, 0f, -12f, 3.2f, 0.9f, 4.2f, 0xFFFF6B35.toInt())
        mb.addBox(14f, 1.05f, -13.6f, 2.8f, 0.35f, 0.9f, 0xFFFFFFFF.toInt())
        mb.addSolidBox(cols, 19.5f, 0f, -14f, 1.8f, 3.2f, 3.0f, 0xFF7C2D12.toInt())
        spots += HidingSpot(spots.size, 19.5f, 0f, -14f, "Шкаф")
        mb.addSolidBox(cols, 5f, 0f, -15f, 1.8f, 3.0f, 2.2f, 0xFF9A3412.toInt())
        spots += HidingSpot(spots.size, 5f, 0f, -15f, "Тайник")

        // Basement corner (bottom-left) shelves & furnace
        mb.addSolidBox(cols, -18f, 0f, 12f, 2.2f, 2.6f, 2.2f, 0xFF64748B.toInt())
        spots += HidingSpot(spots.size, -18f, 0f, 12f, "Подвал")
        mb.addSolidBox(cols, -12f, 0f, 14f, 3.6f, 2.4f, 1.2f, 0xFF78350F.toInt())
        spots += HidingSpot(spots.size, -12f, 0f, 14f, "Стеллаж")
        mb.addSolidBox(cols, -6f, 0f, 10f, 2.0f, 1.6f, 2.0f, 0xFF92400E.toInt())
        spots += HidingSpot(spots.size, -6f, 0f, 10f, "Сундук")

        // Attic boxes
        mb.addCoverSpot(cols, spots, -17f, 3.2f, -15f, 1.8f, 1.6f, 1.8f, 0xFFD97706.toInt(), "Чердак", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, -12f, 3.2f, -16f, 2.0f, 1.5f, 1.8f, 0xFFEA580C.toInt(), "Коробки чердака", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, -8f, 3.2f, -14.5f, 1.6f, 1.7f, 1.6f, 0xFFB45309.toInt(), "Чемодан", 0xFF38BDF8.toInt())
        // Dining table
        mb.addCoverSpot(cols, spots, 14f, 0f, -3f, 3.2f, 1.0f, 2.0f, 0xFFD97706.toInt(), "Под столом")
        // More rich house spots: fireplace, laundry, bathroom, under stairs, bookshelf, porch bush, fridge, hall bench, attic dormer
        mb.addCoverSpot(cols, spots, 18.8f, 0f, 10f, 1.8f, 2.8f, 2.2f, 0xFF78716C.toInt(), "Камин", 0xFFFF6B35.toInt(), true)
        mb.addCoverSpot(cols, spots, -19f, 0f, 4.5f, 1.9f, 1.9f, 1.9f, 0xFFE2E8F0.toInt(), "Стиральная машина", 0xFF38BDF8.toInt())
        mb.addCoverSpot(cols, spots, -19.5f, 0f, -14f, 1.9f, 3.0f, 1.9f, 0xFFCBD5E1.toInt(), "За холодильником", 0xFF00E5FF.toInt(), true)
        mb.addCoverSpot(cols, spots, -7f, 0f, -15f, 2.2f, 2.4f, 1.5f, 0xFF0EA5E9.toInt(), "Буфет", 0xFF38BDF8.toInt(), true)
        mb.addCoverSpot(cols, spots, 4.5f, 0f, 16f, 2.4f, 2.6f, 1.5f, 0xFF7C2D12.toInt(), "Книжный шкаф", 0xFFFACC15.toInt(), true)
        mb.addCoverSpot(cols, spots, 18.5f, 0f, 16f, 2.2f, 1.6f, 2.0f, 0xFF22C55E.toInt(), "Фикус", 0xFF4ADE80.toInt())
        mb.addCoverSpot(cols, spots, -3.5f, 0f, 16f, 2.2f, 1.8f, 1.5f, 0xFF475569.toInt(), "Котельная", 0xFF94A3B8.toInt(), true)
        mb.addCoverSpot(cols, spots, 19.2f, 0f, -5.5f, 1.8f, 1.3f, 2.2f, 0xFFFFFFFF.toInt(), "Ванна", 0xFF38BDF8.toInt())
        mb.addCoverSpot(cols, spots, -14f, 0f, 7f, 2.0f, 1.5f, 1.5f, 0xFF9A3412.toInt(), "Бочка в подвале", 0xFFF59E0B.toInt())
        mb.addCoverSpot(cols, spots, 5.5f, 0f, -7.5f, 1.8f, 1.4f, 1.4f, 0xFFB45309.toInt(), "Кресло", 0xFFFACC15.toInt())

        val hiderSpawns = listOf(
            SpawnPoint(16f, 0f, -11f), SpawnPoint(-16f, 0f, 15f), SpawnPoint(-14f, 3.2f, -13f),
            SpawnPoint(16f, 0f, 10f), SpawnPoint(-13f, 0f, -11f), SpawnPoint(6f, 0f, -9f),
            SpawnPoint(-5f, 0f, 14f), SpawnPoint(18f, 0f, 14f), SpawnPoint(5f, 0f, 12f),
            SpawnPoint(-17f, 0f, -4f), SpawnPoint(12f, 0f, 2f)
        )
        MapDetailsBuilder.addDetails(MapId.HOUSE, mb)
        return WorldMap(
            mapId = MapId.HOUSE,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = ramps, hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, -2f, 180f),
            menuTargetX = 0f, menuTargetY = 2.0f, menuTargetZ = 0f, menuOrbitRadius = 19f
        )
    }

    // =========================================================================
    // 3. 🏙️ ГОРОД
    // =========================================================================
    private fun buildCity(): WorldMap {
        val hw = 25f; val hd = 23f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val spots = mutableListOf<HidingSpot>()

        // Asphalt street base
        mb.addCheckerFloor(hw, hd, 0f, 5f, 0xFF334155.toInt(), 0xFF3E4C63.toInt())
        // Sidewalk plaza center
        mb.addBox(0f, 0.06f, 0f, 14f, 0.12f, 14f, 0xFFCBD5E1.toInt())
        // Crosswalk stripes
        for (i in -2..2) {
            mb.addBox(i * 1.4f, 0.02f, 10.5f, 0.75f, 0.03f, 3.2f, 0xFFF8FAFC.toInt())
            mb.addBox(i * 1.4f, 0.02f, -10.5f, 0.75f, 0.03f, 3.2f, 0xFFF8FAFC.toInt())
        }
        mb.addPerimeter(cols, hw, hd, 3.5f, 0xFF475569.toInt(), 0xFF94A3B8.toInt())

        // Central fountain
        mb.addCylinder(0f, 0.1f, 0f, 2.8f, 0.8f, 0xFFE2E8F0.toInt(), 14)
        mb.addCylinder(0f, 0.85f, 0f, 2.3f, 0.18f, 0xFF38BDF8.toInt(), 14)
        mb.addCylinder(0f, 0.8f, 0f, 0.55f, 2.0f, 0xFFCBD5E1.toInt(), 10)
        mb.addSphere(0f, 2.95f, 0f, 0.65f, 0xFF7DD3FC.toInt(), 5, 8)
        cols += ColliderBox(-2.8f, 0f, -2.8f, 2.8f, 1.1f, 2.8f)

        // Colorful shops / buildings creating alleys
        val buildings = listOf(
            listOf(-17f, -15f, 9f, 9f, 7.5f, 0xFFEF4444.toInt(), 0xFFFCA5A5.toInt()),
            listOf(17f, -15f, 9f, 9f, 8.5f, 0xFF3B82F6.toInt(), 0xFF93C5FD.toInt()),
            listOf(-17f, 15f, 9f, 9f, 6.8f, 0xFFF59E0B.toInt(), 0xFFFDE68A.toInt()),
            listOf(17f, 15f, 9f, 9f, 7.8f, 0xFF10B981.toInt(), 0xFF6EE7B7.toInt()),
            listOf(-18f, 0f, 6.5f, 7f, 5.5f, 0xFFA855F7.toInt(), 0xFFD8B4FE.toInt()),
            listOf(18f, 0f, 6.5f, 7f, 6.0f, 0xFFEC4899.toInt(), 0xFFF9A8D4.toInt())
        )
        for (b in buildings) {
            val bx = b[0] as Float; val bz = b[1] as Float
            val sx = b[2] as Float; val sz = b[3] as Float
            val h = b[4] as Float; val c = b[5] as Int; val trim = b[6] as Int
            mb.addSolidBox(cols, bx, 0f, bz, sx, h, sz, c)
            mb.addBox(bx, h + 0.25f, bz, sx + 0.5f, 0.5f, sz + 0.5f, trim)
            // Bright awning facing center
            val az = if (bz < 0) bz + sz * 0.5f + 0.9f else if (bz > 0) bz - sz * 0.5f - 0.9f else bz
            if (bz != 0f) {
                mb.addBox(bx, 2.7f, az, sx * 0.85f, 0.25f, 1.8f, 0xFFFFFFFF.toInt())
            }
            // Lit windows
            mb.addBox(bx - 1.8f, h * 0.65f, bz + (if (bz <= 0) sz * 0.51f else -sz * 0.51f), 1.6f, 1.5f, 0.14f, 0xFFFEF08A.toInt())
            mb.addBox(bx + 1.8f, h * 0.65f, bz + (if (bz <= 0) sz * 0.51f else -sz * 0.51f), 1.6f, 1.5f, 0.14f, 0xFFFEF08A.toInt())
        }

        // Cars, dumpsters, phone booths & alley crates (hiding spots!)
        val cars = listOf(-8f to -7f to 0xFFFF4D6D.toInt(), 8f to 7f to 0xFF00E5FF.toInt(), -9f to 7f to 0xFFFFC107.toInt(), 9f to -8f to 0xFF22C55E.toInt())
        for ((pos, col) in cars) {
            val (cx, cz) = pos
            mb.addSolidBox(cols, cx, 0.25f, cz, 3.8f, 1.0f, 2.0f, col)
            mb.addBox(cx, 1.55f, cz, 2.2f, 0.75f, 1.8f, 0xFFE0F2FE.toInt())
            mb.addCylinder(cx - 1.2f, 0f, cz - 1.0f, 0.42f, 0.35f, 0xFF111827.toInt(), 8)
            mb.addCylinder(cx + 1.2f, 0f, cz - 1.0f, 0.42f, 0.35f, 0xFF111827.toInt(), 8)
            spots += HidingSpot(spots.size, cx, 0f, cz, "Машина")
        }
        // Alley hiding dumpsters & phone booths
        listOf(-12f to -19f, 12f to -19f, -12f to 19f, 12f to 19f, -22f to 7f, 22f to -7f).forEachIndexed { idx, (hx, hz) ->
            val col = if (idx % 2 == 0) 0xFF047857.toInt() else 0xFFF43F5E.toInt()
            mb.addCoverSpot(cols, spots, hx, 0f, hz, 1.8f, 1.7f, 1.4f, col, if (idx % 2 == 0) "Контейнер" else "Будка", if (idx % 2 == 0) 0xFF34D399.toInt() else 0xFFFF4D6D.toInt(), true)
        }
        // More vivid city hiding spots: newsstand, food truck, subway kiosk, flower stall, alley crates
        mb.addCoverSpot(cols, spots, 0f, 0f, -19.5f, 3.2f, 2.5f, 1.8f, 0xFF3B82F6.toInt(), "Киоск прессы", 0xFF38BDF8.toInt(), true)
        mb.addCoverSpot(cols, spots, 0f, 0f, 19.5f, 4.0f, 2.6f, 2.0f, 0xFFF59E0B.toInt(), "Фудтрак", 0xFFFACC15.toInt(), true)
        mb.addCoverSpot(cols, spots, -22f, 0f, -7f, 2.0f, 2.4f, 1.8f, 0xFF0F172A.toInt(), "Вход в метро", 0xFF00E5FF.toInt(), true)
        mb.addCoverSpot(cols, spots, 22f, 0f, 7f, 2.0f, 2.2f, 1.8f, 0xFFEC4899.toInt(), "Цветочная лавка", 0xFFF472B6.toInt(), true)
        mb.addCoverSpot(cols, spots, -5f, 0f, 5f, 2.0f, 0.9f, 1.1f, 0xFF92400E.toInt(), "Скамейка парка", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, 5f, 0f, -5f, 2.0f, 0.9f, 1.1f, 0xFF92400E.toInt(), "Скамейка", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, -12.5f, 0f, -1f, 1.9f, 1.9f, 1.9f, 0xFFD97706.toInt(), "Паллеты", 0xFFFB923C.toInt())
        mb.addCoverSpot(cols, spots, 12.5f, 0f, 1f, 1.9f, 2.0f, 1.9f, 0xFF6366F1.toInt(), "Банкомат", 0xFF818CF8.toInt(), true)
        mb.addCoverSpot(cols, spots, -6f, 0f, -15f, 2.1f, 1.8f, 1.6f, 0xFF10B981.toInt(), "Куст у кафе", 0xFF34D399.toInt())
        // Street lamps
        listOf(-6f to -6f, 6f to -6f, -6f to 6f, 6f to 6f).forEach { (lx, lz) ->
            mb.addCylinder(lx, 0.1f, lz, 0.14f, 4.6f, 0xFF1E293B.toInt(), 6)
            mb.addSphere(lx, 4.85f, lz, 0.42f, 0xFFFEF08A.toInt(), 4, 6)
        }

        val hiderSpawns = listOf(
            SpawnPoint(-10f, 0f, -18f), SpawnPoint(10f, 0f, -18f), SpawnPoint(-10f, 0f, 18f),
            SpawnPoint(10f, 0f, 18f), SpawnPoint(-22f, 0f, -7f), SpawnPoint(22f, 0f, 7f),
            SpawnPoint(-12f, 0f, 0f), SpawnPoint(12f, 0f, 0f), SpawnPoint(0f, 0f, -18f),
            SpawnPoint(0f, 0f, 18f), SpawnPoint(-6f, 0f, -14f)
        )
        MapDetailsBuilder.addDetails(MapId.CITY, mb)
        return WorldMap(
            mapId = MapId.CITY,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = emptyList(), hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 6f, 0f),
            menuTargetX = 0f, menuTargetY = 2.0f, menuTargetZ = 0f, menuOrbitRadius = 21f
        )
    }

    // =========================================================================
    // 4. 🌲 ЛЕС
    // =========================================================================
    private fun buildForest(): WorldMap {
        val hw = 25f; val hd = 23f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val spots = mutableListOf<HidingSpot>()

        mb.addCheckerFloor(hw, hd, 0f, 4.5f, 0xFF34A853.toInt(), 0xFF2B8A44.toInt())
        // Winding dirt path clearing
        mb.addDisc(0f, 0.03f, 0f, 5.8f, 0xFFB08968.toInt(), 18)
        mb.addBox(0f, 0.02f, 10f, 3.6f, 0.04f, 12f, 0xFF9C6644.toInt())
        // Campfire logs & glowing flame
        mb.addBox(0f, 0.2f, 0f, 1.8f, 0.28f, 0.35f, 0xFF5C3A21.toInt())
        mb.addBox(0f, 0.2f, 0f, 0.35f, 0.28f, 1.8f, 0xFF5C3A21.toInt())
        mb.addCone(0f, 0.3f, 0f, 0.65f, 1.5f, 0xFFFF6B00.toInt(), 8)
        mb.addCone(0f, 0.3f, 0f, 0.4f, 1.0f, 0xFFFFEA00.toInt(), 7)
        cols += ColliderBox(-1.1f, 0f, -1.1f, 1.1f, 1.6f, 1.1f)

        // Rock ridge perimeter
        mb.addPerimeter(cols, hw, hd, 3.0f, 0xFF14532D.toInt(), 0xFF15803D.toInt())

        // Pine trees (layered cones) & oak trees (spheres)
        val trees = listOf(
            -18f to -16f, -12f to -17f, -4f to -18f, 6f to -17f, 14f to -16f, 20f to -12f,
            -20f to -6f, -14f to -8f, 16f to -5f, 21f to 4f, -19f to 6f, -13f to 9f,
            -18f to 16f, -7f to 17f, 7f to 18f, 15f to 16f, 21f to 14f, 9f to 9f, -7f to -10f
        )
        trees.forEachIndexed { idx, (tx, tz) ->
            mb.addCylinder(tx, 0f, tz, 0.48f, 2.8f, 0xFF6B4226.toInt(), 7)
            cols += ColliderBox(tx - 0.6f, 0f, tz - 0.6f, tx + 0.6f, 2.8f, tz + 0.6f)
            if (idx % 2 == 0) {
                mb.addCone(tx, 2.1f, tz, 2.6f, 3.2f, 0xFF15803D.toInt(), 8)
                mb.addCone(tx, 4.0f, tz, 2.0f, 2.8f, 0xFF16A34A.toInt(), 8)
                mb.addCone(tx, 5.6f, tz, 1.3f, 2.2f, 0xFF22C55E.toInt(), 7)
            } else {
                mb.addSphere(tx, 3.6f, tz, 2.1f, 0xFF22C55E.toInt(), 5, 7)
                mb.addSphere(tx + 0.8f, 4.3f, tz - 0.5f, 1.5f, 0xFF4ADE80.toInt(), 5, 6)
            }
        }

        // Colorful camping tents (hiding spots!)
        val tents = listOf(
            Triple(-7.5f, -3.5f, 0xFFFF6B35.toInt()),
            Triple(7.5f, -4.5f, 0xFF00B4D8.toInt()),
            Triple(-5.5f, 8.5f, 0xFFA855F7.toInt()),
            Triple(8.5f, 5.5f, 0xFFFACC15.toInt())
        )
        for ((tx, tz, col) in tents) {
            mb.addCone(tx, 0f, tz, 2.1f, 2.5f, col, 4)
            mb.addBox(tx, 0.6f, tz + 1.15f, 0.85f, 1.2f, 0.14f, 0xFF1E1B4B.toInt())
            cols += ColliderBox(tx - 1.3f, 0f, tz - 1.3f, tx + 1.3f, 2.0f, tz + 1.3f)
            spots += HidingSpot(spots.size, tx, 0f, tz, "Палатка")
        }

        // Abandoned Wooden Cabin in top-right quadrant
        mb.addWall(cols, 11f, -15f, 20f, -14.4f, 3.8f, 0xFF78350F.toInt(), 0xFF451A03.toInt())
        mb.addWall(cols, 19.4f, -15f, 20f, -7f, 3.8f, 0xFF78350F.toInt(), 0xFF451A03.toInt())
        mb.addWall(cols, 11f, -15f, 11.6f, -7f, 3.8f, 0xFF78350F.toInt(), 0xFF451A03.toInt())
        mb.addWall(cols, 11f, -7.6f, 14.5f, -7f, 3.8f, 0xFF78350F.toInt(), 0xFF451A03.toInt())
        mb.addWall(cols, 17f, -7.6f, 20f, -7f, 3.8f, 0xFF78350F.toInt(), 0xFF451A03.toInt())
        mb.addBox(15.5f, 4.1f, -11f, 10.2f, 0.6f, 9.2f, 0xFF451A03.toInt())
        spots += HidingSpot(spots.size, 17.5f, 0f, -12.5f, "Заброш. дом")

        // Dense hiding bushes & boulders
        listOf(-15f to 1f, 2f to -12f, 14f to 2f, -2f to 14f, 12f to 13f, -13f to 14f, 1f to -16f).forEachIndexed { idx, (bx, bz) ->
            if (idx % 2 == 0) {
                mb.addSphere(bx, 0.9f, bz, 1.4f, 0xFF15803D.toInt(), 5, 7)
                mb.addSphere(bx + 0.7f, 0.7f, bz + 0.5f, 1.0f, 0xFF22C55E.toInt(), 4, 6)
                spots += HidingSpot(spots.size, bx, 0f, bz, "Кусты")
            } else {
                mb.addSolidBox(cols, bx, 0f, bz, 2.2f, 1.7f, 2.0f, 0xFF94A3B8.toInt())
                spots += HidingSpot(spots.size, bx, 0f, bz, "Валун")
            }
        }
        // Extra woodland hiding spots: hollow logs, ranger box, dense ferns, shrine, woodpile
        mb.addCoverSpot(cols, spots, -16f, 0f, -11f, 2.8f, 1.5f, 1.4f, 0xFF5C3A21.toInt(), "Полое бревно", 0xFF4ADE80.toInt())
        mb.addCoverSpot(cols, spots, 4f, 0f, -10f, 2.0f, 1.8f, 1.8f, 0xFF166534.toInt(), "Папоротник", 0xFF22C55E.toInt())
        mb.addCoverSpot(cols, spots, -11f, 0f, 17f, 2.4f, 1.6f, 1.6f, 0xFF78350F.toInt(), "Поленница", 0xFFFB923C.toInt())
        mb.addCoverSpot(cols, spots, 18f, 0f, 10f, 2.2f, 2.6f, 2.0f, 0xFF64748B.toInt(), "Лесной тотем", 0xFF38BDF8.toInt(), true)
        mb.addCoverSpot(cols, spots, -20f, 0f, -1f, 2.2f, 2.2f, 2.2f, 0xFF78350F.toInt(), "Дупло", 0xFF4ADE80.toInt(), true)
        mb.addCoverSpot(cols, spots, 12f, 0f, -4f, 2.0f, 1.4f, 1.6f, 0xFFD97706.toInt(), "Ящик лесника", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, -1f, 0f, -19f, 2.4f, 1.8f, 1.8f, 0xFF475569.toInt(), "Скала", 0xFF94A3B8.toInt())
        mb.addCoverSpot(cols, spots, 17f, 0f, -17f, 2.2f, 1.9f, 1.8f, 0xFF14532D.toInt(), "Густая ель", 0xFF4ADE80.toInt())
        mb.addCoverSpot(cols, spots, -18f, 0f, 11f, 2.1f, 1.6f, 1.7f, 0xFF15803D.toInt(), "Мшистый пень", 0xFF22C55E.toInt())

        val hiderSpawns = listOf(
            SpawnPoint(16f, 0f, -11f), SpawnPoint(-16f, 0f, -12f), SpawnPoint(-14f, 0f, 12f),
            SpawnPoint(16f, 0f, 11f), SpawnPoint(0f, 0f, -14f), SpawnPoint(-10f, 0f, 2f),
            SpawnPoint(11f, 0f, 1f), SpawnPoint(-4f, 0f, 15f), SpawnPoint(6f, 0f, 14f),
            SpawnPoint(-20f, 0f, 10f), SpawnPoint(20f, 0f, -1f)
        )
        MapDetailsBuilder.addDetails(MapId.FOREST, mb)
        return WorldMap(
            mapId = MapId.FOREST,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = emptyList(), hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 4.5f, 0f),
            menuTargetX = 0f, menuTargetY = 1.6f, menuTargetZ = 0f, menuOrbitRadius = 19f,
            campfirePos = Triple(0f, 1.4f, 0f)
        )
    }

    // =========================================================================
    // 5. 🏭 ЗАБРОШЕННАЯ ФАБРИКА
    // =========================================================================
    private fun buildFactory(): WorldMap {
        val hw = 24f; val hd = 20f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val spots = mutableListOf<HidingSpot>()
        val conveyors = mutableListOf<MovingConveyor>()

        mb.addCheckerFloor(hw, hd, 0f, 4f, 0xFF3F4454.toInt(), 0xFF333846.toInt())
        // Hazard yellow stripes border
        mb.addBox(0f, 0.02f, -10f, 44f, 0.03f, 0.45f, 0xFFFACC15.toInt())
        mb.addBox(0f, 0.02f, 10f, 44f, 0.03f, 0.45f, 0xFFFACC15.toInt())
        mb.addPerimeter(cols, hw, hd, 5.2f, 0xFF4B5563.toInt(), 0xFFF59E0B.toInt())

        // Conveyor belts (animated in renderer!)
        mb.addSolidBox(cols, 0f, 0f, -5.5f, 22f, 0.9f, 2.2f, 0xFF1F2937.toInt())
        conveyors += MovingConveyor(0f, 0.93f, -5.5f, 2.0f, 21.5f, alongX = true, speed = 2.8f)
        mb.addSolidBox(cols, 0f, 0f, 5.5f, 22f, 0.9f, 2.2f, 0xFF1F2937.toInt())
        conveyors += MovingConveyor(0f, 0.93f, 5.5f, 2.0f, 21.5f, alongX = true, speed = -2.8f)

        // Industrial Silos
        listOf(-18f to -13f, -18f to -7f, 18f to 13f, 18f to 7f).forEach { (sx, sz) ->
            mb.addCylinder(sx, 0f, sz, 2.1f, 5.5f, 0xFF94A3B8.toInt(), 12)
            mb.addCone(sx, 5.5f, sz, 2.2f, 1.3f, 0xFFF43F5E.toInt(), 12)
            cols += ColliderBox(sx - 2.1f, 0f, sz - 2.1f, sx + 2.1f, 5.5f, sz + 2.1f)
        }

        // Control room + Secret vent room
        mb.addWall(cols, 10f, -19.2f, 10.6f, -11.5f, 4.2f, 0xFF64748B.toInt(), 0xFF38BDF8.toInt())
        mb.addWall(cols, 10f, -12f, 16.5f, -11.4f, 4.2f, 0xFF64748B.toInt(), 0xFF38BDF8.toInt())
        mb.addSolidBox(cols, 18f, 0f, -16f, 4.5f, 1.2f, 1.4f, 0xFF0EA5E9.toInt())
        spots += HidingSpot(spots.size, 18f, 0f, -16f, "Пульт")

        // Stacked wooden & metal shipping crates (many hiding spots!)
        val crates = listOf(
            Triple(-10f, -14f, 0xFFD97706.toInt()), Triple(-6f, -14f, 0xFFB45309.toInt()),
            Triple(2f, -14f, 0xFFD97706.toInt()), Triple(-12f, 14f, 0xFFEA580C.toInt()),
            Triple(-7f, 14f, 0xFFB45309.toInt()), Triple(3f, 14f, 0xFFD97706.toInt()),
            Triple(8f, 13f, 0xFFEF4444.toInt()), Triple(-17f, 12f, 0xFF0EA5E9.toInt()),
            Triple(-15f, 0f, 0xFFD97706.toInt()), Triple(15f, 0f, 0xFFEA580C.toInt())
        )
        for ((cx, cz, col) in crates) {
            mb.addSolidBox(cols, cx, 0f, cz, 2.3f, 2.2f, 2.3f, col)
            mb.addBox(cx, 2.8f, cz, 1.6f, 1.2f, 1.6f, 0xFF92400E.toInt())
            mb.addDisc(cx, 0.03f, cz + 1.3f, 0.6f, 0xFFF59E0B.toInt(), 10)
            spots += HidingSpot(spots.size, cx, 0f, cz, "Ящики")
        }
        // Extra industrial hiding spots: furnace, oil drums, generator, pipe cluster, locker, vat
        mb.addCoverSpot(cols, spots, -20f, 0f, -16f, 2.2f, 2.6f, 2.0f, 0xFF991B1B.toInt(), "Печь", 0xFFFF6B35.toInt(), true)
        mb.addCoverSpot(cols, spots, -3f, 0f, -16f, 2.2f, 2.0f, 1.8f, 0xFF0EA5E9.toInt(), "Бочки с маслом", 0xFF38BDF8.toInt())
        mb.addCoverSpot(cols, spots, 6f, 0f, -15.5f, 2.4f, 2.1f, 1.8f, 0xFF475569.toInt(), "Генератор", 0xFFFACC15.toInt(), true)
        mb.addCoverSpot(cols, spots, 20f, 0f, -1f, 2.0f, 2.5f, 1.8f, 0xFF334155.toInt(), "Щитовая", 0xFF00E5FF.toInt(), true)
        mb.addCoverSpot(cols, spots, -20f, 0f, 6f, 2.0f, 2.0f, 1.8f, 0xFFF97316.toInt(), "Паллета", 0xFFFB923C.toInt())
        mb.addCoverSpot(cols, spots, 14f, 0f, 15.5f, 2.1f, 2.2f, 1.9f, 0xFF15803D.toInt(), "Контейнер", 0xFF34D399.toInt(), true)
        mb.addCoverSpot(cols, spots, -2f, 0f, 16f, 2.3f, 1.9f, 1.8f, 0xFF64748B.toInt(), "Трубы", 0xFF94A3B8.toInt())
        mb.addCoverSpot(cols, spots, -19.5f, 0f, 17f, 2.0f, 2.4f, 1.7f, 0xFF0F766E.toInt(), "Шкаф рабочих", 0xFF2DD4BF.toInt(), true)
        mb.addCoverSpot(cols, spots, 6f, 0f, -1f, 2.0f, 1.8f, 1.7f, 0xFFD97706.toInt(), "Катушка кабеля", 0xFFFACC15.toInt())

        // Steel support pillars
        listOf(-8f to 0f, 0f to 0f, 8f to 0f).forEach { (px, pz) ->
            if (px != 0f) mb.addSolidBox(cols, px, 0f, pz, 1.1f, 5.2f, 1.1f, 0xFFF59E0B.toInt())
        }

        val hiderSpawns = listOf(
            SpawnPoint(-14f, 0f, -14f), SpawnPoint(16f, 0f, -14f), SpawnPoint(-14f, 0f, 16f),
            SpawnPoint(12f, 0f, 16f), SpawnPoint(0f, 0f, -15f), SpawnPoint(0f, 0f, 15f),
            SpawnPoint(-19f, 0f, 1f), SpawnPoint(19f, 0f, 1f), SpawnPoint(-4f, 0f, 10f),
            SpawnPoint(5f, 0f, -10f), SpawnPoint(14f, 0f, -6f)
        )
        MapDetailsBuilder.addDetails(MapId.FACTORY, mb)
        return WorldMap(
            mapId = MapId.FACTORY,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = emptyList(), hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 0f, 0f),
            menuTargetX = 0f, menuTargetY = 1.8f, menuTargetZ = 0f, menuOrbitRadius = 19f,
            conveyors = conveyors
        )
    }

    // =========================================================================
    // 6. 🏬 ТОРГОВЫЙ ЦЕНТР
    // =========================================================================
    private fun buildMall(): WorldMap {
        val hw = 25f; val hd = 22f
        val mb = MeshBuilder()
        val cols = mutableListOf<ColliderBox>()
        val ramps = mutableListOf<RampSurface>()
        val spots = mutableListOf<HidingSpot>()

        // Glossy light marble atrium
        mb.addCheckerFloor(hw, hd, 0f, 4f, 0xFFFDF4FF.toInt(), 0xFFEDE9FE.toInt())
        // Center atrium circle
        mb.addDisc(0f, 0.03f, 0f, 5.2f, 0xFFF5D0FE.toInt(), 20)
        mb.addPerimeter(cols, hw, hd, 5.6f, 0xFFF5F3FF.toInt(), 0xFFA855F7.toInt())

        // Second-floor mezzanine balcony at back (-Z)
        mb.addBoxMinMax(-24f, 2.9f, -21f, 24f, 3.2f, -13f, 0xFFE9D5FF.toInt())
        cols += ColliderBox(-24f, 2.9f, -21f, 24f, 3.2f, -13f)
        // Safety rail lip (visual)
        mb.addBox(0f, 3.8f, -13.1f, 32f, 0.16f, 0.18f, 0xFFD946EF.toInt())
        // Dual escalator ramps!
        mb.addRampZ(-13.5f, -10.5f, -4.5f, -13f, 0f, 3.2f, 0xFF00E5FF.toInt())
        ramps += RampSurface(-13.5f, -10.5f, -4.5f, -13f, 0f, 3.2f)
        mb.addRampZ(10.5f, 13.5f, -4.5f, -13f, 0f, 3.2f, 0xFFEC4899.toInt())
        ramps += RampSurface(10.5f, 13.5f, -4.5f, -13f, 0f, 3.2f)

        // Bright storefronts left & right
        val stores = listOf(
            Triple(-19f, -6f, 0xFF38BDF8.toInt()),
            Triple(-19f, 5f, 0xFFFF4D6D.toInt()),
            Triple(-19f, 15f, 0xFF22C55E.toInt()),
            Triple(19f, -6f, 0xFFFACC15.toInt()),
            Triple(19f, 5f, 0xFFA855F7.toInt()),
            Triple(19f, 15f, 0xFFF97316.toInt())
        )
        for ((sx, sz, col) in stores) {
            mb.addSolidBox(cols, sx, 0f, sz, 7f, 4.4f, 6.2f, col)
            mb.addBox(sx + (if (sx < 0) 3.55f else -3.55f), 2.1f, sz, 0.18f, 3.4f, 4.6f, 0xFFE0F2FE.toInt())
            val hideX = if (sx < 0) sx + 4.9f else sx - 4.9f
            mb.addSolidBox(cols, hideX, 0f, sz + 1.8f, 1.4f, 2.0f, 1.4f, 0xFF1E1B4B.toInt())
            spots += HidingSpot(spots.size, hideX, 0f, sz + 1.8f, "Манекен")
        }

        // Warehouse stacked boxes on upper mezzanine & bottom-center
        listOf(-19f to -17f, -4f to -18f, 4f to -18f, 19f to -17f).forEach { (bx, bz) ->
            mb.addSolidBox(cols, bx, 3.2f, bz, 2.2f, 1.9f, 2.2f, 0xFFFB923C.toInt())
            spots += HidingSpot(spots.size, bx, 3.2f, bz, "Склад")
        }
        // Food court tables & center kiosk
        mb.addCylinder(0f, 0f, 0f, 2.0f, 1.2f, 0xFF9333EA.toInt(), 12)
        mb.addCylinder(0f, 1.2f, 0f, 2.3f, 0.18f, 0xFFF0ABFC.toInt(), 12)
        mb.addCylinder(0f, 1.35f, 0f, 0.35f, 2.2f, 0xFFFFC107.toInt(), 8)
        cols += ColliderBox(-2.0f, 0f, -2.0f, 2.0f, 1.4f, 2.0f)

        listOf(-7f to 10f, 0f to 12f, 7f to 10f, -7f to 16f, 7f to 16f).forEach { (tx, tz) ->
            mb.addCylinder(tx, 0f, tz, 1.0f, 0.9f, 0xFFFFFFFF.toInt(), 10)
            mb.addCylinder(tx, 0.9f, tz, 1.2f, 0.12f, 0xFFE879F9.toInt(), 10)
            cols += ColliderBox(tx - 0.9f, 0f, tz - 0.9f, tx + 0.9f, 1.0f, tz + 0.9f)
            spots += HidingSpot(spots.size, tx, 0f, tz, "Фудкорт")
        }
        // Decorative mall palm planters
        listOf(-6f to -3f, 6f to -3f, -6f to 4f, 6f to 4f).forEach { (px, pz) ->
            mb.addCylinder(px, 0f, pz, 0.7f, 0.75f, 0xFFD946EF.toInt(), 8)
            mb.addSphere(px, 1.5f, pz, 0.95f, 0xFF22C55E.toInt(), 5, 7)
        }
        // Extra security booth & secret storage alcove
        mb.addCoverSpot(cols, spots, 0f, 0f, -19f, 2.8f, 2.6f, 1.6f, 0xFF334155.toInt(), "Пост охраны", 0xFF00E5FF.toInt(), true)
        mb.addCoverSpot(cols, spots, 13.5f, 0f, 18f, 2.2f, 2.0f, 1.8f, 0xFF0EA5E9.toInt(), "Подсобка", 0xFF38BDF8.toInt(), true)
        // More mall spots: photo booth, ATM kiosk, fitting rooms, arcade cabinet, luggage stack, planter
        mb.addCoverSpot(cols, spots, -13.5f, 0f, 18f, 2.0f, 2.5f, 1.7f, 0xFFEC4899.toInt(), "Фотобудка", 0xFFF472B6.toInt(), true)
        mb.addCoverSpot(cols, spots, -13f, 0f, -1f, 1.8f, 2.3f, 1.6f, 0xFF6366F1.toInt(), "Примерочная", 0xFF818CF8.toInt(), true)
        mb.addCoverSpot(cols, spots, 13f, 0f, -1f, 1.8f, 2.3f, 1.6f, 0xFF9333EA.toInt(), "Примерочная", 0xFFC084FC.toInt(), true)
        mb.addCoverSpot(cols, spots, -11f, 3.2f, -19.5f, 2.0f, 2.1f, 1.7f, 0xFF00B4D8.toInt(), "Игровой автомат", 0xFF00E5FF.toInt(), true)
        mb.addCoverSpot(cols, spots, 11f, 3.2f, -19.5f, 2.2f, 1.8f, 1.8f, 0xFFF59E0B.toInt(), "Багаж", 0xFFFACC15.toInt())
        mb.addCoverSpot(cols, spots, 0f, 0f, 18.5f, 2.4f, 2.0f, 1.5f, 0xFF10B981.toInt(), "Банкомат", 0xFF34D399.toInt(), true)
        mb.addCoverSpot(cols, spots, 7.5f, 0f, -8.5f, 1.9f, 1.8f, 1.8f, 0xFFD946EF.toInt(), "Клумба", 0xFFE879F9.toInt())

        val hiderSpawns = listOf(
            SpawnPoint(-17f, 3.2f, -15f), SpawnPoint(17f, 3.2f, -15f), SpawnPoint(0f, 3.2f, -17f),
            SpawnPoint(-11f, 0f, 14f), SpawnPoint(11f, 0f, 14f), SpawnPoint(0f, 0f, 17f),
            SpawnPoint(-12f, 0f, 4f), SpawnPoint(12f, 0f, 4f), SpawnPoint(-11f, 0f, -1f),
            SpawnPoint(11f, 0f, -1f), SpawnPoint(0f, 0f, -8f)
        )
        MapDetailsBuilder.addDetails(MapId.MALL, mb)
        return WorldMap(
            mapId = MapId.MALL,
            mesh = mb.build(),
            halfWidth = hw, halfDepth = hd,
            colliders = cols, ramps = ramps, hidingSpots = spots,
            hiderSpawns = hiderSpawns,
            seekerSpawn = SpawnPoint(0f, 0f, 6f, 0f),
            menuTargetX = 0f, menuTargetY = 2.0f, menuTargetZ = -2f, menuOrbitRadius = 21f
        )
    }
}
