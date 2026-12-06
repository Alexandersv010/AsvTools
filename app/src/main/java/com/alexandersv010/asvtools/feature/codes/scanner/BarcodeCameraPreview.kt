package com.alexandersv010.asvtools.feature.codes.scanner

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage

/**
 * Vista previa de la cámara con análisis de códigos en vivo.
 *
 * La cámara se enlaza al ciclo de vida de la pantalla y se desenlaza al pausar
 * ([Lifecycle.Event.ON_PAUSE]) o al salir del composable: nunca queda abierta en
 * segundo plano. El analizador usa `STRATEGY_KEEP_ONLY_LATEST` para no acumular
 * fotogramas y cierra cada [ImageProxy] al terminar de procesarlo.
 */
@Composable
internal fun BarcodeCameraPreview(
    torchOn: Boolean,
    onBarcode: (format: Int, raw: String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val scanner = remember { BarcodeScanning.getClient(BarcodeFormats.options()) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { resumed = false }

    DisposableEffect(Unit) {
        onDispose { scanner.close() }
    }

    DisposableEffect(resumed, lifecycleOwner) {
        if (!resumed) {
            return@DisposableEffect onDispose { }
        }

        val executor = ContextCompat.getMainExecutor(context)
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
                        executor,
                        ImageAnalysis.Analyzer { imageProxy ->
                            analyzeFrame(
                                imageProxy = imageProxy,
                                scanner = scanner,
                                isActive = { !disposed },
                                onBarcode = onBarcode,
                            )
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
            executor,
        )

        onDispose {
            disposed = true
            analysis?.clearAnalyzer()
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

@OptIn(ExperimentalGetImage::class)
private fun analyzeFrame(
    imageProxy: ImageProxy,
    scanner: BarcodeScanner,
    isActive: () -> Boolean,
    onBarcode: (format: Int, raw: String) -> Unit,
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(input)
        .addOnSuccessListener { barcodes ->
            if (!isActive()) return@addOnSuccessListener
            val barcode = barcodes.firstOrNull() ?: return@addOnSuccessListener
            val raw = barcode.rawValue ?: barcode.displayValue ?: return@addOnSuccessListener
            onBarcode(barcode.format, raw)
        }
        .addOnCompleteListener { imageProxy.close() }
}
