package com.londkirs.barcodia.legacy

import android.app.Activity
import android.hardware.Camera
import android.view.*
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.Result
import java.util.concurrent.Executors

@Suppress("DEPRECATION")
class Preview(private val activity: Activity, private val cameraId: Int, val found: (ScanHit,ByteArray,Int,Int)->Unit,
              val failure: ()->Unit) : SurfaceView(activity), SurfaceHolder.Callback {
    private var camera: Camera? = null
    private val worker = Executors.newSingleThreadExecutor()
    private var closed = false
    private var previous = ""
    init { holder.addCallback(this); setOnClickListener { focus() } }
    override fun surfaceCreated(h: SurfaceHolder) {}
    override fun surfaceChanged(h: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (closed) return
        releaseCamera()
        try {
            val c = Camera.open(cameraId)
            camera = c
            val p = c.parameters
            val size = p.supportedPreviewSizes.filter { it.width * it.height <= 1280*720 }.maxByOrNull { it.width * it.height }
            if (size != null) p.setPreviewSize(size.width, size.height)
            if (p.supportedFocusModes?.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE) == true)
                p.focusMode = Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE
            p.previewFormat = android.graphics.ImageFormat.NV21
            c.parameters = p
            val info = Camera.CameraInfo()
            Camera.getCameraInfo(cameraId, info)
            val degrees = activity.windowManager.defaultDisplay.rotation * 90
            c.setDisplayOrientation(if (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT)
                (360 - (info.orientation + degrees) % 360) % 360 else (info.orientation - degrees + 360) % 360)
            c.setPreviewDisplay(h)
            c.startPreview()
            next(c)
        } catch (_: Exception) { releaseCamera(); failure() }
    }
    private fun next(c: Camera) {
        if (closed || c !== camera) return
        c.setOneShotPreviewCallback { bytes, active ->
            if (bytes == null || closed || active !== camera) return@setOneShotPreviewCallback
            val size = active.parameters.previewSize
            worker.execute {
                val result = runCatching {
                    if (NativeReader.initialize(activity)) NativeReader.decode(bytes,size.width,size.height,false)?.let { return@runCatching it }
                    val source = PlanarYUVLuminanceSource(bytes, size.width, size.height, 0, 0, size.width, size.height, false)
                    (Codec.decode(source, false) ?: run {
                        val rotated = ByteArray(size.width * size.height)
                        for (y in 0 until size.height) for (x in 0 until size.width)
                            rotated[x * size.height + size.height - y - 1] = bytes[y * size.width + x]
                        Codec.decode(PlanarYUVLuminanceSource(rotated, size.height, size.width, 0, 0, size.height, size.width, false), false)
                    })?.let { ScanHit(it.text,it.barcodeFormat.name) }
                }.getOrNull()
                post {
                    if (active !== camera || closed) return@post
                    val key = result?.let { it.format + it.text }.orEmpty()
                    val accept = result != null && key == previous
                    previous = key
                    if (accept) found(result!!,bytes,size.width,size.height)
                    if (!closed && active === camera) postDelayed({ next(active) }, 100)
                }
            }
        }
    }
    fun focus() { runCatching { camera?.autoFocus(null) } }
    fun torch(): Boolean = change { p ->
        val mode = if (p.flashMode == Camera.Parameters.FLASH_MODE_TORCH) "off" else "torch"
        require(p.supportedFlashModes?.contains(mode) == true)
        p.flashMode = mode
    }
    fun zoom(delta: Int): Boolean = change { p -> require(p.isZoomSupported); p.zoom = (p.zoom + delta).coerceIn(0,p.maxZoom) }
    private fun change(f: (Camera.Parameters)->Unit): Boolean = runCatching {
        val c = requireNotNull(camera); c.parameters = c.parameters.apply(f)
    }.isSuccess
    private fun releaseCamera() {
        val old = camera
        camera = null
        previous = ""
        runCatching { old?.setOneShotPreviewCallback(null) }
        runCatching { old?.stopPreview() }
        runCatching { old?.release() }
    }
    override fun surfaceDestroyed(h: SurfaceHolder) = releaseCamera()
    fun close() { closed = true; releaseCamera(); worker.shutdown() }
}
