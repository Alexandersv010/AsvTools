package com.alexandersv010.asvtools.feature.images.eyedropper

import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

/**
 * Vista previa de la cámara que entrega el color medio del centro.
 *
 * Usa CameraX con `STRATEGY_KEEP_ONLY_LATEST` y un executor propio. La cámara
 * se desenlaza al pausar o salir, y cada fotograma se cierra siempre. Solo se
 * lee el centro de 7×7 píxeles: no se guarda ninguna imagen.
 */
@Composable
internal fun EyedropperCameraPreview(
    onColor: (Int, Int, Int) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnColor by rememberUpdatedState(onColor)
    val currentOnError by rememberUpdatedState(onError)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { resumed = false }

    DisposableEffect(resumed, lifecycleOwner) {
        if (!resumed) return@DisposableEffect onDispose { }

        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var analysis: ImageAnalysis? = null
        var disposed = false

        future.addListener(
            {
                if (disposed) return@addListener
                try {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    var lastEmit = 0L
                    imageAnalysis.setAnalyzer(
                        analysisExecutor,
                        ImageAnalysis.Analyzer { imageProxy ->
                            try {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastEmit >= SAMPLE_INTERVAL_MS) {
                                    lastEmit = now
                                    sampleCenterColor(imageProxy)?.let { color ->
                                        currentOnColor(color.r, color.g, color.b)
                                    }
                                }
                            } finally {
                                imageProxy.close()
                            }
                        },
                    )
                    analysis = imageAnalysis
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis,
                    )
                } catch (_: Exception) {
                    currentOnError()
                }
            },
            mainExecutor,
        )

        onDispose {
            disposed = true
            analysis?.clearAnalyzer()
            runCatching { provider?.unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

private fun sampleCenterColor(image: ImageProxy): RgbColor? {
    return try {
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null
        val planes = image.planes
        if (planes.size < 3) return null
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]
        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        val centerX = width / 2
        val centerY = height / 2
        var sumY = 0
        var count = 0
        for (dy in -SAMPLE_RADIUS..SAMPLE_RADIUS) {
            for (dx in -SAMPLE_RADIUS..SAMPLE_RADIUS) {
                val x = (centerX + dx).coerceIn(0, width - 1)
                val y = (centerY + dy).coerceIn(0, height - 1)
                val index = y * yPlane.rowStride + x * yPlane.pixelStride
                if (index < yBuffer.limit()) {
                    sumY += yBuffer.get(index).toInt() and 0xFF
                    count += 1
                }
            }
        }
        if (count == 0) return null

        val uIndex = (centerY / 2) * uPlane.rowStride + (centerX / 2) * uPlane.pixelStride
        val vIndex = (centerY / 2) * vPlane.rowStride + (centerX / 2) * vPlane.pixelStride
        if (uIndex >= uBuffer.limit() || vIndex >= vBuffer.limit()) return null
        val u = uBuffer.get(uIndex).toInt() and 0xFF
        val v = vBuffer.get(vIndex).toInt() and 0xFF
        ColorMath.yuvToRgb(sumY / count, u, v)
    } catch (_: Exception) {
        null
    }
}

private const val SAMPLE_INTERVAL_MS = 120L
private const val SAMPLE_RADIUS = 3
