package com.londkirs.mazkirut.speech

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.londkirs.mazkirut.util.ToneSynth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Records from the microphone at 16kHz mono and keeps the audio for Gemini.
 * Recording stops when [stop] is called. There is no speech engine inside the app, to keep it light.
 */
class VoiceRecorder {
    @Volatile private var running = true
    private val pcm = java.io.ByteArrayOutputStream()
    private var samples = 0

    val seconds: Int get() = samples / SAMPLE_RATE

    fun stop() { running = false }

    /** Records until [stop]; [onLevel] gets the loudness, 0..1. */
    @SuppressLint("MissingPermission") // the caller asks for the microphone first
    suspend fun run(onLevel: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val rate = SAMPLE_RATE
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate))
        if (record.state != AudioRecord.STATE_INITIALIZED) { record.release(); error("המיקרופון לא זמין כרגע") }
        val chunk = ShortArray(rate / 10)
        record.startRecording()
        try {
            while (running && coroutineContext.isActive && samples < MAX_SECONDS * rate) {
                val n = record.read(chunk, 0, chunk.size)
                if (n <= 0) continue
                samples += n
                var peak = 0
                for (i in 0 until n) {
                    val s = chunk[i].toInt()
                    pcm.write(s and 0xff); pcm.write(s shr 8 and 0xff)
                    if (kotlin.math.abs(s) > peak) peak = kotlin.math.abs(s)
                }
                onLevel((peak / 12000f).coerceIn(0f, 1f))
            }
        } finally {
            record.stop()
            record.release()
        }
    }

    /** The recording as a WAV file (for Gemini). */
    fun wav(): ByteArray {
        val bytes = pcm.toByteArray()
        val shorts = ShortArray(bytes.size / 2) { i -> ((bytes[2 * i].toInt() and 0xff) or (bytes[2 * i + 1].toInt() shl 8)).toShort() }
        return ToneSynth.wav(shorts, SAMPLE_RATE)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        /** Three minutes at most, so a forgotten open microphone stops by itself. */
        const val MAX_SECONDS = 180
    }
}
