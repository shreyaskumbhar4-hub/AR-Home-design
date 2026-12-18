package com.example.arhomedecorator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arhomedecorator.R
import com.example.arhomedecorator.model.ArTrackingStatus
import com.example.arhomedecorator.model.DecoratorUiState
import com.example.arhomedecorator.model.FurnitureCatalogItem
import com.example.arhomedecorator.model.FurnitureCategory
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomToolMode
import com.example.arhomedecorator.model.WallPatternSpec
import com.example.arhomedecorator.render.RoomInteractiveOverlay
import com.example.arhomedecorator.render.WallPatternGenerator
import com.example.arhomedecorator.ui.theme.HudTranslucent
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DecoratorWorkspace(
    state: DecoratorUiState,
    arBackgroundContent: @Composable () -> Unit,
    onAllowCameraClick: () -> Unit,
    onTakeWallPicClick: () -> Unit,
    onPickRoomPhotoClick: () -> Unit,
    onClearRoomPhoto: () -> Unit,
    onOpenStudioPreview: () -> Unit,
    onExitStudioPreview: () -> Unit,
    onSelectTool: (RoomToolMode) -> Unit,
    onWallColorSelected: (Long) -> Unit,
    onWallOpacityChanged: (Float) -> Unit,
    onPatternSelected: (String?) -> Unit,
    onImportWallPhotoClick: () -> Unit,
    onEraserBrushChanged: (Float) -> Unit,
    onBeginEraser: (NormalizedPoint) -> Unit,
    onMoveEraser: (NormalizedPoint) -> Unit,
    onEndEraser: () -> Unit,
    onAddManualCorner: (NormalizedPoint) -> Unit,
    onUndoLastManualCorner: () -> Unit = {},
    onFinishManualWall: () -> Unit = {},
    onClearManualCorners: () -> Unit,
    onSelectWall: (String) -> Unit = {},
    onAddWall: () -> Unit = {},
    onDeleteWall: (String) -> Unit = {},
    onSelectCategory: (FurnitureCategory) -> Unit,
    onPlaceFurniture: (FurnitureCatalogItem) -> Unit,
    onSelectFurniture: (String?) -> Unit,
    onBeginFurnitureTransform: () -> Unit,
    onMoveFurniture: (String, Float, Float) -> Unit,
    onRotateFurnitureDelta: (Float) -> Unit,
    onSetFurnitureRotation: (Float) -> Unit,
    onSetFurnitureScale: (Float) -> Unit,
    onSetFurnitureElevation: (Float) -> Unit = {},
    onSetFurnitureTilt: (Float) -> Unit = {},
    onEndFurnitureTransform: () -> Unit,
    onRemoveSelectedFurniture: () -> Unit,
    onUndo: () -> Unit,
    onToggleScaleCheck: () -> Unit,
    onSnapshotClick: () -> Unit,
    onLightIntensityChanged: (Float) -> Unit,
    onOpenRoomsSheet: () -> Unit,
    onDismissRoomsSheet: () -> Unit,
    onCreateRoom: (String) -> Unit,
    onSelectRoom: (String) -> Unit,
    onRenameActiveRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onOpenCloudNotice: () -> Unit,
    onDismissCloudNotice: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onDismissPrivacyPolicy: () -> Unit,
    onDismissStatusBanner: () -> Unit,
    onResetAllChanges: () -> Unit = {},
    onToggleUpperPanel: () -> Unit = {},
    onToggleBottomPanel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showWorkspace = state.useStudioPreview || (state.isArSupported && state.hasCameraPermission)

    Box(modifier = modifier.fillMaxSize()) {
        if (showWorkspace) {
            if (!state.useStudioPreview) {
                arBackgroundContent()
            }

            RoomInteractiveOverlay(
                room = state.activeRoom,
                selectedTool = state.selectedTool,
                selectedFurnitureId = state.selectedFurnitureId,
                pendingManualCorners = state.pendingManualCorners,
                eraserBrushSizeNorm = state.eraserBrushSizeNorm,
                showScaleCheck = state.showScaleCheck,
                ambientLightIntensity = state.ambientLightIntensity,
                isStudioPreview = state.useStudioPreview,
                onAddManualCorner = onAddManualCorner,
                onBeginEraser = onBeginEraser,
                onMoveEraser = onMoveEraser,
                onEndEraser = onEndEraser,
                onSelectWall = onSelectWall,
                onSelectFurniture = onSelectFurniture,
                onBeginFurnitureTransform = onBeginFurnitureTransform,
                onMoveFurniture = onMoveFurniture,
                onRotateFurnitureDelta = onRotateFurnitureDelta,
                onScaleFurnitureMultiplier = { mult ->
                    val current = state.activeRoom.furniture.firstOrNull {
                        it.instanceId == state.selectedFurnitureId
                    }
                    if (current != null) {
                        onSetFurnitureScale(current.scale * mult)
                    }
                },
                onEndFurnitureTransform = onEndFurnitureTransform
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Collapsible Top HUD + Guidance with persistent arrow handle when hidden
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = !state.isUpperPanelHidden,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TopHudBar(
                                roomName = state.activeRoom.name,
                                isDemoMode = state.isDemoMode,
                                canUndo = state.canUndo,
                                undoCount = state.undoCount,
                                showScaleCheck = state.showScaleCheck,
                                onOpenRoomsSheet = onOpenRoomsSheet,
                                onUndo = onUndo,
                                onToggleScaleCheck = onToggleScaleCheck,
                                onSnapshotClick = onSnapshotClick,
                                onOpenInfo = onOpenPrivacyPolicy,
                                onHideUpperPanel = onToggleUpperPanel
                            )

                            GuidanceStrip(
                                state = state,
                                onMarkWallCornersClick = { onSelectTool(RoomToolMode.MANUAL_WALL) },
                                onFinishManualWall = onFinishManualWall,
                                onClearManualCorners = onClearManualCorners,
                                onTakeWallPicClick = onTakeWallPicClick,
                                onPickRoomPhotoClick = onPickRoomPhotoClick,
                                onClearRoomPhoto = onClearRoomPhoto,
                                onOpenStudioPreview = onOpenStudioPreview,
                                onExitStudioPreview = onExitStudioPreview,
                                onResetAllChanges = onResetAllChanges,
                                onDismissBanner = onDismissStatusBanner
                            )
                        }
                    }

                    if (state.isUpperPanelHidden) {
                        UpperPanelArrowHandle(
                            isHidden = true,
                            onToggle = onToggleUpperPanel
                        )
                    }
                }

                // Collapsible Bottom Tool Tray + Navigation Dock with persistent arrow handle when hidden
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
                ) {
                    AnimatedVisibility(
                        visible = !state.isBottomPanelHidden,
                        modifier = Modifier.weight(1f, fill = false),
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
                        ) {
                            ToolControlTray(
                                state = state,
                                onWallColorSelected = onWallColorSelected,
                                onWallOpacityChanged = onWallOpacityChanged,
                                onPatternSelected = onPatternSelected,
                                onImportWallPhotoClick = onImportWallPhotoClick,
                                onEraserBrushChanged = onEraserBrushChanged,
                                onUndoLastManualCorner = onUndoLastManualCorner,
                                onFinishManualWall = onFinishManualWall,
                                onClearManualCorners = onClearManualCorners,
                                onSelectWall = onSelectWall,
                                onAddWall = onAddWall,
                                onDeleteWall = onDeleteWall,
                                onSelectCategory = onSelectCategory,
                                onPlaceFurniture = onPlaceFurniture,
                                onBeginFurnitureTransform = onBeginFurnitureTransform,
                                onSetFurnitureRotation = onSetFurnitureRotation,
                                onSetFurnitureScale = onSetFurnitureScale,
                                onSetFurnitureElevation = onSetFurnitureElevation,
                                onSetFurnitureTilt = onSetFurnitureTilt,
                                onEndFurnitureTransform = onEndFurnitureTransform,
                                onRemoveSelectedFurniture = onRemoveSelectedFurniture,
                                onDeselectFurniture = { onSelectFurniture(null) },
                                onLightIntensityChanged = onLightIntensityChanged,
                                onHideBottomPanel = onToggleBottomPanel,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            BottomToolDock(
                                selectedTool = state.selectedTool,
                                onSelectTool = onSelectTool
                            )
                        }
                    }

                    if (state.isBottomPanelHidden) {
                        BottomPanelArrowHandle(
                            isHidden = true,
                            onToggle = onToggleBottomPanel
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentAlignment = Alignment.Center
            ) {
                ArEntryOnboardingCard(
                    isArSupported = state.isArSupported,
                    hasCameraPermission = state.hasCameraPermission,
                    onAllowCameraClick = onAllowCameraClick,
                    onTakeWallPicClick = onTakeWallPicClick,
                    onPickRoomPhotoClick = onPickRoomPhotoClick,
                    onOpenStudioPreview = onOpenStudioPreview,
                    onOpenPrivacyPolicy = onOpenPrivacyPolicy
                )
            }
        }

        if (state.showRoomsSheet) {
            RoomsManagerDialog(
                activeRoom = state.activeRoom,
                savedRooms = state.savedRooms,
                isDemoMode = state.isDemoMode,
                onDismiss = onDismissRoomsSheet,
                onCreateRoom = onCreateRoom,
                onSelectRoom = onSelectRoom,
                onRenameActiveRoom = onRenameActiveRoom,
                onDeleteRoom = onDeleteRoom,
                onToggleDemoMode = onToggleDemoMode,
                onOpenCloudNotice = onOpenCloudNotice,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy
            )
        }

        if (state.showCloudNoticeDialog) {
            CloudNoticeDialog(onDismiss = onDismissCloudNotice)
        }

        if (state.showPrivacyPolicyDialog) {
            PrivacyPolicyDialog(onDismiss = onDismissPrivacyPolicy)
        }
    }
}

