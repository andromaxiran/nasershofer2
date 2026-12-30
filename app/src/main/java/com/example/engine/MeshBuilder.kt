package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GpuMesh(
    val vboId: Int,
    val vertexCount: Int
) {
    fun draw(
        posLoc: Int,
        normLoc: Int,
        colLoc: Int,
        matLoc: Int
    ) {
        if (vertexCount <= 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, GameShaders.STRIDE_BYTES, 0)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, GameShaders.STRIDE_BYTES, 12)
        GLES20.glVertexAttribPointer(colLoc, 3, GLES20.GL_FLOAT, false, GameShaders.STRIDE_BYTES, 24)
        GLES20.glVertexAttribPointer(matLoc, 4, GLES20.GL_FLOAT, false, GameShaders.STRIDE_BYTES, 36)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
        }
    }
}

/**
 * Procedural high-detail 3D mesh builder packing position, normal, RGB color,
 * and stylized PBR material attributes (metallic, roughness, emissive, detailType).
 *
 * detailType values:
 *  0 = standard solid/painted metal/plastic
 *  1 = asphalt road with micro grain
 *  2 = stratified rock/terrain
 *  3 = glowing emissive
 *  4 = glossy sky-reflecting cab glass
 *  5 = paintable body panel (responds to uTintColor livery!)
 */
class MeshBuilder {
    private var data = FloatArray(16384)
    private var count = 0 // float count

