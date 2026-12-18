package com.example.arhomedecorator

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.render.FurnitureGlRenderer
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.SessionPausedException
import com.google.ar.core.exceptions.UnavailableException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

private const val TAG = "ArScreen"

fun checkArCoreSupported(context: Context): Boolean {
    return try {
        val pm = context.packageManager
        val arCoreInstalled = try {
            pm.getPackageInfo("com.google.ar.core", 0)
            true
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            false
        }
        if (arCoreInstalled) {
            return com.google.ar.core.ArCoreApk.getInstance().checkAvailability(context).isSupported
        }
        if (isProbablyEmulator()) {
            return false
        }
        val installIntent = android.content.Intent("com.google.android.play.core.install.BIND_INSTALL_SERVICE")
            .setPackage("com.android.vending")
        val canBindPlayStore = pm.resolveService(installIntent, 0) != null
        if (!canBindPlayStore) {
            return false
        }
        com.google.ar.core.ArCoreApk.getInstance().checkAvailability(context).isSupported
    } catch (_: Throwable) {
        false
    }
}

private fun isProbablyEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.startsWith("unknown") ||
        Build.MODEL.contains("google_sdk") ||
        Build.MODEL.contains("Emulator") ||
        Build.MODEL.contains("Android SDK built for") ||
        Build.MANUFACTURER.contains("Genymotion") ||
        Build.HARDWARE.contains("goldfish") ||
        Build.HARDWARE.contains("ranchu") ||
        Build.PRODUCT.contains("sdk") ||
        Build.PRODUCT.contains("emulator") ||
        (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
}