@Composable
private fun TopHudBar(
    roomName: String,
    isDemoMode: Boolean,
    canUndo: Boolean,
    undoCount: Int,
    showScaleCheck: Boolean,
    onOpenRoomsSheet: () -> Unit,
    onUndo: () -> Unit,
    onToggleScaleCheck: () -> Unit,
    onSnapshotClick: () -> Unit,
    onOpenInfo: () -> Unit,
    onHideUpperPanel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = HudTranslucent,
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenRoomsSheet,
                shape = RoundedCornerShape(14.dp),
                color = Color(0x28FFFFFF),
                modifier = Modifier
                    .weight(1f)
                    .testTag("rooms_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MeetingRoom,
                        contentDescription = "Rooms",
                        tint = Color(0xFFE4835E),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = roomName,
                            color = Color(0xFFFAF7F2),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isDemoMode) "Demo Mode" else "Auto-saved",
                            color = Color(0xFFC8C2B8),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("undo_button")
            ) {
                BadgedBox(
                    badge = {
                        if (undoCount > 0) {
                            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                Text("$undoCount", fontSize = 10.sp)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo last step",
                        tint = if (canUndo) Color(0xFFFAF7F2) else Color(0x55FAF7F2)
                    )
                }
            }

            IconButton(
                onClick = onToggleScaleCheck,
                modifier = Modifier.testTag("scale_check_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Straighten,
                    contentDescription = "Toggle scale check dimensions",
                    tint = if (showScaleCheck) Color(0xFFE4835E) else Color(0xFFFAF7F2)
                )
            }

            IconButton(
                onClick = onSnapshotClick,
                modifier = Modifier.testTag("snapshot_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = "Save and share snapshot",
                    tint = Color(0xFFFAF7F2)
                )
            }

            IconButton(
                onClick = onOpenInfo,
                modifier = Modifier.testTag("info_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Privacy and info",
                    tint = Color(0xFFFAF7F2)
                )
            }

            IconButton(
                onClick = onHideUpperPanel,
                modifier = Modifier.testTag("toggle_upper_panel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.hide_upper_panel),
                    tint = Color(0xFFFAF7F2)
                )
            }
        }
    }
}

