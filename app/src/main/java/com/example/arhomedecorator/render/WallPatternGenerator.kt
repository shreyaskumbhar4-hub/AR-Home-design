package com.example.arhomedecorator.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.util.LruCache
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.WallPatternSpec
import com.example.arhomedecorator.model.WallPatternStyle
import com.example.arhomedecorator.model.WallSurfaceConfig
import java.io.File
import java.io.InputStream
import kotlin.math.cos
import kotlin.math.sin

object WallPatternGenerator {

    private val patternCache = LruCache<String, Bitmap>(16)
    private val importedBitmapCache = LruCache<String, Bitmap>(4)
    private val roomPhotoCache = LruCache<String, Bitmap>(3)

    fun getPatternTile(spec: WallPatternSpec, tileSizePx: Int = 192): Bitmap {
        val key = "${spec.id}_$tileSizePx"
        patternCache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(tileSizePx, tileSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.baseColorArgb.toInt()
            style = Paint.Style.FILL
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accentColorArgb.toInt()
            style = Paint.Style.STROKE
            strokeWidth = tileSizePx * 0.03f
        }
        val accentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accentColorArgb.toInt()
            style = Paint.Style.FILL
        }

        val s = tileSizePx.toFloat()
        canvas.drawRect(0f, 0f, s, s, basePaint)

