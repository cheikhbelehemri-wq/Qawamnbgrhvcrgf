package com.example.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.AnimationKey
import com.example.model.BodyProfile
import com.example.model.MuscleGroup
import com.example.three_d.GlbMeshParser
import com.example.three_d.GlbModelData
import com.example.three_d.GlbSkinningAnimator
import com.example.three_d.GlbSlotState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class GlRenderParams(
    val bodyProfile: BodyProfile,
    val animKey: AnimationKey,
    val targetMuscle: MuscleGroup?,
    val yaw: Float,
    val pitch: Float,
    val zoom: Float,
    val isWireframe: Boolean,
    val isPlaying: Boolean,
    val slowMo: Boolean,
    val bgColor: Color,
    val accentColor: Color
)

@Composable
fun GlbNativeViewport(
    glbReady: GlbSlotState.GlbAssetReady,
    bodyProfile: BodyProfile,
    animKey: AnimationKey,
    targetMuscle: MuscleGroup?,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    isWireframe: Boolean,
    isPlaying: Boolean,
    slowMo: Boolean,
    bgColor: Color,
    accentColor: Color,
    customGlbUri: Uri?,
    onFallbackToProcedural: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestParams = rememberUpdatedState(
        GlRenderParams(
            bodyProfile = bodyProfile,
            animKey = animKey,
            targetMuscle = targetMuscle,
            yaw = yaw,
            pitch = pitch,
            zoom = zoom,
            isWireframe = isWireframe,
            isPlaying = isPlaying,
            slowMo = slowMo,
            bgColor = bgColor,
            accentColor = accentColor
        )
    )
    val latestFallback = rememberUpdatedState(onFallbackToProcedural)

    val rendererHolder = remember(glbReady.sourcePath, customGlbUri) {
        NativeGlbThreadHolder(
            sourcePath = glbReady.sourcePath,
            customGlbUri = customGlbUri,
            paramsProvider = { latestParams.value },
            onFallback = { latestFallback.value.invoke() }
        )
    }

    DisposableEffect(rendererHolder) {
        onDispose { rendererHolder.stop() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        rendererHolder.start(ctx.applicationContext, surface, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        rendererHolder.resize(width, height)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        rendererHolder.stop()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private class NativeGlbThreadHolder(
    private val sourcePath: String,
    private val customGlbUri: Uri?,
    private val paramsProvider: () -> GlRenderParams,
    private val onFallback: () -> Unit
) {
    @Volatile
    private var running = false
    @Volatile
    private var surfaceWidth = 1
    @Volatile
    private var surfaceHeight = 1
    private var thread: Thread? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun start(appContext: Context, surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        stop()
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        running = true
        thread = Thread({
            runGlLoop(appContext, surfaceTexture)
        }, "QawamGLBThread").apply { start() }
    }

    fun resize(width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
    }

    fun stop() {
        running = false
        try {
            thread?.join(600)
        } catch (_: InterruptedException) {
        }
        thread = null
    }

    private fun openGlbStream(ctx: Context): java.io.InputStream? {
        return if (customGlbUri != null) {
            ctx.contentResolver.openInputStream(customGlbUri)
        } else {
            val assetRel = sourcePath.removePrefix("asset:///")
            ctx.assets.open(assetRel)
        }
    }

    private fun runGlLoop(ctx: Context, surfaceTexture: SurfaceTexture) {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        try {
            val model: GlbModelData = openGlbStream(ctx)?.use { GlbMeshParser.parse(it) }
                ?: throw IllegalStateException("Missing GLB stream")
            val animator = GlbSkinningAnimator(model)

            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                throw IllegalStateException("eglInitialize failed")
            }

            val attribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
                throw IllegalStateException("eglChooseConfig failed")
            }
            val config = configs[0]!!
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            eglSurface = EGL14.eglCreateWindowSurface(display, config, surfaceTexture, intArrayOf(EGL14.EGL_NONE), 0)
            if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) {
                throw IllegalStateException("eglMakeCurrent failed")
            }

            val meshProgram = createProgram(LIT_VERTEX_SHADER, LIT_FRAGMENT_SHADER)
            val lineProgram = createProgram(LINE_VERTEX_SHADER, LINE_FRAGMENT_SHADER)

            // Upload static index buffers and allocate dynamic vertex buffers per primitive
            val primCount = model.primitives.size
            val posVbos = IntArray(primCount)
            val normVbos = IntArray(primCount)
            val triIbos = IntArray(primCount)
            val wireIbos = IntArray(primCount)
            GLES20.glGenBuffers(primCount, posVbos, 0)
            GLES20.glGenBuffers(primCount, normVbos, 0)
            GLES20.glGenBuffers(primCount, triIbos, 0)
            GLES20.glGenBuffers(primCount, wireIbos, 0)

            val posDirectBufs = Array(primCount) { idx ->
                ByteBuffer.allocateDirect(model.primitives[idx].positions.size * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer()
            }
            val normDirectBufs = Array(primCount) { idx ->
                ByteBuffer.allocateDirect(model.primitives[idx].normals.size * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer()
            }

            for (i in 0 until primCount) {
                val prim = model.primitives[i]
                val idxBuf: ShortBuffer = ByteBuffer.allocateDirect(prim.indices.size * 2)
                    .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                        put(prim.indices); position(0)
                    }
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, triIbos[i])
                GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.indices.size * 2, idxBuf, GLES20.GL_STATIC_DRAW)

                val wireBuf: ShortBuffer = ByteBuffer.allocateDirect(prim.wireIndices.size * 2)
                    .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                        put(prim.wireIndices); position(0)
                    }
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, wireIbos[i])
                GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.wireIndices.size * 2, wireBuf, GLES20.GL_STATIC_DRAW)
            }
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

            // Floor Grid Buffer
            val gridVerts = buildFloorGridVertices()
            val gridBuf: FloatBuffer = ByteBuffer.allocateDirect(gridVerts.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(gridVerts); position(0)
                }

            // Static unit cube buffer for 3D Bench Pad & Barbell Props
            val cubeData = buildUnitCubeTriangles()
            val cubePosBuf: FloatBuffer = ByteBuffer.allocateDirect(cubeData.first.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(cubeData.first); position(0)
                }
            val cubeNormBuf: FloatBuffer = ByteBuffer.allocateDirect(cubeData.second.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(cubeData.second); position(0)
                }

            val projMat = FloatArray(16)
            val viewMat = FloatArray(16)
            val mvpMat = FloatArray(16)
            val modelMat = FloatArray(16)
            val propMvp = FloatArray(16)

            var phase = 0f
            var lastTimeNs = System.nanoTime()

            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthFunc(GLES20.GL_LEQUAL)

            while (running) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastTimeNs = nowNs

                val params = paramsProvider()
                if (params.isPlaying) {
                    val cycleSec = if (params.slowMo) 4.4f else 2.5f
                    phase = (phase + dt / cycleSec) % 1f
                }

                // Update skeletal pose and skin mesh
                animator.updatePose(params.animKey, phase, params.bodyProfile, params.targetMuscle)

                val w = surfaceWidth.coerceAtLeast(1)
                val h = surfaceHeight.coerceAtLeast(1)
                GLES20.glViewport(0, 0, w, h)
                GLES20.glClearColor(params.bgColor.red, params.bgColor.green, params.bgColor.blue, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

                val aspect = w.toFloat() / h.toFloat()
                Matrix.perspectiveM(projMat, 0, 38f, aspect, 0.1f, 30f)

                val targetY = if (params.animKey == AnimationKey.BENCH_PRESS || params.animKey == AnimationKey.PUSH_UP || params.animKey == AnimationKey.PLANK) {
                    0.55f
                } else {
                    0.90f
                }
                val camDist = 2.85f / params.zoom.coerceIn(0.6f, 1.8f)
                val cp = cos(params.pitch)
                val camX = camDist * cp * sin(params.yaw)
                val camY = targetY + camDist * sin(params.pitch)
                val camZ = camDist * cp * cos(params.yaw)
                Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, 0f, targetY, 0f, 0f, 1f, 0f)
                Matrix.multiplyMM(mvpMat, 0, projMat, 0, viewMat, 0)

                // 1. Draw Floor Grid
                GLES20.glUseProgram(lineProgram)
                val lPosLoc = GLES20.glGetAttribLocation(lineProgram, "aPosition")
                val lMvpLoc = GLES20.glGetUniformLocation(lineProgram, "uMvp")
                val lColLoc = GLES20.glGetUniformLocation(lineProgram, "uColor")
                GLES20.glUniformMatrix4fv(lMvpLoc, 1, false, mvpMat, 0)
                GLES20.glUniform4f(lColLoc, 0.45f, 0.50f, 0.58f, 0.45f)
                GLES20.glEnableVertexAttribArray(lPosLoc)
                GLES20.glVertexAttribPointer(lPosLoc, 3, GLES20.GL_FLOAT, false, 0, gridBuf)
                GLES20.glLineWidth(1.5f)
                GLES20.glDrawArrays(GLES20.GL_LINES, 0, gridVerts.size / 3)
                GLES20.glDisableVertexAttribArray(lPosLoc)

                // 2. Draw Gym Bench & Barbell Props for Bench/Barbell exercises
                if (params.animKey == AnimationKey.BENCH_PRESS) {
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = 0f, ty = 0.41f, tz = 0f, sx = 0.30f, sy = 0.06f, sz = 1.24f,
                        r = 0.16f, g = 0.19f, b = 0.24f, camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = 0f, ty = 0.20f, tz = -0.45f, sx = 0.06f, sy = 0.40f, sz = 0.06f,
                        r = 0.45f, g = 0.50f, b = 0.56f, camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = 0f, ty = 0.20f, tz = 0.45f, sx = 0.06f, sy = 0.40f, sz = 0.06f,
                        r = 0.45f, g = 0.50f, b = 0.56f, camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                    val s = 0.5f - 0.5f * cos(phase * 2f * PI.toFloat())
                    val barY = 0.72f + s * 0.34f
                    val barZ = -0.22f
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = 0f, ty = barY, tz = barZ, sx = 1.48f, sy = 0.03f, sz = 0.03f,
                        r = 0.78f, g = 0.82f, b = 0.88f, camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = -0.62f, ty = barY, tz = barZ, sx = 0.05f, sy = 0.26f, sz = 0.26f,
                        r = params.accentColor.red, g = params.accentColor.green, b = params.accentColor.blue,
                        camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                    drawLitBox(meshProgram, projMat, viewMat, modelMat, propMvp, cubePosBuf, cubeNormBuf,
                        tx = 0.62f, ty = barY, tz = barZ, sx = 0.05f, sy = 0.26f, sz = 0.26f,
                        r = params.accentColor.red, g = params.accentColor.green, b = params.accentColor.blue,
                        camX = camX, camY = camY, camZ = camZ, accent = params.accentColor)
                }

                // 3. Draw Skinned GLB Character Primitives
                for (i in 0 until primCount) {
                    val prim = model.primitives[i]
                    val pBuf = posDirectBufs[i].apply { clear(); put(animator.skinnedPositions[i]); position(0) }
                    val nBuf = normDirectBufs[i].apply { clear(); put(animator.skinnedNormals[i]); position(0) }

                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbos[i])
                    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, animator.skinnedPositions[i].size * 4, pBuf, GLES20.GL_DYNAMIC_DRAW)

                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, normVbos[i])
                    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, animator.skinnedNormals[i].size * 4, nBuf, GLES20.GL_DYNAMIC_DRAW)

                    if (params.isWireframe) {
                        GLES20.glUseProgram(lineProgram)
                        val posLoc = GLES20.glGetAttribLocation(lineProgram, "aPosition")
                        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(lineProgram, "uMvp"), 1, false, mvpMat, 0)
                        if (prim.isJointMaterial) {
                            GLES20.glUniform4f(GLES20.glGetUniformLocation(lineProgram, "uColor"), params.accentColor.red, params.accentColor.green, params.accentColor.blue, 0.9f)
                        } else {
                            GLES20.glUniform4f(GLES20.glGetUniformLocation(lineProgram, "uColor"), 0.72f, 0.78f, 0.86f, 0.85f)
                        }
                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbos[i])
                        GLES20.glEnableVertexAttribArray(posLoc)
                        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, 0)
                        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, wireIbos[i])
                        GLES20.glLineWidth(1.2f)
                        GLES20.glDrawElements(GLES20.GL_LINES, prim.wireIndices.size, GLES20.GL_UNSIGNED_SHORT, 0)
                        GLES20.glDisableVertexAttribArray(posLoc)
                    } else {
                        GLES20.glUseProgram(meshProgram)
                        val posLoc = GLES20.glGetAttribLocation(meshProgram, "aPosition")
                        val normLoc = GLES20.glGetAttribLocation(meshProgram, "aNormal")

                        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(meshProgram, "uMvp"), 1, false, mvpMat, 0)
                        Matrix.setIdentityM(modelMat, 0)
                        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(meshProgram, "uModel"), 1, false, modelMat, 0)
                        GLES20.glUniform3f(GLES20.glGetUniformLocation(meshProgram, "uCamPos"), camX, camY, camZ)
                        GLES20.glUniform3f(GLES20.glGetUniformLocation(meshProgram, "uAccent"), params.accentColor.red, params.accentColor.green, params.accentColor.blue)
                        GLES20.glUniform3f(GLES20.glGetUniformLocation(meshProgram, "uBaseColor"), prim.baseColor[0], prim.baseColor[1], prim.baseColor[2])

                        val targetRegion = targetMuscleHighlightRegion(params.targetMuscle)
                        GLES20.glUniform3f(
                            GLES20.glGetUniformLocation(meshProgram, "uTargetY"),
                            targetRegion.first,
                            targetRegion.second,
                            if (prim.isJointMaterial) 0.15f else 0.42f
                        )

                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVbos[i])
                        GLES20.glEnableVertexAttribArray(posLoc)
                        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, 0)

                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, normVbos[i])
                        GLES20.glEnableVertexAttribArray(normLoc)
                        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, 0)

                        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, triIbos[i])
                        GLES20.glDrawElements(GLES20.GL_TRIANGLES, prim.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)

                        GLES20.glDisableVertexAttribArray(posLoc)
                        GLES20.glDisableVertexAttribArray(normLoc)
                    }
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
                    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
                }

                EGL14.eglSwapBuffers(display, eglSurface)
                Thread.sleep(16)
            }
        } catch (_: Throwable) {
            mainHandler.post { onFallback() }
        } finally {
            if (display !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext)
                EGL14.eglTerminate(display)
            }
        }
    }
}