@Composable
private fun GuidanceStrip(
    state: DecoratorUiState,
    onMarkWallCornersClick: () -> Unit,
    onFinishManualWall: () -> Unit,
    onClearManualCorners: () -> Unit,
    onTakeWallPicClick: () -> Unit,
    onPickRoomPhotoClick: () -> Unit,
    onClearRoomPhoto: () -> Unit,
    onOpenStudioPreview: () -> Unit,
    onExitStudioPreview: () -> Unit,
    onResetAllChanges: () -> Unit,
    onDismissBanner: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (state.isOffline) {
            StatusPill(
                text = stringResource(R.string.offline_banner),
                icon = {
                    Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = Color(0xFFF3C677), modifier = Modifier.size(16.dp))
                }
            )
        }

        // Quick mode & photo actions strip — right below TopHudBar so it's always reachable on compact screens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickModePill(
                label = "Wall Pic",
                contentDesc = stringResource(R.string.take_wall_pic),
                icon = Icons.Outlined.AddAPhoto,
                highlighted = !state.activeRoom.roomPhotoPath.isNullOrBlank(),
                onClick = onTakeWallPicClick,
                modifier = Modifier.testTag("workspace_take_pic_button")
            )
            QuickModePill(
                label = "Gallery",
                contentDesc = stringResource(R.string.pick_room_photo),
                icon = Icons.Outlined.PhotoLibrary,
                highlighted = false,
                onClick = onPickRoomPhotoClick,
                modifier = Modifier.testTag("workspace_pick_photo_button")
            )
            if (!state.activeRoom.roomPhotoPath.isNullOrBlank()) {
                QuickModePill(
                    label = "Clear",
                    contentDesc = "Clear wall photo",
                    icon = Icons.Rounded.Close,
                    highlighted = false,
                    onClick = onClearRoomPhoto,
                    modifier = Modifier.testTag("clear_room_photo_button")
                )
            }
            if (!state.useStudioPreview) {
                QuickModePill(
                    label = "Studio",
                    contentDesc = "Switch to Studio Preview",
                    icon = Icons.Rounded.ViewInAr,
                    highlighted = false,
                    onClick = onOpenStudioPreview,
                    modifier = Modifier.testTag("switch_studio_button")
                )
            } else if (state.isArSupported && state.hasCameraPermission) {
                QuickModePill(
                    label = "Live AR",
                    contentDesc = "Switch to Live AR",
                    icon = Icons.Rounded.ViewInAr,
                    highlighted = false,
                    onClick = onExitStudioPreview,
                    modifier = Modifier.testTag("switch_live_ar_button")
                )
            }
            QuickModePill(
                label = stringResource(R.string.reset_all_changes),
                contentDesc = stringResource(R.string.reset_all_changes),
                icon = Icons.Rounded.RestartAlt,
                highlighted = false,
                onClick = onResetAllChanges,
                modifier = Modifier.testTag("reset_all_button")
            )
        }

        val activeWall = state.activeRoom.activeWall
        val modeMessage: Pair<String, Pair<String, () -> Unit>?>? = when {
            state.statusBanner != null -> state.statusBanner to ("Dismiss" to onDismissBanner)
            state.selectedTool == RoomToolMode.MANUAL_WALL && state.pendingManualCorners.size >= 3 -> (
                "${state.pendingManualCorners.size} corners for ${activeWall.name} — tap more or Done" to
                    ("Done (${state.pendingManualCorners.size})" to onFinishManualWall)
                )
            state.selectedTool == RoomToolMode.MANUAL_WALL -> (
                "Tap 3+ corners for ${activeWall.name} (${state.pendingManualCorners.size} pts)" to
                    if (activeWall.manualCorners.isNotEmpty()) ("Reset" to onClearManualCorners) else null
                )
            state.useStudioPreview && !state.activeRoom.roomPhotoPath.isNullOrBlank() ->
                stringResource(R.string.photo_mode_guidance) to ("Outline" to onMarkWallCornersClick)
            state.useStudioPreview ->
                "Studio Preview • ${activeWall.name} • Light ${(state.ambientLightIntensity * 100).roundToInt()}%" to ("Outline" to onMarkWallCornersClick)
            state.arStatus == ArTrackingStatus.SCANNING ->
                stringResource(R.string.scan_guidance_prompt) to ("Outline" to onMarkWallCornersClick)
            state.arStatus == ArTrackingStatus.FLOOR_DETECTED ->
                "Floor ready (${state.detectedFloorCount}). Scan wall or outline corners." to ("Outline" to onMarkWallCornersClick)
            state.arStatus == ArTrackingStatus.WALL_AND_FLOOR_DETECTED ->
                "Wall (${state.detectedWallCount}) & floor (${state.detectedFloorCount}) • Light ${(state.ambientLightIntensity * 100).roundToInt()}%" to null
            state.arStatus == ArTrackingStatus.SCAN_FAILED ->
                stringResource(R.string.scan_failed_prompt) to ("Outline" to onMarkWallCornersClick)
            else -> null
        }

        modeMessage?.let { (text, action) ->
            StatusPill(
                text = text,
                actionLabel = action?.first,
                onAction = action?.second
            )
        }
    }
}

