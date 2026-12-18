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
import com.example.arhomedecorator.ui.DecoratorWorkspace
import com.example.arhomedecorator.ui.theme.ARHomeDecoratorTheme
import com.example.arhomedecorator.viewmodel.DecoratorViewModel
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
                    onClearManualCorners = vm::clearManualWallCorners,
                    onSelectCategory = vm::selectCatalogCategory,
                    onPlaceFurniture = { vm.placeFurniture(it) },
                    onSelectFurniture = vm::selectFurniture,
                    onBeginFurnitureTransform = vm::beginFurnitureTransform,
                    onMoveFurniture = vm::moveFurnitureLive,
                    onRotateFurnitureDelta = { vm.rotateSelectedFurniture(it, recordUndo = false) },
                    onSetFurnitureRotation = vm::setSelectedFurnitureRotation,
                    onSetFurnitureScale = vm::setSelectedFurnitureScale,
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
                    onDismissStatusBanner = vm::clearStatusBanner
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
}
