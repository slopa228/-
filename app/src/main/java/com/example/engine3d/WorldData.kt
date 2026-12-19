package com.example.engine3d

import com.example.model.MapId

data class ColliderBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val isFloorOnly: Boolean = false
)

data class RampSurface(
    val minX: Float,
    val maxX: Float,
    val zLow: Float,
    val zHigh: Float,
    val yLow: Float,
    val yHigh: Float
) {
    fun heightAt(x: Float, z: Float): Float? {
        if (x < minX || x > maxX) return null
        val zMin = minOf(zLow, zHigh)
        val zMax = maxOf(zLow, zHigh)
        if (z < zMin || z > zMax) return null
        val t = ((z - zLow) / (zHigh - zLow)).coerceIn(0f, 1f)
        return yLow + (yHigh - yLow) * t
    }
}

data class HidingSpot(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val labelRu: String,
    val radius: Float = 1.9f
)

data class SpawnPoint(val x: Float, val y: Float, val z: Float, val yaw: Float = 0f)

data class MovingConveyor(
    val cx: Float,
    val y: Float,
    val cz: Float,
    val width: Float,
    val length: Float,
    val alongX: Boolean,
    val speed: Float
)

data class WorldMap(
    val mapId: MapId,
    val mesh: GpuMesh,
    val halfWidth: Float,
    val halfDepth: Float,
    val colliders: List<ColliderBox>,
    val ramps: List<RampSurface>,
    val hidingSpots: List<HidingSpot>,
    val hiderSpawns: List<SpawnPoint>,
    val seekerSpawn: SpawnPoint,
    val menuTargetX: Float,
    val menuTargetY: Float,
    val menuTargetZ: Float,
    val menuOrbitRadius: Float,
    val conveyors: List<MovingConveyor> = emptyList(),
    val campfirePos: Triple<Float, Float, Float>? = null
) {
    fun groundHeightAt(x: Float, z: Float, currentY: Float): Float {
        var best = 0f
        for (ramp in ramps) {
            val h = ramp.heightAt(x, z)
            if (h != null && h <= currentY + 0.85f && h > best) {
                best = h
            }
        }
        for (c in colliders) {
            if (x >= c.minX && x <= c.maxX && z >= c.minZ && z <= c.maxZ) {
                if (c.maxY <= currentY + 0.55f && c.maxY > best) {
                    best = c.maxY
                }
            }
        }
        return best
    }
}