@Composable
private fun UpperPanelArrowHandle(
    isHidden: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("toggle_upper_panel_button"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudTranslucent,
            tonalElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (isHidden) Color(0x99E4835E) else Color(0x38FFFFFF),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isHidden) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(
                        if (isHidden) R.string.show_upper_panel else R.string.hide_upper_panel
                    ),
                    tint = Color(0xFFFAF7F2),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomPanelArrowHandle(
    isHidden: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("toggle_bottom_panel_button"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudTranslucent,
            tonalElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (isHidden) Color(0x99E4835E) else Color(0x38FFFFFF),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isHidden) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (isHidden) R.string.show_bottom_panel else R.string.hide_bottom_panel
                    ),
                    tint = Color(0xFFFAF7F2),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickModePill(
    label: String,
    contentDesc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primary else HudTranslucent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = Color(0xFFFAF7F2),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color(0xFFFAF7F2),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    icon: (@Composable () -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudTranslucent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = Color(0xFFFAF7F2),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("status_pill_action")
                ) {
                    Text(actionLabel, color = Color(0xFFE4835E), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ToolControlTray(
    state: DecoratorUiState,
    onWallColorSelected: (Long) -> Unit,
    onWallOpacityChanged: (Float) -> Unit,
    onPatternSelected: (String?) -> Unit,
    onImportWallPhotoClick: () -> Unit,
    onEraserBrushChanged: (Float) -> Unit,
    onUndoLastManualCorner: () -> Unit,
    onFinishManualWall: () -> Unit,
    onClearManualCorners: () -> Unit,
    onSelectWall: (String) -> Unit,
    onAddWall: () -> Unit,
    onDeleteWall: (String) -> Unit,
    onSelectCategory: (FurnitureCategory) -> Unit,
    onPlaceFurniture: (FurnitureCatalogItem) -> Unit,
    onBeginFurnitureTransform: () -> Unit,
    onSetFurnitureRotation: (Float) -> Unit,
    onSetFurnitureScale: (Float) -> Unit,
    onSetFurnitureElevation: (Float) -> Unit,
    onSetFurnitureTilt: (Float) -> Unit,
    onEndFurnitureTransform: () -> Unit,
    onRemoveSelectedFurniture: () -> Unit,
    onDeselectFurniture: () -> Unit,
    onLightIntensityChanged: (Float) -> Unit,
    onHideBottomPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFurniture = state.activeRoom.furniture.firstOrNull {
        it.instanceId == state.selectedFurnitureId
    }
    val activeWall = state.activeRoom.activeWall
    val isWallTool = state.selectedTool in listOf(
        RoomToolMode.WALL_PAINT,
        RoomToolMode.WALL_PATTERN,
        RoomToolMode.ERASER,
        RoomToolMode.MANUAL_WALL
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = HudTranslucent,
        tonalElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (isWallTool) {
                        WallSelectorStrip(
                            walls = state.activeRoom.walls,
                            activeWallId = activeWall.id,
                            onSelectWall = onSelectWall,
                            onAddWall = onAddWall
                        )
                    } else {
                        Text(
                            text = when {
                                selectedFurniture != null -> "3D Move • ${selectedFurniture.name}"
                                state.selectedTool == RoomToolMode.FURNITURE -> "3D Furniture Catalog"
                                else -> "Lighting-Matched Shading"
                            },
                            color = Color(0xFFD5CFC5),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onHideBottomPanel,
                    modifier = Modifier.testTag("toggle_bottom_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.hide_bottom_panel),
                        tint = Color(0xFFFAF7F2)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {

            if (selectedFurniture != null && state.selectedTool == RoomToolMode.FURNITURE) {
                SelectedFurnitureInspector(
                    item = selectedFurniture,
                    onBeginTransform = onBeginFurnitureTransform,
                    onRotationChanged = onSetFurnitureRotation,
                    onScaleChanged = onSetFurnitureScale,
                    onElevationChanged = onSetFurnitureElevation,
                    onTiltChanged = onSetFurnitureTilt,
                    onEndTransform = onEndFurnitureTransform,
                    onRemove = onRemoveSelectedFurniture,
                    onDone = onDeselectFurniture
                )
            } else {
                when (state.selectedTool) {
                    RoomToolMode.WALL_PAINT -> {
                        ColorWheelPicker(
                            selectedColorArgb = activeWall.colorArgb,
                            wallOpacity = activeWall.opacity,
                            onColorSelected = onWallColorSelected,
                            onOpacityChanged = onWallOpacityChanged
                        )
                    }
                    RoomToolMode.WALL_PATTERN -> {
                        PatternPickerTray(
                            patterns = state.builtInPatterns,
                            selectedPatternId = activeWall.patternId,
                            hasCustomImage = activeWall.customImagePath != null,
                            onPatternSelected = onPatternSelected,
                            onImportWallPhotoClick = onImportWallPhotoClick
                        )
                    }
                    RoomToolMode.ERASER -> {
                        EraserTray(
                            wallName = activeWall.name,
                            brushRadiusNorm = state.eraserBrushSizeNorm,
                            strokeCount = activeWall.eraserStrokes.size,
                            onBrushChanged = onEraserBrushChanged
                        )
                    }
                    RoomToolMode.MANUAL_WALL -> {
                        ManualWallTray(
                            wallName = activeWall.name,
                            pendingCount = state.pendingManualCorners.size,
                            savedCornerCount = activeWall.manualCorners.size,
                            canDeleteWall = state.activeRoom.walls.size > 1,
                            onUndoPoint = onUndoLastManualCorner,
                            onFinishPolygon = onFinishManualWall,
                            onResetAuto = onClearManualCorners,
                            onDeleteWall = { onDeleteWall(activeWall.id) }
                        )
                    }
                    RoomToolMode.FURNITURE -> {
                        FurnitureCatalogTray(
                            items = state.catalogItems,
                            selectedCategory = state.selectedCatalogCategory,
                            onSelectCategory = onSelectCategory,
                            onPlaceFurniture = onPlaceFurniture
                        )
                    }
                    RoomToolMode.LIGHTING -> {
                        LightingTray(
                            isStudioPreview = state.useStudioPreview,
                            intensity = state.ambientLightIntensity,
                            onIntensityChanged = onLightIntensityChanged
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun WallSelectorStrip(
    walls: List<com.example.arhomedecorator.model.WallSurfaceConfig>,
    activeWallId: String,
    onSelectWall: (String) -> Unit,
    onAddWall: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        walls.forEachIndexed { index, wall ->
            val selected = wall.id == activeWallId
            Surface(
                onClick = { onSelectWall(wall.id) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else Color(0x28FFFFFF),
                modifier = Modifier.testTag("wall_selector_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(wall.colorArgb.toInt()))
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                    val ptsSuffix = if (wall.manualCorners.size >= 3) " (${wall.manualCorners.size})" else ""
                    Text(
                        text = "${wall.name}$ptsSuffix",
                        color = Color(0xFFFAF7F2),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            onClick = onAddWall,
            shape = RoundedCornerShape(12.dp),
            color = Color(0x38E4835E),
            modifier = Modifier.testTag("add_wall_button")
        ) {
            Text(
                text = "+ Add Wall",
                color = Color(0xFFFAF7F2),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun PatternPickerTray(
    patterns: List<WallPatternSpec>,
    selectedPatternId: String?,
    hasCustomImage: Boolean,
    onPatternSelected: (String?) -> Unit,
    onImportWallPhotoClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Wall Patterns (${patterns.size})",
                color = Color(0xFFFAF7F2),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPatternSelected(null) },
                    modifier = Modifier.testTag("clear_pattern_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Solid", color = Color(0xFFFAF7F2))
                }
                Button(
                    onClick = onImportWallPhotoClick,
                    modifier = Modifier.testTag("import_wall_photo_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasCustomImage) "Photo Active" else "Import Photo")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(patterns, key = { it.id }) { spec ->
                val tileBitmap = remember(spec.id) {
                    WallPatternGenerator.getPatternTile(spec, 128).asImageBitmap()
                }
                val isSelected = spec.id == selectedPatternId && !hasCustomImage
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPatternSelected(spec.id) }
                        .testTag("pattern_${spec.id}")
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color(0xFFE4835E) else Color(0x55FFFFFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Image(
                            bitmap = tileBitmap,
                            contentDescription = spec.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .size(16.dp)
                                    .background(Color(0xFFC85A32), CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = spec.name,
                        color = Color(0xFFE8E2D8),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EraserTray(
    wallName: String,
    brushRadiusNorm: Float,
    strokeCount: Int,
    onBrushChanged: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$wallName Finger Eraser", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.titleMedium)
            Text(
                text = "$strokeCount stroke${if (strokeCount == 1) "" else "s"}",
                color = Color(0xFFC8C2B8),
                style = MaterialTheme.typography.labelMedium
            )
        }
        Text(
            text = "Drag your finger over painted areas to reveal the original wall (use Undo for 1-step revert).",
            color = Color(0xFFD5CFC5),
            style = MaterialTheme.typography.labelSmall
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Brush", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(12.dp))
            Slider(
                value = brushRadiusNorm,
                onValueChange = onBrushChanged,
                valueRange = 0.015f..0.11f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("eraser_brush_slider")
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${(brushRadiusNorm * 1000).roundToInt()}px",
                color = Color(0xFFE8E2D8),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun ManualWallTray(
    wallName: String,
    pendingCount: Int,
    savedCornerCount: Int,
    canDeleteWall: Boolean,
    onUndoPoint: () -> Unit,
    onFinishPolygon: () -> Unit,
    onResetAuto: () -> Unit,
    onDeleteWall: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Outline $wallName (${pendingCount} pts)",
                    color = Color(0xFFFAF7F2),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = when {
                        pendingCount >= 3 -> "$pendingCount points placed — tap more corners or Apply Wall."
                        savedCornerCount >= 3 -> "$savedCornerCount-point shape active. Tap 3+ points to redraw."
                        else -> "Tap 3, 4, or more corners (for L-shapes, arches, or multiple walls)."
                    },
                    color = Color(0xFFD5CFC5),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (canDeleteWall) {
                IconButton(
                    onClick = onDeleteWall,
                    modifier = Modifier.testTag("delete_wall_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete $wallName",
                        tint = Color(0xFFFF8A75)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onFinishPolygon,
                enabled = pendingCount >= 3,
                modifier = Modifier.testTag("finish_wall_polygon_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (pendingCount >= 3) "Apply Wall ($pendingCount)" else "Apply Wall")
            }
            OutlinedButton(
                onClick = onUndoPoint,
                enabled = pendingCount > 0,
                modifier = Modifier.testTag("undo_wall_point_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Undo Pt", color = if (pendingCount > 0) Color(0xFFFAF7F2) else Color(0x66FAF7F2))
            }
            OutlinedButton(
                onClick = onResetAuto,
                modifier = Modifier.testTag("reset_manual_wall_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Reset", color = Color(0xFFFAF7F2))
            }
        }
    }
}

@Composable
private fun FurnitureCatalogTray(
    items: List<FurnitureCatalogItem>,
    selectedCategory: FurnitureCategory,
    onSelectCategory: (FurnitureCategory) -> Unit,
    onPlaceFurniture: (FurnitureCatalogItem) -> Unit
) {
    val filtered = remember(items, selectedCategory) {
        if (selectedCategory == FurnitureCategory.ALL) items
        else items.filter { it.category == selectedCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FurnitureCategory.entries.forEach { cat ->
                FilterChip(
                    selected = cat == selectedCategory,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) },
                    modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { item ->
                Surface(
                    onClick = { onPlaceFurniture(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF282E30),
                    modifier = Modifier
                        .width(156.dp)
                        .testTag("catalog_item_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.primaryColorArgb.toInt()))
                                    .border(1.dp, Color(item.accentColorArgb.toInt()), CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.priceRange,
                                color = Color(0xFFE4835E),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.name,
                            color = Color(0xFFFAF7F2),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.widthCm}×${item.heightCm}×${item.depthCm} cm",
                            color = Color(0xFFC8C2B8),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedFurnitureInspector(
    item: PlacedFurniture,
    onBeginTransform: () -> Unit,
    onRotationChanged: (Float) -> Unit,
    onScaleChanged: (Float) -> Unit,
    onElevationChanged: (Float) -> Unit,
    onTiltChanged: (Float) -> Unit,
    onEndTransform: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, color = Color(0xFFFAF7F2), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Scale: ${item.scaledWidthCm}W × ${item.scaledHeightCm}H × ${item.scaledDepthCm}D cm • Drag floor for X/Z, sliders for 3D lift/tilt",
                    color = Color(0xFFC8C2B8),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_furniture_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove furniture", tint = Color(0xFFFF8A75))
            }
            IconButton(
                onClick = onDone,
                modifier = Modifier.testTag("deselect_furniture_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close selection", tint = Color(0xFFFAF7F2))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3D Spin ${item.rotationDeg.roundToInt()}°", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
            Slider(
                value = item.rotationDeg,
                onValueChange = onRotationChanged,
                onValueChangeFinished = {
                    onBeginTransform()
                    onEndTransform()
                },
                valueRange = 0f..360f,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("furniture_rotate_slider")
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Size ${String.format(Locale.US, "%.2fx", item.scale)}", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
            Slider(
                value = item.scale,
                onValueChange = onScaleChanged,
                onValueChangeFinished = {
                    onBeginTransform()
                    onEndTransform()
                },
                valueRange = 0.45f..2.0f,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("furniture_scale_slider")
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3D Height ${item.elevationCm.roundToInt()}cm", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
            Slider(
                value = item.elevationCm,
                onValueChange = onElevationChanged,
                onValueChangeFinished = {
                    onBeginTransform()
                    onEndTransform()
                },
                valueRange = 0f..150f,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("furniture_elevation_slider")
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3D Tilt ${item.tiltDeg.roundToInt()}°", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
            Slider(
                value = item.tiltDeg,
                onValueChange = onTiltChanged,
                onValueChangeFinished = {
                    onBeginTransform()
                    onEndTransform()
                },
                valueRange = -25f..35f,
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("furniture_tilt_slider")
            )
        }
    }
}

@Composable
private fun LightingTray(
    isStudioPreview: Boolean,
    intensity: Float,
    onIntensityChanged: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Lighting-Matched Shading", color = Color(0xFFFAF7F2), style = MaterialTheme.typography.titleMedium)
            Text("${(intensity * 100).roundToInt()}%", color = Color(0xFFE4835E), fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = if (isStudioPreview) {
                "Adjust ambient room light to preview how furniture & wall paint adapt."
            } else {
                "Automatically synced with ARCore Light Estimation from your camera."
            },
            color = Color(0xFFD5CFC5),
            style = MaterialTheme.typography.labelSmall
        )
        if (isStudioPreview) {
            Slider(
                value = intensity,
                onValueChange = onIntensityChanged,
                valueRange = 0.35f..1.35f,
                modifier = Modifier.testTag("lighting_slider")
            )
        }
    }
}

@Composable
private fun BottomToolDock(
    selectedTool: RoomToolMode,
    onSelectTool: (RoomToolMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = HudTranslucent,
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RoomToolMode.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                val icon = when (tool) {
                    RoomToolMode.WALL_PAINT -> Icons.Rounded.Palette
                    RoomToolMode.WALL_PATTERN -> Icons.Outlined.Layers
                    RoomToolMode.ERASER -> Icons.Rounded.AutoFixNormal
                    RoomToolMode.MANUAL_WALL -> Icons.Rounded.CropFree
                    RoomToolMode.FURNITURE -> Icons.Rounded.Chair
                    RoomToolMode.LIGHTING -> Icons.Outlined.LightMode
                }
                Surface(
                    onClick = { onSelectTool(tool) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .height(50.dp)
                        .weight(1f)
                        .testTag("tool_${tool.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tool.label,
                            tint = if (isSelected) Color.White else Color(0xFFD5CFC5),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = tool.label,
                            color = if (isSelected) Color.White else Color(0xFFD5CFC5),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