fun captureGlSurfaceViewSnapshot(
    surfaceView: GLSurfaceView?,
    onResult: (Bitmap?) -> Unit
) {
    if (surfaceView == null || surfaceView.width <= 0 || surfaceView.height <= 0) {
        onResult(null)
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val bitmap = Bitmap.createBitmap(surfaceView.width, surfaceView.height, Bitmap.Config.ARGB_8888)
        try {
            android.view.PixelCopy.request(
                surfaceView,
                bitmap,
                { copyResult ->
                    if (copyResult == android.view.PixelCopy.SUCCESS) {
                        onResult(bitmap)
                    } else {
                        bitmap.recycle()
                        onResult(null)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (_: Throwable) {
            bitmap.recycle()
            onResult(null)
        }
    } else {
        onResult(null)
    }
}

@Composable
fun ArScreen(
    room: RoomDesign,
    selectedFurnitureId: String?,
    modifier: Modifier = Modifier,
    onTrackingUpdated: (floorCount: Int, wallCount: Int, lightIntensity: Float) -> Unit,
    onScanError: (String) -> Unit,
    onSurfaceViewReady: (GLSurfaceView?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestTrackingCb by rememberUpdatedState(onTrackingUpdated)
    val latestErrorCb by rememberUpdatedState(onScanError)

    val renderStateRef = remember {
        AtomicReference(
            ArRenderState(room = room, selectedFurnitureId = selectedFurnitureId)
        )
    }
    renderStateRef.set(ArRenderState(room = room, selectedFurnitureId = selectedFurnitureId))

    var glView by remember { mutableStateOf<GLSurfaceView?>(null) }
    val renderer = remember {
        ArRenderer(
            ctx = context.applicationContext,
            stateRef = renderStateRef,
            onTrackingUpdated = { f, w, light ->
                Handler(Looper.getMainLooper()).post { latestTrackingCb(f, w, light) }
            },
            onError = { msg ->
                Handler(Looper.getMainLooper()).post { latestErrorCb(msg) }
            }
        )
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView?.onResume()
                    renderer.resumeSession()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    renderer.pauseSession()
                    glView?.onPause()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    renderer.closeSession()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderer.closeSession()
            onSurfaceViewReady(null)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx: Context ->
                GLSurfaceView(ctx).apply {
                    preserveEGLContextOnPause = true
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glView = this
                    onSurfaceViewReady(this)
                }
            }
        )
    }
}

private data class ArRenderState(
    val room: RoomDesign,
    val selectedFurnitureId: String?
)

private class ArRenderer(
    private val ctx: Context,
    private val stateRef: AtomicReference<ArRenderState>,
    private val onTrackingUpdated: (Int, Int, Float) -> Unit,
    private val onError: (String) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    private var session: Session? = null
    private val background = BackgroundRenderer()
    private val furnitureRenderer = FurnitureGlRenderer()
    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private var lastReportedFloor = -1
    private var lastReportedWall = -1
    private var lastReportedLight = -1f
    private var surfaceWidth = 1
    private var surfaceHeight = 1

    fun resumeSession() {
        try {
            session?.resume()
        } catch (e: CameraNotAvailableException) {
            Log.e(TAG, "Camera unavailable on resume", e)
            onError("Camera unavailable. Close other camera apps or switch to Studio Preview.")
        }
    }

    fun pauseSession() {
        runCatching { session?.pause() }
    }

    fun closeSession() {
        runCatching { session?.close() }
        session = null
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val texId = background.createTexture()
        background.createProgram()
        furnitureRenderer.initGl()

        try {
            val s = Session(ctx)
            val cfg = Config(s).apply {
                planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
                updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            }
            s.configure(cfg)
            s.setCameraTextureName(texId)
            s.resume()
            session = s
        } catch (e: UnavailableException) {
            Log.e(TAG, "ARCore unavailable", e)
            onError("ARCore could not initialize on this device.")
        } catch (e: CameraNotAvailableException) {
            Log.e(TAG, "Camera not available", e)
            onError("Camera is busy or unavailable.")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        @Suppress("DEPRECATION")
        val rotation = (ctx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
            ?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        session?.setDisplayGeometry(rotation, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val s = session ?: return

        try {
            val frame: Frame = s.update()
            background.draw(frame)

            val camera = frame.camera
            camera.getViewMatrix(viewMatrix, 0)
            camera.getProjectionMatrix(projMatrix, 0, 0.1f, 30f)

            val planes = s.getAllTrackables(Plane::class.java)
            val trackingPlanes = planes.filter { it.trackingState == TrackingState.TRACKING }
            val floorPlanes = trackingPlanes.filter {
                it.type == Plane.Type.HORIZONTAL_UPWARD_FACING
            }
            val wallPlanes = trackingPlanes.filter { it.type == Plane.Type.VERTICAL }

            val pixelIntensity = frame.lightEstimate
                ?.takeIf { it.state == com.google.ar.core.LightEstimate.State.VALID }
                ?.pixelIntensity
                ?.coerceIn(0.35f, 1.35f) ?: 0.88f

            if (floorPlanes.size != lastReportedFloor ||
                wallPlanes.size != lastReportedWall ||
                kotlin.math.abs(pixelIntensity - lastReportedLight) > 0.08f
            ) {
                lastReportedFloor = floorPlanes.size
                lastReportedWall = wallPlanes.size
                lastReportedLight = pixelIntensity
                onTrackingUpdated(floorPlanes.size, wallPlanes.size, pixelIntensity)
            }

            val renderState = stateRef.get()
            // Render wall colours/patterns/erasers on all outlined walls or detected vertical planes
            furnitureRenderer.drawWallsOverlay(
                walls = renderState.room.walls,
                wallDetected = wallPlanes.isNotEmpty(),
                lightIntensity = pixelIntensity
            )

            // Render 3D furniture on detected floor height (or default room floor y)
            if (camera.trackingState == TrackingState.TRACKING) {
                val floorY = floorPlanes.firstOrNull()?.centerPose?.ty() ?: -1.1f
                furnitureRenderer.drawFurnitureList(
                    furniture = renderState.room.furniture,
                    selectedId = renderState.selectedFurnitureId,
                    viewMatrix = viewMatrix,
                    projMatrix = projMatrix,
                    floorY = floorY,
                    lightIntensity = pixelIntensity
                )
            }
        } catch (_: SessionPausedException) {
            // Session paused; skip frame cleanly
        } catch (e: CameraNotAvailableException) {
            Log.e(TAG, "Camera stopped", e)
            onError("Camera feed interrupted.")
        }
    }
}

/** Draws the camera image (an external OES texture) as a full-screen background. */
private class BackgroundRenderer {
    private var textureId = 0
    private var program = 0
    private var positionAttr = 0
    private var texCoordAttr = 0
    private var textureUniform = 0

    private val quadCoords: FloatBuffer = floatBuffer(
        floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
    )
    private val quadTexCoords: FloatBuffer = floatBuffer(FloatArray(8))

    fun createTexture(): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        return textureId
    }

    fun createProgram() {
        val vertex = """
            attribute vec4 a_Position;
            attribute vec2 a_TexCoord;
            varying vec2 v_TexCoord;
            void main() {
                gl_Position = a_Position;
                v_TexCoord = a_TexCoord;
            }
        """.trimIndent()
        val fragment = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 v_TexCoord;
            uniform samplerExternalOES u_Texture;
            void main() {
                gl_FragColor = texture2D(u_Texture, v_TexCoord);
            }
        """.trimIndent()
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER, vertex))
        GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, fragment))
        GLES20.glLinkProgram(program)
        positionAttr = GLES20.glGetAttribLocation(program, "a_Position")
        texCoordAttr = GLES20.glGetAttribLocation(program, "a_TexCoord")
        textureUniform = GLES20.glGetUniformLocation(program, "u_Texture")
    }

    fun draw(frame: Frame) {
        val screenQuad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val texQuad = FloatArray(8)
        frame.transformCoordinates2d(
            Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, screenQuad,
            Coordinates2d.TEXTURE_NORMALIZED, texQuad
        )
        quadTexCoords.clear()
        quadTexCoords.put(texQuad)
        quadTexCoords.position(0)

        GLES20.glDepthMask(false)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUniform1i(textureUniform, 0)

        GLES20.glEnableVertexAttribArray(positionAttr)
        GLES20.glVertexAttribPointer(positionAttr, 2, GLES20.GL_FLOAT, false, 0, quadCoords)
        GLES20.glEnableVertexAttribArray(texCoordAttr)
        GLES20.glVertexAttribPointer(texCoordAttr, 2, GLES20.GL_FLOAT, false, 0, quadTexCoords)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(positionAttr)
        GLES20.glDisableVertexAttribArray(texCoordAttr)
        GLES20.glDepthMask(true)
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(data); position(0) }
}