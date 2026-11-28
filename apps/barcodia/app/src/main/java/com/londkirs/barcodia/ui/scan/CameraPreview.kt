package com.londkirs.barcodia.ui.scan

import android.annotation.SuppressLint
import android.util.Size
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.londkirs.barcodia.core.ScanEngine
import com.londkirs.barcodia.core.ScanHit
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** A centred square covering [fraction] of the image's short side (the on-screen frame area). */
internal fun centerSquare(w: Int, h: Int, fraction: Float): android.graphics.Rect {
    val side = (minOf(w, h) * fraction).toInt().coerceAtLeast(1)
    val left = (w - side) / 2
    val top = (h - side) / 2
    return android.graphics.Rect(left, top, left + side, top + side)
}

/** Upright photo of the area around the barcode, from the current camera frame. */
private fun framePhoto(image: androidx.camera.core.ImageProxy, area: android.graphics.Rect): android.graphics.Bitmap? = runCatching {
    val bmp = image.toBitmap()
    val crop = if (bmp.width == image.width && bmp.height == image.height) {
        android.graphics.Bitmap.createBitmap(bmp, area.left, area.top, area.width(), area.height())
    } else bmp
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) crop else {
        val m = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
        android.graphics.Bitmap.createBitmap(crop, 0, 0, crop.width, crop.height, m, true)
    }
}.getOrNull()

class CameraControls {
    var camera: Camera? by mutableStateOf(null)
    var hasFlash by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

/**
 * Live camera preview with an on-device barcode analyzer.
 * [active] pauses analysis (e.g. while a result is shown) without closing the camera.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraPreview(
    engine: ScanEngine,
    active: Boolean,
    torch: Boolean,
    zoom: Float,
    frontCamera: Boolean,
    controls: CameraControls,
    onZoomChange: (Float) -> Unit,
    onHits: (List<ScanHit>, android.graphics.Bitmap?) -> Unit,
    frameOnly: Boolean = true,
    capturePhoto: Boolean = true,
    onFocusTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnHits by rememberUpdatedState(onHits)
    val currentZoomChange by rememberUpdatedState(onZoomChange)
    val currentFocusTap by rememberUpdatedState(onFocusTap)
    val currentZoom by rememberUpdatedState(zoom)
    val enabled = remember { AtomicBoolean(active) }
    enabled.set(active)
    val roiOn = remember { AtomicBoolean(frameOnly) }
    roiOn.set(frameOnly)
    val photoOn = remember { AtomicBoolean(capturePhoto) }
    photoOn.set(capturePhoto)
    val engineRef = remember { arrayOf(engine) }
    engineRef[0] = engine

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            contentDescription = "תצוגת המצלמה. כוונו אל ברקוד והוא ייסרק אוטומטית"
        }
    }

    DisposableEffect(lifecycleOwner, frontCamera) {
        val executor = Executors.newSingleThreadExecutor()
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        providerFuture.addListener({
            try {
                val p = providerFuture.get()
                provider = p
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(Size(1280, 960), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                            )
                            .build(),
                    )
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { image ->
                    try {
                        if (enabled.get()) {
                            val full = android.graphics.Rect(0, 0, image.width, image.height)
                            val roi = if (roiOn.get()) centerSquare(image.width, image.height, 0.62f) else full
                            image.setCropRect(roi)
                            val hits = engineRef[0].read(image)
                            if (hits.isNotEmpty() && enabled.get()) {
                                val photo = if (photoOn.get()) {
                                    image.setCropRect(full)
                                    framePhoto(image, centerSquare(image.width, image.height, if (roiOn.get()) 0.8f else 1f))
                                } else null
                                mainHandler.post { currentOnHits(hits, photo) }
                            }
                        }
                    } catch (e: Exception) {
                        // A single bad frame must never stop the scanner.
                    } finally {
                        image.close()
                    }
                }
                val selector = if (frontCamera && p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) CameraSelector.DEFAULT_FRONT_CAMERA
                else CameraSelector.DEFAULT_BACK_CAMERA
                p.unbindAll()
                val cam = p.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                controls.camera = cam
                controls.hasFlash = cam.cameraInfo.hasFlashUnit()
                controls.error = null
            } catch (e: Exception) {
                controls.error = "לא הצלחנו להפעיל את המצלמה. ייתכן שאפליקציה אחרת משתמשת בה."
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { provider?.unbindAll() }
            controls.camera = null
            executor.shutdown()
            runCatching { executor.awaitTermination(300, TimeUnit.MILLISECONDS) }
        }
    }

    val cam = controls.camera
    LaunchedEffect(cam, torch) {
        if (cam != null && controls.hasFlash) runCatching { cam.cameraControl.enableTorch(torch) }
    }
    LaunchedEffect(cam, zoom) {
        if (cam != null) runCatching { cam.cameraControl.setLinearZoom(zoom.coerceIn(0f, 1f)) }
    }

    AndroidView(
        factory = {
            val scaleDetector = ScaleGestureDetector(
                context,
                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        val next = (currentZoom + (detector.scaleFactor - 1f) * 0.6f).coerceIn(0f, 1f)
                        currentZoomChange(next)
                        return true
                    }
                },
            )
            val tapDetector = GestureDetector(
                context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapUp(e: MotionEvent): Boolean {
                        val c = controls.camera ?: return false
                        val point = previewView.meteringPointFactory.createPoint(e.x, e.y)
                        runCatching {
                            c.cameraControl.startFocusAndMetering(
                                FocusMeteringAction.Builder(point).setAutoCancelDuration(4, TimeUnit.SECONDS).build(),
                            )
                        }
                        currentFocusTap(e.x, e.y)
                        return true
                    }

                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        currentZoomChange(if (currentZoom > 0.25f) 0f else 0.5f)
                        return true
                    }
                },
            )
            previewView.setOnTouchListener { _, ev ->
                scaleDetector.onTouchEvent(ev)
                if (!scaleDetector.isInProgress) tapDetector.onTouchEvent(ev)
                true
            }
            previewView
        },
        modifier = modifier,
    )
}
