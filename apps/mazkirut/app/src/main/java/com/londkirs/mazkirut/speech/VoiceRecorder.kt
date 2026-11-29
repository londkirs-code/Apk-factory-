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
 * Records from the microphone at 16kHz mono. Feeds the local engine as it goes (live text),
 * and keeps the audio so it can be sent to Gemini instead. Recording stops when [stop] is called.
 */
class VoiceRecorder(private val session: LocalTranscriber.Session?) {
    @Volatile private var running = true
    private val pcm = java.io.ByteArrayOutputStream()
    private var samples = 0

    val seconds: Int get() = samples / LocalTranscriber.SAMPLE_RATE

    fun stop() { running = false }

    /** Records until [stop]; [onText] gets the live text from the local engine, [onLevel] 0..1 loudness. */
    @SuppressLint("MissingPermission") // the caller asks for the microphone first
    suspend fun run(onText: (String) -> Unit, onLevel: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val rate = LocalTranscriber.SAMPLE_RATE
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
                val floats = FloatArray(n) { i ->
                    val s = chunk[i].toInt()
                    pcm.write(s and 0xff); pcm.write(s shr 8 and 0xff)
                    if (kotlin.math.abs(s) > peak) peak = kotlin.math.abs(s)
                    s / 32768f
                }
                onLevel((peak / 12000f).coerceIn(0f, 1f))
                if (session != null) onText(session.accept(floats))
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
        return ToneSynth.wav(shorts, LocalTranscriber.SAMPLE_RATE)
    }

    companion object {
        /** Three minutes at most, so a forgotten open microphone stops by itself. */
        const val MAX_SECONDS = 180
    }
}
