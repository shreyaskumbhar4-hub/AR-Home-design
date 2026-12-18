package com.example.arhomedecorator

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.data.LocalRoomStorageRepository
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.ui.DecoratorWorkspace
import com.example.arhomedecorator.ui.theme.ARHomeDecoratorTheme
import com.example.arhomedecorator.viewmodel.DecoratorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecoratorUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun launchWorkspace(
        arSupported: Boolean = false,
        hasPermission: Boolean = false
    ): DecoratorViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = DecoratorViewModel(
            storage = LocalRoomStorageRepository(context),
            catalogItems = BuiltInCatalog.defaultFurniture,
            initialArSupported = arSupported,
            initialHasCameraPermission = hasPermission,
            initialIsOffline = false
        )
        composeRule.setContent {
            ARHomeDecoratorTheme {
                val state by vm.uiState.collectAsStateWithLifecycle()
                DecoratorWorkspace(
                    state = state,
                    arBackgroundContent = {},
                    onAllowCameraClick = {},
                    onTakeWallPicClick = {},
                    onPickRoomPhotoClick = {},
                    onClearRoomPhoto = vm::clearRoomPhoto,
                    onOpenStudioPreview = vm::enterStudioPreview,
                    onExitStudioPreview = vm::exitStudioPreview,
                    onSelectTool = vm::selectTool,
                    onWallColorSelected = vm::setWallColor,
                    onWallOpacityChanged = vm::setWallOpacity,
                    onPatternSelected = vm::selectWallPattern,
                    onImportWallPhotoClick = {},
                    onEraserBrushChanged = vm::setEraserBrushSize,
                    onBeginEraser = vm::beginEraserStroke,
                    onMoveEraser = vm::appendEraserPoint,
                    onEndEraser = vm::endEraserStroke,
                    onAddManualCorner = vm::addManualCorner,
                    onUndoLastManualCorner = vm::undoLastManualCorner,
                    onFinishManualWall = vm::finishManualWall,
                    onClearManualCorners = vm::clearManualWallCorners,
                    onSelectWall = vm::selectWall,
                    onAddWall = vm::addWall,
                    onDeleteWall = vm::deleteWall,
                    onSelectCategory = vm::selectCatalogCategory,
                    onPlaceFurniture = { vm.placeFurniture(it) },
                    onSelectFurniture = vm::selectFurniture,
                    onBeginFurnitureTransform = vm::beginFurnitureTransform,
                    onMoveFurniture = vm::moveFurnitureLive,
                    onRotateFurnitureDelta = { vm.rotateSelectedFurniture(it, recordUndo = false) },
                    onSetFurnitureRotation = vm::setSelectedFurnitureRotation,
                    onSetFurnitureScale = vm::setSelectedFurnitureScale,
                    onSetFurnitureElevation = vm::setSelectedFurnitureElevation,
                    onSetFurnitureTilt = vm::setSelectedFurnitureTilt,
                    onEndFurnitureTransform = vm::endFurnitureTransform,
                    onRemoveSelectedFurniture = vm::removeSelectedFurniture,
                    onUndo = vm::undo,
                    onToggleScaleCheck = vm::toggleScaleCheck,
                    onSnapshotClick = {},
                    onLightIntensityChanged = vm::setStudioLightIntensity,
                    onOpenRoomsSheet = { vm.setRoomsSheetVisible(true) },
                    onDismissRoomsSheet = { vm.setRoomsSheetVisible(false) },
                    onCreateRoom = vm::createNewRoom,
                    onSelectRoom = vm::switchToRoom,
                    onRenameActiveRoom = vm::renameActiveRoom,
                    onDeleteRoom = vm::deleteSavedRoom,
                    onToggleDemoMode = vm::setDemoMode,
                    onOpenCloudNotice = { vm.setCloudNoticeVisible(true) },
                    onDismissCloudNotice = { vm.setCloudNoticeVisible(false) },
                    onOpenPrivacyPolicy = { vm.setPrivacyPolicyVisible(true) },
                    onDismissPrivacyPolicy = { vm.setPrivacyPolicyVisible(false) },
                    onDismissStatusBanner = vm::clearStatusBanner,
                    onResetAllChanges = vm::resetAllChanges,
                    onToggleUpperPanel = vm::toggleUpperPanel,
                    onToggleBottomPanel = vm::toggleBottomPanel,
                    onApplyStylePreset = vm::applyStylePreset,
                    onToggleBeforeAfter = vm::toggleBeforeAfter,
                    onBeforeAfterSplitChanged = vm::setBeforeAfterSplit,
                    onToggleAdvanced3DControls = vm::toggleAdvanced3DControls,
                    onToggleWallSnap = vm::toggleWallSnap,
                    onTogglePhotoBlend = vm::togglePhotoBlendRealistic,
                    onFloorPitchChanged = vm::setFloorPitchDeg
                )
            }
        }
        composeRule.waitForIdle()
        return vm
    }

    @Test
    fun cuj_unsupportedDeviceShowsClearMessageAndOpensStudioTools() {
        launchWorkspace(arSupported = false, hasPermission = false)

        composeRule.onNodeWithTag("take_wall_pic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pick_room_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_studio_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Studio canvas & bottom tools are visible
        composeRule.onNodeWithTag("room_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("wall_color_wheel").assertIsDisplayed()

        // Switch to Patterns -> select Subway Tile
        composeRule.onNodeWithTag("tool_wall_pattern").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pattern_subway_tile").assertIsDisplayed().performClick()

        // Switch to Furniture -> place Nordic Sofa -> toggle Scale Check -> remove -> Undo
        composeRule.onNodeWithTag("tool_furniture").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_item_sofa_nordic").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scale_check_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_badge_sofa_nordic").assertIsDisplayed()

        composeRule.onNodeWithTag("remove_furniture_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_badge_sofa_nordic").assertDoesNotExist()

        composeRule.onNodeWithTag("undo_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_badge_sofa_nordic").assertIsDisplayed()
    }

    @Test
    fun cuj_roomsManagerCreatesNamedRoomTogglesDemoAndShowsDialogs() {
        launchWorkspace(arSupported = true, hasPermission = false)

        // Camera permission rationale shown first
        composeRule.onNodeWithTag("allow_camera_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_studio_button").performClick()
        composeRule.waitForIdle()

        // Open Rooms & Workspace dialog
        composeRule.onNodeWithTag("rooms_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_room_name_input").performTextInput("Bedroom")
        composeRule.onNodeWithTag("create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bedroom").assertIsDisplayed()

        // Open Privacy Policy from Top HUD
        composeRule.onNodeWithTag("info_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_privacy_dialog").assertIsDisplayed().performClick()
    }

    @Test
    fun cuj_wallPhotoModeDisplaysGuidanceQuickActionsAndClearPhoto() {
        val vm = launchWorkspace(arSupported = true, hasPermission = true)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalRoomStorageRepository(context)
        val tempFile = repo.createTempCameraCaptureFile()
        val rawBmp = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        rawBmp.eraseColor(android.graphics.Color.GRAY)
        tempFile.outputStream().use { rawBmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        rawBmp.recycle()

        vm.finalizeCapturedRoomPhoto(tempFile)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("room_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_take_pic_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_pick_photo_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("clear_room_photo_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("switch_live_ar_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("clear_room_photo_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNull(vm.uiState.value.activeRoom.roomPhotoPath)
        composeRule.onNodeWithTag("clear_room_photo_button").assertDoesNotExist()
        composeRule.onNodeWithTag("switch_live_ar_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cuj_multiPointPolygonAndMultipleWalls() {
        val vm = launchWorkspace(arSupported = false, hasPermission = false)
        composeRule.onNodeWithTag("open_studio_button").performClick()
        composeRule.waitForIdle()

        // Switch to Walls tool and outline a 6-point shape then undo 1 point to apply 5-point shape
        composeRule.onNodeWithTag("tool_manual_wall").performClick()
        composeRule.waitForIdle()

        listOf(
            NormalizedPoint(0.10f, 0.20f),
            NormalizedPoint(0.45f, 0.20f),
            NormalizedPoint(0.45f, 0.45f),
            NormalizedPoint(0.65f, 0.45f),
            NormalizedPoint(0.65f, 0.70f),
            NormalizedPoint(0.10f, 0.70f)
        ).forEach { vm.addManualCorner(it) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("undo_wall_point_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(5, vm.uiState.value.pendingManualCorners.size)

        composeRule.onNodeWithTag("finish_wall_polygon_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(5, vm.uiState.value.activeRoom.walls[0].manualCorners.size)

        // Add a second wall and select/delete it
        composeRule.onNodeWithTag("add_wall_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, vm.uiState.value.activeRoom.walls.size)
        composeRule.onNodeWithTag("wall_selector_1").performScrollTo().assertIsDisplayed()

        // Switch back to Wall 1 via chip
        composeRule.onNodeWithTag("wall_selector_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("wall_1", vm.uiState.value.activeRoom.activeWallId)

        // Select Wall 2 again, open Walls tray, and delete it
        composeRule.onNodeWithTag("wall_selector_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_manual_wall").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_wall_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.activeRoom.walls.size)
    }

    @Test
    fun cuj_separateWallColorsResetAllAndToggleUpperPanel() {
        val vm = launchWorkspace(arSupported = false, hasPermission = false)
        composeRule.onNodeWithTag("open_studio_button").performClick()
        composeRule.waitForIdle()

        // Add Wall 2 while on Colour tool and paint Wall 2 and Wall 1 separate colors
        composeRule.onNodeWithTag("add_wall_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, vm.uiState.value.activeRoom.walls.size)

        composeRule.onNodeWithTag("paint_swatch_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wall_selector_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("paint_swatch_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0xFFC85A32L, vm.uiState.value.activeRoom.walls[0].colorArgb)
        assertEquals(0xFF4A6B5DL, vm.uiState.value.activeRoom.walls[1].colorArgb)

        // Reset all changes restores single default wall, and Undo brings both back
        composeRule.onNodeWithTag("reset_all_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.activeRoom.walls.size)
        assertEquals(0xFFE6DDD0L, vm.uiState.value.activeRoom.wall.colorArgb)

        composeRule.onNodeWithTag("undo_button").performClick()
        composeRule.waitForIdle()
        assertEquals(2, vm.uiState.value.activeRoom.walls.size)

        // Hide upper panel with arrow -> rooms_button disappears, arrow remains visible
        composeRule.onNodeWithTag("rooms_button").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_upper_panel_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rooms_button").assertDoesNotExist()
        composeRule.onNodeWithTag("toggle_upper_panel_button").assertIsDisplayed()

        // Press arrow again -> upper panel comes back
        composeRule.onNodeWithTag("toggle_upper_panel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rooms_button").assertIsDisplayed()
    }

    @Test
    fun cuj_bottomPanelArrowToggleAnd3DFurnitureControls() {
        val vm = launchWorkspace(arSupported = false, hasPermission = false)
        composeRule.onNodeWithTag("open_studio_button").performClick()
        composeRule.waitForIdle()

        // Place a 3D sofa: Rotate and Size are visible by default; Height and Tilt are behind Fine-tune 3D
        composeRule.onNodeWithTag("tool_furniture").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_item_sofa_nordic").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("furniture_rotate_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("furniture_scale_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("furniture_elevation_slider").assertDoesNotExist()
        composeRule.onNodeWithTag("furniture_tilt_slider").assertDoesNotExist()

        composeRule.onNodeWithTag("toggle_advanced_3d_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("furniture_elevation_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("furniture_tilt_slider").performScrollTo().assertIsDisplayed()

        vm.setSelectedFurnitureElevation(45f)
        vm.setSelectedFurnitureTilt(12f)
        composeRule.waitForIdle()
        assertEquals(45f, vm.uiState.value.activeRoom.furniture.first().elevationCm, 0.01f)
        assertEquals(12f, vm.uiState.value.activeRoom.furniture.first().tiltDeg, 0.01f)

        // Press bottom arrow -> bottom dock & tray hide, arrow handle stays visible
        composeRule.onNodeWithTag("toggle_bottom_panel_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_furniture").assertDoesNotExist()
        composeRule.onNodeWithTag("toggle_bottom_panel_button").assertIsDisplayed()

        // Press bottom arrow again -> bottom panel comes back
        composeRule.onNodeWithTag("toggle_bottom_panel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_furniture").assertIsDisplayed()
    }

    @Test
    fun cuj_stylePresetsBudgetAndBeforeAfter() {
        val vm = launchWorkspace(arSupported = false, hasPermission = false)
        composeRule.onNodeWithTag("open_studio_button").performClick()
        composeRule.waitForIdle()

        // Open Furniture -> switch to Room Styles tab -> apply Japandi Warmth preset
        composeRule.onNodeWithTag("tool_furniture").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_styles_tab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("style_preset_japandi_warmth").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(4, vm.uiState.value.activeRoom.furniture.size)

        // Live Budget pill & Before/After toggle are shown in GuidanceStrip
        composeRule.onNodeWithTag("budget_hud_pill").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("before_after_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0.5f, vm.uiState.value.beforeAfterSplit ?: 0f, 0.01f)

        // Undo reverts the style preset
        composeRule.onNodeWithTag("undo_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, vm.uiState.value.activeRoom.furniture.size)
    }
}
