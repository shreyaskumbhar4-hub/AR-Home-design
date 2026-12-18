package com.example.arhomedecorator.model

import kotlin.math.roundToInt

enum class RoomToolMode(val label: String) {
    WALL_PAINT("Colour"),
    WALL_PATTERN("Pattern"),
    ERASER("Eraser"),
    MANUAL_WALL("Walls"),
    FURNITURE("Furniture"),
    LIGHTING("Light")
}

enum class WallPatternStyle {
    SUBWAY_TILE,
    TERRACOTTA_BRICK,
    HERRINGBONE_OAK,
    CARRARA_MARBLE,
    TERRAZZO_SPECKLE,
    FLUTED_WOOD,
    GEOMETRIC_HEX,
    LINEN_WEAVE,
    BOTANICAL_SAGE,
    CONCRETE_LOFT,
    CHEVRON_SLATE,
    MOROCCAN_ARCH
}

data class WallPatternSpec(
    val id: String,
    val name: String,
    val style: WallPatternStyle,
    val baseColorArgb: Long,
    val accentColorArgb: Long
)

enum class FurnitureCategory(val label: String) {
    ALL("All"),
    SEATING("Seating"),
    TABLES("Tables"),
    STORAGE("Storage"),
    LIGHTING("Lighting"),
    DECOR("Decor")
}

enum class FurnitureMeshKind {
    SOFA,
    ARMCHAIR,
    DINING_CHAIR,
    COFFEE_TABLE,
    DINING_TABLE,
    SIDE_TABLE,
    BOOKSHELF,
    TV_CONSOLE,
    FLOOR_LAMP,
    TABLE_LAMP,
    AREA_RUG,
    POTTED_PLANT,
    BED_FRAME,
    NIGHTSTAND,
    ACCENT_MIRROR,
    WALL_ART
}

data class FurnitureCatalogItem(
    val id: String,
    val name: String,
    val category: FurnitureCategory,
    val meshKind: FurnitureMeshKind,
    val priceRange: String,
    val widthCm: Int,
    val heightCm: Int,
    val depthCm: Int,
    val primaryColorArgb: Long,
    val accentColorArgb: Long,
    val subtitle: String
)

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class EraserStroke(
    val points: List<NormalizedPoint>,
    val brushRadiusNorm: Float
)

data class PlacedFurniture(
    val instanceId: String,
    val catalogId: String,
    val name: String,
    val meshKind: FurnitureMeshKind,
    val normX: Float,
    val normY: Float,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f,
    val elevationCm: Float = 0f,
    val tiltDeg: Float = 0f,
    val baseWidthCm: Int,
    val baseHeightCm: Int,
    val baseDepthCm: Int,
    val primaryColorArgb: Long,
    val accentColorArgb: Long
) {
    val scaledWidthCm: Int get() = (baseWidthCm * scale).roundToInt().coerceAtLeast(5)
    val scaledHeightCm: Int get() = (baseHeightCm * scale).roundToInt().coerceAtLeast(5)
    val scaledDepthCm: Int get() = (baseDepthCm * scale).roundToInt().coerceAtLeast(5)
}

data class WallSurfaceConfig(
    val id: String = "wall_1",
    val name: String = "Wall 1",
    val colorArgb: Long = 0xFFE6DDD0L,
    val opacity: Float = 0.72f,
    val patternId: String? = null,
    val customImagePath: String? = null,
    val manualCorners: List<NormalizedPoint> = emptyList(),
    val eraserStrokes: List<EraserStroke> = emptyList()
)

data class PresetPlacementSpec(
    val catalogId: String,
    val normX: Float,
    val normY: Float,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f
)

data class RoomStylePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val wallColorArgb: Long,
    val wallPatternId: String? = null,
    val wallOpacity: Float = 0.72f,
    val furniture: List<PresetPlacementSpec>
)

data class BudgetEstimate(
    val minUsd: Int,
    val maxUsd: Int,
    val itemCount: Int
)

data class RoomDesign(
    val id: String,
    val name: String,
    val walls: List<WallSurfaceConfig> = listOf(WallSurfaceConfig()),
    val activeWallId: String = walls.firstOrNull()?.id ?: "wall_1",
    val furniture: List<PlacedFurniture> = emptyList(),
    val roomPhotoPath: String? = null,
    val floorPitchDeg: Float = 0f,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val activeWall: WallSurfaceConfig
        get() = walls.firstOrNull { it.id == activeWallId } ?: walls.first()

    val wall: WallSurfaceConfig
        get() = activeWall
}

data class RoomDesignSnapshot(
    val walls: List<WallSurfaceConfig>,
    val activeWallId: String,
    val furniture: List<PlacedFurniture>
)

enum class ArTrackingStatus {
    CHECKING,
    CAMERA_PERMISSION_REQUIRED,
    UNSUPPORTED,
    SCANNING,
    FLOOR_DETECTED,
    WALL_AND_FLOOR_DETECTED,
    SCAN_FAILED,
    STUDIO_PREVIEW
}

data class DecoratorUiState(
    val hasCameraPermission: Boolean = false,
    val isArSupported: Boolean = false,
    val useStudioPreview: Boolean = false,
    val arStatus: ArTrackingStatus = ArTrackingStatus.CHECKING,
    val detectedFloorCount: Int = 0,
    val detectedWallCount: Int = 0,
    val ambientLightIntensity: Float = 0.88f,
    val isDemoMode: Boolean = false,
    val activeRoom: RoomDesign = RoomDesign(id = "living_room", name = "Living Room"),
    val savedRooms: List<RoomDesign> = emptyList(),
    val selectedTool: RoomToolMode = RoomToolMode.WALL_PAINT,
    val selectedFurnitureId: String? = null,
    val selectedCatalogCategory: FurnitureCategory = FurnitureCategory.ALL,
    val showScaleCheck: Boolean = false,
    val eraserBrushSizeNorm: Float = 0.045f,
    val pendingManualCorners: List<NormalizedPoint> = emptyList(),
    val canUndo: Boolean = false,
    val undoCount: Int = 0,
    val statusBanner: String? = null,
    val catalogItems: List<FurnitureCatalogItem> = emptyList(),
    val builtInPatterns: List<WallPatternSpec> = emptyList(),
    val stylePresets: List<RoomStylePreset> = emptyList(),
    val isOffline: Boolean = false,
    val isUpperPanelHidden: Boolean = false,
    val isBottomPanelHidden: Boolean = false,
    val showAdvanced3DControls: Boolean = false,
    val beforeAfterSplit: Float? = null,
    val snapWallEdges: Boolean = true,
    val photoBlendRealistic: Boolean = true,
    val showCloudNoticeDialog: Boolean = false,
    val showPrivacyPolicyDialog: Boolean = false,
    val showRoomsSheet: Boolean = false
)