private fun targetMuscleHighlightRegion(muscle: MuscleGroup?): Pair<Float, Float> = when (muscle) {
    MuscleGroup.CHEST -> 1.15f to 1.42f
    MuscleGroup.BACK -> 1.05f to 1.44f
    MuscleGroup.SHOULDERS -> 1.32f to 1.54f
    MuscleGroup.ARMS -> 0.92f to 1.38f
    MuscleGroup.CORE -> 0.92f to 1.18f
    MuscleGroup.QUADS -> 0.48f to 0.92f
    MuscleGroup.HAMSTRINGS_GLUTES -> 0.52f to 0.96f
    null -> -10f to -10f
}

private fun drawLitBox(
    program: Int,
    projMat: FloatArray,
    viewMat: FloatArray,
    modelMat: FloatArray,
    mvpMat: FloatArray,
    posBuf: FloatBuffer,
    normBuf: FloatBuffer,
    tx: Float, ty: Float, tz: Float,
    sx: Float, sy: Float, sz: Float,
    r: Float, g: Float, b: Float,
    camX: Float, camY: Float, camZ: Float,
    accent: Color
) {
    GLES20.glUseProgram(program)
    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, tx, ty, tz)
    Matrix.scaleM(modelMat, 0, sx, sy, sz)
    val vm = FloatArray(16)
    Matrix.multiplyMM(vm, 0, viewMat, 0, modelMat, 0)
    Matrix.multiplyMM(mvpMat, 0, projMat, 0, vm, 0)

    val posLoc = GLES20.glGetAttribLocation(program, "aPosition")
    val normLoc = GLES20.glGetAttribLocation(program, "aNormal")
    GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uMvp"), 1, false, mvpMat, 0)
    GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uModel"), 1, false, modelMat, 0)
    GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uCamPos"), camX, camY, camZ)
    GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uAccent"), accent.red, accent.green, accent.blue)
    GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uBaseColor"), r, g, b)
    GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uTargetY"), -10f, -10f, 0f)

    GLES20.glEnableVertexAttribArray(posLoc)
    GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, posBuf)
    GLES20.glEnableVertexAttribArray(normLoc)
    GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, normBuf)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    GLES20.glDisableVertexAttribArray(posLoc)
    GLES20.glDisableVertexAttribArray(normLoc)
}

private fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
    val prog = GLES20.glCreateProgram()
    GLES20.glAttachShader(prog, vs)
    GLES20.glAttachShader(prog, fs)
    GLES20.glLinkProgram(prog)
    return prog
}

private fun compileShader(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    return shader
}

private fun buildFloorGridVertices(): FloatArray {
    val lines = mutableListOf<Float>()
    val span = 1.4f
    val steps = 7
    for (i in -steps..steps) {
        val t = i * (span / steps)
        lines.add(t); lines.add(0f); lines.add(-span)
        lines.add(t); lines.add(0f); lines.add(span)
        lines.add(-span); lines.add(0f); lines.add(t)
        lines.add(span); lines.add(0f); lines.add(t)
    }
    return lines.toFloatArray()
}

private fun buildUnitCubeTriangles(): Pair<FloatArray, FloatArray> {
    val p = ArrayList<Float>(36 * 3)
    val n = ArrayList<Float>(36 * 3)
    fun quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        val verts = floatArrayOf(ax, ay, az, bx, by, bz, cx, cy, cz, ax, ay, az, cx, cy, cz, dx, dy, dz)
        for (v in verts) p.add(v)
        repeat(6) { n.add(nx); n.add(ny); n.add(nz) }
    }
    val h = 0.5f
    quad(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
    quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
    quad(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
    quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
    quad(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
    quad(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
    return p.toFloatArray() to n.toFloatArray()
}

private const val LIT_VERTEX_SHADER = """
uniform mat4 uMvp;
uniform mat4 uModel;
attribute vec3 aPosition;
attribute vec3 aNormal;
varying vec3 vWorldPos;
varying vec3 vNormal;
void main() {
    vec4 wp = uModel * vec4(aPosition, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
    gl_Position = uMvp * vec4(aPosition, 1.0);
}
"""

private const val LIT_FRAGMENT_SHADER = """
precision mediump float;
uniform vec3 uCamPos;
uniform vec3 uBaseColor;
uniform vec3 uAccent;
uniform vec3 uTargetY;
varying vec3 vWorldPos;
varying vec3 vNormal;
void main() {
    vec3 N = normalize(vNormal);
    vec3 L1 = normalize(vec3(0.55, 0.85, 0.60));
    vec3 L2 = normalize(vec3(-0.65, 0.35, -0.50));
    vec3 V = normalize(uCamPos - vWorldPos);
    float diff = max(dot(N, L1), 0.0) * 0.78 + max(dot(N, L2), 0.0) * 0.25;
    float hemi = 0.26 + 0.14 * (N.y * 0.5 + 0.5);
    vec3 H = normalize(L1 + V);
    float spec = pow(max(dot(N, H), 0.0), 28.0) * 0.32;
    float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6) * 0.32;

    float zoneMask = smoothstep(uTargetY.x - 0.05, uTargetY.x + 0.06, vWorldPos.y)
                   * (1.0 - smoothstep(uTargetY.y - 0.06, uTargetY.y + 0.05, vWorldPos.y));
    vec3 matColor = mix(uBaseColor, uAccent, zoneMask * uTargetY.z);
    vec3 color = matColor * (hemi + diff) + vec3(spec) + uAccent * (rim * 0.45 + zoneMask * uTargetY.z * 0.12);
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
"""

private const val LINE_VERTEX_SHADER = """
uniform mat4 uMvp;
attribute vec3 aPosition;
void main() {
    gl_Position = uMvp * vec4(aPosition, 1.0);
}
"""

private const val LINE_FRAGMENT_SHADER = """
precision mediump float;
uniform vec4 uColor;
void main() {
    gl_FragColor = uColor;
}
"""
