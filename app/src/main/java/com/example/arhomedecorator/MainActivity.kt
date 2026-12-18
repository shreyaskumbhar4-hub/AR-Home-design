package com.example.arhomedecorator

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.arhomedecorator.data.BuiltInCatalog
import com.example.arhomedecorator.data.LocalRoomStorageRepository
import com.example.arhomedecorator.data.SnapshotExporter
import com.example.arhomedecorator.render.renderStudioRoomToBitmap
import com.example.arhomedecorator.ui.DecoratorWorkspace
import com.example.arhomedecorator.ui.theme.ARHomeDecoratorTheme
import com.example.arhomedecorator.viewmodel.DecoratorViewModel
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ARHomeDecoratorTheme {
                val context = LocalContext.current
                val storage = remember(context) {
                    LocalRoomStorageRepository(context.applicationContext)
                }
                val viewModel: DecoratorViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val catalog = BuiltInCatalog.loadCachedOrDefaultCatalog(app)
                            val arSupported = checkArCoreSupported(app)
                            val hasCam = ContextCompat.checkSelfPermission(
                                app,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            DecoratorViewModel(
                                storage = storage,
                                catalogItems = catalog,
                                initialArSupported = arSupported,
                                initialHasCameraPermission = hasCam,
                                initialIsOffline = isCurrentlyOffline(app)
                            )
                        }
                    }
                )

                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var activeGlView by remember { mutableStateOf<GLSurfaceView?>(null) }
                var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
                var pendingTakePicAfterPermission by remember { mutableStateOf(false) }

                val takeWallPictureLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.TakePicture()
                ) { success ->
                    val captureFile = pendingCaptureFile
                    pendingCaptureFile = null
                    if (success && captureFile != null) {
                        viewModel.finalizeCapturedRoomPhoto(captureFile)
                    } else {
                        captureFile?.delete()
                    }
                }

                fun launchWallPhotoCamera() {
                    val tempFile = storage.createTempCameraCaptureFile()
                    pendingCaptureFile = tempFile
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile
                    )
                    runCatching {
                        takeWallPictureLauncher.launch(uri)
                    }.onFailure {
                        pendingCaptureFile = null
                        tempFile.delete()
                        viewModel.showStatusBanner("Camera app unavailable. Use Pick Photo to select a room image.")
                    }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    viewModel.onCameraPermissionChanged(granted)
                    if (pendingTakePicAfterPermission) {
                        pendingTakePicAfterPermission = false
                        if (granted) {
                            launchWallPhotoCamera()
                        } else {
                            viewModel.showStatusBanner("Camera permission denied. You can pick a room photo from your gallery instead.")
                        }
                    }
                }

                val wallTexturePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importWallImage(uri)
                    }
                }

                val roomPhotoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importRoomPhoto(uri)
                    }
                }

                LaunchedEffect(Unit) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.onCameraPermissionChanged(granted)
                }

                DisposableEffect(context) {
                    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    val callback = object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            viewModel.setOffline(false)
                        }

                        override fun onLost(network: Network) {
                            viewModel.setOffline(isCurrentlyOffline(context))
                        }
                    }
                    runCatching { cm?.registerDefaultNetworkCallback(callback) }
                    onDispose {
                        runCatching { cm?.unregisterNetworkCallback(callback) }
                    }
                }

                DecoratorWorkspace(
                    state = state,
                    arBackgroundContent = {
                        ArScreen(
                            room = state.activeRoom,
                            selectedFurnitureId = state.selectedFurnitureId,
                            onTrackingUpdated = viewModel::onArTrackingUpdated,
                            onScanError = viewModel::onArScanFailed,
                            onSurfaceViewReady = { activeGlView = it }
                        )
                    },
                    onAllowCameraClick = {
                        pendingTakePicAfterPermission = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onTakeWallPicClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            launchWallPhotoCamera()
                        } else {
                            pendingTakePicAfterPermission = true
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickRoomPhotoClick = {
                        roomPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearRoomPhoto = viewModel::clearRoomPhoto,
                    onOpenStudioPreview = viewModel::enterStudioPreview,
                    onExitStudioPreview = viewModel::exitStudioPreview,
                    onSelectTool = viewModel::selectTool,
                    onWallColorSelected = viewModel::setWallColor,
                    onWallOpacityChanged = viewModel::setWallOpacity,
                    onPatternSelected = viewModel::selectWallPattern,
                    onImportWallPhotoClick = {
                        wallTexturePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onEraserBrushChanged = viewModel::setEraserBrushSize,
                    onBeginEraser = viewModel::beginEraserStroke,
                    onMoveEraser = viewModel::appendEraserPoint,
                    onEndEraser = viewModel::endEraserStroke,
                    onAddManualCorner = viewModel::addManualCorner,
                    onUndoLastManualCorner = viewModel::undoLastManualCorner,
                    onFinishManualWall = viewModel::finishManualWall,
                    onClearManualCorners = viewModel::clearManualWallCorners,
                    onSelectWall = viewModel::selectWall,
                    onAddWall = viewModel::addWall,
                    onDeleteWall = viewModel::deleteWall,
                    onSelectCategory = viewModel::selectCatalogCategory,
                    onPlaceFurniture = { item -> viewModel.placeFurniture(item) },
                    onSelectFurniture = viewModel::selectFurniture,
                    onBeginFurnitureTransform = viewModel::beginFurnitureTransform,
                    onMoveFurniture = viewModel::moveFurnitureLive,
                    onRotateFurnitureDelta = { delta ->
                        viewModel.rotateSelectedFurniture(delta, recordUndo = false)
                    },
                    onSetFurnitureRotation = viewModel::setSelectedFurnitureRotation,
                    onSetFurnitureScale = viewModel::setSelectedFurnitureScale,
                    onSetFurnitureElevation = viewModel::setSelectedFurnitureElevation,
                    onSetFurnitureTilt = viewModel::setSelectedFurnitureTilt,
                    onEndFurnitureTransform = viewModel::endFurnitureTransform,
                    onRemoveSelectedFurniture = viewModel::removeSelectedFurniture,
                    onUndo = viewModel::undo,
                    onToggleScaleCheck = viewModel::toggleScaleCheck,
                    onSnapshotClick = {
                        if (state.useStudioPreview || activeGlView == null) {
                            val bmp = renderStudioRoomToBitmap(
                                room = state.activeRoom,
                                ambientLightIntensity = state.ambientLightIntensity,
                                showScaleCheck = state.showScaleCheck
                            )
                            SnapshotExporter.saveAndShareSnapshot(context, bmp, state.activeRoom.name)
                                .onSuccess { viewModel.showStatusBanner("Snapshot saved & ready to share.") }
                                .onFailure { viewModel.showStatusBanner("Snapshot failed: ${it.localizedMessage}") }
                            bmp.recycle()
                        } else {
                            captureGlSurfaceViewSnapshot(activeGlView) { bmp ->
                                if (bmp != null) {
                                    SnapshotExporter.saveAndShareSnapshot(context, bmp, state.activeRoom.name)
                                        .onSuccess { viewModel.showStatusBanner("AR snapshot saved & ready to share.") }
                                        .onFailure { viewModel.showStatusBanner("Snapshot failed: ${it.localizedMessage}") }
                                    bmp.recycle()
                                } else {
                                    viewModel.showStatusBanner("Could not capture AR frame.")
                                }
                            }
                        }
                    },
                    onLightIntensityChanged = viewModel::setStudioLightIntensity,
                    onOpenRoomsSheet = { viewModel.setRoomsSheetVisible(true) },
                    onDismissRoomsSheet = { viewModel.setRoomsSheetVisible(false) },
                    onCreateRoom = viewModel::createNewRoom,
                    onSelectRoom = viewModel::switchToRoom,
                    onRenameActiveRoom = viewModel::renameActiveRoom,
                    onDeleteRoom = viewModel::deleteSavedRoom,
                    onToggleDemoMode = viewModel::setDemoMode,
                    onOpenCloudNotice = { viewModel.setCloudNoticeVisible(true) },
                    onDismissCloudNotice = { viewModel.setCloudNoticeVisible(false) },
                    onOpenPrivacyPolicy = { viewModel.setPrivacyPolicyVisible(true) },
                    onDismissPrivacyPolicy = { viewModel.setPrivacyPolicyVisible(false) },
                    onDismissStatusBanner = viewModel::clearStatusBanner,
                    onResetAllChanges = viewModel::resetAllChanges,
                    onToggleUpperPanel = viewModel::toggleUpperPanel,
                    onToggleBottomPanel = viewModel::toggleBottomPanel,
                    onApplyStylePreset = viewModel::applyStylePreset,
                    onToggleBeforeAfter = viewModel::toggleBeforeAfter,
                    onBeforeAfterSplitChanged = viewModel::setBeforeAfterSplit,
                    onToggleAdvanced3DControls = viewModel::toggleAdvanced3DControls,
                    onToggleWallSnap = viewModel::toggleWallSnap,
                    onTogglePhotoBlend = viewModel::togglePhotoBlendRealistic,
                    onFloorPitchChanged = viewModel::setFloorPitchDeg
                )
            }
        }
    }
}

private fun isCurrentlyOffline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return true
    val caps = cm.getNetworkCapabilities(network) ?: return true
    return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
