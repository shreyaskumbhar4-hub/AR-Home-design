package com.example.arhomedecorator.render

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arhomedecorator.model.FurnitureMeshKind
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.RoomToolMode
import kotlin.math.hypot
import kotlin.math.roundToInt

private val DefaultStudioWallQuad = listOf(
    NormalizedPoint(0.08f, 0.12f),
    NormalizedPoint(0.92f, 0.12f),
    NormalizedPoint(0.92f, 0.58f),
    NormalizedPoint(0.08f, 0.58f)
)

private val DefaultPhotoWallQuad = listOf(
    NormalizedPoint(0.05f, 0.08f),
    NormalizedPoint(0.95f, 0.08f),
    NormalizedPoint(0.95f, 0.66f),
    NormalizedPoint(0.05f, 0.66f)
)

@Composable
fun RoomInteractiveOverlay(
    room: RoomDesign,
    selectedTool: RoomToolMode,
    selectedFurnitureId: String?,
    pendingManualCorners: List<NormalizedPoint>,
    eraserBrushSizeNorm: Float,
    showScaleCheck: Boolean,
    ambientLightIntensity: Float,
    isStudioPreview: Boolean,
    modifier: Modifier = Modifier,
    onAddManualCorner: (NormalizedPoint) -> Unit,
    onBeginEraser: (NormalizedPoint) -> Unit,
    onMoveEraser: (NormalizedPoint) -> Unit,
    onEndEraser: () -> Unit,
    onSelectWall: (String) -> Unit = {},
    onSelectFurniture: (String?) -> Unit,
    onBeginFurnitureTransform: () -> Unit,
    onMoveFurniture: (String, Float, Float) -> Unit,
    onRotateFurnitureDelta: (Float) -> Unit,
    onScaleFurnitureMultiplier: (Float) -> Unit,
    onEndFurnitureTransform: () -> Unit
) {
    val currentRoom by rememberUpdatedState(room)
    val currentTool by rememberUpdatedState(selectedTool)
    val currentSelectedId by rememberUpdatedState(selectedFurnitureId)

    var activeEraserCursor by remember { mutableStateOf<NormalizedPoint?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("room_canvas")
            .pointerInput(currentTool) {
                if (currentTool == RoomToolMode.MANUAL_WALL) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onAddManualCorner(NormalizedPoint(nx, ny))
                    }
                } else {
                    detectTapGestures { offset ->
                        val nx = offset.x / size.width.toFloat()
                        val ny = offset.y / size.height.toFloat()
                        val hit = findHitFurniture(currentRoom.furniture, nx, ny)
                        if (hit != null) {
                            onSelectFurniture(hit.instanceId)
                        } else {
                            onSelectFurniture(null)
                            if (currentRoom.walls.size > 1) {
                                val defaultQuad = if (!currentRoom.roomPhotoPath.isNullOrBlank()) {
                                    DefaultPhotoWallQuad
                                } else {
                                    DefaultStudioWallQuad
                                }
                                findHitWall(currentRoom.walls, nx, ny, defaultQuad)?.let { tappedWall ->
                                    onSelectWall(tappedWall.id)
                                }
                            }
                        }
                    }
                }
            }
            .pointerInput(currentTool, eraserBrushSizeNorm) {
                if (currentTool == RoomToolMode.ERASER) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val pt = NormalizedPoint(
                                (offset.x / size.width.toFloat()).coerceIn(0f, 1f),
                                (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                            )
                            activeEraserCursor = pt
                            onBeginEraser(pt)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = NormalizedPoint(
                                (change.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            )
                            activeEraserCursor = pt
                            onMoveEraser(pt)
                        },
                        onDragEnd = {
                            activeEraserCursor = null
                            onEndEraser()
                        },
                        onDragCancel = {
                            activeEraserCursor = null
                            onEndEraser()
                        }
                    )
                }
            }
            .pointerInput(currentTool, currentSelectedId) {
                if (currentTool != RoomToolMode.ERASER && currentTool != RoomToolMode.MANUAL_WALL) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var gestureStarted = false
                        var dragTargetId: String? = null
                        var cumulativePan = Offset.Zero
                        var cumulativeZoom = 1f
                        var cumulativeRotation = 0f

                        do {
                            val event = awaitPointerEvent()
                            val canceled = event.changes.any { it.isConsumed }
                            if (!canceled) {
                                val pan = event.calculatePan()
                                val zoom = event.calculateZoom()
                                val rotation = event.calculateRotation()
                                val centroid = event.calculateCentroid(useCurrent = false)

                                if (!gestureStarted) {
                                    cumulativePan += pan
                                    cumulativeZoom *= zoom
                                    cumulativeRotation += rotation
                                    val movedEnough = cumulativePan.getDistance() > touchSlop ||
                                        kotlin.math.abs(cumulativeZoom - 1f) > 0.04f ||
                                        kotlin.math.abs(cumulativeRotation) > 4f
                                    if (movedEnough && centroid != Offset.Unspecified) {
                                        val hitId = findHitFurniture(
                                            currentRoom.furniture,
                                            centroid.x / size.width.toFloat(),
                                            centroid.y / size.height.toFloat()
                                        )?.instanceId ?: currentSelectedId
                                        if (hitId != null) {
                                            gestureStarted = true
                                            dragTargetId = hitId
                                            onSelectFurniture(hitId)
                                            onBeginFurnitureTransform()
                                        }
                                    }
                                }

                                val activeId = dragTargetId
                                if (gestureStarted && activeId != null) {
                                    val item = currentRoom.furniture.firstOrNull { it.instanceId == activeId }
                                    if (item != null) {
                                        if (pan != Offset.Zero) {
                                            onMoveFurniture(
                                                activeId,
                                                item.normX + pan.x / size.width.toFloat(),
                                                item.normY + pan.y / size.height.toFloat()
                                            )
                                        }
                                        if (kotlin.math.abs(rotation) > 0.25f) {
                                            onRotateFurnitureDelta(rotation)
                                        }
                                        if (kotlin.math.abs(zoom - 1f) > 0.004f) {
                                            onScaleFurnitureMultiplier(zoom)
                                        }
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (gestureStarted) {
                            onEndFurnitureTransform()
                        }
                    }
                }
            }
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val roomPhotoBitmap = remember(room.roomPhotoPath, isStudioPreview) {
            if (isStudioPreview && !room.roomPhotoPath.isNullOrBlank()) {
                WallPatternGenerator.getRoomPhotoBitmap(room.roomPhotoPath)?.asImageBitmap()
            } else {
                null
            }
        }
        val hasRoomPhoto = roomPhotoBitmap != null
        val defaultQuad = if (hasRoomPhoto) DefaultPhotoWallQuad else DefaultStudioWallQuad
        val activeWallCorners = if (room.activeWall.manualCorners.size >= 3) {
            room.activeWall.manualCorners
        } else if (room.walls.indexOfFirst { it.id == room.activeWall.id } <= 0) {
            defaultQuad
        } else {
            emptyList()
        }

        val wallOverlayBitmap = remember(
            room.walls,
            room.roomPhotoPath,
            hasRoomPhoto,
            ambientLightIntensity,
            isStudioPreview,
            widthPx.toInt(),
            heightPx.toInt()
        ) {
            if (!isStudioPreview) null
            else {
                val bmpW = widthPx.toInt().coerceIn(240, 720)
                val bmpH = heightPx.toInt().coerceIn(240, 1280)
                WallPatternGenerator.renderWallsOverlayBitmap(
                    walls = room.walls,
                    width = bmpW,
                    height = bmpH,
                    defaultCorners = defaultQuad,
                    lightIntensity = ambientLightIntensity
                ).asImageBitmap()
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isStudioPreview) {
                if (roomPhotoBitmap != null) {
                    drawRoomPhotoCenterCrop(roomPhotoBitmap, ambientLightIntensity)
                } else {
                    drawStudioRoomBackdrop(ambientLightIntensity)
                }
                wallOverlayBitmap?.let { bmp ->
                    drawImage(
                        image = bmp,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt())
                    )
                }
                if (roomPhotoBitmap == null) {
                    drawStudioRoomTrim(corners = defaultQuad)
                }
                room.furniture.forEach { item ->
                    drawStudioFurniture(
                        item = item,
                        isSelected = item.instanceId == selectedFurnitureId,
                        lightIntensity = ambientLightIntensity
                    )
                }
            } else {
                // In AR mode, draw clean selection ring on selected item's projected floor location
                room.furniture.firstOrNull { it.instanceId == selectedFurnitureId }?.let { sel ->
                    val cx = sel.normX * size.width
                    val cy = sel.normY * size.height
                    drawCircle(
                        color = Color(0xFFE07A5F),
                        radius = 34.dp.toPx() * sel.scale,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }
            }

            // Draw N-point manual wall outline pins & preview polygon when editing or active
            if (selectedTool == RoomToolMode.MANUAL_WALL || pendingManualCorners.isNotEmpty()) {
                drawPendingManualCorners(pendingManualCorners)
            }
            if (activeWallCorners.size >= 3 &&
                (selectedTool == RoomToolMode.ERASER ||
                    (room.walls.size > 1 && selectedTool in listOf(RoomToolMode.WALL_PAINT, RoomToolMode.WALL_PATTERN, RoomToolMode.MANUAL_WALL)))
            ) {
                drawCompletedManualOutline(activeWallCorners)
            }

            // Draw live finger eraser brush ring
            activeEraserCursor?.let { pt ->
                val r = eraserBrushSizeNorm * minOf(size.width, size.height)
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = Offset(pt.x * size.width, pt.y * size.height),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Priority 2: Scale Check real-world width × height × depth badges
        if (showScaleCheck) {
            room.furniture.forEach { item ->
                val px = (item.normX * widthPx).roundToInt()
                val py = (item.normY * heightPx).roundToInt()
                Surface(
                    modifier = Modifier
                        .offset { IntOffset((px - 90).coerceIn(12, (widthPx - 210).toInt().coerceAtLeast(12)), (py - 125).coerceAtLeast(96)) }
                        .testTag("scale_badge_${item.catalogId}"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xD9161A1B),
                    tonalElevation = 4.dp
                ) {
                    Text(
                        text = "${item.name}\n${item.scaledWidthCm}W × ${item.scaledHeightCm}H × ${item.scaledDepthCm}D cm",
                        color = Color(0xFFFAF7F2),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun findHitFurniture(furniture: List<PlacedFurniture>, nx: Float, ny: Float): PlacedFurniture? {
    return furniture.lastOrNull { item ->
        val radius = 0.085f * item.scale.coerceIn(0.6f, 1.5f)
        hypot(item.normX - nx, item.normY - ny) <= radius
    }
}

private fun findHitWall(
    walls: List<com.example.arhomedecorator.model.WallSurfaceConfig>,
    nx: Float,
    ny: Float,
    defaultQuad: List<NormalizedPoint>
): com.example.arhomedecorator.model.WallSurfaceConfig? {
    for (idx in walls.indices.reversed()) {
        val w = walls[idx]
        val poly = when {
            w.manualCorners.size >= 3 -> w.manualCorners
            idx == 0 -> defaultQuad
            else -> emptyList()
        }
        if (poly.size >= 3 && isPointInPolygon(nx, ny, poly)) {
            return w
        }
    }
    return null
}

private fun isPointInPolygon(px: Float, py: Float, polygon: List<NormalizedPoint>): Boolean {
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersect = ((yi > py) != (yj > py)) &&
            (px < (xj - xi) * (py - yi) / ((yj - yi).takeIf { kotlin.math.abs(it) > 1e-6f } ?: 1e-6f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

private fun DrawScope.drawStudioRoomBackdrop(lightIntensity: Float) {
    val light = lightIntensity.coerceIn(0.35f, 1.25f)
    val ceilingColor = Color(
        red = (0.94f * light).coerceIn(0f, 1f),
        green = (0.92f * light).coerceIn(0f, 1f),
        blue = (0.89f * light).coerceIn(0f, 1f)
    )
    val sideWallColor = Color(
        red = (0.85f * light).coerceIn(0f, 1f),
        green = (0.82f * light).coerceIn(0f, 1f),
        blue = (0.77f * light).coerceIn(0f, 1f)
    )
    val baseWallColor = Color(
        red = (0.90f * light).coerceIn(0f, 1f),
        green = (0.88f * light).coerceIn(0f, 1f),
        blue = (0.84f * light).coerceIn(0f, 1f)
    )
    val floorLight = Color(
        red = (0.76f * light).coerceIn(0f, 1f),
        green = (0.64f * light).coerceIn(0f, 1f),
        blue = (0.50f * light).coerceIn(0f, 1f)
    )
    val floorDark = Color(
        red = (0.58f * light).coerceIn(0f, 1f),
        green = (0.47f * light).coerceIn(0f, 1f),
        blue = (0.35f * light).coerceIn(0f, 1f)
    )

    // Side walls & ceiling background
    drawRect(color = sideWallColor)
    val ceiling = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width * 0.92f, size.height * 0.12f)
        lineTo(size.width * 0.08f, size.height * 0.12f)
        close()
    }
    drawPath(ceiling, color = ceilingColor)

    // Base unpainted plaster wall behind the overlay
    drawRect(
        color = baseWallColor,
        topLeft = Offset(size.width * 0.08f, size.height * 0.12f),
        size = Size(size.width * 0.84f, size.height * 0.46f)
    )

    // Perspective hardwood floor
    val floor = Path().apply {
        moveTo(size.width * 0.08f, size.height * 0.58f)
        lineTo(size.width * 0.92f, size.height * 0.58f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(
        path = floor,
        brush = Brush.verticalGradient(
            colors = listOf(floorDark, floorLight),
            startY = size.height * 0.58f,
            endY = size.height
        )
    )

    // Perspective floor plank lines
    val plankPaintColor = Color(0x33382716)
    val topY = size.height * 0.58f
    val bottomY = size.height
    for (i in 0..8) {
        val t = i / 8f
        val topX = size.width * (0.08f + t * 0.84f)
        val botX = size.width * (t * 1.16f - 0.08f)
        drawLine(plankPaintColor, Offset(topX, topY), Offset(botX, bottomY), strokeWidth = 1.5f)
    }
    for (r in 1..4) {
        val ry = topY + (bottomY - topY) * (r / 5f)
        drawLine(plankPaintColor, Offset(0f, ry), Offset(size.width, ry), strokeWidth = 1.2f)
    }
}

private fun DrawScope.drawStudioRoomTrim(corners: List<NormalizedPoint>) {
    if (corners.size < 4) return
    val p = Path().apply {
        corners.forEachIndexed { idx, pt ->
            val x = pt.x * size.width
            val y = pt.y * size.height
            if (idx == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(p, color = Color(0x44000000), style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawStudioFurniture(
    item: PlacedFurniture,
    isSelected: Boolean,
    lightIntensity: Float
) {
    val cx = item.normX * size.width
    val cy = item.normY * size.height
    val scale = item.scale.coerceIn(0.45f, 2.0f)
    val pxPerCm = (minOf(size.width, size.height) / 360f) * scale
    val w = (item.baseWidthCm * pxPerCm).coerceIn(36f, size.width * 0.65f)
    val h = (item.baseHeightCm * pxPerCm).coerceIn(18f, size.height * 0.45f)
    val d = (item.baseDepthCm * pxPerCm * 0.42f).coerceIn(16f, 140f)

    val primary = shadeColor(Color(item.primaryColorArgb.toInt()), lightIntensity)
    val accent = shadeColor(Color(item.accentColorArgb.toInt()), lightIntensity)
    val shadow = Color(0x42000000)

    rotate(degrees = item.rotationDeg, pivot = Offset(cx, cy)) {
        // Floor contact shadow
        drawOval(
            color = shadow,
            topLeft = Offset(cx - w * 0.54f, cy - d * 0.25f),
            size = Size(w * 1.08f, d * 0.65f)
        )

        when (item.meshKind) {
            FurnitureMeshKind.AREA_RUG -> {
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - w * 0.5f, cy - d * 0.5f),
                    size = Size(w, d),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - w * 0.4f, cy - d * 0.38f),
                    size = Size(w * 0.8f, d * 0.76f),
                    style = Stroke(width = 3f)
                )
            }
            FurnitureMeshKind.FLOOR_LAMP, FurnitureMeshKind.TABLE_LAMP -> {
                drawOval(primary, Offset(cx - w * 0.3f, cy - 8f), Size(w * 0.6f, 16f))
                drawLine(primary, Offset(cx, cy), Offset(cx, cy - h * 0.75f), strokeWidth = 5f)
                val shadeTop = cy - h
                val shade = Path().apply {
                    moveTo(cx - w * 0.28f, shadeTop)
                    lineTo(cx + w * 0.28f, shadeTop)
                    lineTo(cx + w * 0.42f, shadeTop + h * 0.25f)
                    lineTo(cx - w * 0.42f, shadeTop + h * 0.25f)
                    close()
                }
                drawPath(shade, color = accent)
            }
            FurnitureMeshKind.POTTED_PLANT -> {
                drawRoundRect(accent, Offset(cx - w * 0.26f, cy - h * 0.34f), Size(w * 0.52f, h * 0.34f), CornerRadius(8f, 8f))
                drawCircle(primary, radius = w * 0.40f, center = Offset(cx, cy - h * 0.64f))
                drawCircle(primary.copy(alpha = 0.85f), radius = w * 0.28f, center = Offset(cx - w * 0.22f, cy - h * 0.78f))
                drawCircle(primary.copy(alpha = 0.85f), radius = w * 0.26f, center = Offset(cx + w * 0.22f, cy - h * 0.76f))
            }
            FurnitureMeshKind.SOFA, FurnitureMeshKind.ARMCHAIR, FurnitureMeshKind.BED_FRAME -> {
                // Legs
                drawLine(accent, Offset(cx - w * 0.4f, cy - 6f), Offset(cx - w * 0.4f, cy + 4f), strokeWidth = 5f)
                drawLine(accent, Offset(cx + w * 0.4f, cy - 6f), Offset(cx + w * 0.4f, cy + 4f), strokeWidth = 5f)
                // Backrest
                drawRoundRect(
                    color = primary.copy(alpha = 0.92f),
                    topLeft = Offset(cx - w * 0.48f, cy - h),
                    size = Size(w * 0.96f, h * 0.64f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Seat / Mattress
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - w * 0.5f, cy - h * 0.48f),
                    size = Size(w, h * 0.42f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0x28000000),
                    topLeft = Offset(cx - w * 0.5f, cy - h * 0.48f),
                    size = Size(w, h * 0.42f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2f)
                )
            }
            FurnitureMeshKind.COFFEE_TABLE, FurnitureMeshKind.DINING_TABLE, FurnitureMeshKind.SIDE_TABLE -> {
                drawLine(accent, Offset(cx - w * 0.36f, cy - h * 0.8f), Offset(cx - w * 0.36f, cy), strokeWidth = 5f)
                drawLine(accent, Offset(cx + w * 0.36f, cy - h * 0.8f), Offset(cx + w * 0.36f, cy), strokeWidth = 5f)
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - w * 0.5f, cy - h),
                    size = Size(w, h * 0.24f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
            else -> {
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - w * 0.5f, cy - h),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - w * 0.44f, cy - h * 0.90f),
                    size = Size(w * 0.88f, h * 0.80f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        if (isSelected) {
            drawRoundRect(
                color = Color(0xFFE07A5F),
                topLeft = Offset(cx - w * 0.56f, cy - h - 8f),
                size = Size(w * 1.12f, h + 18f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))
                )
            )
        }
    }
}

private fun DrawScope.drawPendingManualCorners(points: List<NormalizedPoint>) {
    if (points.isEmpty()) return
    val path = Path()
    points.forEachIndexed { idx, pt ->
        val x = pt.x * size.width
        val y = pt.y * size.height
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (points.size >= 3) {
        path.close()
        drawPath(
            path = path,
            color = Color(0x36E07A5F)
        )
    }
    drawPath(
        path = path,
        color = Color(0xFFE07A5F),
        style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
    )
    points.forEachIndexed { idx, pt ->
        val center = Offset(pt.x * size.width, pt.y * size.height)
        if (idx == 0) {
            drawCircle(Color(0x66E07A5F), radius = 14.dp.toPx(), center = center)
        }
        drawCircle(Color.White, radius = 9.dp.toPx(), center = center)
        drawCircle(
            if (idx == 0) Color(0xFF4A6B5D) else Color(0xFFC85A32),
            radius = 6.dp.toPx(),
            center = center
        )
    }
}

private fun DrawScope.drawCompletedManualOutline(points: List<NormalizedPoint>) {
    val path = Path()
    points.forEachIndexed { idx, pt ->
        val x = pt.x * size.width
        val y = pt.y * size.height
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        color = Color(0xAAFFFFFF),
        style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    )
}

private fun shadeColor(color: Color, lightIntensity: Float): Color {
    val factor = lightIntensity.coerceIn(0.45f, 1.25f)
    return Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}

private fun DrawScope.drawRoomPhotoCenterCrop(
    image: ImageBitmap,
    lightIntensity: Float
) {
    val srcW = image.width.toFloat()
    val srcH = image.height.toFloat()
    val dstW = size.width
    val dstH = size.height
    if (srcW <= 0f || srcH <= 0f || dstW <= 0f || dstH <= 0f) return

    val srcAspect = srcW / srcH
    val dstAspect = dstW / dstH
    val cropW: Int
    val cropH: Int
    val cropX: Int
    val cropY: Int
    if (srcAspect > dstAspect) {
        cropH = image.height
        cropW = (image.height * dstAspect).roundToInt().coerceIn(1, image.width)
        cropX = ((image.width - cropW) / 2).coerceAtLeast(0)
        cropY = 0
    } else {
        cropW = image.width
        cropH = (image.width / dstAspect).roundToInt().coerceIn(1, image.height)
        cropX = 0
        cropY = ((image.height - cropH) / 2).coerceAtLeast(0)
    }

    drawImage(
        image = image,
        srcOffset = IntOffset(cropX, cropY),
        srcSize = IntSize(cropW, cropH),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1))
    )

    val light = lightIntensity.coerceIn(0.35f, 1.35f)
    if (light < 0.96f) {
        drawRect(color = Color.Black.copy(alpha = ((1f - light) * 0.45f).coerceIn(0f, 0.45f)))
    } else if (light > 1.04f) {
        drawRect(color = Color.White.copy(alpha = ((light - 1f) * 0.18f).coerceIn(0f, 0.18f)))
    }
}

/** Captures an offscreen snapshot Bitmap of the Studio Preview or Wall Photo room for Snapshot & Share. */
fun renderStudioRoomToBitmap(
    room: RoomDesign,
    ambientLightIntensity: Float,
    showScaleCheck: Boolean,
    width: Int = 1080,
    height: Int = 1920
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val light = ambientLightIntensity.coerceIn(0.4f, 1.25f)

    val roomPhoto = room.roomPhotoPath?.takeIf { it.isNotBlank() }?.let {
        WallPatternGenerator.getRoomPhotoBitmap(it)
    }
    if (roomPhoto != null && roomPhoto.width > 0 && roomPhoto.height > 0) {
        val srcAspect = roomPhoto.width.toFloat() / roomPhoto.height.toFloat()
        val dstAspect = width.toFloat() / height.toFloat()
        val srcRect = if (srcAspect > dstAspect) {
            val cw = (roomPhoto.height * dstAspect).roundToInt().coerceIn(1, roomPhoto.width)
            val cx = ((roomPhoto.width - cw) / 2).coerceAtLeast(0)
            android.graphics.Rect(cx, 0, cx + cw, roomPhoto.height)
        } else {
            val ch = (roomPhoto.width / dstAspect).roundToInt().coerceIn(1, roomPhoto.height)
            val cy = ((roomPhoto.height - ch) / 2).coerceAtLeast(0)
            android.graphics.Rect(0, cy, roomPhoto.width, cy + ch)
        }
        val dstRect = android.graphics.Rect(0, 0, width, height)
        canvas.drawBitmap(
            roomPhoto,
            srcRect,
            dstRect,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        if (light < 0.96f) {
            val darkPaint = Paint().apply {
                color = android.graphics.Color.argb(((1f - light) * 0.45f * 255).toInt().coerceIn(0, 120), 0, 0, 0)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), darkPaint)
        } else if (light > 1.04f) {
            val brightPaint = Paint().apply {
                color = android.graphics.Color.argb(((light - 1f) * 0.18f * 255).toInt().coerceIn(0, 60), 255, 255, 255)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), brightPaint)
        }
    } else {
        // Backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(
                (224 * light).toInt().coerceIn(0, 255),
                (218 * light).toInt().coerceIn(0, 255),
                (207 * light).toInt().coerceIn(0, 255)
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Floor
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(
                (176 * light).toInt().coerceIn(0, 255),
                (145 * light).toInt().coerceIn(0, 255),
                (112 * light).toInt().coerceIn(0, 255)
            )
        }
        val floorPath = AndroidPath().apply {
            moveTo(width * 0.08f, height * 0.58f)
            lineTo(width * 0.92f, height * 0.58f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        canvas.drawPath(floorPath, floorPaint)
    }

    // Wall finishes + erasers for all walls in the room
    val defaultQuad = if (roomPhoto != null) DefaultPhotoWallQuad else DefaultStudioWallQuad
    val wallBmp = WallPatternGenerator.renderWallsOverlayBitmap(
        walls = room.walls,
        width = width,
        height = height,
        defaultCorners = defaultQuad,
        lightIntensity = ambientLightIntensity
    )
    canvas.drawBitmap(wallBmp, 0f, 0f, null)
    wallBmp.recycle()

    // Furniture
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val labelBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xD9161A1B.toInt() }
    val labelText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFAF7F2.toInt()
        textSize = 26f
    }
    room.furniture.forEach { item ->
        val cx = item.normX * width
        val cy = item.normY * height
        val pxPerCm = (minOf(width, height) / 360f) * item.scale
        val fw = (item.baseWidthCm * pxPerCm).coerceIn(60f, width * 0.6f)
        val fh = (item.baseHeightCm * pxPerCm).coerceIn(30f, height * 0.4f)
        boxPaint.color = item.primaryColorArgb.toInt()
        canvas.save()
        canvas.rotate(item.rotationDeg, cx, cy)
        canvas.drawRoundRect(cx - fw * 0.5f, cy - fh, cx + fw * 0.5f, cy, 18f, 18f, boxPaint)
        canvas.restore()

        if (showScaleCheck) {
            val text = "${item.name}: ${item.scaledWidthCm}×${item.scaledHeightCm} cm"
            val tw = labelText.measureText(text)
            canvas.drawRoundRect(cx - tw * 0.5f - 16f, cy - fh - 56f, cx + tw * 0.5f + 16f, cy - fh - 12f, 12f, 12f, labelBg)
            canvas.drawText(text, cx - tw * 0.5f, cy - fh - 26f, labelText)
        }
    }
    return bmp
}
