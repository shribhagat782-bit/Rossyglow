package com.example.beauty

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import androidx.camera.core.CameraEffect
import androidx.camera.core.SurfaceOutput
import androidx.camera.core.SurfaceProcessor
import androidx.camera.core.SurfaceRequest
import androidx.core.util.Consumer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class RosyCameraEffect(
    processor: BeautySurfaceProcessor,
    errorListener: Consumer<Throwable>,
) : CameraEffect(
    PREVIEW,
    processor.glExecutor,
    processor,
    errorListener,
)

/**
 * CameraX SurfaceProcessor that runs our RosyBeauty GLSL shader on the live preview stream
 * via EGL14 + OpenGL ES 2.0 on a dedicated GL render thread.
 */
class BeautySurfaceProcessor : SurfaceProcessor {

    companion object {
        private const val TAG = "BeautySurfaceProcessor"

        private val QUAD_VERTICES = floatArrayOf(
            // X, Y, U, V
            -1f, -1f, 0f, 0f,
             1f, -1f, 1f, 0f,
            -1f,  1f, 0f, 1f,
             1f,  1f, 1f, 1f,
        )
    }

    private val glThread = HandlerThread("RosyGlow-GL").apply { start() }
    private val glHandler = Handler(glThread.looper)
    val glExecutor: Executor = Executor { runnable ->
        if (!released.get()) {
            glHandler.post(runnable)
        }
    }

    private val released = AtomicBoolean(false)
    private val settingsRef = AtomicReference(BeautyPresets.SAKURA_PINK.toSettings())
    private val compareRawRef = AtomicBoolean(false)

    // EGL / GL state — accessed exclusively on glThread
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglConfig: EGLConfig? = null
    private var dummySurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var program = 0
    private var aPositionLoc = -1
    private var aTextureCoordLoc = -1
    private var uTexMatrixLoc = -1
    private var uTextureLoc = -1
    private var uTexelSizeLoc = -1
    private var uSmoothLoc = -1
    private var uFairnessLoc = -1
    private var uRosyPinkLoc = -1
    private var uSoftGlowLoc = -1
    private var uCompareRawLoc = -1

    private var oesTextureId = 0
    private var activeInputTexture: SurfaceTexture? = null
    private var inputWidth = 1080
    private var inputHeight = 1920

