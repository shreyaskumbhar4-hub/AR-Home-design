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
        val pLight = tint(pColor, 1.12f)
        val pDark = tint(pColor, 0.82f)
        val aColor = argbToRgb(accentArgb)
        val aDark = tint(aColor, 0.78f)
        val w = widthM.coerceAtLeast(0.1f)
        val h = heightM.coerceAtLeast(0.02f)
        val d = depthM.coerceAtLeast(0.04f)

        when (kind) {
            FurnitureMeshKind.SOFA -> {
                // Wooden / metal base plinth + 4 legs
                addFourLegs(builder, w * 0.88f, d * 0.78f, h * 0.16f, 0.055f, aDark)
                builder.addBox(0f, h * 0.21f, 0f, w * 0.94f, h * 0.10f, d * 0.86f, aColor)
                // 3 separate seat cushions for realistic tufted seam lines
                val cW = w * 0.265f
                for (i in -1..1) {
                    builder.addBox(i * w * 0.275f, h * 0.34f, d * 0.04f, cW, h * 0.17f, d * 0.76f, pLight)
                }
                // Backrest frame + 3 back cushions + 2 throw pillows
                builder.addBox(0f, h * 0.64f, -d * 0.37f, w * 0.94f, h * 0.56f, d * 0.16f, pDark)
                for (i in -1..1) {
                    builder.addBox(i * w * 0.275f, h * 0.66f, -d * 0.24f, cW * 0.96f, h * 0.42f, d * 0.14f, pColor)
                }
                // Left & right contoured armrests
                builder.addBox(-w * 0.44f, h * 0.47f, 0f, w * 0.11f, h * 0.42f, d * 0.88f, pDark)
                builder.addBox(w * 0.44f, h * 0.47f, 0f, w * 0.11f, h * 0.42f, d * 0.88f, pDark)
                // Accent throw pillows
                builder.addBox(-w * 0.32f, h * 0.54f, -d * 0.10f, w * 0.13f, h * 0.22f, d * 0.15f, floatArrayOf(0.92f, 0.87f, 0.79f))
                builder.addBox(w * 0.32f, h * 0.54f, -d * 0.10f, w * 0.13f, h * 0.22f, d * 0.15f, floatArrayOf(0.84f, 0.58f, 0.42f))
            }
            FurnitureMeshKind.ARMCHAIR -> {
                addFourLegs(builder, w * 0.74f, d * 0.72f, h * 0.22f, 0.05f, aDark)
                builder.addBox(0f, h * 0.27f, 0f, w * 0.84f, h * 0.10f, d * 0.82f, aColor)
                builder.addBox(0f, h * 0.39f, d * 0.03f, w * 0.70f, h * 0.16f, d * 0.72f, pLight)
                builder.addBox(0f, h * 0.68f, -d * 0.32f, w * 0.84f, h * 0.54f, d * 0.18f, pDark)
                builder.addBox(0f, h * 0.68f, -d * 0.20f, w * 0.66f, h * 0.40f, d * 0.12f, pColor)
                builder.addBox(-w * 0.38f, h * 0.49f, 0f, w * 0.12f, h * 0.36f, d * 0.80f, pDark)
                builder.addBox(w * 0.38f, h * 0.49f, 0f, w * 0.12f, h * 0.36f, d * 0.80f, pDark)
                builder.addBox(0f, h * 0.54f, -d * 0.08f, w * 0.36f, h * 0.18f, d * 0.14f, floatArrayOf(0.93f, 0.89f, 0.82f))
            }
            FurnitureMeshKind.DINING_CHAIR -> {
                addFourLegs(builder, w * 0.80f, d * 0.78f, h * 0.48f, 0.042f, aDark)
                builder.addBox(0f, h * 0.49f, 0f, w * 0.88f, h * 0.06f, d * 0.86f, aColor)
                builder.addBox(0f, h * 0.54f, 0.01f, w * 0.82f, h * 0.055f, d * 0.80f, pLight)
                // Side stiles + curved-style back splat
                builder.addBox(-w * 0.38f, h * 0.75f, -d * 0.38f, 0.045f, h * 0.50f, 0.05f, aColor)
                builder.addBox(w * 0.38f, h * 0.75f, -d * 0.38f, 0.045f, h * 0.50f, 0.05f, aColor)
                builder.addBox(0f, h * 0.84f, -d * 0.38f, w * 0.80f, h * 0.30f, d * 0.08f, pColor)
            }
            FurnitureMeshKind.COFFEE_TABLE, FurnitureMeshKind.DINING_TABLE, FurnitureMeshKind.SIDE_TABLE -> {
                val topThickness = (h * 0.12f).coerceAtLeast(0.03f)
                builder.addBox(0f, h - topThickness * 0.45f, 0f, w, topThickness, d, pLight)
                builder.addBox(0f, h - topThickness * 1.15f, 0f, w * 0.90f, topThickness * 0.65f, d * 0.86f, pDark)
                addFourLegs(builder, w * 0.82f, d * 0.82f, h - topThickness, (w * 0.055f).coerceIn(0.032f, 0.075f), aColor)
                if (kind == FurnitureMeshKind.COFFEE_TABLE) {
                    // Decorative centerpiece tray + ceramic bowl on coffee table
                    builder.addBox(-w * 0.12f, h + 0.018f, d * 0.05f, w * 0.28f, 0.025f, d * 0.34f, aColor)
                    builder.addBox(w * 0.18f, h + 0.035f, -d * 0.08f, w * 0.12f, 0.06f, d * 0.16f, floatArrayOf(0.92f, 0.90f, 0.86f))
                }
            }
            FurnitureMeshKind.BOOKSHELF -> {
                // Backboard + tall side frames + plinth
                builder.addBox(0f, h * 0.5f, -d * 0.46f, w * 0.96f, h, 0.025f, aDark)
                builder.addBox(-w * 0.47f, h * 0.5f, 0f, 0.045f, h, d, aColor)
                builder.addBox(w * 0.47f, h * 0.5f, 0f, 0.045f, h, d, aColor)
                for (i in 0..4) {
                    val sy = 0.05f + i * ((h - 0.10f) / 4f)
                    builder.addBox(0f, sy, 0f, w * 0.92f, 0.035f, d * 0.94f, pColor)
                    if (i in 1..3) {
                        // Books & accent box on shelves
                        builder.addBox(-w * 0.25f + i * 0.06f, sy + 0.11f, 0.02f, w * 0.14f, 0.18f, d * 0.56f, tint(pLight, 0.86f + i * 0.05f))
                        builder.addBox(w * 0.22f, sy + 0.08f, 0.04f, w * 0.12f, 0.12f, d * 0.45f, aColor)
                    }
                }
            }
            FurnitureMeshKind.TV_CONSOLE, FurnitureMeshKind.NIGHTSTAND -> {
                addFourLegs(builder, w * 0.86f, d * 0.80f, h * 0.22f, 0.04f, aDark)
                builder.addBox(0f, h * 0.58f, 0f, w, h * 0.68f, d, pColor)
                builder.addBox(0f, h * 0.93f, 0f, w * 1.02f, h * 0.05f, d * 1.02f, pLight)
                // Drawer/door recessed fronts + warm brass handles
                val doors = if (kind == FurnitureMeshKind.TV_CONSOLE) 3 else 2
                for (i in 0 until doors) {
                    val dx = if (doors == 3) (i - 1) * w * 0.31f else 0f
                    val dy = if (doors == 3) h * 0.56f else h * (0.43f + i * 0.28f)
                    val dw = if (doors == 3) w * 0.27f else w * 0.86f
                    val dh = if (doors == 3) h * 0.52f else h * 0.22f
                    builder.addBox(dx, dy, d * 0.50f, dw, dh, 0.02f, pDark)
                    builder.addBox(dx, dy + dh * 0.2f, d * 0.52f, dw * 0.28f, 0.02f, 0.025f, floatArrayOf(0.84f, 0.72f, 0.48f))
                }
            }
            FurnitureMeshKind.BED_FRAME -> {
                addFourLegs(builder, w * 0.92f, d * 0.88f, h * 0.14f, 0.06f, aDark)
                builder.addBox(0f, h * 0.20f, 0f, w * 1.01f, h * 0.14f, d * 0.98f, aColor)
                builder.addBox(0f, h * 0.33f, 0.02f, w * 0.96f, h * 0.20f, d * 0.92f, floatArrayOf(0.95f, 0.94f, 0.91f))
                // Folded colored duvet cover over lower 2/3 of mattress
                builder.addBox(0f, h * 0.36f, d * 0.16f, w * 0.98f, h * 0.18f, d * 0.64f, pColor)
                // Headboard with frame border
                builder.addBox(0f, h * 0.58f, -d * 0.45f, w * 1.04f, h * 0.84f, d * 0.09f, aColor)
                builder.addBox(0f, h * 0.60f, -d * 0.40f, w * 0.92f, h * 0.68f, d * 0.05f, pDark)
                // Pillows
                builder.addBox(-w * 0.23f, h * 0.47f, -d * 0.28f, w * 0.38f, h * 0.12f, d * 0.22f, floatArrayOf(0.97f, 0.96f, 0.94f))
                builder.addBox(w * 0.23f, h * 0.47f, -d * 0.28f, w * 0.38f, h * 0.12f, d * 0.22f, floatArrayOf(0.97f, 0.96f, 0.94f))
            }
            FurnitureMeshKind.FLOOR_LAMP -> {
                builder.addBox(0f, 0.025f, 0f, w * 0.72f, 0.05f, d * 0.72f, pDark)
                builder.addBox(0f, h * 0.46f, 0f, 0.036f, h * 0.86f, 0.036f, pColor)
                // Tapered two-tier warm glow lampshade
                builder.addBox(0f, h * 0.86f, 0f, w * 0.92f, h * 0.11f, d * 0.92f, tint(aColor, 1.08f))
                builder.addBox(0f, h * 0.95f, 0f, w * 0.74f, h * 0.10f, d * 0.74f, tint(aColor, 1.16f))
            }
            FurnitureMeshKind.TABLE_LAMP -> {
                builder.addBox(0f, h * 0.12f, 0f, w * 0.60f, h * 0.22f, d * 0.60f, pDark)
                builder.addBox(0f, h * 0.34f, 0f, w * 0.46f, h * 0.34f, d * 0.46f, pLight)
                builder.addBox(0f, h * 0.70f, 0f, w * 0.98f, h * 0.24f, d * 0.98f, tint(aColor, 1.10f))
                builder.addBox(0f, h * 0.89f, 0f, w * 0.76f, h * 0.20f, d * 0.76f, tint(aColor, 1.18f))
            }
            FurnitureMeshKind.AREA_RUG -> {
                builder.addBox(0f, 0.014f, 0f, w, 0.028f, d, pColor)
                builder.addBox(0f, 0.018f, 0f, w * 0.88f, 0.030f, d * 0.86f, aColor)
                builder.addBox(0f, 0.020f, 0f, w * 0.74f, 0.032f, d * 0.70f, pLight)
            }
            FurnitureMeshKind.POTTED_PLANT -> {
                // Ceramic pot + top rim + dark soil + wood stems + tiered lush leaf clusters
                builder.addBox(0f, h * 0.16f, 0f, w * 0.54f, h * 0.32f, d * 0.54f, aColor)
                builder.addBox(0f, h * 0.32f, 0f, w * 0.60f, h * 0.06f, d * 0.60f, tint(aColor, 1.10f))
                builder.addBox(0f, h * 0.34f, 0f, w * 0.50f, h * 0.03f, d * 0.50f, floatArrayOf(0.24f, 0.18f, 0.14f))
                builder.addBox(0f, h * 0.48f, 0f, 0.055f, h * 0.30f, 0.055f, floatArrayOf(0.42f, 0.28f, 0.18f))
                builder.addBox(-w * 0.18f, h * 0.65f, d * 0.12f, w * 0.48f, h * 0.26f, d * 0.46f, pDark)
                builder.addBox(w * 0.20f, h * 0.70f, -d * 0.10f, w * 0.48f, h * 0.28f, d * 0.46f, pColor)
                builder.addBox(0f, h * 0.84f, 0f, w * 0.62f, h * 0.28f, d * 0.58f, pLight)
                builder.addBox(0f, h * 0.94f, d * 0.06f, w * 0.34f, h * 0.18f, d * 0.34f, tint(pLight, 1.10f))
            }
            FurnitureMeshKind.ACCENT_MIRROR, FurnitureMeshKind.WALL_ART -> {
                val frameDepth = d.coerceAtLeast(0.05f)
                builder.addBox(0f, h * 0.5f, 0f, w, h, frameDepth, aColor)
                builder.addBox(0f, h * 0.5f, frameDepth * 0.36f, w * 0.86f, h * 0.86f, frameDepth * 0.42f, pLight)
                // Inner accent stripe / mirror glint
                builder.addBox(-w * 0.14f, h * 0.54f, frameDepth * 0.52f, w * 0.24f, h * 0.64f, frameDepth * 0.22f, tint(pLight, 1.14f))
            }
        }

        val data = builder.build()
        cache[key] = data
        return data
    }

    private fun tint(rgb: FloatArray, factor: Float): FloatArray = floatArrayOf(
        (rgb[0] * factor).coerceIn(0f, 1f),
        (rgb[1] * factor).coerceIn(0f, 1f),
        (rgb[2] * factor).coerceIn(0f, 1f)
    )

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
