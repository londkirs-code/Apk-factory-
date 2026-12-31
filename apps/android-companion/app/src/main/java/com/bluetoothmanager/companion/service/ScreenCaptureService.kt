package com.bluetoothmanager.companion.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/**
 * Foreground service that captures the Android screen via MediaProjection,
 * compresses frames to lightweight JPEG for Bluetooth RFCOMM, and always shows
 * a persistent notification with an immediate "עצור שיתוף" button.
 */
class ScreenCaptureService : Service() {

    companion object {
        const val CHANNEL_ID = "bt_screen_share_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.bluetoothmanager.companion.ACTION_START_CAPTURE"
        /** Sent only when the user taps "עצור שיתוף" in the persistent notification. */
        const val ACTION_STOP_USER = "com.bluetoothmanager.companion.ACTION_STOP_USER"
        /** Sent internally when only View permission is revoked (keeps Bluetooth session & Control alive). */
        const val ACTION_STOP_INTERNAL = "com.bluetoothmanager.companion.ACTION_STOP_INTERNAL"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var onFrameCaptured: ((ByteArray) -> Unit)? = null

        @Volatile
        var onStopRequested: (() -> Unit)? = null

        @Volatile
        var onCaptureStateChanged: ((Boolean) -> Unit)? = null

        @Volatile
        var onProjectionStopped: (() -> Unit)? = null

        @Volatile
        var onError: ((String) -> Unit)? = null

        @Volatile
        var onLog: ((String) -> Unit)? = null
    }

    private var projection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private var lastHash: ByteArray? = null
    private var lastSentMs: Long = 0L

    private val captureWidth = 540
    private val captureHeight = 960
    private val jpegQuality = 42
    private val minFrameIntervalMs = 300L // ~3 FPS for Bluetooth RFCOMM

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_USER -> {
                stopCapture()
                onStopRequested?.invoke()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP_INTERNAL -> {
                stopCapture()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                createNotificationChannel()
                startForeground(NOTIFICATION_ID, buildNotification())

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultData != null) {
                    startCapture(resultCode, resultData)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(resultCode, data) ?: run {
            onError?.invoke("getMediaProjection החזיר null")
            stopSelf()
            return
        }
        onLog?.invoke("MediaProjection obtained, registering callback...")

        captureThread = HandlerThread("BtScreenCapture").apply { start() }
        captureHandler = Handler(captureThread!!.looper)

        // Required on Android 14+ (API 34+): register MediaProjection.Callback BEFORE createVirtualDisplay
        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                onLog?.invoke("MediaProjection stopped by Android/system")
                stopCapture()
                onProjectionStopped?.invoke()
                stopSelf()
            }
        }
        projectionCallback = callback
        projection?.registerCallback(callback, captureHandler)

        val density = resources.displayMetrics.densityDpi
        imageReader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        imageReader?.setOnImageAvailableListener({ reader ->
            val now = System.currentTimeMillis()
            if (now - lastSentMs < minFrameIntervalMs) {
                reader.acquireLatestImage()?.close()
                return@setOnImageAvailableListener
            }

            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * captureWidth

                val bitmap = Bitmap.createBitmap(
                    captureWidth + rowPadding / pixelStride,
                    captureHeight,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.copyPixelsFromBuffer(buffer)
                val cropped = Bitmap.createBitmap(bitmap, 0, 0, captureWidth, captureHeight)
                bitmap.recycle()

                val out = ByteArrayOutputStream()
                cropped.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                cropped.recycle()

                val jpeg = out.toByteArray()
                val hash = MessageDigest.getInstance("SHA-256").digest(jpeg)
                if (lastHash == null || !hash.contentEquals(lastHash)) {
                    lastHash = hash
                    lastSentMs = now
                    onFrameCaptured?.invoke(jpeg)
                }
            } catch (e: Exception) {
                onError?.invoke("שגיאה בלכידת מסך אנדרואיד: ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                image.close()
            }
        }, captureHandler)

        virtualDisplay = projection?.createVirtualDisplay(
            "BtManagerShare",
            captureWidth,
            captureHeight,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            captureHandler
        )
        if (virtualDisplay == null) {
            onError?.invoke("Android לא הצליח ליצור תצוגה וירטואלית ללכידת המסך")
            stopCapture()
            stopSelf()
            return
        }
        isRunning = true
        onCaptureStateChanged?.invoke(true)
    }

    private fun stopCapture() {
        val wasRunning = isRunning
        isRunning = false

        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null

        val proj = projection
        val cb = projectionCallback
        projection = null
        projectionCallback = null
        if (proj != null) {
            if (cb != null) {
                try { proj.unregisterCallback(cb) } catch (_: Exception) {}
            }
            try { proj.stop() } catch (_: Exception) {}
        }

        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        lastHash = null

        if (wasRunning) {
            onCaptureStateChanged?.invoke(false)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ScreenCaptureService::class.java).apply {
            action = ACTION_STOP_USER
        }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("שיתוף מסך בבלוטוס פעיל")
            .setContentText("לחץ לעצירת השיתוף מיד בכל רגע")
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "עצור שיתוף", stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "שיתוף מסך בבלוטוס",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }
}
