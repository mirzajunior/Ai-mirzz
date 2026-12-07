package com.example.engine3d

import com.example.domain.model.ModelGeometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MeshData(
    val vertices: FloatArray, // x, y, z interleaved (stride 3)
    val normals: FloatArray,  // nx, ny, nz interleaved (stride 3)
    val triangleIndices: ShortArray,
    val lineIndices: ShortArray
)

object MeshGenerator {
    fun generate(geometry: ModelGeometry): MeshData {
        return when (geometry) {
            ModelGeometry.CYBER_CUBE -> buildSubdividedCube(divisions = 8, size = 1.35f)
            ModelGeometry.GEODESIC_SPHERE -> buildSphere(stacks = 20, slices = 28, radius = 0.95f)
            ModelGeometry.TORUS_REACTOR -> buildTorus(majorSegs = 36, minorSegs = 18, majorR = 0.78f, minorR = 0.30f)
            ModelGeometry.HELIX_MATRIX -> buildDoubleHelix(turns = 2.5f, segments = 64, radius = 0.58f, height = 1.9f)
            ModelGeometry.CRYSTAL_OCTAHEDRON -> buildCrystalPrism(rings = 10, sectors = 8, radius = 0.9f, height = 1.9f)
            ModelGeometry.MECH_DRONE -> buildMechDrone()
            ModelGeometry.WAVE_TERRAIN -> buildTerrainGrid(grid = 28, size = 2.3f)
        }
    }

