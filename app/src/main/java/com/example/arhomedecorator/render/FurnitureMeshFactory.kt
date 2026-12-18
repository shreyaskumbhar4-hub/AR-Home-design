package com.example.arhomedecorator.render

import com.example.arhomedecorator.model.FurnitureMeshKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

data class FurnitureMeshData(
    val positions: FloatArray,
    val normals: FloatArray,
    val colors: FloatArray,
    val vertexCount: Int
) {
    val positionBuffer: FloatBuffer = toDirectFloatBuffer(positions)
    val normalBuffer: FloatBuffer = toDirectFloatBuffer(normals)
    val colorBuffer: FloatBuffer = toDirectFloatBuffer(colors)

    private companion object {
        fun toDirectFloatBuffer(data: FloatArray): FloatBuffer =
            ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
                .asFloatBuffer().apply { put(data); position(0) }
    }
}

object FurnitureMeshFactory {

    private val cache = mutableMapOf<String, FurnitureMeshData>()

    fun buildMesh(
        kind: FurnitureMeshKind,
        widthM: Float,
        heightM: Float,
        depthM: Float,
        primaryArgb: Long,
        accentArgb: Long
    ): FurnitureMeshData {
        val key = "${kind.name}_${widthM}_${heightM}_${depthM}_${primaryArgb}_$accentArgb"
        cache[key]?.let { return it }

        val builder = MeshBuilder()
        val pColor = argbToRgb(primaryArgb)
        val aColor = argbToRgb(accentArgb)
        val w = widthM.coerceAtLeast(0.1f)
        val h = heightM.coerceAtLeast(0.02f)
        val d = depthM.coerceAtLeast(0.04f)

        when (kind) {
            FurnitureMeshKind.SOFA -> {
                // Seat base
                builder.addBox(0f, h * 0.30f, 0f, w * 0.94f, h * 0.28f, d * 0.88f, pColor)
                // Backrest
                builder.addBox(0f, h * 0.66f, -d * 0.34f, w * 0.94f, h * 0.56f, d * 0.22f, pColor)
                // Left & right arms
                builder.addBox(-w * 0.43f, h * 0.50f, 0f, w * 0.12f, h * 0.42f, d * 0.88f, pColor)
                builder.addBox(w * 0.43f, h * 0.50f, 0f, w * 0.12f, h * 0.42f, d * 0.88f, pColor)
                // 4 legs
                addFourLegs(builder, w * 0.86f, d * 0.78f, h * 0.16f, 0.05f, aColor)
            }
            FurnitureMeshKind.ARMCHAIR -> {
                builder.addBox(0f, h * 0.34f, 0f, w * 0.86f, h * 0.24f, d * 0.84f, pColor)
                builder.addBox(0f, h * 0.68f, -d * 0.32f, w * 0.86f, h * 0.54f, d * 0.20f, pColor)
                builder.addBox(-w * 0.38f, h * 0.50f, 0f, w * 0.12f, h * 0.36f, d * 0.80f, pColor)
                builder.addBox(w * 0.38f, h * 0.50f, 0f, w * 0.12f, h * 0.36f, d * 0.80f, pColor)
                addFourLegs(builder, w * 0.72f, d * 0.72f, h * 0.22f, 0.045f, aColor)
            }
            FurnitureMeshKind.DINING_CHAIR -> {
                builder.addBox(0f, h * 0.52f, 0f, w * 0.90f, h * 0.07f, d * 0.88f, pColor)
                builder.addBox(0f, h * 0.78f, -d * 0.38f, w * 0.86f, h * 0.48f, d * 0.09f, pColor)
                addFourLegs(builder, w * 0.80f, d * 0.78f, h * 0.50f, 0.04f, aColor)
            }
            FurnitureMeshKind.COFFEE_TABLE, FurnitureMeshKind.DINING_TABLE, FurnitureMeshKind.SIDE_TABLE -> {
                val topThickness = (h * 0.14f).coerceAtLeast(0.03f)
                builder.addBox(0f, h - topThickness * 0.5f, 0f, w, topThickness, d, pColor)
                addFourLegs(builder, w * 0.82f, d * 0.82f, h - topThickness, (w * 0.06f).coerceIn(0.03f, 0.08f), aColor)
            }
            FurnitureMeshKind.BOOKSHELF -> {
                // Side frames
                builder.addBox(-w * 0.47f, h * 0.5f, 0f, 0.04f, h, d, aColor)
                builder.addBox(w * 0.47f, h * 0.5f, 0f, 0.04f, h, d, aColor)
                // 5 shelves
                for (i in 0..4) {
                    val sy = 0.06f + i * ((h - 0.12f) / 4f)
                    builder.addBox(0f, sy, 0f, w * 0.92f, 0.035f, d * 0.95f, pColor)
                }
            }
            FurnitureMeshKind.TV_CONSOLE, FurnitureMeshKind.NIGHTSTAND -> {
                builder.addBox(0f, h * 0.58f, 0f, w, h * 0.68f, d, pColor)
                addFourLegs(builder, w * 0.86f, d * 0.80f, h * 0.24f, 0.04f, aColor)
            }
            FurnitureMeshKind.BED_FRAME -> {
                builder.addBox(0f, h * 0.26f, 0f, w, h * 0.34f, d * 0.96f, pColor)
                builder.addBox(0f, h * 0.58f, -d * 0.44f, w * 1.02f, h * 0.84f, d * 0.10f, aColor)
                builder.addBox(-w * 0.23f, h * 0.48f, -d * 0.30f, w * 0.38f, h * 0.12f, d * 0.22f, floatArrayOf(0.96f, 0.95f, 0.93f))
                builder.addBox(w * 0.23f, h * 0.48f, -d * 0.30f, w * 0.38f, h * 0.12f, d * 0.22f, floatArrayOf(0.96f, 0.95f, 0.93f))
            }
            FurnitureMeshKind.FLOOR_LAMP -> {
                builder.addBox(0f, 0.025f, 0f, w * 0.72f, 0.05f, d * 0.72f, pColor)
                builder.addBox(0f, h * 0.46f, 0f, 0.035f, h * 0.86f, 0.035f, pColor)
                builder.addBox(0f, h * 0.88f, 0f, w * 0.86f, h * 0.20f, d * 0.86f, aColor)
            }
            FurnitureMeshKind.TABLE_LAMP -> {
                builder.addBox(0f, h * 0.28f, 0f, w * 0.55f, h * 0.56f, d * 0.55f, pColor)
                builder.addBox(0f, h * 0.74f, 0f, w, h * 0.48f, d, aColor)
            }
            FurnitureMeshKind.AREA_RUG -> {
                builder.addBox(0f, 0.015f, 0f, w, 0.03f, d, pColor)
                builder.addBox(0f, 0.018f, 0f, w * 0.84f, 0.032f, d * 0.84f, aColor)
            }
            FurnitureMeshKind.POTTED_PLANT -> {
                builder.addBox(0f, h * 0.18f, 0f, w * 0.58f, h * 0.36f, d * 0.58f, aColor)
                builder.addBox(0f, h * 0.46f, 0f, 0.06f, h * 0.30f, 0.06f, floatArrayOf(0.42f, 0.28f, 0.18f))
                builder.addBox(0f, h * 0.74f, 0f, w * 0.90f, h * 0.46f, d * 0.90f, pColor)
            }
            FurnitureMeshKind.ACCENT_MIRROR, FurnitureMeshKind.WALL_ART -> {
                builder.addBox(0f, h * 0.5f, 0f, w, h, d.coerceAtLeast(0.04f), aColor)
                builder.addBox(0f, h * 0.5f, d * 0.35f, w * 0.88f, h * 0.88f, d * 0.5f, pColor)
            }
        }

        val data = builder.build()
        cache[key] = data
        return data
    }

