package com.example.arhomedecorator

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.data.LocalRoomStorageRepository
import com.example.arhomedecorator.data.RoomStorageRepository
import com.example.arhomedecorator.data.StoredWorkspace
import com.example.arhomedecorator.model.ArTrackingStatus
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.RoomToolMode
import com.example.arhomedecorator.render.FurnitureMeshFactory
import com.example.arhomedecorator.render.WallPatternGenerator
import com.example.arhomedecorator.render.renderStudioRoomToBitmap
import com.example.arhomedecorator.render.snapManualCornerPoint
import com.example.arhomedecorator.viewmodel.DecoratorViewModel
import com.example.arhomedecorator.viewmodel.UndoHistoryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecoratorViewModelTest {

    private class InMemoryRoomStorage : RoomStorageRepository {
        private var rooms = mutableListOf(RoomDesign(id = "living_room", name = "Living Room"))
        private var activeId = "living_room"

        override fun loadWorkspace(): StoredWorkspace =
            StoredWorkspace(activeRoomId = activeId, rooms = rooms.toList())

        override fun saveRoom(room: RoomDesign) {
            val idx = rooms.indexOfFirst { it.id == room.id }
            if (idx >= 0) rooms[idx] = room else rooms.add(0, room)
            activeId = room.id
        }

        override fun setActiveRoomId(roomId: String) {
            activeId = roomId
        }

        override fun deleteRoom(roomId: String) {
            rooms.removeAll { it.id == roomId }
            if (rooms.isEmpty()) rooms.add(RoomDesign(id = "living_room", name = "Living Room"))
            activeId = rooms.first().id
        }

        override fun importWallImage(uri: Uri): String? = null

        override fun createTempCameraCaptureFile(): File = File.createTempFile("test_cam_", ".jpg")

        override fun finalizeCapturedRoomPhoto(tempFile: File): String? = tempFile.absolutePath

        override fun importRoomPhoto(uri: Uri): String? = null
    }

    @Test
    fun `catalog has 15 to 20 items with price ranges and 10 to 20 patterns`() {
        assertTrue(BuiltInCatalog.defaultFurniture.size in 15..20)
        assertTrue(BuiltInCatalog.wallPatterns.size in 10..20)
        BuiltInCatalog.defaultFurniture.forEach { item ->
            assertTrue(item.priceRange.contains("$"))
            assertTrue(item.widthCm > 0 && item.heightCm > 0 && item.depthCm > 0)
            val mesh = FurnitureMeshFactory.buildMesh(
                kind = item.meshKind,
                widthM = item.widthCm / 100f,
                heightM = item.heightCm / 100f,
                depthM = item.depthCm / 100f,
                primaryArgb = item.primaryColorArgb,
                accentArgb = item.accentColorArgb
            )
            assertTrue(mesh.vertexCount > 0)
        }
        BuiltInCatalog.wallPatterns.forEach { spec ->
            val tile = WallPatternGenerator.getPatternTile(spec, 64)
            assertEquals(64, tile.width)
            assertEquals(64, tile.height)
        }
    }

    @Test
    fun `undo history caps at 25 steps and restores wall, eraser, and furniture state`() {
        val vm = DecoratorViewModel(storage = InMemoryRoomStorage())
        val initialColor = vm.uiState.value.activeRoom.wall.colorArgb

        for (i in 1..30) {
            vm.setWallColor(0xFF000000L + i)
        }
        assertTrue(vm.uiState.value.canUndo)
        assertEquals(UndoHistoryManager.MAX_UNDO_STEPS, vm.uiState.value.undoCount)

        repeat(UndoHistoryManager.MAX_UNDO_STEPS) { vm.undo() }
        assertFalse(vm.uiState.value.canUndo)
        assertEquals(0xFF000005L, vm.uiState.value.activeRoom.wall.colorArgb)

        // Verify eraser & furniture undo
        vm.setWallColor(initialColor)
        vm.beginEraserStroke(NormalizedPoint(0.2f, 0.2f))
        vm.appendEraserPoint(NormalizedPoint(0.4f, 0.4f))
        vm.endEraserStroke()
        assertEquals(1, vm.uiState.value.activeRoom.wall.eraserStrokes.size)

        val sofa = BuiltInCatalog.defaultFurniture.first()
        vm.placeFurniture(sofa)
        assertEquals(1, vm.uiState.value.activeRoom.furniture.size)

        vm.undo()
        assertEquals(0, vm.uiState.value.activeRoom.furniture.size)
        vm.undo()
        assertEquals(0, vm.uiState.value.activeRoom.wall.eraserStrokes.size)
    }

    @Test
    fun `manual four corner fallback collects 4 points and orders clockwise on apply`() {
        val vm = DecoratorViewModel(storage = InMemoryRoomStorage())
        vm.selectTool(RoomToolMode.MANUAL_WALL)

        // Tap corners in shuffled order
        vm.addManualCorner(NormalizedPoint(0.8f, 0.6f))
        vm.addManualCorner(NormalizedPoint(0.2f, 0.2f))
        vm.addManualCorner(NormalizedPoint(0.2f, 0.6f))
        assertEquals(3, vm.uiState.value.pendingManualCorners.size)

        vm.addManualCorner(NormalizedPoint(0.8f, 0.2f))
        assertEquals(4, vm.uiState.value.pendingManualCorners.size)

        vm.finishManualWall()
        assertEquals(0, vm.uiState.value.pendingManualCorners.size)
        val corners = vm.uiState.value.activeRoom.wall.manualCorners
        assertEquals(4, corners.size)
        // First corner should be top-left (0.2, 0.2)
        assertEquals(0.2f, corners[0].x, 0.01f)
        assertEquals(0.2f, corners[0].y, 0.01f)
    }

    @Test
    fun `manual polygon supports more than 4 points preserves concave order and supports undo point`() {
        val vm = DecoratorViewModel(storage = InMemoryRoomStorage())
        vm.selectTool(RoomToolMode.MANUAL_WALL)

        val lShapeCorners = listOf(
            NormalizedPoint(0.10f, 0.15f),
            NormalizedPoint(0.55f, 0.15f),
            NormalizedPoint(0.55f, 0.40f),
            NormalizedPoint(0.85f, 0.40f),
            NormalizedPoint(0.85f, 0.72f),
            NormalizedPoint(0.10f, 0.72f)
        )
        lShapeCorners.forEach { vm.addManualCorner(it) }
        vm.addManualCorner(NormalizedPoint(0.05f, 0.50f))
        assertEquals(7, vm.uiState.value.pendingManualCorners.size)

        vm.undoLastManualCorner()
        assertEquals(6, vm.uiState.value.pendingManualCorners.size)

        vm.finishManualWall()
        val savedCorners = vm.uiState.value.activeRoom.activeWall.manualCorners
        assertEquals(6, savedCorners.size)
        assertEquals(lShapeCorners, savedCorners)

        // Undo reverts to pre-outline corners
        vm.undo()
        assertTrue(vm.uiState.value.activeRoom.activeWall.manualCorners.isEmpty())
    }

    @Test
    fun `multiple walls maintain independent shapes colors patterns erasers and persist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalRoomStorageRepository(context)
        val vm1 = DecoratorViewModel(storage = repo1)

        // Configure Wall 1
        vm1.setWallColor(0xFFC85A32L)
        vm1.selectWallPattern(BuiltInCatalog.wallPatterns.first().id)

        // Add Wall 2 and outline a 5-point pentagon wall with its own color + eraser
        vm1.addWall()
        assertEquals(2, vm1.uiState.value.activeRoom.walls.size)
        val wall2Id = vm1.uiState.value.activeRoom.activeWallId
        assertEquals("Wall 2", vm1.uiState.value.activeRoom.activeWall.name)

        val pentagon = listOf(
            NormalizedPoint(0.50f, 0.12f),
            NormalizedPoint(0.82f, 0.25f),
            NormalizedPoint(0.82f, 0.65f),
            NormalizedPoint(0.50f, 0.72f),
            NormalizedPoint(0.35f, 0.45f)
        )
        pentagon.forEach { vm1.addManualCorner(it) }
        vm1.finishManualWall()
        vm1.setWallColor(0xFF3E5F6EL)
        vm1.beginEraserStroke(NormalizedPoint(0.6f, 0.4f))
        vm1.appendEraserPoint(NormalizedPoint(0.7f, 0.5f))
        vm1.endEraserStroke()

        // Switch back to Wall 1 and verify isolation
        vm1.selectWall("wall_1")
        assertEquals(0xFFC85A32L, vm1.uiState.value.activeRoom.activeWall.colorArgb)
        assertEquals(0, vm1.uiState.value.activeRoom.activeWall.eraserStrokes.size)

        // Reopen with fresh repository & ViewModel -> both walls persist
        val vm2 = DecoratorViewModel(storage = LocalRoomStorageRepository(context))
        assertEquals(2, vm2.uiState.value.activeRoom.walls.size)
        val reloadedWall2 = vm2.uiState.value.activeRoom.walls.first { it.id == wall2Id }
        assertEquals(5, reloadedWall2.manualCorners.size)
        assertEquals(0xFF3E5F6EL, reloadedWall2.colorArgb)
        assertEquals(1, reloadedWall2.eraserStrokes.size)

        // Render multi-wall room to snapshot bitmap cleanly
        val bmp = renderStudioRoomToBitmap(
            room = vm2.uiState.value.activeRoom,
            ambientLightIntensity = 0.8f,
            showScaleCheck = false,
            width = 320,
            height = 480
        )
        assertEquals(320, bmp.width)
        bmp.recycle()

        // Deleting Wall 2 leaves Wall 1 intact
        vm2.deleteWall(wall2Id)
        assertEquals(1, vm2.uiState.value.activeRoom.walls.size)
        assertEquals("wall_1", vm2.uiState.value.activeRoom.activeWallId)
    }

    @Test
    fun `scale check computes scaled dimensions and remove plus undo restores item`() {
        val vm = DecoratorViewModel(storage = InMemoryRoomStorage())
        val chair = BuiltInCatalog.defaultFurniture[1] // 78x80x82 cm
        vm.placeFurniture(chair)
        vm.setSelectedFurnitureScale(1.5f)

        val placed = vm.uiState.value.activeRoom.furniture.first()
        assertEquals(117, placed.scaledWidthCm)
        assertEquals(120, placed.scaledHeightCm)
        assertEquals(123, placed.scaledDepthCm)

        vm.removeSelectedFurniture()
        assertTrue(vm.uiState.value.activeRoom.furniture.isEmpty())
        assertNull(vm.uiState.value.selectedFurnitureId)

        vm.undo()
        assertEquals(1, vm.uiState.value.activeRoom.furniture.size)
    }

    @Test
    fun `local storage persists named rooms and reopen restores active room while demo mode stays isolated`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalRoomStorageRepository(context)
        val vm1 = DecoratorViewModel(storage = repo1)

        vm1.createNewRoom("Study")
        vm1.setWallColor(0xFFC85A32L)
        vm1.placeFurniture(BuiltInCatalog.defaultFurniture[3])
        val studyId = vm1.uiState.value.activeRoom.id

        // Simulate reopening app with a fresh Repository + ViewModel
        val repo2 = LocalRoomStorageRepository(context)
        val vm2 = DecoratorViewModel(storage = repo2)
        assertEquals(studyId, vm2.uiState.value.activeRoom.id)
        assertEquals("Study", vm2.uiState.value.activeRoom.name)
        assertEquals(0xFFC85A32L, vm2.uiState.value.activeRoom.wall.colorArgb)
        assertEquals(1, vm2.uiState.value.activeRoom.furniture.size)

        // Demo mode edits must not overwrite Study
        vm2.setDemoMode(true)
        assertTrue(vm2.uiState.value.isDemoMode)
        vm2.setWallColor(0xFF112233L)
        vm2.setDemoMode(false)
        assertFalse(vm2.uiState.value.isDemoMode)
        assertEquals("Study", vm2.uiState.value.activeRoom.name)
        assertEquals(0xFFC85A32L, vm2.uiState.value.activeRoom.wall.colorArgb)
    }

    @Test
    fun `ar tracking updates status and light intensity`() {
        val vm = DecoratorViewModel(
            storage = InMemoryRoomStorage(),
            initialArSupported = true,
            initialHasCameraPermission = true
        )
        assertEquals(ArTrackingStatus.SCANNING, vm.uiState.value.arStatus)
        vm.onArTrackingUpdated(floorCount = 1, wallCount = 0, lightIntensity = 0.72f)
        assertEquals(ArTrackingStatus.FLOOR_DETECTED, vm.uiState.value.arStatus)
        vm.onArTrackingUpdated(floorCount = 1, wallCount = 2, lightIntensity = 0.65f)
        assertEquals(ArTrackingStatus.WALL_AND_FLOOR_DETECTED, vm.uiState.value.arStatus)
        assertEquals(0.65f, vm.uiState.value.ambientLightIntensity, 0.01f)
        assertNotNull(BuiltInCatalog.loadCachedOrDefaultCatalog(ApplicationProvider.getApplicationContext()))
    }

    @Test
    fun `captured wall photo persists across reopen renders snapshot and allows returning to AR`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalRoomStorageRepository(context)
        val vm1 = DecoratorViewModel(
            storage = repo1,
            initialArSupported = true,
            initialHasCameraPermission = true
        )

        val tempFile = repo1.createTempCameraCaptureFile()
        val rawBmp = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        rawBmp.eraseColor(android.graphics.Color.LTGRAY)
        tempFile.outputStream().use { out ->
            rawBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        rawBmp.recycle()

        vm1.finalizeCapturedRoomPhoto(tempFile)
        val savedPhotoPath = vm1.uiState.value.activeRoom.roomPhotoPath
        assertNotNull(savedPhotoPath)
        assertTrue(File(savedPhotoPath!!).exists())
        assertTrue(vm1.uiState.value.useStudioPreview)
        assertEquals(ArTrackingStatus.STUDIO_PREVIEW, vm1.uiState.value.arStatus)

        vm1.setWallColor(0xFF4A6B5DL)
        vm1.placeFurniture(BuiltInCatalog.defaultFurniture.first())

        // Reopen app: should automatically restore Wall Photo mode with saved picture & edits
        val repo2 = LocalRoomStorageRepository(context)
        val vm2 = DecoratorViewModel(
            storage = repo2,
            initialArSupported = true,
            initialHasCameraPermission = true
        )
        assertEquals(savedPhotoPath, vm2.uiState.value.activeRoom.roomPhotoPath)
        assertTrue(vm2.uiState.value.useStudioPreview)
        assertEquals(0xFF4A6B5DL, vm2.uiState.value.activeRoom.wall.colorArgb)
        assertEquals(1, vm2.uiState.value.activeRoom.furniture.size)

        val snapshot = renderStudioRoomToBitmap(
            room = vm2.uiState.value.activeRoom,
            ambientLightIntensity = 0.85f,
            showScaleCheck = true,
            width = 360,
            height = 640
        )
        assertEquals(360, snapshot.width)
        assertEquals(640, snapshot.height)
        snapshot.recycle()

        // Clearing wall photo and switching back to Live AR works seamlessly
        vm2.clearRoomPhoto()
        assertNull(vm2.uiState.value.activeRoom.roomPhotoPath)
        vm2.exitStudioPreview()
        assertFalse(vm2.uiState.value.useStudioPreview)
        assertEquals(ArTrackingStatus.SCANNING, vm2.uiState.value.arStatus)
    }

    @Test
    fun `addWall assigns starter region and edits colors separately plus resetAllChanges and upper panel toggle`() {
        val vm = DecoratorViewModel(storage = InMemoryRoomStorage())
        vm.setWallColor(0xFFC85A32L)

        // Add Wall 2 while in Paint tool -> gets starter corners & keeps paint tool active
        vm.addWall()
        assertEquals(RoomToolMode.WALL_PAINT, vm.uiState.value.selectedTool)
        assertEquals(2, vm.uiState.value.activeRoom.walls.size)
        assertEquals(4, vm.uiState.value.activeRoom.activeWall.manualCorners.size)

        vm.setWallColor(0xFF4A6B5DL)
        assertEquals(0xFF4A6B5DL, vm.uiState.value.activeRoom.walls[1].colorArgb)
        assertEquals(0xFFC85A32L, vm.uiState.value.activeRoom.walls[0].colorArgb)

        // Place furniture then Reset All Changes -> preserves room name & photo, resets walls & furniture
        vm.placeFurniture(BuiltInCatalog.defaultFurniture.first())
        vm.resetAllChanges()
        assertEquals(1, vm.uiState.value.activeRoom.walls.size)
        assertEquals(0xFFE6DDD0L, vm.uiState.value.activeRoom.wall.colorArgb)
        assertTrue(vm.uiState.value.activeRoom.furniture.isEmpty())

        // Undo restores the 2 colored walls & placed furniture
        vm.undo()
        assertEquals(2, vm.uiState.value.activeRoom.walls.size)
        assertEquals(0xFF4A6B5DL, vm.uiState.value.activeRoom.walls[1].colorArgb)
        assertEquals(1, vm.uiState.value.activeRoom.furniture.size)

        // Toggle upper panel visibility
        assertFalse(vm.uiState.value.isUpperPanelHidden)
        vm.toggleUpperPanel()
        assertTrue(vm.uiState.value.isUpperPanelHidden)
        vm.toggleUpperPanel()
        assertFalse(vm.uiState.value.isUpperPanelHidden)
    }

    @Test
    fun `bottom panel toggle and 3D furniture elevation tilt and snapshot persist accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm1 = DecoratorViewModel(storage = LocalRoomStorageRepository(context))

        assertFalse(vm1.uiState.value.isBottomPanelHidden)
        vm1.toggleBottomPanel()
        assertTrue(vm1.uiState.value.isBottomPanelHidden)
        vm1.toggleBottomPanel()
        assertFalse(vm1.uiState.value.isBottomPanelHidden)

        val sofa = BuiltInCatalog.defaultFurniture.first()
        vm1.placeFurniture(sofa)
        val id = vm1.uiState.value.activeRoom.furniture.first().instanceId

        vm1.beginFurnitureTransform()
        vm1.moveFurnitureLive(id, 0.62f, 0.74f)
        vm1.setSelectedFurnitureRotation(42f)
        vm1.setSelectedFurnitureElevation(48f)
        vm1.setSelectedFurnitureTilt(14f)
        vm1.endFurnitureTransform()

        val placed = vm1.uiState.value.activeRoom.furniture.first()
        assertEquals(42f, placed.rotationDeg, 0.01f)
        assertEquals(48f, placed.elevationCm, 0.01f)
        assertEquals(14f, placed.tiltDeg, 0.01f)

        // Persist and reload from storage
        val vm2 = DecoratorViewModel(storage = LocalRoomStorageRepository(context))
        val reloaded = vm2.uiState.value.activeRoom.furniture.first()
        assertEquals(42f, reloaded.rotationDeg, 0.01f)
        assertEquals(48f, reloaded.elevationCm, 0.01f)
        assertEquals(14f, reloaded.tiltDeg, 0.01f)

        // Render 3D scene offscreen cleanly
        val snapshot = renderStudioRoomToBitmap(
            room = vm2.uiState.value.activeRoom,
            ambientLightIntensity = 0.95f,
            showScaleCheck = true,
            width = 360,
            height = 640
        )
        assertEquals(360, snapshot.width)
        assertEquals(640, snapshot.height)
        snapshot.recycle()
    }

    @Test
    fun `style preset applies coordinated room budget recommendations overlaps snap and floor pitch persist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm1 = DecoratorViewModel(storage = LocalRoomStorageRepository(context))

        // Apply Japandi Warmth preset in one step
        vm1.applyStylePreset("japandi_warmth")
        assertEquals(4, vm1.uiState.value.activeRoom.furniture.size)
        assertEquals("linen_weave", vm1.uiState.value.activeRoom.activeWall.patternId)

        val budget = BuiltInCatalog.calculateRoomBudget(
            vm1.uiState.value.activeRoom.furniture,
            vm1.uiState.value.catalogItems
        )
        assertEquals(4, budget.itemCount)
        assertTrue(budget.minUsd > 0 && budget.maxUsd >= budget.minUsd)

        // Color Harmony recommends matching items
        val recommended = BuiltInCatalog.findRecommendedCatalogIds(
            wallColorArgb = 0xFFC85A32L,
            wallPatternId = null,
            catalog = vm1.uiState.value.catalogItems
        )
        assertEquals(4, recommended.size)

        // Undo reverts the entire style preset cleanly
        vm1.undo()
        assertTrue(vm1.uiState.value.activeRoom.furniture.isEmpty())

        // Clearance overlap detection flags two pieces placed closely on the floor
        vm1.placeFurniture(BuiltInCatalog.defaultFurniture.first(), normX = 0.50f, normY = 0.68f)
        vm1.placeFurniture(BuiltInCatalog.defaultFurniture[1], normX = 0.51f, normY = 0.68f)
        val overlaps = BuiltInCatalog.detectFurnitureOverlaps(vm1.uiState.value.activeRoom.furniture)
        assertEquals(2, overlaps.size)

        // Snap 90° aligns near-aligned X coordinate to previous point
        val (snapped, snapLabel) = snapManualCornerPoint(
            raw = NormalizedPoint(0.215f, 0.65f),
            previousCorners = listOf(NormalizedPoint(0.20f, 0.20f)),
            enabled = true
        )
        assertEquals(0.20f, snapped.x, 0.0001f)
        assertEquals("90° Snap", snapLabel)

        // Floor pitch persists & UI toggles work
        vm1.setFloorPitchDeg(8f)
        vm1.toggleBeforeAfter()
        assertEquals(0.5f, vm1.uiState.value.beforeAfterSplit ?: 0f, 0.001f)
        vm1.toggleAdvanced3DControls()
        assertTrue(vm1.uiState.value.showAdvanced3DControls)

        val vm2 = DecoratorViewModel(storage = LocalRoomStorageRepository(context))
        assertEquals(8f, vm2.uiState.value.activeRoom.floorPitchDeg, 0.01f)
    }
}
