package com.example.arhomedecorator.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.data.RoomStorageRepository
import com.example.arhomedecorator.model.ArTrackingStatus
import com.example.arhomedecorator.model.DecoratorUiState
import com.example.arhomedecorator.model.EraserStroke
import com.example.arhomedecorator.model.FurnitureCatalogItem
import com.example.arhomedecorator.model.FurnitureCategory
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.RoomToolMode
import com.example.arhomedecorator.model.WallSurfaceConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.UUID

class DecoratorViewModel(
    private val storage: RoomStorageRepository,
    catalogItems: List<FurnitureCatalogItem> = BuiltInCatalog.defaultFurniture,
    initialArSupported: Boolean = false,
    initialHasCameraPermission: Boolean = false,
    initialIsOffline: Boolean = false
) : ViewModel() {

    private val undoManager = UndoHistoryManager(UndoHistoryManager.MAX_UNDO_STEPS)
    private var activeStrokePoints: MutableList<NormalizedPoint>? = null

    private val initialWorkspace = storage.loadWorkspace()
    private val initialRoom = initialWorkspace.rooms.firstOrNull {
        it.id == initialWorkspace.activeRoomId
    } ?: initialWorkspace.rooms.first()

    private val initialUseStudio = initialRoom.roomPhotoPath != null

    private val initialStatus = when {
        initialUseStudio -> ArTrackingStatus.STUDIO_PREVIEW
        !initialArSupported -> ArTrackingStatus.UNSUPPORTED
        !initialHasCameraPermission -> ArTrackingStatus.CAMERA_PERMISSION_REQUIRED
        else -> ArTrackingStatus.SCANNING
    }

    private val _uiState = MutableStateFlow(
        DecoratorUiState(
            hasCameraPermission = initialHasCameraPermission,
            isArSupported = initialArSupported,
            useStudioPreview = initialUseStudio,
            arStatus = initialStatus,
            activeRoom = initialRoom,
            savedRooms = initialWorkspace.rooms,
            catalogItems = catalogItems,
            builtInPatterns = BuiltInCatalog.wallPatterns,
            stylePresets = BuiltInCatalog.stylePresets,
            isOffline = initialIsOffline
        )
    )
    val uiState: StateFlow<DecoratorUiState> = _uiState.asStateFlow()

    fun onCameraPermissionChanged(granted: Boolean) {
        _uiState.update { state ->
            val nextStatus = when {
                state.useStudioPreview -> ArTrackingStatus.STUDIO_PREVIEW
                !state.isArSupported -> ArTrackingStatus.UNSUPPORTED
                !granted -> ArTrackingStatus.CAMERA_PERMISSION_REQUIRED
                else -> ArTrackingStatus.SCANNING
            }
            state.copy(hasCameraPermission = granted, arStatus = nextStatus)
        }
    }

    fun onArSupportChecked(supported: Boolean) {
        _uiState.update { state ->
            val nextStatus = when {
                state.useStudioPreview -> ArTrackingStatus.STUDIO_PREVIEW
                !supported -> ArTrackingStatus.UNSUPPORTED
                !state.hasCameraPermission -> ArTrackingStatus.CAMERA_PERMISSION_REQUIRED
                else -> ArTrackingStatus.SCANNING
            }
            state.copy(isArSupported = supported, arStatus = nextStatus)
        }
    }

    fun enterStudioPreview() {
        _uiState.update { state ->
            state.copy(
                useStudioPreview = true,
                arStatus = ArTrackingStatus.STUDIO_PREVIEW,
                statusBanner = null
            )
        }
    }

    fun exitStudioPreview() {
        _uiState.update { state ->
            val nextStatus = when {
                !state.isArSupported -> ArTrackingStatus.UNSUPPORTED
                !state.hasCameraPermission -> ArTrackingStatus.CAMERA_PERMISSION_REQUIRED
                else -> ArTrackingStatus.SCANNING
            }
            state.copy(
                useStudioPreview = false,
                arStatus = nextStatus
            )
        }
    }

    fun onArTrackingUpdated(floorCount: Int, wallCount: Int, lightIntensity: Float) {
        _uiState.update { state ->
            if (state.useStudioPreview) return@update state
            val clampedLight = lightIntensity.coerceIn(0.25f, 1.4f)
            val status = when {
                floorCount > 0 && wallCount > 0 -> ArTrackingStatus.WALL_AND_FLOOR_DETECTED
                floorCount > 0 -> ArTrackingStatus.FLOOR_DETECTED
                else -> ArTrackingStatus.SCANNING
            }
            state.copy(
                detectedFloorCount = floorCount,
                detectedWallCount = wallCount,
                ambientLightIntensity = clampedLight,
                arStatus = status
            )
        }
    }

    fun onArScanFailed(message: String) {
        _uiState.update { state ->
            if (state.useStudioPreview) return@update state
            state.copy(
                arStatus = ArTrackingStatus.SCAN_FAILED,
                statusBanner = message
            )
        }
    }

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun selectTool(tool: RoomToolMode) {
        _uiState.update { state ->
            state.copy(
                selectedTool = tool,
                pendingManualCorners = if (tool == RoomToolMode.MANUAL_WALL) state.pendingManualCorners else emptyList()
            )
        }
    }

    fun setWallColor(colorArgb: Long) {
        mutateActiveWall { wall ->
            wall.copy(
                colorArgb = colorArgb,
                patternId = null,
                customImagePath = null
            )
        }
    }

    fun setWallOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.15f, 1f)
        mutateActiveWall { wall ->
            wall.copy(opacity = clamped)
        }
    }

    fun selectWallPattern(patternId: String?) {
        mutateActiveWall { wall ->
            wall.copy(
                patternId = patternId,
                customImagePath = null
            )
        }
    }

    fun importWallImage(uri: Uri) {
        val copiedPath = storage.importWallImage(uri)
        if (copiedPath == null) {
            _uiState.update { it.copy(statusBanner = "Could not import selected photo.") }
            return
        }
        mutateActiveWall { wall ->
            wall.copy(
                customImagePath = copiedPath,
                patternId = null
            )
        }
    }

    fun finalizeCapturedRoomPhoto(tempFile: File) {
        val savedPath = storage.finalizeCapturedRoomPhoto(tempFile)
        if (savedPath == null) {
            _uiState.update { it.copy(statusBanner = "Could not load captured wall photo.") }
            return
        }
        setRoomPhotoPath(savedPath)
    }

    fun importRoomPhoto(uri: Uri) {
        val savedPath = storage.importRoomPhoto(uri)
        if (savedPath == null) {
            _uiState.update { it.copy(statusBanner = "Could not open selected room photo.") }
            return
        }
        setRoomPhotoPath(savedPath)
    }

    fun setRoomPhotoPath(path: String) {
        _uiState.update { state ->
            val updated = state.activeRoom.copy(
                roomPhotoPath = path,
                updatedAtMillis = System.currentTimeMillis()
            )
            if (!state.isDemoMode) {
                storage.saveRoom(updated)
            }
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(
                useStudioPreview = true,
                arStatus = ArTrackingStatus.STUDIO_PREVIEW,
                activeRoom = updated,
                savedRooms = updatedSaved,
                statusBanner = "Wall photo ready! Tap 4-Corner to outline your wall, or paint & add furniture."
            )
        }
    }

    fun clearRoomPhoto() {
        _uiState.update { state ->
            if (state.activeRoom.roomPhotoPath == null) return@update state
            val updated = state.activeRoom.copy(
                roomPhotoPath = null,
                updatedAtMillis = System.currentTimeMillis()
            )
            if (!state.isDemoMode) {
                storage.saveRoom(updated)
            }
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(
                activeRoom = updated,
                savedRooms = updatedSaved,
                statusBanner = "Wall photo cleared — showing Studio room."
            )
        }
    }

    fun setEraserBrushSize(radiusNorm: Float) {
        _uiState.update { it.copy(eraserBrushSizeNorm = radiusNorm.coerceIn(0.015f, 0.11f)) }
    }

    fun beginEraserStroke(point: NormalizedPoint) {
        val current = _uiState.value.activeRoom
        undoManager.record(current)
        val clamped = NormalizedPoint(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        activeStrokePoints = mutableListOf(clamped)
        val brush = _uiState.value.eraserBrushSizeNorm
        val newStroke = EraserStroke(points = listOf(clamped), brushRadiusNorm = brush)
        _uiState.update { state ->
            val updatedRoom = updateWallInRoom(state.activeRoom) { w ->
                w.copy(eraserStrokes = w.eraserStrokes + newStroke)
            }
            state.copy(
                activeRoom = updatedRoom,
                canUndo = undoManager.canUndo,
                undoCount = undoManager.size
            )
        }
    }

    fun appendEraserPoint(point: NormalizedPoint) {
        val pts = activeStrokePoints ?: return
        val clamped = NormalizedPoint(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        val last = pts.lastOrNull()
        if (last != null) {
            val dx = clamped.x - last.x
            val dy = clamped.y - last.y
            if (dx * dx + dy * dy < 0.00008f) return
        }
        pts.add(clamped)
        val brush = _uiState.value.eraserBrushSizeNorm
        _uiState.update { state ->
            val strokes = state.activeRoom.activeWall.eraserStrokes
            if (strokes.isEmpty()) return@update state
            val updatedStrokes = strokes.dropLast(1) + EraserStroke(pts.toList(), brush)
            state.copy(
                activeRoom = updateWallInRoom(state.activeRoom) { w ->
                    w.copy(eraserStrokes = updatedStrokes)
                }
            )
        }
    }

    fun endEraserStroke() {
        if (activeStrokePoints == null) return
        activeStrokePoints = null
        persistIfSavedMode(_uiState.value.activeRoom)
    }

    fun addManualCorner(point: NormalizedPoint) {
        val clamped = NormalizedPoint(point.x.coerceIn(0.02f, 0.98f), point.y.coerceIn(0.04f, 0.92f))
        _uiState.update { state ->
            state.copy(pendingManualCorners = state.pendingManualCorners + clamped)
        }
    }

    fun undoLastManualCorner() {
        _uiState.update { state ->
            if (state.pendingManualCorners.isEmpty()) state
            else state.copy(pendingManualCorners = state.pendingManualCorners.dropLast(1))
        }
    }

    fun clearPendingManualCorners() {
        _uiState.update { it.copy(pendingManualCorners = emptyList()) }
    }

    fun finishManualWall() {
        val currentPending = _uiState.value.pendingManualCorners
        if (currentPending.size < 3) return
        val finalPolygon = if (currentPending.size == 4) {
            orderQuadCorners(currentPending)
        } else {
            currentPending.toList()
        }
        _uiState.update {
            it.copy(
                pendingManualCorners = emptyList(),
                selectedTool = RoomToolMode.WALL_PAINT
            )
        }
        mutateActiveWall { wall ->
            wall.copy(manualCorners = finalPolygon)
        }
    }

    fun clearManualWallCorners() {
        _uiState.update { it.copy(pendingManualCorners = emptyList()) }
        mutateActiveWall { wall ->
            wall.copy(manualCorners = emptyList())
        }
    }

    fun selectWall(wallId: String) {
        _uiState.update { state ->
            if (state.activeRoom.walls.none { it.id == wallId }) return@update state
            val updated = state.activeRoom.copy(
                activeWallId = wallId,
                updatedAtMillis = System.currentTimeMillis()
            )
            persistIfSavedMode(updated)
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(
                activeRoom = updated,
                savedRooms = updatedSaved,
                pendingManualCorners = emptyList()
            )
        }
    }

    fun addWall() {
        val room = _uiState.value.activeRoom
        val nextNum = room.walls.size + 1
        val accentColors = listOf(0xFFE6DDD0L, 0xFFC85A32L, 0xFF4A6B5DL, 0xFF3E4E59L, 0xFFD9B99BL)
        val usedColors = room.walls.map { it.colorArgb }.toSet()
        val chosenColor = accentColors.firstOrNull { it !in usedColors }
            ?: accentColors[(nextNum - 1) % accentColors.size]
        val starterCorners = defaultStarterCornersForWallIndex(room.walls.size)
        val newWall = WallSurfaceConfig(
            id = "wall_${UUID.randomUUID().toString().take(8)}",
            name = "Wall $nextNum",
            colorArgb = chosenColor,
            opacity = room.activeWall.opacity,
            manualCorners = starterCorners
        )
        val nextTool = if (_uiState.value.selectedTool in listOf(
                RoomToolMode.WALL_PAINT,
                RoomToolMode.WALL_PATTERN,
                RoomToolMode.ERASER,
                RoomToolMode.MANUAL_WALL
            )
        ) {
            _uiState.value.selectedTool
        } else {
            RoomToolMode.WALL_PAINT
        }
        _uiState.update {
            it.copy(
                pendingManualCorners = emptyList(),
                selectedTool = nextTool,
                statusBanner = "${newWall.name} added — pick a separate colour or tap Walls to reshape."
            )
        }
        mutateActiveRoom { current ->
            current.copy(
                walls = current.walls + newWall,
                activeWallId = newWall.id
            )
        }
    }

    private fun defaultStarterCornersForWallIndex(index: Int): List<NormalizedPoint> {
        return when (index % 4) {
            1 -> listOf(
                NormalizedPoint(0.54f, 0.14f),
                NormalizedPoint(0.91f, 0.14f),
                NormalizedPoint(0.91f, 0.56f),
                NormalizedPoint(0.54f, 0.56f)
            )
            2 -> listOf(
                NormalizedPoint(0.09f, 0.14f),
                NormalizedPoint(0.46f, 0.14f),
                NormalizedPoint(0.46f, 0.56f),
                NormalizedPoint(0.09f, 0.56f)
            )
            3 -> listOf(
                NormalizedPoint(0.28f, 0.18f),
                NormalizedPoint(0.72f, 0.18f),
                NormalizedPoint(0.72f, 0.52f),
                NormalizedPoint(0.28f, 0.52f)
            )
            else -> listOf(
                NormalizedPoint(0.20f, 0.22f),
                NormalizedPoint(0.80f, 0.22f),
                NormalizedPoint(0.80f, 0.48f),
                NormalizedPoint(0.20f, 0.48f)
            )
        }
    }

    fun resetAllChanges() {
        val current = _uiState.value.activeRoom
        undoManager.record(current)
        val resetRoom = current.copy(
            walls = listOf(WallSurfaceConfig()),
            activeWallId = "wall_1",
            furniture = emptyList(),
            updatedAtMillis = System.currentTimeMillis()
        )
        _uiState.update { state ->
            persistIfSavedMode(resetRoom)
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, resetRoom)
            state.copy(
                activeRoom = resetRoom,
                savedRooms = updatedSaved,
                selectedFurnitureId = null,
                pendingManualCorners = emptyList(),
                ambientLightIntensity = 0.88f,
                showScaleCheck = false,
                canUndo = undoManager.canUndo,
                undoCount = undoManager.size,
                statusBanner = "All changes reset — tap Undo to restore."
            )
        }
    }

    fun toggleUpperPanel() {
        _uiState.update { it.copy(isUpperPanelHidden = !it.isUpperPanelHidden) }
    }

    fun toggleBottomPanel() {
        _uiState.update { it.copy(isBottomPanelHidden = !it.isBottomPanelHidden) }
    }

    fun toggleAdvanced3DControls() {
        _uiState.update { it.copy(showAdvanced3DControls = !it.showAdvanced3DControls) }
    }

    fun toggleBeforeAfter() {
        _uiState.update { state ->
            val nextSplit = if (state.beforeAfterSplit == null) 0.5f else null
            state.copy(beforeAfterSplit = nextSplit)
        }
    }

    fun setBeforeAfterSplit(splitNorm: Float) {
        _uiState.update { it.copy(beforeAfterSplit = splitNorm.coerceIn(0.08f, 0.92f)) }
    }

    fun toggleWallSnap() {
        _uiState.update { it.copy(snapWallEdges = !it.snapWallEdges) }
    }

    fun togglePhotoBlendRealistic() {
        _uiState.update { it.copy(photoBlendRealistic = !it.photoBlendRealistic) }
    }

    fun setFloorPitchDeg(pitchDeg: Float) {
        val clamped = pitchDeg.coerceIn(-18f, 22f)
        updateRoomWithoutUndo { room ->
            room.copy(floorPitchDeg = clamped)
        }
    }

    fun applyStylePreset(presetId: String) {
        val state = _uiState.value
        val preset = state.stylePresets.firstOrNull { it.id == presetId } ?: return
        val catalogById = state.catalogItems.associateBy { it.id }
        val newFurniture = preset.furniture.mapNotNull { spec ->
            val item = catalogById[spec.catalogId] ?: return@mapNotNull null
            PlacedFurniture(
                instanceId = UUID.randomUUID().toString(),
                catalogId = item.id,
                name = item.name,
                meshKind = item.meshKind,
                normX = spec.normX.coerceIn(0.12f, 0.88f),
                normY = spec.normY.coerceIn(0.45f, 0.88f),
                worldX = (spec.normX - 0.5f) * 2.8f,
                worldY = -0.35f,
                worldZ = -0.9f - (1f - spec.normY) * 2.4f,
                rotationDeg = spec.rotationDeg,
                scale = spec.scale,
                baseWidthCm = item.widthCm,
                baseHeightCm = item.heightCm,
                baseDepthCm = item.depthCm,
                primaryColorArgb = item.primaryColorArgb,
                accentColorArgb = item.accentColorArgb
            )
        }
        mutateActiveRoom(selectFurnitureId = newFurniture.firstOrNull()?.instanceId) { room ->
            val updatedRoom = updateWallInRoom(room) { w ->
                w.copy(
                    colorArgb = preset.wallColorArgb,
                    patternId = preset.wallPatternId,
                    customImagePath = null,
                    opacity = preset.wallOpacity
                )
            }
            updatedRoom.copy(furniture = newFurniture)
        }
        _uiState.update { it.copy(statusBanner = "${preset.name} applied — tap Undo anytime to revert.") }
    }

    fun deleteWall(wallId: String) {
        val room = _uiState.value.activeRoom
        if (room.walls.size <= 1) {
            clearManualWallCorners()
            return
        }
        _uiState.update { it.copy(pendingManualCorners = emptyList()) }
        mutateActiveRoom { current ->
            val remaining = current.walls.filterNot { it.id == wallId }.ifEmpty { listOf(WallSurfaceConfig()) }
            val nextActive = if (current.activeWallId == wallId || remaining.none { it.id == current.activeWallId }) {
                remaining.first().id
            } else {
                current.activeWallId
            }
            current.copy(walls = remaining, activeWallId = nextActive)
        }
    }

    fun selectCatalogCategory(category: FurnitureCategory) {
        _uiState.update { it.copy(selectedCatalogCategory = category) }
    }

    fun placeFurniture(
        item: FurnitureCatalogItem,
        normX: Float = 0.5f,
        normY: Float = 0.66f,
        worldX: Float = 0f,
        worldY: Float = -0.35f,
        worldZ: Float = -1.8f
    ) {
        val staggerOffset = (_uiState.value.activeRoom.furniture.size % 4 - 1.5f) * 0.08f
        val placed = PlacedFurniture(
            instanceId = UUID.randomUUID().toString(),
            catalogId = item.id,
            name = item.name,
            meshKind = item.meshKind,
            normX = (normX + staggerOffset).coerceIn(0.15f, 0.85f),
            normY = normY.coerceIn(0.45f, 0.85f),
            worldX = worldX + staggerOffset * 1.4f,
            worldY = worldY,
            worldZ = worldZ,
            rotationDeg = 0f,
            scale = 1f,
            baseWidthCm = item.widthCm,
            baseHeightCm = item.heightCm,
            baseDepthCm = item.depthCm,
            primaryColorArgb = item.primaryColorArgb,
            accentColorArgb = item.accentColorArgb
        )
        mutateActiveRoom(selectFurnitureId = placed.instanceId) { room ->
            room.copy(furniture = room.furniture + placed)
        }
    }

    fun selectFurniture(instanceId: String?) {
        _uiState.update { it.copy(selectedFurnitureId = instanceId) }
    }

    fun beginFurnitureTransform() {
        undoManager.record(_uiState.value.activeRoom)
        _uiState.update { it.copy(canUndo = undoManager.canUndo, undoCount = undoManager.size) }
    }

    fun moveFurnitureLive(instanceId: String, normX: Float, normY: Float) {
        val nx = normX.coerceIn(0.08f, 0.92f)
        val ny = normY.coerceIn(0.36f, 0.90f)
        val wx = (nx - 0.5f) * 2.8f
        val wz = -0.9f - (1f - ny) * 2.4f
        _uiState.update { state ->
            val updated = state.activeRoom.furniture.map { f ->
                if (f.instanceId == instanceId) f.copy(normX = nx, normY = ny, worldX = wx, worldZ = wz) else f
            }
            state.copy(
                activeRoom = state.activeRoom.copy(
                    furniture = updated,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun endFurnitureTransform() {
        persistIfSavedMode(_uiState.value.activeRoom)
    }

    fun rotateSelectedFurniture(deltaDeg: Float, recordUndo: Boolean = true) {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        val block: (RoomDesign) -> RoomDesign = { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.instanceId == selectedId) {
                        val nextRot = ((f.rotationDeg + deltaDeg) % 360f + 360f) % 360f
                        f.copy(rotationDeg = nextRot)
                    } else f
                }
            )
        }
        if (recordUndo) mutateActiveRoom(transform = block) else updateRoomWithoutUndo(block)
    }

    fun setSelectedFurnitureRotation(rotationDeg: Float) {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        val normalized = ((rotationDeg % 360f) + 360f) % 360f
        updateRoomWithoutUndo { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.instanceId == selectedId) f.copy(rotationDeg = normalized) else f
                }
            )
        }
    }

    fun setSelectedFurnitureScale(scale: Float) {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        val clamped = scale.coerceIn(0.45f, 2.0f)
        updateRoomWithoutUndo { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.instanceId == selectedId) f.copy(scale = clamped) else f
                }
            )
        }
    }

    fun setSelectedFurnitureElevation(elevationCm: Float) {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        val clamped = elevationCm.coerceIn(0f, 150f)
        updateRoomWithoutUndo { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.instanceId == selectedId) {
                        f.copy(
                            elevationCm = clamped,
                            worldY = -0.35f + clamped / 100f
                        )
                    } else f
                }
            )
        }
    }

    fun setSelectedFurnitureTilt(tiltDeg: Float) {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        val clamped = tiltDeg.coerceIn(-25f, 35f)
        updateRoomWithoutUndo { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.instanceId == selectedId) f.copy(tiltDeg = clamped) else f
                }
            )
        }
    }

    fun removeSelectedFurniture() {
        val selectedId = _uiState.value.selectedFurnitureId ?: return
        mutateActiveRoom(selectFurnitureId = null) { room ->
            room.copy(furniture = room.furniture.filterNot { it.instanceId == selectedId })
        }
    }

    fun toggleScaleCheck() {
        _uiState.update { it.copy(showScaleCheck = !it.showScaleCheck) }
    }

    fun setStudioLightIntensity(intensity: Float) {
        _uiState.update { it.copy(ambientLightIntensity = intensity.coerceIn(0.25f, 1.4f)) }
    }

    fun undo() {
        val snapshot = undoManager.pop() ?: return
        _uiState.update { state ->
            val restored = state.activeRoom.copy(
                walls = snapshot.walls,
                activeWallId = snapshot.activeWallId,
                furniture = snapshot.furniture,
                updatedAtMillis = System.currentTimeMillis()
            )
            val stillSelected = restored.furniture.any { it.instanceId == state.selectedFurnitureId }
            persistIfSavedMode(restored)
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, restored)
            state.copy(
                activeRoom = restored,
                savedRooms = updatedSaved,
                selectedFurnitureId = if (stillSelected) state.selectedFurnitureId else null,
                canUndo = undoManager.canUndo,
                undoCount = undoManager.size
            )
        }
    }

    fun setDemoMode(enabled: Boolean) {
        undoManager.clear()
        _uiState.update { state ->
            if (enabled) {
                state.copy(
                    isDemoMode = true,
                    activeRoom = RoomDesign(id = "demo_session", name = "Demo Room"),
                    selectedFurnitureId = null,
                    pendingManualCorners = emptyList(),
                    canUndo = false,
                    undoCount = 0,
                    statusBanner = "Demo Mode: changes stay in this session only."
                )
            } else {
                val workspace = storage.loadWorkspace()
                val restored = workspace.rooms.firstOrNull { it.id == workspace.activeRoomId }
                    ?: workspace.rooms.first()
                val hasPhoto = restored.roomPhotoPath != null
                state.copy(
                    isDemoMode = false,
                    useStudioPreview = if (hasPhoto) true else state.useStudioPreview,
                    arStatus = if (hasPhoto) ArTrackingStatus.STUDIO_PREVIEW else state.arStatus,
                    activeRoom = restored,
                    savedRooms = workspace.rooms,
                    selectedFurnitureId = null,
                    pendingManualCorners = emptyList(),
                    canUndo = false,
                    undoCount = 0,
                    statusBanner = "Switched to saved rooms."
                )
            }
        }
    }

    fun createNewRoom(name: String) {
        val cleanName = name.trim().ifBlank { "Room ${_uiState.value.savedRooms.size + 1}" }
        val newRoom = RoomDesign(
            id = "room_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            walls = listOf(WallSurfaceConfig()),
            activeWallId = "wall_1",
            furniture = emptyList()
        )
        undoManager.clear()
        storage.saveRoom(newRoom)
        val workspace = storage.loadWorkspace()
        _uiState.update {
            it.copy(
                isDemoMode = false,
                activeRoom = newRoom,
                savedRooms = workspace.rooms,
                selectedFurnitureId = null,
                pendingManualCorners = emptyList(),
                canUndo = false,
                undoCount = 0,
                showRoomsSheet = false
            )
        }
    }

    fun switchToRoom(roomId: String) {
        val target = _uiState.value.savedRooms.firstOrNull { it.id == roomId } ?: return
        undoManager.clear()
        storage.setActiveRoomId(target.id)
        _uiState.update {
            val hasPhoto = target.roomPhotoPath != null
            it.copy(
                isDemoMode = false,
                useStudioPreview = if (hasPhoto) true else it.useStudioPreview,
                arStatus = if (hasPhoto) ArTrackingStatus.STUDIO_PREVIEW else it.arStatus,
                activeRoom = target,
                selectedFurnitureId = null,
                pendingManualCorners = emptyList(),
                canUndo = false,
                undoCount = 0,
                showRoomsSheet = false
            )
        }
    }

    fun renameActiveRoom(newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        _uiState.update { state ->
            val updated = state.activeRoom.copy(name = clean, updatedAtMillis = System.currentTimeMillis())
            persistIfSavedMode(updated)
            val saved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(activeRoom = updated, savedRooms = saved)
        }
    }

    fun deleteSavedRoom(roomId: String) {
        storage.deleteRoom(roomId)
        val workspace = storage.loadWorkspace()
        val nextActive = workspace.rooms.firstOrNull { it.id == workspace.activeRoomId }
            ?: workspace.rooms.first()
        undoManager.clear()
        _uiState.update { state ->
            state.copy(
                activeRoom = if (state.isDemoMode) state.activeRoom else nextActive,
                savedRooms = workspace.rooms,
                selectedFurnitureId = null,
                canUndo = false,
                undoCount = 0
            )
        }
    }

    fun setRoomsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showRoomsSheet = visible) }
    }

    fun setCloudNoticeVisible(visible: Boolean) {
        _uiState.update { it.copy(showCloudNoticeDialog = visible) }
    }

    fun setPrivacyPolicyVisible(visible: Boolean) {
        _uiState.update { it.copy(showPrivacyPolicyDialog = visible) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun showStatusBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    private fun mutateActiveRoom(
        selectFurnitureId: String? = _uiState.value.selectedFurnitureId,
        transform: (RoomDesign) -> RoomDesign
    ) {
        undoManager.record(_uiState.value.activeRoom)
        _uiState.update { state ->
            val updated = transform(state.activeRoom).copy(updatedAtMillis = System.currentTimeMillis())
            persistIfSavedMode(updated)
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(
                activeRoom = updated,
                savedRooms = updatedSaved,
                selectedFurnitureId = selectFurnitureId,
                canUndo = undoManager.canUndo,
                undoCount = undoManager.size
            )
        }
    }

    private fun updateRoomWithoutUndo(transform: (RoomDesign) -> RoomDesign) {
        _uiState.update { state ->
            val updated = transform(state.activeRoom).copy(updatedAtMillis = System.currentTimeMillis())
            persistIfSavedMode(updated)
            val updatedSaved = if (state.isDemoMode) state.savedRooms else upsertRoomList(state.savedRooms, updated)
            state.copy(
                activeRoom = updated,
                savedRooms = updatedSaved
            )
        }
    }

    private fun mutateActiveWall(transform: (WallSurfaceConfig) -> WallSurfaceConfig) {
        mutateActiveRoom { room -> updateWallInRoom(room, transform) }
    }

    private fun updateWallInRoom(
        room: RoomDesign,
        transform: (WallSurfaceConfig) -> WallSurfaceConfig
    ): RoomDesign {
        val targetId = room.activeWall.id
        val updatedWalls = room.walls.map { w ->
            if (w.id == targetId) transform(w) else w
        }
        return room.copy(
            walls = updatedWalls,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun persistIfSavedMode(room: RoomDesign) {
        if (!_uiState.value.isDemoMode) {
            storage.saveRoom(room)
        }
    }

    private fun upsertRoomList(rooms: List<RoomDesign>, updated: RoomDesign): List<RoomDesign> {
        val list = rooms.toMutableList()
        val index = list.indexOfFirst { it.id == updated.id }
        if (index >= 0) list[index] = updated else list.add(0, updated)
        return list
    }

    companion object {
        /** Orders 4 arbitrary tapped points clockwise starting from top-left around their centroid. */
        fun orderQuadCorners(points: List<NormalizedPoint>): List<NormalizedPoint> {
            if (points.size != 4) return points
            val cx = points.map { it.x }.average().toFloat()
            val cy = points.map { it.y }.average().toFloat()
            val sorted = points.sortedBy { pt ->
                kotlin.math.atan2((pt.y - cy).toDouble(), (pt.x - cx).toDouble())
            }
            // Start from the top-left-most point (minimum x + y)
            val startIdx = sorted.indices.minByOrNull { i -> sorted[i].x + sorted[i].y } ?: 0
            return (0 until 4).map { offset -> sorted[(startIdx + offset) % 4] }
        }
    }
}
