package com.example.arhomedecorator.render

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.WallSurfaceConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * OpenGL ES 2.0 renderer for ARCore 3D furniture meshes (with ARCore LightEstimate shading)
 * and wall surface overlays (colour, pattern, photo, and finger-erased mask).
 */
class FurnitureGlRenderer {

    private var meshProgram = 0
    private var mvpMatrixUniform = 0
    private var modelMatrixUniform = 0
    private var lightUniform = 0
    private var highlightUniform = 0
    private var posAttr = 0
    private var normAttr = 0
    private var colorAttr = 0

    private var wallProgram = 0
    private var wallTexUniform = 0
    private var wallPosAttr = 0
    private var wallUvAttr = 0
    private var wallTextureId = 0

    private var lastWallKey: String? = null
    private var lastWallBitmap: Bitmap? = null

    private val modelMatrix = FloatArray(16)
    private val mvMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val wallUvBuffer = floatBuffer(
        floatArrayOf(
            0f, 0f,
            1f, 0f,
            1f, 1f,
            0f, 1f
        )
    )
    private val wallPosBuffer = floatBuffer(
        floatArrayOf(
            -1f, 1f,
            1f, 1f,
            1f, -1f,
            -1f, -1f
        )
    )

    fun initGl() {
        meshProgram = linkProgram(MESH_VERTEX_SHADER, MESH_FRAGMENT_SHADER)
        mvpMatrixUniform = GLES20.glGetUniformLocation(meshProgram, "u_MvpMatrix")
        modelMatrixUniform = GLES20.glGetUniformLocation(meshProgram, "u_ModelMatrix")
        lightUniform = GLES20.glGetUniformLocation(meshProgram, "u_LightIntensity")
        highlightUniform = GLES20.glGetUniformLocation(meshProgram, "u_SelectedHighlight")
        posAttr = GLES20.glGetAttribLocation(meshProgram, "a_Position")
        normAttr = GLES20.glGetAttribLocation(meshProgram, "a_Normal")
        colorAttr = GLES20.glGetAttribLocation(meshProgram, "a_Color")

        wallProgram = linkProgram(WALL_VERTEX_SHADER, WALL_FRAGMENT_SHADER)
        wallTexUniform = GLES20.glGetUniformLocation(wallProgram, "u_Texture")
        wallPosAttr = GLES20.glGetAttribLocation(wallProgram, "a_Position")
        wallUvAttr = GLES20.glGetAttribLocation(wallProgram, "a_TexCoord")

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        wallTextureId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, wallTextureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    fun drawWallsOverlay(
        walls: List<WallSurfaceConfig>,
        wallDetected: Boolean,
        lightIntensity: Float
    ) {
        val hasOutlinedWall = walls.any { it.manualCorners.size >= 3 }
        if (!hasOutlinedWall && !wallDetected) return

        val wallKey = buildString {
            append(wallDetected).append('|')
            append((lightIntensity * 10).toInt()).append('|')
            walls.forEach { w ->
                append(w.id).append(':')
                append(w.colorArgb).append(':')
                append(w.opacity).append(':')
                append(w.patternId).append(':')
                append(w.customImagePath).append(':')
                append(w.eraserStrokes.hashCode()).append(':')
                append(w.manualCorners.hashCode()).append(';')
            }
        }

        if (wallKey != lastWallKey) {
            lastWallKey = wallKey
            lastWallBitmap?.recycle()
            lastWallBitmap = WallPatternGenerator.renderWallsOverlayBitmap(
                walls = walls,
                width = 768,
                height = 768,
                defaultCorners = if (wallDetected) DEFAULT_DETECTED_WALL_QUAD else null,
                lightIntensity = lightIntensity
            )
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, wallTextureId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, lastWallBitmap, 0)
        }

        wallPosBuffer.position(0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)

        GLES20.glUseProgram(wallProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, wallTextureId)
        GLES20.glUniform1i(wallTexUniform, 0)

        GLES20.glEnableVertexAttribArray(wallPosAttr)
        GLES20.glVertexAttribPointer(wallPosAttr, 2, GLES20.GL_FLOAT, false, 0, wallPosBuffer)
        GLES20.glEnableVertexAttribArray(wallUvAttr)
        GLES20.glVertexAttribPointer(wallUvAttr, 2, GLES20.GL_FLOAT, false, 0, wallUvBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, 4)
        GLES20.glDisableVertexAttribArray(wallPosAttr)
        GLES20.glDisableVertexAttribArray(wallUvAttr)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    fun drawFurnitureList(
        furniture: List<PlacedFurniture>,
        selectedId: String?,
        viewMatrix: FloatArray,
        projMatrix: FloatArray,
        floorY: Float,
        lightIntensity: Float
    ) {
        if (furniture.isEmpty()) return
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(meshProgram)
        GLES20.glUniform1f(lightUniform, lightIntensity.coerceIn(0.35f, 1.35f))

        furniture.forEach { item ->
            val mesh = FurnitureMeshFactory.buildMesh(
                kind = item.meshKind,
                widthM = item.baseWidthCm / 100f,
                heightM = item.baseHeightCm / 100f,
                depthM = item.baseDepthCm / 100f,
                primaryArgb = item.primaryColorArgb,
                accentArgb = item.accentColorArgb
            )

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, item.worldX, floorY + item.elevationCm / 100f, item.worldZ)
            Matrix.rotateM(modelMatrix, 0, item.rotationDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, item.tiltDeg, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, item.scale, item.scale, item.scale)

            Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

            GLES20.glUniformMatrix4fv(mvpMatrixUniform, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(modelMatrixUniform, 1, false, modelMatrix, 0)
            GLES20.glUniform1f(highlightUniform, if (item.instanceId == selectedId) 0.18f else 0f)

            val posBuf = mesh.positionBuffer.apply { position(0) }
            val normBuf = mesh.normalBuffer.apply { position(0) }
            val colBuf = mesh.colorBuffer.apply { position(0) }

            GLES20.glEnableVertexAttribArray(posAttr)
            GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, 0, posBuf)
            GLES20.glEnableVertexAttribArray(normAttr)
            GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, 0, normBuf)
            GLES20.glEnableVertexAttribArray(colorAttr)
            GLES20.glVertexAttribPointer(colorAttr, 3, GLES20.GL_FLOAT, false, 0, colBuf)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

            GLES20.glDisableVertexAttribArray(posAttr)
            GLES20.glDisableVertexAttribArray(normAttr)
            GLES20.glDisableVertexAttribArray(colorAttr)
        }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    }

    private fun linkProgram(vertexSrc: String, fragmentSrc: String): Int {
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc))
        GLES20.glAttachShader(program, compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc))
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(data); position(0) }

    companion object {
        private val DEFAULT_DETECTED_WALL_QUAD = listOf(
            NormalizedPoint(0.12f, 0.14f),
            NormalizedPoint(0.88f, 0.14f),
            NormalizedPoint(0.88f, 0.62f),
            NormalizedPoint(0.12f, 0.62f)
        )

        private const val MESH_VERTEX_SHADER = """
            uniform mat4 u_MvpMatrix;
            uniform mat4 u_ModelMatrix;
            attribute vec4 a_Position;
            attribute vec3 a_Normal;
            attribute vec3 a_Color;
            varying vec3 v_WorldNormal;
            varying vec3 v_Color;
            void main() {
                gl_Position = u_MvpMatrix * a_Position;
                v_WorldNormal = normalize(mat3(u_ModelMatrix) * a_Normal);
                v_Color = a_Color;
            }
        """

        private const val MESH_FRAGMENT_SHADER = """
            precision mediump float;
            uniform float u_LightIntensity;
            uniform float u_SelectedHighlight;
            varying vec3 v_WorldNormal;
            varying vec3 v_Color;
            void main() {
                vec3 n = normalize(v_WorldNormal);
                vec3 keyDir = normalize(vec3(-0.35, 0.80, 0.48));
                vec3 viewDir = normalize(vec3(0.0, 0.25, 0.96));
                vec3 halfDir = normalize(keyDir + viewDir);
                float diffuse = max(dot(n, keyDir), 0.0);
                float hemi = 0.5 + 0.5 * n.y;
                float spec = pow(max(dot(n, halfDir), 0.0), 18.0) * 0.18;
                float shade = (0.30 + 0.16 * hemi + 0.54 * diffuse) * u_LightIntensity;
                vec3 lit = clamp(v_Color * shade + vec3(spec * u_LightIntensity + u_SelectedHighlight), 0.0, 1.0);
                gl_FragColor = vec4(lit, 1.0);
            }
        """

        private const val WALL_VERTEX_SHADER = """
            attribute vec2 a_Position;
            attribute vec2 a_TexCoord;
            varying vec2 v_TexCoord;
            void main() {
                gl_Position = vec4(a_Position, 0.0, 1.0);
                v_TexCoord = a_TexCoord;
            }
        """

        private const val WALL_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 v_TexCoord;
            uniform sampler2D u_Texture;
            void main() {
                gl_FragColor = texture2D(u_Texture, v_TexCoord);
            }
        """
    }
}