        when (spec.style) {
            WallPatternStyle.SUBWAY_TILE -> {
                val rows = 4
                val rowH = s / rows
                for (r in 0 until rows) {
                    val y = r * rowH
                    canvas.drawLine(0f, y, s, y, accentPaint)
                    val offset = if (r % 2 == 0) 0f else s * 0.25f
                    canvas.drawLine(offset, y, offset, y + rowH, accentPaint)
                    canvas.drawLine((offset + s * 0.5f) % s, y, (offset + s * 0.5f) % s, y + rowH, accentPaint)
                }
            }
            WallPatternStyle.TERRACOTTA_BRICK -> {
                val rows = 4
                val rowH = s / rows
                accentPaint.strokeWidth = s * 0.045f
                for (r in 0 until rows) {
                    val y = r * rowH
                    canvas.drawLine(0f, y, s, y, accentPaint)
                    val offset = if (r % 2 == 0) s * 0.1f else s * 0.6f
                    canvas.drawLine(offset % s, y, offset % s, y + rowH, accentPaint)
                    canvas.drawLine((offset + s * 0.5f) % s, y, (offset + s * 0.5f) % s, y + rowH, accentPaint)
                }
            }
            WallPatternStyle.HERRINGBONE_OAK -> {
                val step = s / 4f
                for (i in -2..5) {
                    val x = i * step
                    canvas.drawLine(x, 0f, x + s * 0.5f, s * 0.5f, accentPaint)
                    canvas.drawLine(x + s * 0.5f, s * 0.5f, x, s, accentPaint)
                }
            }
            WallPatternStyle.CARRARA_MARBLE -> {
                accentPaint.strokeWidth = s * 0.018f
                accentPaint.alpha = 145
                val vein1 = Path().apply {
                    moveTo(0f, s * 0.2f)
                    cubicTo(s * 0.35f, s * 0.05f, s * 0.55f, s * 0.65f, s, s * 0.45f)
                }
                val vein2 = Path().apply {
                    moveTo(s * 0.15f, s)
                    cubicTo(s * 0.4f, s * 0.7f, s * 0.75f, s * 0.85f, s, s * 0.72f)
                }
                canvas.drawPath(vein1, accentPaint)
                canvas.drawPath(vein2, accentPaint)
            }
            WallPatternStyle.TERRAZZO_SPECKLE -> {
                val flecks = listOf(
                    0.18f to 0.22f, 0.48f to 0.15f, 0.78f to 0.28f,
                    0.30f to 0.55f, 0.66f to 0.50f, 0.85f to 0.74f,
                    0.16f to 0.82f, 0.52f to 0.85f
                )
                val altPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4A6B5D.toInt() }
                flecks.forEachIndexed { idx, (fx, fy) ->
                    val r = s * (0.045f + (idx % 3) * 0.018f)
                    canvas.drawOval(
                        RectF(fx * s - r, fy * s - r * 0.7f, fx * s + r, fy * s + r * 0.8f),
                        if (idx % 2 == 0) accentFill else altPaint
                    )
                }
            }
            WallPatternStyle.FLUTED_WOOD -> {
                val slats = 8
                val w = s / slats
                accentPaint.strokeWidth = s * 0.03f
                for (i in 0 until slats) {
                    val x = i * w
                    canvas.drawLine(x, 0f, x, s, accentPaint)
                }
            }
            WallPatternStyle.GEOMETRIC_HEX -> {
                accentPaint.strokeWidth = s * 0.025f
                val r = s * 0.24f
                val centers = listOf(
                    s * 0.25f to s * 0.25f,
                    s * 0.75f to s * 0.25f,
                    s * 0.5f to s * 0.68f,
                    s * 0.0f to s * 0.68f,
                    s * 1.0f to s * 0.68f
                )
                centers.forEach { (cx, cy) ->
                    val hex = Path()
                    for (k in 0..5) {
                        val angle = Math.toRadians((60 * k + 30).toDouble())
                        val px = cx + r * cos(angle).toFloat()
                        val py = cy + r * sin(angle).toFloat()
                        if (k == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                    }
                    hex.close()
                    canvas.drawPath(hex, accentPaint)
                }
            }
            WallPatternStyle.LINEN_WEAVE -> {
                accentPaint.strokeWidth = 1.5f
                accentPaint.alpha = 110
                val step = s / 12f
                for (i in 0..12) {
                    val p = i * step
                    canvas.drawLine(p, 0f, p, s, accentPaint)
                    canvas.drawLine(0f, p, s, p, accentPaint)
                }
            }
            WallPatternStyle.BOTANICAL_SAGE -> {
                accentFill.alpha = 180
                val leaves = listOf(0.25f to 0.30f, 0.72f to 0.26f, 0.48f to 0.72f, 0.84f to 0.78f)
                leaves.forEachIndexed { idx, (lx, ly) ->
                    canvas.save()
                    canvas.translate(lx * s, ly * s)
                    canvas.rotate(if (idx % 2 == 0) -28f else 28f)
                    canvas.drawOval(RectF(-s * 0.07f, -s * 0.14f, s * 0.07f, s * 0.14f), accentFill)
                    canvas.restore()
                }
            }
            WallPatternStyle.CONCRETE_LOFT -> {
                accentFill.alpha = 38
                canvas.drawCircle(s * 0.3f, s * 0.35f, s * 0.22f, accentFill)
                canvas.drawCircle(s * 0.75f, s * 0.68f, s * 0.28f, accentFill)
                accentPaint.alpha = 70
                canvas.drawLine(0f, s * 0.5f, s, s * 0.5f, accentPaint)
            }
            WallPatternStyle.CHEVRON_SLATE -> {
                accentPaint.strokeWidth = s * 0.04f
                val step = s / 3f
                for (r in 0..3) {
                    val y = r * step
                    val p = Path().apply {
                        moveTo(0f, y)
                        lineTo(s * 0.5f, y - step * 0.45f)
                        lineTo(s, y)
                    }
                    canvas.drawPath(p, accentPaint)
                }
            }
            WallPatternStyle.MOROCCAN_ARCH -> {
                accentPaint.strokeWidth = s * 0.03f
                val arch = Path().apply {
                    moveTo(s * 0.15f, s * 0.9f)
                    lineTo(s * 0.15f, s * 0.45f)
                    cubicTo(s * 0.15f, s * 0.12f, s * 0.85f, s * 0.12f, s * 0.85f, s * 0.45f)
                    lineTo(s * 0.85f, s * 0.9f)
                    close()
                }
                canvas.drawPath(arch, accentPaint)
            }
        }
        patternCache.put(key, bmp)
        return bmp
    }

    fun getImportedImageBitmap(path: String): Bitmap? {
        importedBitmapCache.get(path)?.let { return it }
        return decodeSampledBitmap(path, maxDim = 640)?.also {
            importedBitmapCache.put(path, it)
        }
    }

    fun getRoomPhotoBitmap(path: String): Bitmap? {
        roomPhotoCache.get(path)?.let { return it }
        return decodeSampledBitmap(path, maxDim = 1440)?.also {
            roomPhotoCache.put(path, it)
        }
    }

    fun saveUprightJpeg(sourceFile: File, targetFile: File, maxDim: Int = 1440): Boolean {
        return try {
            val decoded = decodeSampledBitmap(sourceFile.absolutePath, maxDim) ?: return false
            val exif = runCatching { ExifInterface(sourceFile.absolutePath) }.getOrNull()
            val orientation = exif?.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            ) ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            }

            val finalBitmap = if (!matrix.isIdentity) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            targetFile.parentFile?.mkdirs()
            targetFile.outputStream().use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            roomPhotoCache.put(targetFile.absolutePath, finalBitmap)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeSampledBitmap(path: String, maxDim: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, decodeOpts)
    }

    /**
     * Renders all room walls (solid colour, tiled pattern, or imported image) with isolated
     * per-wall eraser masks strictly inside each wall's polygon into a transparent ARGB bitmap.
     */
    fun renderWallsOverlayBitmap(
        walls: List<WallSurfaceConfig>,
        width: Int,
        height: Int,
        defaultCorners: List<NormalizedPoint>?,
        lightIntensity: Float = 1f,
        backdropBitmap: Bitmap? = null
    ): Bitmap {
        val w = width.coerceAtLeast(32)
        val h = height.coerceAtLeast(32)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        walls.forEachIndexed { idx, wall ->
            val corners = when {
                wall.manualCorners.size >= 3 -> wall.manualCorners
                idx == 0 && defaultCorners != null && defaultCorners.size >= 3 -> defaultCorners
                else -> null
            }
            if (corners != null) {
                drawSingleWallOnCanvas(
                    canvas = canvas,
                    wall = wall,
                    w = w,
                    h = h,
                    wallCorners = corners,
                    lightIntensity = lightIntensity,
                    backdropBitmap = backdropBitmap
                )
            }
        }
        return bmp
    }

    /**
     * Renders a single wall finish (solid colour, tiled pattern, or imported image) with eraser strokes
     * masked strictly inside the wall polygon into a transparent ARGB bitmap of [width] x [height].
     */
    fun renderWallOverlayBitmap(
        wall: WallSurfaceConfig,
        width: Int,
        height: Int,
        wallCorners: List<NormalizedPoint>,
        lightIntensity: Float = 1f
    ): Bitmap {
        val w = width.coerceAtLeast(32)
        val h = height.coerceAtLeast(32)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSingleWallOnCanvas(canvas, wall, w, h, wallCorners, lightIntensity, backdropBitmap = null)
        return bmp
    }

    private fun drawSingleWallOnCanvas(
        canvas: Canvas,
        wall: WallSurfaceConfig,
        w: Int,
        h: Int,
        wallCorners: List<NormalizedPoint>,
        lightIntensity: Float,
        backdropBitmap: Bitmap?
    ) {
        val poly = Path()
        if (wallCorners.size >= 3) {
            wallCorners.forEachIndexed { idx, pt ->
                val px = pt.x * w
                val py = pt.y * h
                if (idx == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
            }
            poly.close()
        } else {
            poly.addRect(0f, 0f, w.toFloat(), h.toFloat(), Path.Direction.CW)
        }

        val layerId = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), null)
        canvas.clipPath(poly)

        val useMultiply = backdropBitmap != null && backdropBitmap.width > 0 && backdropBitmap.height > 0
        if (useMultiply && backdropBitmap != null) {
            val srcAspect = backdropBitmap.width.toFloat() / backdropBitmap.height.toFloat()
            val dstAspect = w.toFloat() / h.toFloat()
            val srcRect = if (srcAspect > dstAspect) {
                val cw = (backdropBitmap.height * dstAspect).toInt().coerceIn(1, backdropBitmap.width)
                val cx = ((backdropBitmap.width - cw) / 2).coerceAtLeast(0)
                android.graphics.Rect(cx, 0, cx + cw, backdropBitmap.height)
            } else {
                val ch = (backdropBitmap.width / dstAspect).toInt().coerceIn(1, backdropBitmap.height)
                val cy = ((backdropBitmap.height - ch) / 2).coerceAtLeast(0)
                android.graphics.Rect(0, cy, backdropBitmap.width, cy + ch)
            }
            canvas.drawBitmap(
                backdropBitmap,
                srcRect,
                RectF(0f, 0f, w.toFloat(), h.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        val multiplyMode = if (useMultiply) PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) else null
        val alphaInt = (wall.opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val imported = wall.customImagePath?.let { getImportedImageBitmap(it) }
        val patternSpec = wall.patternId?.let { id ->
            BuiltInCatalog.wallPatterns.firstOrNull { it.id == id }
        }

        if (imported != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = alphaInt
                xfermode = multiplyMode
            }
            canvas.drawBitmap(imported, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
        } else if (patternSpec != null) {
            val tile = getPatternTile(patternSpec, 192)
            val shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            val matrix = Matrix()
            val scale = (w / 6f) / tile.width.toFloat()
            matrix.setScale(scale, scale)
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
                alpha = alphaInt
                xfermode = multiplyMode
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyLightToColor(wall.colorArgb.toInt(), lightIntensity)
                alpha = alphaInt
                style = Paint.Style.FILL
                xfermode = multiplyMode
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }

        if (wall.eraserStrokes.isNotEmpty()) {
            val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                style = Paint.Style.FILL
            }
            wall.eraserStrokes.forEach { stroke ->
                val radiusPx = stroke.brushRadiusNorm * minOf(w, h)
                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    canvas.drawCircle(p.x * w, p.y * h, radiusPx, dotPaint)
                } else if (stroke.points.size > 1) {
                    eraserPaint.strokeWidth = radiusPx * 2f
                    val path = Path()
                    stroke.points.forEachIndexed { idx, pt ->
                        if (idx == 0) path.moveTo(pt.x * w, pt.y * h)
                        else path.lineTo(pt.x * w, pt.y * h)
                    }
                    canvas.drawPath(path, eraserPaint)
                }
            }
        }

        canvas.restoreToCount(layerId)
    }

    private fun applyLightToColor(argb: Int, lightIntensity: Float): Int {
        val factor = lightIntensity.coerceIn(0.45f, 1.25f)
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * factor).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