    private val outputSurfaces = LinkedHashMap<SurfaceOutput, EGLSurface>()
    private val stMatrix = FloatArray(16)
    private val glMatrix = FloatArray(16)

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_VERTICES)
            position(0)
        }

    fun updateSettings(settings: BeautySettings) {
        settingsRef.set(settings.clamped())
    }

    fun setCompareRaw(raw: Boolean) {
        compareRawRef.set(raw)
    }

    override fun onInputSurface(request: SurfaceRequest) {
        if (released.get()) {
            request.willNotProvideSurface()
            return
        }
        glExecutor.execute {
            if (released.get()) {
                request.willNotProvideSurface()
                return@execute
            }
            ensureGlInitialized()

            inputWidth = request.resolution.width.coerceAtLeast(1)
            inputHeight = request.resolution.height.coerceAtLeast(1)

            val surfaceTexture = SurfaceTexture(oesTextureId).apply {
                setDefaultBufferSize(inputWidth, inputHeight)
            }
            activeInputTexture = surfaceTexture
            val surface = Surface(surfaceTexture)

            surfaceTexture.setOnFrameAvailableListener({ st ->
                if (!released.get() && st === activeInputTexture) {
                    renderAvailableFrame(st)
                }
            }, glHandler)

            request.provideSurface(surface, glExecutor) {
                surface.release()
                surfaceTexture.setOnFrameAvailableListener(null)
                surfaceTexture.release()
                if (activeInputTexture === surfaceTexture) {
                    activeInputTexture = null
                }
            }
        }
    }

    override fun onOutputSurface(surfaceOutput: SurfaceOutput) {
        if (released.get()) {
            surfaceOutput.close()
            return
        }
        glExecutor.execute {
            if (released.get()) {
                surfaceOutput.close()
                return@execute
            }
            ensureGlInitialized()
            val surface = surfaceOutput.getSurface(glExecutor) { event ->
                if (event.eventCode == SurfaceOutput.Event.EVENT_REQUEST_CLOSE) {
                    closeOutputSurface(surfaceOutput)
                }
            }
            val eglSurface = createWindowSurface(surface)
            if (eglSurface != EGL14.EGL_NO_SURFACE) {
                outputSurfaces[surfaceOutput] = eglSurface
            } else {
                surfaceOutput.close()
            }
        }
    }

    fun release() {
        if (released.compareAndSet(false, true)) {
            glHandler.post {
                activeInputTexture?.let {
                    it.setOnFrameAvailableListener(null)
                    it.release()
                }
                activeInputTexture = null

                outputSurfaces.keys.toList().forEach { closeOutputSurface(it) }
                outputSurfaces.clear()

                if (oesTextureId != 0) {
                    GLES20.glDeleteTextures(1, intArrayOf(oesTextureId), 0)
                    oesTextureId = 0
                }
                if (program != 0) {
                    GLES20.glDeleteProgram(program)
                    program = 0
                }
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(
                        eglDisplay,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT,
                    )
                    if (dummySurface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(eglDisplay, dummySurface)
                        dummySurface = EGL14.EGL_NO_SURFACE
                    }
                    if (eglContext != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(eglDisplay, eglContext)
                        eglContext = EGL14.EGL_NO_CONTEXT
                    }
                    EGL14.eglTerminate(eglDisplay)
                    eglDisplay = EGL14.EGL_NO_DISPLAY
                }
                glThread.quitSafely()
            }
        }
    }

    private fun closeOutputSurface(surfaceOutput: SurfaceOutput) {
        val eglSurface = outputSurfaces.remove(surfaceOutput)
        if (eglSurface != null && eglSurface != EGL14.EGL_NO_SURFACE && eglDisplay != EGL14.EGL_NO_DISPLAY) {
            if (dummySurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(eglDisplay, dummySurface, dummySurface, eglContext)
            }
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
        }
        surfaceOutput.close()
    }

    private fun ensureGlInitialized() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) return

        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(display, version, 0, version, 1)

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0)
        val config = configs[0] ?: throw IllegalStateException("No EGLConfig found")

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE,
        )
        val context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)

        val pbufferAttribs = intArrayOf(
            EGL14.EGL_WIDTH, 1,
            EGL14.EGL_HEIGHT, 1,
            EGL14.EGL_NONE,
        )
        val pbuffer = EGL14.eglCreatePbufferSurface(display, config, pbufferAttribs, 0)
        EGL14.eglMakeCurrent(display, pbuffer, pbuffer, context)

        eglDisplay = display
        eglConfig = config
        eglContext = context
        dummySurface = pbuffer

        program = RosyBeautyShader.createProgram(
            RosyBeautyShader.VERTEX_SHADER,
            RosyBeautyShader.FRAGMENT_SHADER_OES,
        )
        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTextureCoordLoc = GLES20.glGetAttribLocation(program, "aTextureCoord")
        uTexMatrixLoc = GLES20.glGetUniformLocation(program, "uTexMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(program, "uTexture")
        uTexelSizeLoc = GLES20.glGetUniformLocation(program, "uTexelSize")
        uSmoothLoc = GLES20.glGetUniformLocation(program, "uSmooth")
        uFairnessLoc = GLES20.glGetUniformLocation(program, "uFairness")
        uRosyPinkLoc = GLES20.glGetUniformLocation(program, "uRosyPink")
        uSoftGlowLoc = GLES20.glGetUniformLocation(program, "uSoftGlow")
        uCompareRawLoc = GLES20.glGetUniformLocation(program, "uCompareRaw")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        oesTextureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun createWindowSurface(surface: Surface): EGLSurface {
        val config = eglConfig ?: return EGL14.EGL_NO_SURFACE
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        return try {
            EGL14.eglCreateWindowSurface(eglDisplay, config, surface, surfaceAttribs, 0)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create EGL window surface", e)
            EGL14.EGL_NO_SURFACE
        }
    }

    private fun renderAvailableFrame(surfaceTexture: SurfaceTexture) {
        if (eglDisplay == EGL14.EGL_NO_DISPLAY || program == 0) return

        try {
            if (dummySurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(eglDisplay, dummySurface, dummySurface, eglContext)
            }
            surfaceTexture.updateTexImage()
            surfaceTexture.getTransformMatrix(stMatrix)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update SurfaceTexture", e)
            return
        }

        if (outputSurfaces.isEmpty()) return

        val settings = settingsRef.get()
        val compareRaw = if (compareRawRef.get()) 1f else 0f

        for ((surfaceOutput, eglSurface) in outputSurfaces.entries.toList()) {
            if (eglSurface == EGL14.EGL_NO_SURFACE) continue
            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                continue
            }

            Matrix.setIdentityM(glMatrix, 0)
            surfaceOutput.updateTransformMatrix(glMatrix, stMatrix)

            val outW = surfaceOutput.size.width.coerceAtLeast(1)
            val outH = surfaceOutput.size.height.coerceAtLeast(1)
            GLES20.glViewport(0, 0, outW, outH)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            GLES20.glUseProgram(program)

            vertexBuffer.position(0)
            GLES20.glEnableVertexAttribArray(aPositionLoc)
            GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

            vertexBuffer.position(2)
            GLES20.glEnableVertexAttribArray(aTextureCoordLoc)
            GLES20.glVertexAttribPointer(aTextureCoordLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

            GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, glMatrix, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
            GLES20.glUniform1i(uTextureLoc, 0)

            GLES20.glUniform2f(uTexelSizeLoc, 1f / inputWidth.toFloat(), 1f / inputHeight.toFloat())
            GLES20.glUniform1f(uSmoothLoc, settings.smooth)
            GLES20.glUniform1f(uFairnessLoc, settings.fairness)
            GLES20.glUniform1f(uRosyPinkLoc, settings.rosyPink)
            GLES20.glUniform1f(uSoftGlowLoc, settings.softGlow)
            GLES20.glUniform1f(uCompareRawLoc, compareRaw)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(aPositionLoc)
            GLES20.glDisableVertexAttribArray(aTextureCoordLoc)

            EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, surfaceTexture.timestamp)
            EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        }
    }
}
