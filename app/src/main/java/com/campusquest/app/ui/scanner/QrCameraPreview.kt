package com.campusquest.app.ui.scanner

import android.os.SystemClock
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.campusquest.app.data.scanner.MlKitBarcodeAdapter
import com.campusquest.app.domain.pattern.adapter.StationCodePayload
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

private const val DUPLICATE_SCAN_DEBOUNCE_MS = 2000L

/**
 * CameraX + ML Kit tabanlı QR kod tarayıcı bileşeni.
 * Taranan Barcode nesneleri MlKitBarcodeAdapter ile ortak StationCodePayload'a uyarlanır.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun QrCameraPreview(
    onPayloadDetected: (StationCodePayload) -> Unit,
    onCameraUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPayloadDetected by rememberUpdatedState(onPayloadDetected)
    val currentOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)

    val adapter = remember { MlKitBarcodeAdapter() }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    val lastScannedCode = remember { AtomicReference<String?>(null) }
    val lastScannedAtMs = remember { AtomicLong(0L) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        var boundCameraProvider: ProcessCameraProvider? = null
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    boundCameraProvider = cameraProvider

                    if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        currentOnCameraUnavailable("Bu cihazda veya emülatörde arka kamera bulunamadı.")
                        return@addListener
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )

                        barcodeScanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                val payload = barcodes
                                    .asSequence()
                                    .mapNotNull { adapter.adapt(it) }
                                    .firstOrNull()

                                if (payload != null) {
                                    val now = SystemClock.elapsedRealtime()
                                    val previousCode = lastScannedCode.get()
                                    val previousTime = lastScannedAtMs.get()
                                    val isDuplicate = payload.rawCode == previousCode &&
                                        (now - previousTime) < DUPLICATE_SCAN_DEBOUNCE_MS

                                    if (!isDuplicate) {
                                        lastScannedCode.set(payload.rawCode)
                                        lastScannedAtMs.set(now)
                                        mainExecutor.execute {
                                            currentOnPayloadDetected(payload)
                                        }
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    currentOnCameraUnavailable(
                        e.localizedMessage?.let { "Kamera başlatılamadı: $it" }
                            ?: "Kamera kullanılamıyor. Aşağıdan istasyon kodunu elle girebilirsiniz."
                    )
                }
            },
            mainExecutor
        )

        onDispose {
            runCatching { boundCameraProvider?.unbindAll() }
            barcodeScanner.close()
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
