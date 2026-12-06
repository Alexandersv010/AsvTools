package com.alexandersv010.asvtools.feature.codes.scanner

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.google.zxing.BarcodeFormat
import java.util.concurrent.Executors

/**
 * Vista previa de la cámara con decodificación ZXing en vivo.
 *
 * El analyzer corre en un executor propio de un solo hilo, nunca en el hilo
 * principal: el preview no se bloquea aunque un fotograma tarde. Usa
 * `STRATEGY_KEEP_ONLY_LATEST` para que solo se analice el frame más reciente y
 * cierra cada `ImageProxy` al terminar. La cámara se desenlaza al pausar
 * ([Lifecycle.Event.ON_PAUSE]) y al salir del composable.
 */
@Composable
internal fun BarcodeCameraPreview(
    torchOn: Boolean,
    formats: List<BarcodeFormat>,
    onBarcode: (ZxingScan) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentFormats by rememberUpdatedState(formats)
    val currentOnBarcode by rememberUpdatedState(onBarcode)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { resumed = false }

    DisposableEffect(resumed, lifecycleOwner) {
        if (!resumed) {
            return@DisposableEffect onDispose { }
        }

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
                    imageAnalysis.setAnalyzer(
                        analysisExecutor,
                        ImageAnalysis.Analyzer { imageProxy ->
                            try {
                                val scan = ZxingDecoder.decodeImageProxy(
                                    image = imageProxy,
                                    formats = currentFormats,
                                )
                                if (scan != null && !disposed) currentOnBarcode(scan)
                            } finally {
                                imageProxy.close()
                            }
                        },
                    )
                    analysis = imageAnalysis

                    cameraProvider.unbindAll()
                    camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis,
                    )
                } catch (_: Exception) {
                    onError()
                }
            },
            mainExecutor,
        )

        onDispose {
            disposed = true
            analysis?.clearAnalyzer()
            analysisExecutor.shutdown()
            provider?.unbindAll()
            camera = null
        }
    }

    LaunchedEffect(camera, torchOn) {
        val control = camera?.cameraControl ?: return@LaunchedEffect
        runCatching { control.enableTorch(torchOn) }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