    private fun buildSubdividedCube(divisions: Int, size: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()
        val half = size / 2f

        val faces = listOf(
            Triple(floatArrayOf(0f, 0f, 1f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 1f, 0f)),
            Triple(floatArrayOf(0f, 0f, -1f), floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 1f, 0f)),
            Triple(floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 1f, 0f)),
            Triple(floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 1f, 0f)),
            Triple(floatArrayOf(0f, 1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, -1f)),
            Triple(floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 1f))
        )

        for ((normal, right, up) in faces) {
            val baseIdx = verts.size / 3
            for (y in 0..divisions) {
                val v = (y.toFloat() / divisions) * 2f - 1f
                for (x in 0..divisions) {
                    val u = (x.toFloat() / divisions) * 2f - 1f
                    verts.add((normal[0] + right[0] * u + up[0] * v) * half)
                    verts.add((normal[1] + right[1] * u + up[1] * v) * half)
                    verts.add((normal[2] + right[2] * u + up[2] * v) * half)
                    norms.add(normal[0])
                    norms.add(normal[1])
                    norms.add(normal[2])
                }
            }
            val row = divisions + 1
            for (y in 0 until divisions) {
                for (x in 0 until divisions) {
                    val i0 = (baseIdx + y * row + x).toShort()
                    val i1 = (baseIdx + y * row + x + 1).toShort()
                    val i2 = (baseIdx + (y + 1) * row + x).toShort()
                    val i3 = (baseIdx + (y + 1) * row + x + 1).toShort()
                    tris.add(i0); tris.add(i1); tris.add(i2)
                    tris.add(i1); tris.add(i3); tris.add(i2)
                    lines.add(i0); lines.add(i1)
                    lines.add(i0); lines.add(i2)
                }
            }
        }
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildSphere(stacks: Int, slices: Int, radius: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()

        for (i in 0..stacks) {
            val phi = PI.toFloat() * i / stacks
            val y = cos(phi)
            val r = sin(phi)
            for (j in 0..slices) {
                val theta = 2f * PI.toFloat() * j / slices
                val x = r * cos(theta)
                val z = r * sin(theta)
                verts.add(x * radius); verts.add(y * radius); verts.add(z * radius)
                norms.add(x); norms.add(y); norms.add(z)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val i0 = (i * row + j).toShort()
                val i1 = (i * row + j + 1).toShort()
                val i2 = ((i + 1) * row + j).toShort()
                val i3 = ((i + 1) * row + j + 1).toShort()
                tris.add(i0); tris.add(i2); tris.add(i1)
                tris.add(i1); tris.add(i2); tris.add(i3)
                lines.add(i0); lines.add(i1)
                lines.add(i0); lines.add(i2)
            }
        }
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildTorus(majorSegs: Int, minorSegs: Int, majorR: Float, minorR: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()

        for (i in 0..majorSegs) {
            val u = 2f * PI.toFloat() * i / majorSegs
            val cu = cos(u)
            val su = sin(u)
            for (j in 0..minorSegs) {
                val v = 2f * PI.toFloat() * j / minorSegs
                val cv = cos(v)
                val sv = sin(v)
                val x = (majorR + minorR * cv) * cu
                val y = minorR * sv
                val z = (majorR + minorR * cv) * su
                verts.add(x); verts.add(y); verts.add(z)
                norms.add(cv * cu); norms.add(sv); norms.add(cv * su)
            }
        }
        val row = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val i0 = (i * row + j).toShort()
                val i1 = (i * row + j + 1).toShort()
                val i2 = ((i + 1) * row + j).toShort()
                val i3 = ((i + 1) * row + j + 1).toShort()
                tris.add(i0); tris.add(i1); tris.add(i2)
                tris.add(i1); tris.add(i3); tris.add(i2)
                lines.add(i0); lines.add(i1)
                lines.add(i0); lines.add(i2)
            }
        }
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildDoubleHelix(turns: Float, segments: Int, radius: Float, height: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()
        val tubeSides = 8
        val tubeR = 0.13f

        fun addStrand(phaseOffset: Float) {
            val baseIdx = verts.size / 3
            for (i in 0..segments) {
                val t = i.toFloat() / segments
                val angle = turns * 2f * PI.toFloat() * t + phaseOffset
                val cx = radius * cos(angle)
                val cy = (t - 0.5f) * height
                val cz = radius * sin(angle)
                val rx = cos(angle)
                val rz = sin(angle)
                for (j in 0..tubeSides) {
                    val phi = 2f * PI.toFloat() * j / tubeSides
                    val nx = cos(phi) * rx
                    val ny = sin(phi)
                    val nz = cos(phi) * rz
                    verts.add(cx + nx * tubeR)
                    verts.add(cy + ny * tubeR)
                    verts.add(cz + nz * tubeR)
                    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                    norms.add(nx / len); norms.add(ny / len); norms.add(nz / len)
                }
            }
            val row = tubeSides + 1
            for (i in 0 until segments) {
                for (j in 0 until tubeSides) {
                    val i0 = (baseIdx + i * row + j).toShort()
                    val i1 = (baseIdx + i * row + j + 1).toShort()
                    val i2 = (baseIdx + (i + 1) * row + j).toShort()
                    val i3 = (baseIdx + (i + 1) * row + j + 1).toShort()
                    tris.add(i0); tris.add(i2); tris.add(i1)
                    tris.add(i1); tris.add(i2); tris.add(i3)
                    lines.add(i0); lines.add(i2)
                }
            }
        }

        addStrand(0f)
        addStrand(PI.toFloat())
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildCrystalPrism(rings: Int, sectors: Int, radius: Float, height: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()

        for (i in 0..rings) {
            val t = i.toFloat() / rings
            val y = (t - 0.5f) * height
            val profile = 1f - kotlin.math.abs(t - 0.5f) * 1.95f
            val r = (radius * profile).coerceAtLeast(0.02f)
            for (j in 0..sectors) {
                val theta = 2f * PI.toFloat() * j / sectors
                val x = r * cos(theta)
                val z = r * sin(theta)
                verts.add(x); verts.add(y); verts.add(z)
                val ny = if (t < 0.5f) -0.45f else 0.45f
                val nx = cos(theta)
                val nz = sin(theta)
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                norms.add(nx / len); norms.add(ny / len); norms.add(nz / len)
            }
        }
        val row = sectors + 1
        for (i in 0 until rings) {
            for (j in 0 until sectors) {
                val i0 = (i * row + j).toShort()
                val i1 = (i * row + j + 1).toShort()
                val i2 = ((i + 1) * row + j).toShort()
                val i3 = ((i + 1) * row + j + 1).toShort()
                tris.add(i0); tris.add(i2); tris.add(i1)
                tris.add(i1); tris.add(i2); tris.add(i3)
                lines.add(i0); lines.add(i1)
                lines.add(i0); lines.add(i2)
            }
        }
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildMechDrone(): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()

        fun appendBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
            val sub = buildSubdividedCube(3, 1f)
            val offset = verts.size / 3
            for (i in sub.vertices.indices step 3) {
                verts.add(sub.vertices[i] * sx + cx)
                verts.add(sub.vertices[i + 1] * sy + cy)
                verts.add(sub.vertices[i + 2] * sz + cz)
                norms.add(sub.normals[i])
                norms.add(sub.normals[i + 1])
                norms.add(sub.normals[i + 2])
            }
            for (idx in sub.triangleIndices) tris.add((idx + offset).toShort())
            for (idx in sub.lineIndices) lines.add((idx + offset).toShort())
        }

        // Central armored chassis + visor + 4 rotor pods
        appendBox(0f, 0f, 0f, 0.78f, 0.42f, 0.85f)
        appendBox(0f, 0.28f, 0.1f, 0.48f, 0.25f, 0.48f)
        appendBox(-0.78f, 0.15f, -0.58f, 0.44f, 0.12f, 0.44f)
        appendBox(0.78f, 0.15f, -0.58f, 0.44f, 0.12f, 0.44f)
        appendBox(-0.78f, 0.15f, 0.58f, 0.44f, 0.12f, 0.44f)
        appendBox(0.78f, 0.15f, 0.58f, 0.44f, 0.12f, 0.44f)
        // Diagonal arms
        appendBox(-0.45f, 0.06f, -0.35f, 0.55f, 0.09f, 0.12f)
        appendBox(0.45f, 0.06f, -0.35f, 0.55f, 0.09f, 0.12f)
        appendBox(-0.45f, 0.06f, 0.35f, 0.55f, 0.09f, 0.12f)
        appendBox(0.45f, 0.06f, 0.35f, 0.55f, 0.09f, 0.12f)

        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }

    private fun buildTerrainGrid(grid: Int, size: Float): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val tris = ArrayList<Short>()
        val lines = ArrayList<Short>()
        val half = size / 2f

        for (z in 0..grid) {
            val tz = z.toFloat() / grid
            val pz = (tz - 0.5f) * size
            for (x in 0..grid) {
                val tx = x.toFloat() / grid
                val px = (tx - 0.5f) * size
                val py = sin(px * 2.5f) * cos(pz * 2.5f) * 0.25f
                verts.add(px); verts.add(py); verts.add(pz)
                norms.add(0f); norms.add(1f); norms.add(0f)
            }
        }
        val row = grid + 1
        for (z in 0 until grid) {
            for (x in 0 until grid) {
                val i0 = (z * row + x).toShort()
                val i1 = (z * row + x + 1).toShort()
                val i2 = ((z + 1) * row + x).toShort()
                val i3 = ((z + 1) * row + x + 1).toShort()
                tris.add(i0); tris.add(i2); tris.add(i1)
                tris.add(i1); tris.add(i2); tris.add(i3)
                lines.add(i0); lines.add(i1)
                lines.add(i0); lines.add(i2)
            }
        }
        return MeshData(verts.toFloatArray(), norms.toFloatArray(), tris.toShortArray(), lines.toShortArray())
    }
}
