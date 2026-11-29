package com.londkirs.mazkirut.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Rings the "שעון מעורר" reminder: the phone's alarm sound in a loop plus repeating vibration,
 * until the user answers (בוצע / עוד 10 דקות / השתק). Played on the alarm audio stream, so it
 * follows the alarm volume and is not silenced by the notification volume.
 */
object AlarmRinger {
    private const val TAG = "AlarmRinger"
    private const val MAX_RING_MS = 10 * 60_000L

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { stop() }

    @Synchronized
    fun start(context: Context) {
        if (player != null || vibrator != null) return
        val app = context.applicationContext
        wakeLock = app.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Mazkirut:AlarmRinger")
            ?.apply { acquire(MAX_RING_MS) }

        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) {
                player = MediaPlayer().apply {
                    setDataSource(app, uri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not play alarm sound", e)
            player?.release()
            player = null
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= 31) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0))
        } catch (e: Exception) {
            Log.e(TAG, "Could not vibrate", e)
            vibrator = null
        }
        // Never ring forever if nobody answers.
        handler.postDelayed(autoStop, MAX_RING_MS)
    }

    @Synchronized
    fun stop() {
        handler.removeCallbacks(autoStop)
        try {
            player?.let { if (it.isPlaying) it.stop(); it.release() }
        } catch (e: Exception) {
            Log.e(TAG, "Could not stop alarm sound", e)
        } finally {
            player = null
        }
        try {
            vibrator?.cancel()
        } finally {
            vibrator = null
        }
        try {
            wakeLock?.takeIf { it.isHeld }?.release()
        } finally {
            wakeLock = null
        }
    }
}
