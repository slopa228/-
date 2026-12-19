package com.example.engine3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: x, y, z, nx, ny, nz, r, g, b (9 floats = 36 bytes per vertex).
 */
class GpuMesh(val data: FloatArray, val vertexCount: Int) {
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }
}

class MeshBuilder {
    private val floats = FloatArrayList(16384)

    fun vertexCount(): Int = floats.size / 9

    fun build(): GpuMesh {
        val arr = floats.toFloatArray()
        return GpuMesh(arr, arr.size / 9)
    }

    private fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        floats.add(x); floats.add(y); floats.add(z)
        floats.add(nx); floats.add(ny); floats.add(nz)
        floats.add(r); floats.add(g); floats.add(b)
    }

    private fun tri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        push(x1, y1, z1, nx, ny, nz, r, g, b)
        push(x2, y2, z2, nx, ny, nz, r, g, b)
        push(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    private fun quad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        tri(x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, r, g, b)
        tri(x1, y1, z1, x3, y3, z3, x4, y4, z4, nx, ny, nz, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: Int, shadeSides: Boolean = true) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        val topMul = if (shadeSides) 1.07f else 1f
        val sideMul = if (shadeSides) 0.94f else 1f
        val botMul = if (shadeSides) 0.78f else 1f

        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        // +Z front
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, clamp(r * sideMul), clamp(g * sideMul), clamp(b * sideMul))
        // -Z back
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, clamp(r * sideMul * 0.96f), clamp(g * sideMul * 0.96f), clamp(b * sideMul * 0.96f))
        // +X right
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, clamp(r * sideMul * 0.91f), clamp(g * sideMul * 0.91f), clamp(b * sideMul * 0.91f))
        // -X left
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, clamp(r * sideMul * 0.91f), clamp(g * sideMul * 0.91f), clamp(b * sideMul * 0.91f))
        // +Y top
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, clamp(r * topMul), clamp(g * topMul), clamp(b * topMul))
        // -Y bottom
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, clamp(r * botMul), clamp(g * botMul), clamp(b * botMul))
    }

    fun addBoxMinMax(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: Int) {
        addBox((x0 + x1) * 0.5f, (y0 + y1) * 0.5f, (z0 + z1) * 0.5f, x1 - x0, y1 - y0, z1 - z0, color)
    }

    fun addCheckerFloor(halfW: Float, halfD: Float, y: Float, tileSize: Float, colorA: Int, colorB: Int) {
        val cols = ((halfW * 2f) / tileSize).toInt().coerceAtLeast(1)
        val rows = ((halfD * 2f) / tileSize).toInt().coerceAtLeast(1)
        val startX = -halfW
        val startZ = -halfD
        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val c = if ((i + j) % 2 == 0) colorA else colorB
                val r = ((c shr 16) and 0xFF) / 255f
                val g = ((c shr 8) and 0xFF) / 255f
                val b = (c and 0xFF) / 255f
                val x0 = startX + i * tileSize
                val z0 = startZ + j * tileSize
                val x1 = x0 + tileSize
                val z1 = z0 + tileSize
                quad(x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0, 0f, 1f, 0f, r, g, b)
            }
        }
    }

    fun addCylinder(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, color: Int, segments: Int = 10) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = cx + c0 * radius; val z0 = cz + s0 * radius
            val x1 = cx + c1 * radius; val z1 = cz + s1 * radius
            val nx = cos((a0 + a1) * 0.5f); val nz = sin((a0 + a1) * 0.5f)
            // Side
            quad(x0, baseY, z0, x1, baseY, z1, x1, topY, z1, x0, topY, z0, nx, 0f, nz, r, g, b)
            // Top cap
            tri(cx, topY, cz, x0, topY, z0, x1, topY, z1, 0f, 1f, 0f, clamp(r * 1.08f), clamp(g * 1.08f), clamp(b * 1.08f))
        }
    }

    fun addCone(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, color: Int, segments: Int = 10) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val tipY = baseY + height
        val nySlope = radius / sqrt(radius * radius + height * height).coerceAtLeast(0.001f)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            val mid = (a0 + a1) * 0.5f
            tri(x0, baseY, z0, x1, baseY, z1, cx, tipY, cz, cos(mid), nySlope, sin(mid), r, g, b)
            tri(cx, baseY, cz, x1, baseY, z1, x0, baseY, z0, 0f, -1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f)
        }
    }

    fun addSphere(cx: Float, cy: Float, cz: Float, radius: Float, color: Int, stacks: Int = 6, slices: Int = 8) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        for (i in 0 until stacks) {
            val p0 = (i.toFloat() / stacks - 0.5f) * PI.toFloat()
            val p1 = ((i + 1).toFloat() / stacks - 0.5f) * PI.toFloat()
            val y0 = sin(p0); val r0 = cos(p0)
            val y1 = sin(p1); val r1 = cos(p1)
            for (j in 0 until slices) {
                val t0 = (j.toFloat() / slices) * 2f * PI.toFloat()
                val t1 = ((j + 1).toFloat() / slices) * 2f * PI.toFloat()
                val x00 = cos(t0) * r0; val z00 = sin(t0) * r0
                val x10 = cos(t1) * r0; val z10 = sin(t1) * r0
                val x11 = cos(t1) * r1; val z11 = sin(t1) * r1
                val x01 = cos(t0) * r1; val z01 = sin(t0) * r1
                val nx = (x00 + x11) * 0.5f
                val ny = (y0 + y1) * 0.5f
                val nz = (z00 + z11) * 0.5f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                quad(
                    cx + x00 * radius, cy + y0 * radius, cz + z00 * radius,
                    cx + x10 * radius, cy + y0 * radius, cz + z10 * radius,
                    cx + x11 * radius, cy + y1 * radius, cz + z11 * radius,
                    cx + x01 * radius, cy + y1 * radius, cz + z01 * radius,
                    nx / len, ny / len, nz / len, r, g, b
                )
            }
        }
    }

    fun addRampZ(x0: Float, x1: Float, zLow: Float, zHigh: Float, yLow: Float, yHigh: Float, color: Int) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val dz = zHigh - zLow
        val dy = yHigh - yLow
        val len = sqrt(dz * dz + dy * dy).coerceAtLeast(0.001f)
        val ny = dz / len
        val nz = -dy / len
        val sign = if (ny < 0) -1f else 1f
        // Top slope
        quad(x0, yLow, zLow, x1, yLow, zLow, x1, yHigh, zHigh, x0, yHigh, zHigh, 0f, ny * sign, nz * sign, clamp(r * 1.05f), clamp(g * 1.05f), clamp(b * 1.05f))
        // Side triangles
        tri(x0, yLow, zLow, x0, yHigh, zHigh, x0, yLow, zHigh, -1f, 0f, 0f, r * 0.85f, g * 0.85f, b * 0.85f)
        tri(x1, yLow, zLow, x1, yLow, zHigh, x1, yHigh, zHigh, 1f, 0f, 0f, r * 0.85f, g * 0.85f, b * 0.85f)
        // Back wall
        quad(x0, yLow, zHigh, x0, yHigh, zHigh, x1, yHigh, zHigh, x1, yLow, zHigh, 0f, 0f, if (dz >= 0) 1f else -1f, r * 0.8f, g * 0.8f, b * 0.8f)
    }

    fun addDisc(cx: Float, y: Float, cz: Float, radius: Float, color: Int, segments: Int = 14) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            tri(
                cx, y, cz,
                cx + cos(a0) * radius, y, cz + sin(a0) * radius,
                cx + cos(a1) * radius, y, cz + sin(a1) * radius,
                0f, 1f, 0f, r, g, b
            )
        }
    }

    fun addRing(cx: Float, y: Float, cz: Float, innerR: Float, outerR: Float, color: Int, segments: Int = 20) {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            quad(
                cx + c0 * innerR, y, cz + s0 * innerR,
                cx + c0 * outerR, y, cz + s0 * outerR,
                cx + c1 * outerR, y, cz + s1 * outerR,
                cx + c1 * innerR, y, cz + s1 * innerR,
                0f, 1f, 0f, r, g, b
            )
        }
    }

    private fun clamp(v: Float): Float = v.coerceIn(0f, 1f)
}

class FloatArrayList(initialCapacity: Int = 1024) {
    private var array = FloatArray(initialCapacity)
    var size = 0
        private set

    fun add(v: Float) {
        if (size >= array.size) {
            array = array.copyOf(array.size * 2)
        }
        array[size++] = v
    }

    fun toFloatArray(): FloatArray = array.copyOf(size)
}