    private fun addFourLegs(
        builder: MeshBuilder,
        spanX: Float,
        spanZ: Float,
        legHeight: Float,
        legThickness: Float,
        color: FloatArray
    ) {
        val hx = spanX * 0.5f
        val hz = spanZ * 0.5f
        val cy = legHeight * 0.5f
        builder.addBox(-hx, cy, -hz, legThickness, legHeight, legThickness, color)
        builder.addBox(hx, cy, -hz, legThickness, legHeight, legThickness, color)
        builder.addBox(-hx, cy, hz, legThickness, legHeight, legThickness, color)
        builder.addBox(hx, cy, hz, legThickness, legHeight, legThickness, color)
    }

    private fun argbToRgb(argb: Long): FloatArray = floatArrayOf(
        ((argb ushr 16) and 0xFF) / 255f,
        ((argb ushr 8) and 0xFF) / 255f,
        (argb and 0xFF) / 255f
    )

    private class MeshBuilder {
        private val pos = ArrayList<Float>(1024)
        private val norm = ArrayList<Float>(1024)
        private val col = ArrayList<Float>(1024)

        fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, rgb: FloatArray) {
            val hx = sx * 0.5f
            val hy = sy * 0.5f
            val hz = sz * 0.5f

            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz

            // Front (+Z)
            addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, rgb)
            // Back (-Z)
            addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, rgb)
            // Top (+Y)
            addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, rgb)
            // Bottom (-Y)
            addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, rgb)
            // Right (+X)
            addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, rgb)
            // Left (-X)
            addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, rgb)
        }

        private fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float,
            rgb: FloatArray
        ) {
            addVertex(x0, y0, z0, nx, ny, nz, rgb)
            addVertex(x1, y1, z1, nx, ny, nz, rgb)
            addVertex(x2, y2, z2, nx, ny, nz, rgb)

            addVertex(x0, y0, z0, nx, ny, nz, rgb)
            addVertex(x2, y2, z2, nx, ny, nz, rgb)
            addVertex(x3, y3, z3, nx, ny, nz, rgb)
        }

        private fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, rgb: FloatArray) {
            pos.add(x); pos.add(y); pos.add(z)
            norm.add(nx); norm.add(ny); norm.add(nz)
            col.add(rgb[0]); col.add(rgb[1]); col.add(rgb[2])
        }

        fun build(): FurnitureMeshData = FurnitureMeshData(
            positions = pos.toFloatArray(),
            normals = norm.toFloatArray(),
            colors = col.toFloatArray(),
            vertexCount = pos.size / 3
        )
    }
}