    private fun ensureCapacity(additionalFloats: Int) {
        val needed = count + additionalFloats
        if (needed > data.size) {
            var newSize = data.size * 2
            while (newSize < needed) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    fun currentFloatCount(): Int = count

    fun rotateRangeY(startFloat: Int, pivotX: Float, pivotZ: Float, yawDeg: Float) {
        if (kotlin.math.abs(yawDeg) < 0.01f) return
        val rad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val c = cos(rad)
        val s = sin(rad)
        var i = startFloat
        while (i + GameShaders.STRIDE_FLOATS <= count) {
            val dx = data[i] - pivotX
            val dz = data[i + 2] - pivotZ
            data[i] = pivotX + dx * c + dz * s
            data[i + 2] = pivotZ - dx * s + dz * c

            val nx = data[i + 3]
            val nz = data[i + 5]
            data[i + 3] = nx * c + nz * s
            data[i + 5] = -nx * s + nz * c
            i += GameShaders.STRIDE_FLOATS
        }
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        metallic: Float = 0.1f,
        roughness: Float = 0.65f,
        emissive: Float = 0f,
        detailType: Float = 0f
    ) {
        ensureCapacity(13)
        data[count++] = x
        data[count++] = y
        data[count++] = z
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = r
        data[count++] = g
        data[count++] = b
        data[count++] = metallic
        data[count++] = roughness
        data[count++] = emissive
        data[count++] = detailType
    }

    fun tri(
        a: Vec3, b: Vec3, c: Vec3,
        rgb: Triple<Float, Float, Float>,
        metallic: Float = 0.1f,
        roughness: Float = 0.65f,
        emissive: Float = 0f,
        detailType: Float = 0f,
        customNormal: Vec3? = null
    ) {
        val n = customNormal ?: (b - a).cross(c - a).normalized()
        vertex(a.x, a.y, a.z, n.x, n.y, n.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
        vertex(b.x, b.y, b.z, n.x, n.y, n.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
        vertex(c.x, c.y, c.z, n.x, n.y, n.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
    }

    fun quad(
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        rgb: Triple<Float, Float, Float>,
        metallic: Float = 0.1f,
        roughness: Float = 0.65f,
        emissive: Float = 0f,
        detailType: Float = 0f,
        customNormal: Vec3? = null
    ) {
        val n = customNormal ?: (b - a).cross(c - a).normalized()
        tri(a, b, c, rgb, metallic, roughness, emissive, detailType, n)
        tri(a, c, d, rgb, metallic, roughness, emissive, detailType, n)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        colorArgb: Int,
        metallic: Float = 0.1f,
        roughness: Float = 0.65f,
        emissive: Float = 0f,
        detailType: Float = 0f
    ) {
        val rgb = Math3D.colorToRgb(colorArgb)
        val hx = w * 0.5f
        val hy = h * 0.5f
        val hz = d * 0.5f
        val p000 = Vec3(cx - hx, cy - hy, cz - hz)
        val p100 = Vec3(cx + hx, cy - hy, cz - hz)
        val p110 = Vec3(cx + hx, cy + hy, cz - hz)
        val p010 = Vec3(cx - hx, cy + hy, cz - hz)
        val p001 = Vec3(cx - hx, cy - hy, cz + hz)
        val p101 = Vec3(cx + hx, cy - hy, cz + hz)
        val p111 = Vec3(cx + hx, cy + hy, cz + hz)
        val p011 = Vec3(cx - hx, cy + hy, cz + hz)

        // +Z front
        quad(p001, p101, p111, p011, rgb, metallic, roughness, emissive, detailType)
        // -Z back
        quad(p100, p000, p010, p110, rgb, metallic, roughness, emissive, detailType)
        // +Y top
        quad(p011, p111, p110, p010, rgb, metallic, roughness, emissive, detailType)
        // -Y bottom
        quad(p000, p100, p101, p001, rgb, metallic, roughness, emissive, detailType)
        // +X right
        quad(p101, p100, p110, p111, rgb, metallic, roughness, emissive, detailType)
        // -X left
        quad(p000, p001, p011, p010, rgb, metallic, roughness, emissive, detailType)
    }

    /**
     * Beveled stylized box — eliminates harsh cube silhouettes so the truck cab, bumper,
     * fenders, and buildings catch juicy metallic specular highlights on every edge!
     */
    fun addBeveledBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        bevel: Float,
        colorArgb: Int,
        metallic: Float = 0.4f,
        roughness: Float = 0.35f,
        emissive: Float = 0f,
        detailType: Float = 0f
    ) {
        val b = bevel.coerceAtMost(minOf(w, h, d) * 0.25f)
        val rgb = Math3D.colorToRgb(colorArgb)
        val iw = w - b * 2f
        val ih = h - b * 2f
        val id = d - b * 2f

        // Core three intersecting slabs
        addBox(cx, cy, cz, iw, ih, d, colorArgb, metallic, roughness, emissive, detailType)
        addBox(cx, cy, cz, w, ih, id, colorArgb, metallic, roughness, emissive, detailType)
        addBox(cx, cy, cz, iw, h, id, colorArgb, metallic, roughness, emissive, detailType)

        // Chamfered 12 edge strips for crisp specular bevel glints
        val hx = iw * 0.5f
        val hy = ih * 0.5f
        val hz = id * 0.5f
        val ox = w * 0.5f
        val oy = h * 0.5f
        val oz = d * 0.5f

        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                val n = Vec3(sx, sy, 0f).normalized()
                val a = Vec3(cx + sx * ox, cy + sy * hy, cz - hz)
                val bPt = Vec3(cx + sx * ox, cy + sy * hy, cz + hz)
                val c = Vec3(cx + sx * hx, cy + sy * oy, cz + hz)
                val dPt = Vec3(cx + sx * hx, cy + sy * oy, cz - hz)
                if (sx * sy > 0) quad(a, bPt, c, dPt, rgb, metallic, roughness, emissive, detailType, n)
                else quad(dPt, c, bPt, a, rgb, metallic, roughness, emissive, detailType, n)
            }
        }
        for (sz in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                val n = Vec3(0f, sy, sz).normalized()
                val a = Vec3(cx - hx, cy + sy * hy, cz + sz * oz)
                val bPt = Vec3(cx + hx, cy + sy * hy, cz + sz * oz)
                val c = Vec3(cx + hx, cy + sy * oy, cz + sz * hz)
                val dPt = Vec3(cx - hx, cy + sy * oy, cz + sz * hz)
                if (sy * sz > 0) quad(a, bPt, c, dPt, rgb, metallic, roughness, emissive, detailType, n)
                else quad(dPt, c, bPt, a, rgb, metallic, roughness, emissive, detailType, n)
            }
        }
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                val n = Vec3(sx, 0f, sz).normalized()
                val a = Vec3(cx + sx * ox, cy - hy, cz + sz * hz)
                val bPt = Vec3(cx + sx * hx, cy - hy, cz + sz * oz)
                val c = Vec3(cx + sx * hx, cy + hy, cz + sz * oz)
                val dPt = Vec3(cx + sx * ox, cy + hy, cz + sz * hz)
                if (sx * sz > 0) quad(a, bPt, c, dPt, rgb, metallic, roughness, emissive, detailType, n)
                else quad(dPt, c, bPt, a, rgb, metallic, roughness, emissive, detailType, n)
            }
        }
    }

    /** Axis-aligned cylinder: axis='Y', 'X', or 'Z' */
    fun addCylinder(
        cx: Float, cy: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float,
        length: Float,
        segments: Int,
        colorArgb: Int,
        axis: Char = 'Y',
        metallic: Float = 0.2f,
        roughness: Float = 0.55f,
        emissive: Float = 0f,
        detailType: Float = 0f,
        capEnds: Boolean = true
    ) {
        val rgb = Math3D.colorToRgb(colorArgb)
        val half = length * 0.5f

        fun pt(r: Float, angle: Float, along: Float): Vec3 {
            val u = cos(angle) * r
            val v = sin(angle) * r
            return when (axis) {
                'X' -> Vec3(cx + along, cy + u, cz + v)
                'Z' -> Vec3(cx + u, cy + v, cz + along)
                else -> Vec3(cx + u, cy + along, cz + v)
            }
        }

        fun nrm(angle: Float): Vec3 {
            val u = cos(angle)
            val v = sin(angle)
            return when (axis) {
                'X' -> Vec3(0f, u, v)
                'Z' -> Vec3(u, v, 0f)
                else -> Vec3(u, 0f, v)
            }
        }

        val c0 = when (axis) {
            'X' -> Vec3(cx - half, cy, cz)
            'Z' -> Vec3(cx, cy, cz - half)
            else -> Vec3(cx, cy - half, cz)
        }
        val c1 = when (axis) {
            'X' -> Vec3(cx + half, cy, cz)
            'Z' -> Vec3(cx, cy, cz + half)
            else -> Vec3(cx, cy + half, cz)
        }

        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val p00 = pt(radiusBottom, a0, -half)
            val p01 = pt(radiusBottom, a1, -half)
            val p11 = pt(radiusTop, a1, half)
            val p10 = pt(radiusTop, a0, half)
            val n0 = nrm(a0)
            val n1 = nrm(a1)
            val nm = (n0 + n1).normalized()

            vertex(p00.x, p00.y, p00.z, n0.x, n0.y, n0.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
            vertex(p01.x, p01.y, p01.z, n1.x, n1.y, n1.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
            vertex(p11.x, p11.y, p11.z, n1.x, n1.y, n1.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)

            vertex(p00.x, p00.y, p00.z, n0.x, n0.y, n0.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
            vertex(p11.x, p11.y, p11.z, n1.x, n1.y, n1.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
            vertex(p10.x, p10.y, p10.z, n0.x, n0.y, n0.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)

            if (capEnds) {
                val capN0 = when (axis) {
                    'X' -> Vec3(-1f, 0f, 0f)
                    'Z' -> Vec3(0f, 0f, -1f)
                    else -> Vec3(0f, -1f, 0f)
                }
                val capN1 = capN0 * -1f
                tri(c0, p01, p00, rgb, metallic, roughness, emissive, detailType, capN0)
                tri(c1, p10, p11, rgb, metallic, roughness, emissive, detailType, capN1)
            }
            // touch nm to avoid warning
            if (nm.y == 999f) break
        }
    }

    /** Stylized sphere/dome (halfDome = true creates Persian mosque domes!) */
    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        latSegs: Int, lonSegs: Int,
        colorArgb: Int,
        metallic: Float = 0.08f,
        roughness: Float = 0.65f,
        emissive: Float = 0f,
        detailType: Float = 0f,
        halfDome: Boolean = false
    ) {
        val rgb = Math3D.colorToRgb(colorArgb)
        val maxLat = if (halfDome) latSegs / 2 else latSegs
        for (i in 0 until maxLat) {
            val t0 = (i.toFloat() / latSegs) * PI.toFloat()
            val t1 = ((i + 1).toFloat() / latSegs) * PI.toFloat()
            for (j in 0 until lonSegs) {
                val p0 = (j.toFloat() / lonSegs) * 2f * PI.toFloat()
                val p1 = ((j + 1).toFloat() / lonSegs) * 2f * PI.toFloat()

                fun v(t: Float, p: Float): Pair<Vec3, Vec3> {
                    val nx = sin(t) * cos(p)
                    val ny = cos(t)
                    val nz = sin(t) * sin(p)
                    return Vec3(cx + nx * rx, cy + ny * ry, cz + nz * rz) to Vec3(nx, ny, nz)
                }

                val (a, na) = v(t0, p0)
                val (b, nb) = v(t0, p1)
                val (c, nc) = v(t1, p1)
                val (d, nd) = v(t1, p0)

                vertex(a.x, a.y, a.z, na.x, na.y, na.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
                vertex(b.x, b.y, b.z, nb.x, nb.y, nb.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
                vertex(c.x, c.y, c.z, nc.x, nc.y, nc.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)

                vertex(a.x, a.y, a.z, na.x, na.y, na.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
                vertex(c.x, c.y, c.z, nc.x, nc.y, nc.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
                vertex(d.x, d.y, d.z, nd.x, nd.y, nd.z, rgb.first, rgb.second, rgb.third, metallic, roughness, emissive, detailType)
            }
        }
    }

    /** Multi-detail truck wheel with tread groove ring, sidewall, deep-dish chrome rim & hub bolts */
    fun addDetailedWheel(radius: Float, width: Float, dual: Boolean = false) {
        val tireColor = 0xFF1E1F26.toInt()
        val treadAccent = 0xFF2B2D36.toInt()
        val chromeColor = 0xFFE6EBF0.toInt()
        val hubColor = 0xFF3A3F4D.toInt()

        val offsets = if (dual) listOf(-width * 0.56f, width * 0.56f) else listOf(0f)
        for (ox in offsets) {
            // Outer rubber tire
            addCylinder(ox, 0f, 0f, radius, radius, width, 18, tireColor, 'X', metallic = 0.05f, roughness = 0.88f)
            // Subtle tread shoulder bands
            addCylinder(ox, 0f, 0f, radius * 1.01f, radius * 1.01f, width * 0.25f, 18, treadAccent, 'X', metallic = 0.05f, roughness = 0.92f)
            // Chrome outer dish rim
            addCylinder(ox, 0f, 0f, radius * 0.58f, radius * 0.58f, width * 1.05f, 14, chromeColor, 'X', metallic = 0.95f, roughness = 0.16f)
            // Dark recessed center hub
            addCylinder(ox, 0f, 0f, radius * 0.28f, radius * 0.28f, width * 1.12f, 12, hubColor, 'X', metallic = 0.65f, roughness = 0.38f)
            // Center axle bolt cap
            addCylinder(ox, 0f, 0f, radius * 0.12f, radius * 0.12f, width * 1.18f, 8, chromeColor, 'X', metallic = 0.98f, roughness = 0.12f)
            // Ring of chrome lug bolts on both faces
            for (side in listOf(-1f, 1f)) {
                val bx = ox + side * width * 0.54f
                for (i in 0 until 6) {
                    val ang = i * (2f * PI.toFloat() / 6f)
                    val by = cos(ang) * radius * 0.42f
                    val bz = sin(ang) * radius * 0.42f
                    addBox(bx, by, bz, 0.04f, 0.06f, 0.06f, 0xFFFFB830.toInt(), metallic = 0.9f, roughness = 0.2f)
                }
            }
        }
    }

    fun uploadToGpu(): GpuMesh {
        if (count == 0) return GpuMesh(0, 0)
        val buffer: FloatBuffer = ByteBuffer.allocateDirect(count * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buffer.put(data, 0, count)
        buffer.position(0)

        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, count * 4, buffer, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GpuMesh(ids[0], count / GameShaders.STRIDE_FLOATS)
    }
}
