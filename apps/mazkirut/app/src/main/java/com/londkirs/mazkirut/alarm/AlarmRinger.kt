package com.londkirs.mazkirut.alarm

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.SoundStyle
import com.londkirs.mazkirut.util.ToneSynth
import java.io.File
import kotlin.math.roundToInt

/**
 * Rings loud reminders until the user answers: the chosen sound in a loop on the alarm stream,
 * the chosen vibration, the app's own volume (restored afterwards), and optional torch flashes
 * when the phone is silent. Stops by itself after [MAX_RING_MS].
 */
object AlarmRinger {
    private const val TAG = "AlarmRinger"
    private const val MAX_RING_MS = 10 * 60_000L

    private var player: MediaPlayer? = null
    private var preview: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var restoreVolume: Int? = null
    private var lastAudio: AudioManager? = null
    private var torchOn = false
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { stop() }
    private var torchContext: Context? = null
    private val torchBlink = object : Runnable {
        override fun run() {
            val ctx = torchContext ?: return
            setTorch(ctx, !torchOn)
            handler.postDelayed(this, 450)
        }
    }

    /** True while ringing without sound (the screen should flash instead). */
    @Volatile var silentRinging = false
        private set

    val isRinging: Boolean get() = player != null || vibrator != null || silentRinging

    /** The sound file/URI for a style. Synthesized tones are written once to app storage. */
    fun soundUri(context: Context, style: SoundStyle, customUri: String?): Uri? = when (style) {
        SoundStyle.PHONE -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        SoundStyle.CUSTOM -> customUri?.let(Uri::parse) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        else -> {
            val file = File(context.filesDir, "tones/${style.name.lowercase()}_v1.wav")
            if (!file.exists()) {
                file.parentFile?.mkdirs()
                file.writeBytes(ToneSynth.wav(ToneSynth.render(style)))
            }
            Uri.fromFile(file)
        }
    }

    @Synchronized
    fun start(context: Context, settings: AppSettings) {
        if (isRinging) return
        val app = context.applicationContext
        wakeLock = app.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Mazkirut:AlarmRinger")
            ?.apply { acquire(MAX_RING_MS) }

        val audio = app.getSystemService(AudioManager::class.java)
        lastAudio = audio
        val phoneSilent = audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
        val playSound = !phoneSilent || settings.ringOnSilent

        if (playSound) {
            try {
                if (audio != null) {
                    val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                    restoreVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
                    val wanted = (max * settings.alarmVolume).roundToInt().coerceIn(1, max)
                    audio.setStreamVolume(AudioManager.STREAM_ALARM, wanted, 0)
                }
                val uri = soundUri(app, settings.soundStyle, settings.customSoundUri)
                if (uri != null) {
                    player = MediaPlayer().apply {
                        setDataSource(app, uri)
                        setAudioAttributes(alarmAttributes())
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
        }
        silentRinging = player == null
        if (silentRinging && settings.flashOnSilent && settings.torchFlash) {
            torchContext = app
            handler.post(torchBlink)
        }

        settings.vibration.pattern?.let { pattern ->
            try {
                vibrator = vibratorOf(app)
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } catch (e: Exception) {
                Log.e(TAG, "Could not vibrate", e)
                vibrator = null
            }
        }
        handler.postDelayed(autoStop, MAX_RING_MS)
    }

    @Synchronized
    fun stop() {
        handler.removeCallbacks(autoStop)
        handler.removeCallbacks(torchBlink)
        torchContext?.let { setTorch(it, false) }
        torchContext = null
        silentRinging = false
        try {
            player?.let { if (it.isPlaying) it.stop(); it.release() }
        } catch (e: Exception) {
            Log.e(TAG, "Could not stop alarm sound", e)
        } finally {
            player = null
        }
        try { vibrator?.cancel() } finally { vibrator = null }
        // Put the alarm volume back the way the user had it.
        restoreVolume?.let { v -> runCatching { lastAudio?.setStreamVolume(AudioManager.STREAM_ALARM, v, 0) } }
        restoreVolume = null
        try { wakeLock?.takeIf { it.isHeld }?.release() } finally { wakeLock = null }
    }

    /** Plays a style once (settings screen), on the alarm stream at the chosen volume. */
    fun preview(context: Context, style: SoundStyle, customUri: String?) {
        stopPreview()
        val app = context.applicationContext
        try {
            val uri = soundUri(app, style, customUri) ?: return
            preview = MediaPlayer().apply {
                setDataSource(app, uri)
                setAudioAttributes(alarmAttributes())
                setOnCompletionListener { stopPreview() }
                prepare()
                start()
            }
            handler.postDelayed({ stopPreview() }, 4000)
        } catch (e: Exception) {
            Log.e(TAG, "Preview failed", e)
            stopPreview()
        }
    }

    fun stopPreview() {
        try { preview?.let { if (it.isPlaying) it.stop(); it.release() } } catch (_: Exception) { }
        preview = null
    }

    private fun alarmAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private fun vibratorOf(context: Context): Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    private fun setTorch(context: Context, on: Boolean) {
        try {
            val cm = context.getSystemService(CameraManager::class.java) ?: return
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            cm.setTorchMode(id, on)
            torchOn = on
        } catch (_: Exception) {
            // No torch, or the camera is busy: the screen flash still works.
        }
    }
}
