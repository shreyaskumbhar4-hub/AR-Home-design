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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.model.FurnitureMeshKind
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.RoomToolMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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
    beforeAfterSplit: Float? = null,
    snapWallEdges: Boolean = true,
    photoBlendRealistic: Boolean = true,
    modifier: Modifier = Modifier,
    onAddManualCorner: (NormalizedPoint) -> Unit,
    onBeginEraser: (NormalizedPoint) -> Unit,
    onMoveEraser: (NormalizedPoint) -> Unit,
    onEndEraser: () -> Unit,
    onBeforeAfterSplitChange: (Float) -> Unit = {},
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
    val currentPendingCorners by rememberUpdatedState(pendingManualCorners)
    val currentSnapEnabled by rememberUpdatedState(snapWallEdges)
    val currentSplit by rememberUpdatedState(beforeAfterSplit)

    var activeEraserCursor by remember { mutableStateOf<NormalizedPoint?>(null) }
    var activeLoupeCorner by remember { mutableStateOf<Pair<NormalizedPoint, String?>?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("room_canvas")
            .pointerInput(currentTool, currentSnapEnabled, currentSplit) {
                if (currentTool == RoomToolMode.MANUAL_WALL) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var latest = NormalizedPoint(
                            (down.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                            (down.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        )
                        var snapped = snapManualCornerPoint(latest, currentPendingCorners, currentSnapEnabled)
                        activeLoupeCorner = snapped
                        do {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                latest = NormalizedPoint(
                                    (active.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                    (active.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                )
                                snapped = snapManualCornerPoint(latest, currentPendingCorners, currentSnapEnabled)
                                activeLoupeCorner = snapped
                                active.consume()
                            }
                        } while (event.changes.any { it.pressed })
                        activeLoupeCorner = null
                        onAddManualCorner(snapped.first)
                    }
                } else {
                    detectTapGestures { offset ->
                        val nx = offset.x / size.width.toFloat()
                        val ny = offset.y / size.height.toFloat()
                        val hit = findHitFurniture(currentRoom.furniture, nx, ny, size.width.toFloat(), size.height.toFloat())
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
            .pointerInput(currentSplit) {
                val split = currentSplit
                if (split != null) {
                    detectDragGestures { change, _ ->
                        val nx = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                        if (abs(nx - (currentSplit ?: 0.5f)) < 0.16f) {
                            change.consume()
                            onBeforeAfterSplitChange(nx)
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
                                            centroid.y / size.height.toFloat(),
                                            size.width.toFloat(),
                                            size.height.toFloat()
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

        val roomPhotoRaw = remember(room.roomPhotoPath, isStudioPreview) {
            if (isStudioPreview && !room.roomPhotoPath.isNullOrBlank()) {
                WallPatternGenerator.getRoomPhotoBitmap(room.roomPhotoPath)
            } else {
                null
            }
        }
        val roomPhotoBitmap = remember(roomPhotoRaw) { roomPhotoRaw?.asImageBitmap() }
        val hasRoomPhoto = roomPhotoBitmap != null
        val defaultQuad = if (hasRoomPhoto) DefaultPhotoWallQuad else DefaultStudioWallQuad
        val activeWallCorners = if (room.activeWall.manualCorners.size >= 3) {
            room.activeWall.manualCorners
        } else if (room.walls.indexOfFirst { it.id == room.activeWall.id } <= 0) {
            defaultQuad
        } else {
            emptyList()
        }

        val overlappingIds = remember(room.furniture) {
            BuiltInCatalog.detectFurnitureOverlaps(room.furniture)
        }

        val wallOverlayBitmap = remember(
            room.walls,
            room.roomPhotoPath,
            hasRoomPhoto,
            photoBlendRealistic,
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
                    lightIntensity = ambientLightIntensity,
                    backdropBitmap = if (photoBlendRealistic) roomPhotoRaw else null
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
                val splitX = beforeAfterSplit?.let { size.width * it } ?: 0f
                clipRect(left = splitX, top = 0f, right = size.width, bottom = size.height) {
                    wallOverlayBitmap?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
                        )
                    }
                    if (roomPhotoBitmap == null) {
                        drawStudioRoomTrim(corners = defaultQuad)
                    }
                    room.furniture
                        .sortedBy { it.normY }
                        .forEach { item ->
                            drawStudioFurniture3D(
                                item = item,
                                isSelected = item.instanceId == selectedFurnitureId,
                                isOverlapping = item.instanceId in overlappingIds,
                                showClearanceRing = showScaleCheck,
                                floorPitchDeg = room.floorPitchDeg,
                                lightIntensity = ambientLightIntensity
                            )
                        }
                }
                if (beforeAfterSplit != null) {
                    drawLine(
                        color = Color.White,
                        start = Offset(splitX, 0f),
                        end = Offset(splitX, size.height),
                        strokeWidth = 2.5.dp.toPx()
                    )
                    drawCircle(
                        color = Color(0xFFE07A5F),
                        radius = 14.dp.toPx(),
                        center = Offset(splitX, size.height * 0.48f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 14.dp.toPx(),
                        center = Offset(splitX, size.height * 0.48f),
                        style = Stroke(width = 2.dp.toPx())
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
            activeLoupeCorner?.let { (pt, snapLabel) ->
                drawWallMagnifierLoupe(
                    point = pt,
                    previousPoints = pendingManualCorners,
                    hasSnap = snapLabel != null
                )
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
                val depthScale = computeDepthScale(item.normY)
                val pxPerMeter = (minOf(widthPx, heightPx) / 3.2f) * depthScale
                val liftPx = (item.elevationCm / 100f) * pxPerMeter
                val px = (item.normX * widthPx).roundToInt()
                val py = (item.normY * heightPx - liftPx).roundToInt()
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

private fun computeDepthScale(normY: Float): Float =
    0.68f + (normY - 0.36f).coerceIn(0f, 0.54f) * 0.85f

private fun findHitFurniture(
    furniture: List<PlacedFurniture>,
    nx: Float,
    ny: Float,
    viewWidthPx: Float,
    viewHeightPx: Float
): PlacedFurniture? {
    val minDim = minOf(viewWidthPx, viewHeightPx).coerceAtLeast(1f)
    val safeH = viewHeightPx.coerceAtLeast(1f)
    return furniture.lastOrNull { item ->
        val depthScale = computeDepthScale(item.normY)
        val pxPerMeter = (minDim / 3.2f) * depthScale
        val liftNormY = ((item.elevationCm / 100f) * pxPerMeter) / safeH
        val bodyCenterLiftNormY = ((item.baseHeightCm / 200f) * item.scale * pxPerMeter) / safeH
        val radius = (0.095f * item.scale * depthScale).coerceIn(0.065f, 0.16f)
        val distFloor = hypot(item.normX - nx, item.normY - ny)
        val distBody = hypot(item.normX - nx, (item.normY - liftNormY - bodyCenterLiftNormY) - ny)
        minOf(distFloor, distBody) <= radius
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

    // Baseboard molding + corner ambient occlusion for realistic architectural depth
    val aoDark = Color(0x281B1410)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(aoDark, Color.Transparent),
            startX = size.width * 0.08f,
            endX = size.width * 0.14f
        ),
        topLeft = Offset(size.width * 0.08f, size.height * 0.12f),
        size = Size(size.width * 0.06f, size.height * 0.46f)
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, aoDark),
            startX = size.width * 0.86f,
            endX = size.width * 0.92f
        ),
        topLeft = Offset(size.width * 0.86f, size.height * 0.12f),
        size = Size(size.width * 0.06f, size.height * 0.46f)
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x221B1410), Color.Transparent),
            startY = size.height * 0.12f,
            endY = size.height * 0.17f
        ),
        topLeft = Offset(size.width * 0.08f, size.height * 0.12f),
        size = Size(size.width * 0.84f, size.height * 0.05f)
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

    // Soft window floor sheen
    drawPath(
        path = floor,
        brush = Brush.radialGradient(
            colors = listOf(Color(0x26FFF6E8), Color.Transparent),
            center = Offset(size.width * 0.45f, size.height * 0.74f),
            radius = size.width * 0.45f
        )
    )

    // Architectural baseboard trim along back wall/floor seam
    val baseboardTop = size.height * 0.562f
    val baseboardHeight = size.height * 0.018f
    drawRect(
        color = Color(
            red = (0.95f * light).coerceIn(0f, 1f),
            green = (0.93f * light).coerceIn(0f, 1f),
            blue = (0.89f * light).coerceIn(0f, 1f)
        ),
        topLeft = Offset(size.width * 0.08f, baseboardTop),
        size = Size(size.width * 0.84f, baseboardHeight)
    )
    drawLine(
        color = Color(0x36000000),
        start = Offset(size.width * 0.08f, size.height * 0.58f),
        end = Offset(size.width * 0.92f, size.height * 0.58f),
        strokeWidth = 3f
    )

    // Perspective floor plank lines
    val plankPaintColor = Color(0x2E382716)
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

private data class ProjectedTriangle(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val depthZ: Float,
    val argb: Int
)

private fun projectFurnitureMesh(
    item: PlacedFurniture,
    canvasWidth: Float,
    canvasHeight: Float,
    floorPitchDeg: Float,
    lightIntensity: Float
): List<ProjectedTriangle> {
    val scale = item.scale.coerceIn(0.45f, 2.0f)
    val depthScale = computeDepthScale(item.normY)
    val minDim = minOf(canvasWidth, canvasHeight)
    val pxPerMeter = (minDim / 3.2f) * depthScale
    val floorCx = item.normX * canvasWidth
    val floorCy = item.normY * canvasHeight
    val liftPx = (item.elevationCm / 100f) * pxPerMeter
    val anchorY = floorCy - liftPx

    val wM = (item.baseWidthCm / 100f) * scale
    val hM = (item.baseHeightCm / 100f) * scale
    val dM = (item.baseDepthCm / 100f) * scale

    val mesh = FurnitureMeshFactory.buildMesh(
        kind = item.meshKind,
        widthM = wM,
        heightM = hM,
        depthM = dM,
        primaryArgb = item.primaryColorArgb,
        accentArgb = item.accentColorArgb
    )

    val yawRad = Math.toRadians(item.rotationDeg.toDouble()).toFloat()
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val pitchRad = Math.toRadians((16.0 + floorPitchDeg - item.tiltDeg).coerceIn(-35.0, 60.0)).toFloat()
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    val focal = 4.2f
    val ambient = lightIntensity.coerceIn(0.35f, 1.35f)
    // Key window light from upper-left-front + camera-aligned half vector for Blinn-Phong specular
    val lx = -0.36f
    val ly = 0.78f
    val lz = 0.51f
    val hxRaw = lx
    val hyRaw = ly
    val hzRaw = lz + 1f
    val hLen = sqrt(hxRaw * hxRaw + hyRaw * hyRaw + hzRaw * hzRaw).coerceAtLeast(1e-4f)
    val hx = hxRaw / hLen
    val hy = hyRaw / hLen
    val hz = hzRaw / hLen

    val triCount = mesh.vertexCount / 3
    val projected = ArrayList<ProjectedTriangle>(triCount)
    val pos = mesh.positions
    val nrm = mesh.normals
    val col = mesh.colors

    var i = 0
    while (i + 8 < pos.size) {
        // Transform face normal first for back-face culling + realistic directional/specular lighting
        val rnx = nrm[i] * cosY + nrm[i + 2] * sinY
        val rny = nrm[i + 1]
        val rnz = -nrm[i] * sinY + nrm[i + 2] * cosY

        val cnx = rnx
        val cny = rny * cosP - rnz * sinP
        val cnz = rny * sinP + rnz * cosP

        if (cnz >= -0.02f) {
            // Vertex 0
            val rx0 = pos[i] * cosY + pos[i + 2] * sinY
            val ry0 = pos[i + 1]
            val rz0 = -pos[i] * sinY + pos[i + 2] * cosY
            val y0p = ry0 * cosP - rz0 * sinP
            val z0p = ry0 * sinP + rz0 * cosP
            val p0 = focal / (focal - z0p).coerceAtLeast(0.65f)
            val sx0 = floorCx + rx0 * p0 * pxPerMeter
            val sy0 = anchorY - y0p * p0 * pxPerMeter

            // Vertex 1
            val rx1 = pos[i + 3] * cosY + pos[i + 5] * sinY
            val ry1 = pos[i + 4]
            val rz1 = -pos[i + 3] * sinY + pos[i + 5] * cosY
            val y1p = ry1 * cosP - rz1 * sinP
            val z1p = ry1 * sinP + rz1 * cosP
            val p1 = focal / (focal - z1p).coerceAtLeast(0.65f)
            val sx1 = floorCx + rx1 * p1 * pxPerMeter
            val sy1 = anchorY - y1p * p1 * pxPerMeter

            // Vertex 2
            val rx2 = pos[i + 6] * cosY + pos[i + 8] * sinY
            val ry2 = pos[i + 7]
            val rz2 = -pos[i + 6] * sinY + pos[i + 8] * cosY
            val y2p = ry2 * cosP - rz2 * sinP
            val z2p = ry2 * sinP + rz2 * cosP
            val p2 = focal / (focal - z2p).coerceAtLeast(0.65f)
            val sx2 = floorCx + rx2 * p2 * pxPerMeter
            val sy2 = anchorY - y2p * p2 * pxPerMeter

            val diff = max(0f, cnx * lx + cny * ly + cnz * lz)
            val hemi = 0.54f + 0.46f * cny
            val spec = max(0f, cnx * hx + cny * hy + cnz * hz).pow(18f) * 0.22f
            val shade = ((0.30f + 0.28f * hemi + 0.56f * diff) * ambient).coerceIn(0.22f, 1.32f)

            val r = (col[i] * shade + spec * ambient).coerceIn(0f, 1f)
            val g = (col[i + 1] * shade + spec * ambient).coerceIn(0f, 1f)
            val b = (col[i + 2] * shade + spec * ambient).coerceIn(0f, 1f)

            val argb = (0xFF shl 24) or
                ((r * 255f).roundToInt().coerceIn(0, 255) shl 16) or
                ((g * 255f).roundToInt().coerceIn(0, 255) shl 8) or
                (b * 255f).roundToInt().coerceIn(0, 255)

            projected.add(
                ProjectedTriangle(
                    x0 = sx0, y0 = sy0,
                    x1 = sx1, y1 = sy1,
                    x2 = sx2, y2 = sy2,
                    depthZ = (z0p + z1p + z2p) / 3f,
                    argb = argb
                )
            )
        }
        i += 9
    }

    projected.sortBy { it.depthZ }
    return projected
}

private fun DrawScope.drawStudioFurniture3D(
    item: PlacedFurniture,
    isSelected: Boolean,
    isOverlapping: Boolean,
    showClearanceRing: Boolean,
    floorPitchDeg: Float,
    lightIntensity: Float
) {
    val depthScale = computeDepthScale(item.normY)
    val scale = item.scale.coerceIn(0.45f, 2.0f)
    val pxPerMeter = (minOf(size.width, size.height) / 3.2f) * depthScale
    val floorCx = item.normX * size.width
    val floorCy = item.normY * size.height
    val liftPx = (item.elevationCm / 100f) * pxPerMeter

    val footprintW = ((item.baseWidthCm / 100f) * scale * pxPerMeter).coerceIn(28f, size.width * 0.72f)
    val footprintD = ((item.baseDepthCm / 100f) * scale * pxPerMeter * 0.56f).coerceIn(18f, size.height * 0.35f)
    val elevNorm = (item.elevationCm / 150f).coerceIn(0f, 1f)
    val shadowSpread = 1f + elevNorm * 0.25f
    val shadowOffsetX = liftPx * 0.22f
    val shadowOffsetY = liftPx * 0.08f

    // Multi-layered soft ambient + directional cast floor shadow
    rotate(degrees = -item.rotationDeg, pivot = Offset(floorCx, floorCy)) {
        drawOval(
            color = Color(0x1E000000).copy(alpha = 0.14f * (1f - elevNorm * 0.45f)),
            topLeft = Offset(
                floorCx - footprintW * 0.62f * shadowSpread + shadowOffsetX,
                floorCy - footprintD * 0.42f * shadowSpread + shadowOffsetY
            ),
            size = Size(footprintW * 1.24f * shadowSpread, footprintD * 0.88f * shadowSpread)
        )
        drawOval(
            color = Color(0x40000000).copy(alpha = 0.34f * (1f - elevNorm * 0.58f)),
            topLeft = Offset(
                floorCx - footprintW * 0.48f * shadowSpread + shadowOffsetX * 0.5f,
                floorCy - footprintD * 0.30f * shadowSpread + shadowOffsetY * 0.5f
            ),
            size = Size(footprintW * 0.96f * shadowSpread, footprintD * 0.64f * shadowSpread)
        )
    }

    // Subtle vertical height tether when elevated in 3D space
    if (liftPx > 6f) {
        drawLine(
            color = if (isSelected) Color(0xCCE07A5F) else Color(0x55FAF7F2),
            start = Offset(floorCx, floorCy),
            end = Offset(floorCx, floorCy - liftPx),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )
        drawCircle(
            color = Color(0x88FAF7F2),
            radius = 4.dp.toPx(),
            center = Offset(floorCx, floorCy)
        )
    }

    // Warm realistic lamp glow halo behind/around lit shades
    if (item.meshKind == FurnitureMeshKind.FLOOR_LAMP || item.meshKind == FurnitureMeshKind.TABLE_LAMP) {
        val lampGlowY = floorCy - liftPx - ((item.baseHeightCm / 100f) * scale * pxPerMeter * 0.84f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x48FFE5A8), Color.Transparent),
                center = Offset(floorCx, lampGlowY),
                radius = footprintW * 1.4f
            ),
            radius = footprintW * 1.4f,
            center = Offset(floorCx, lampGlowY)
        )
    }

    // Perspective 3D selection / clearance warning ring on the floor footprint
    if (isSelected || (isOverlapping && showClearanceRing)) {
        val ringColor = if (isOverlapping) Color(0xFFFF6E52) else Color(0xFFE07A5F)
        rotate(degrees = -item.rotationDeg, pivot = Offset(floorCx, floorCy)) {
            drawOval(
                color = ringColor,
                topLeft = Offset(floorCx - footprintW * 0.60f, floorCy - footprintD * 0.55f),
                size = Size(footprintW * 1.20f, footprintD * 1.10f),
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))
                )
            )
        }
    }

    // Render painter-sorted 3D shaded triangles
    val triangles = projectFurnitureMesh(
        item = item,
        canvasWidth = size.width,
        canvasHeight = size.height,
        floorPitchDeg = floorPitchDeg,
        lightIntensity = lightIntensity
    )
    val triPath = Path()
    triangles.forEach { tri ->
        triPath.reset()
        triPath.moveTo(tri.x0, tri.y0)
        triPath.lineTo(tri.x1, tri.y1)
        triPath.lineTo(tri.x2, tri.y2)
        triPath.close()
        val fillColor = Color(tri.argb)
        drawPath(path = triPath, color = fillColor)
        drawPath(path = triPath, color = fillColor, style = Stroke(width = 0.7f))
    }
}

fun snapManualCornerPoint(
    raw: NormalizedPoint,
    previousCorners: List<NormalizedPoint>,
    enabled: Boolean
): Pair<NormalizedPoint, String?> {
    if (!enabled) return raw to null
    var x = raw.x.coerceIn(0.02f, 0.98f)
    var y = raw.y.coerceIn(0.04f, 0.92f)
    var label: String? = null
    val edgeGuidesX = listOf(0.05f, 0.08f, 0.50f, 0.92f, 0.95f)
    val edgeGuidesY = listOf(0.08f, 0.12f, 0.58f, 0.66f)
    val threshold = 0.026f

    previousCorners.lastOrNull()?.let { prev ->
        if (abs(x - prev.x) < threshold) {
            x = prev.x
            label = "90° Snap"
        }
        if (abs(y - prev.y) < threshold) {
            y = prev.y
            label = "90° Snap"
        }
    }
    if (label == null) {
        edgeGuidesX.firstOrNull { abs(x - it) < threshold }?.let {
            x = it
            label = "Edge Snap"
        }
        edgeGuidesY.firstOrNull { abs(y - it) < threshold }?.let {
            y = it
            label = "Edge Snap"
        }
    }
    return NormalizedPoint(x, y) to label
}

private fun DrawScope.drawWallMagnifierLoupe(
    point: NormalizedPoint,
    previousPoints: List<NormalizedPoint>,
    hasSnap: Boolean
) {
    val px = point.x * size.width
    val py = point.y * size.height
    val radius = 44.dp.toPx()
    val cx = px.coerceIn(radius + 12f, size.width - radius - 12f)
    val cy = (py - radius * 1.9f).coerceAtLeast(radius + 18f)

    drawCircle(color = Color(0xEC161A1B), radius = radius, center = Offset(cx, cy))
    clipRect(left = cx - radius, top = cy - radius, right = cx + radius, bottom = cy + radius) {
        // Crosshair
        drawLine(Color(0x55FAF7F2), Offset(cx - radius, cy), Offset(cx + radius, cy), strokeWidth = 1.5f)
        drawLine(Color(0x55FAF7F2), Offset(cx, cy - radius), Offset(cx, cy + radius), strokeWidth = 1.5f)
        // Zoomed segment from previous corner
        previousPoints.lastOrNull()?.let { prev ->
            val dx = (prev.x * size.width - px) * 2.2f
            val dy = (prev.y * size.height - py) * 2.2f
            drawLine(
                color = Color(0xFFE07A5F),
                start = Offset(cx + dx, cy + dy),
                end = Offset(cx, cy),
                strokeWidth = 3f
            )
        }
        drawCircle(
            color = if (hasSnap) Color(0xFF6BCB77) else Color(0xFFE07A5F),
            radius = 5.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
    drawCircle(
        color = if (hasSnap) Color(0xFF6BCB77) else Color.White,
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5.dp.toPx())
    )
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

        // Architectural baseboard along back wall seam
        val baseboardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(
                (242 * light).toInt().coerceIn(0, 255),
                (237 * light).toInt().coerceIn(0, 255),
                (226 * light).toInt().coerceIn(0, 255)
            )
        }
        canvas.drawRect(width * 0.08f, height * 0.562f, width * 0.92f, height * 0.58f, baseboardPaint)
    }

    // Wall finishes + erasers for all walls in the room
    val defaultQuad = if (roomPhoto != null) DefaultPhotoWallQuad else DefaultStudioWallQuad
    val wallBmp = WallPatternGenerator.renderWallsOverlayBitmap(
        walls = room.walls,
        width = width,
        height = height,
        defaultCorners = defaultQuad,
        lightIntensity = ambientLightIntensity,
        backdropBitmap = roomPhoto
    )
    canvas.drawBitmap(wallBmp, 0f, 0f, null)
    wallBmp.recycle()

    // Realistic 3D Perspective Furniture + Floor Shadows
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeWidth = 0.8f
    }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val triPath = AndroidPath()
    val labelBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xD9161A1B.toInt() }
    val labelText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFAF7F2.toInt()
        textSize = 26f
    }
    val minDim = minOf(width, height).toFloat()
    room.furniture.sortedBy { it.normY }.forEach { item ->
        val depthScale = computeDepthScale(item.normY)
        val pxPerMeter = (minDim / 3.2f) * depthScale
        val floorCx = item.normX * width
        val floorCy = item.normY * height
        val liftPx = (item.elevationCm / 100f) * pxPerMeter
        val fw = ((item.baseWidthCm / 100f) * item.scale * pxPerMeter).coerceIn(40f, width * 0.7f)
        val fd = ((item.baseDepthCm / 100f) * item.scale * pxPerMeter * 0.56f).coerceIn(24f, height * 0.35f)
        val fh = ((item.baseHeightCm / 100f) * item.scale * pxPerMeter).coerceIn(30f, height * 0.5f)

        val elevNorm = (item.elevationCm / 150f).coerceIn(0f, 1f)
        val spread = 1f + elevNorm * 0.25f
        shadowPaint.color = android.graphics.Color.argb((84 * (1f - elevNorm * 0.55f)).toInt(), 0, 0, 0)
        canvas.save()
        canvas.rotate(-item.rotationDeg, floorCx, floorCy)
        canvas.drawOval(
            floorCx - fw * 0.50f * spread + liftPx * 0.14f,
            floorCy - fd * 0.30f * spread + liftPx * 0.05f,
            floorCx + fw * 0.50f * spread + liftPx * 0.14f,
            floorCy + fd * 0.34f * spread + liftPx * 0.05f,
            shadowPaint
        )
        canvas.restore()

        val triangles = projectFurnitureMesh(
            item = item,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
            floorPitchDeg = room.floorPitchDeg,
            lightIntensity = ambientLightIntensity
        )
        triangles.forEach { tri ->
            fillPaint.color = tri.argb
            triPath.reset()
            triPath.moveTo(tri.x0, tri.y0)
            triPath.lineTo(tri.x1, tri.y1)
            triPath.lineTo(tri.x2, tri.y2)
            triPath.close()
            canvas.drawPath(triPath, fillPaint)
        }

        if (showScaleCheck) {
            val topY = (floorCy - liftPx - fh).coerceAtLeast(80f)
            val text = "${item.name}: ${item.scaledWidthCm}×${item.scaledHeightCm} cm"
            val tw = labelText.measureText(text)
            canvas.drawRoundRect(floorCx - tw * 0.5f - 16f, topY - 56f, floorCx + tw * 0.5f + 16f, topY - 12f, 12f, 12f, labelBg)
            canvas.drawText(text, floorCx - tw * 0.5f, topY - 26f, labelText)
        }
    }
    return bmp
}
