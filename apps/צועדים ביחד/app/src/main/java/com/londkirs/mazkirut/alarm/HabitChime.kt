package com.londkirs.mazkirut.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.londkirs.mazkirut.util.ToneSynth
import kotlinx.coroutines.delay

/**
 * Plays the habit card's soft tune once, on the notification stream: silent and vibrate modes
 * keep it quiet, and the notification volume sets how loud it is.
 */
object HabitChime {
    private const val TAG = "HabitChime"

    /** Suspends until the tune is over (about 2.6 seconds). */
    suspend fun play(context: Context) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val samples = ToneSynth.habitMelody()
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(ToneSynth.RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            delay(samples.size * 1000L / ToneSynth.RATE + 150)
        } catch (e: Exception) {
            Log.e(TAG, "Habit tune failed", e)
        } finally {
            try { track?.stop() } catch (_: Exception) { }
            track?.release()
        }
    }
}
