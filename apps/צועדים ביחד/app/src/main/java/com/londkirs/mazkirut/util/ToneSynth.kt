package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.SoundStyle
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates the app's own reminder tones with simple additive synthesis, so no audio files are
 * shipped. Each style renders a short phrase (about 3 seconds) that loops smoothly. Pure Kotlin.
 */
object ToneSynth {
    const val RATE = 22050

    private class Voice(val start: Double, val freq: Double, val length: Double, val partials: List<Pair<Double, Double>>, val decay: Double, val attack: Double = 0.005)

    private fun note(name: Int): Double = 440.0 * Math.pow(2.0, (name - 69) / 12.0) // MIDI note number

    private fun voices(style: SoundStyle): Pair<Double, List<Voice>> = when (style) {
        SoundStyle.CHIMES -> 3.0 to listOf(72, 76, 79, 84).mapIndexed { i, n ->
            Voice(i * 0.32, note(n), 2.2, listOf(1.0 to 1.0, 2.76 to 0.35, 5.4 to 0.12), decay = 2.4)
        }
        SoundStyle.MARIMBA -> 2.4 to listOf(69, 73, 76, 81, 76, 73).mapIndexed { i, n ->
            Voice(i * 0.2, note(n), 0.6, listOf(1.0 to 1.0, 4.0 to 0.25, 10.0 to 0.05), decay = 7.0)
        }
        SoundStyle.GLOW -> 3.6 to listOf(57, 64, 69, 73).map { n ->
            Voice(0.0, note(n), 3.4, listOf(1.0 to 1.0, 2.0 to 0.3, 3.0 to 0.1), decay = 0.6, attack = 1.2)
        }
        SoundStyle.BIRDS -> 2.6 to listOf(0.0, 0.14, 0.28, 1.1, 1.24).map { t ->
            Voice(t, 2600.0, 0.11, listOf(1.0 to 1.0, 2.0 to 0.15), decay = 14.0, attack = 0.01)
        }
        SoundStyle.PHONE, SoundStyle.CUSTOM -> 0.5 to emptyList()
    }

    /** Mono 16-bit samples, peak about 80% of full scale. */
    fun render(style: SoundStyle): ShortArray {
        val (seconds, list) = voices(style)
        return mixDown(seconds, list, chirp = style == SoundStyle.BIRDS, level = 0.8)
    }

    /**
     * The popup habit card's tune: three soft, slow bell notes going up (a major chord), played once,
     * at about a third of full scale, so it invites rather than alarms.
     */
    fun habitMelody(): ShortArray = mixDown(
        2.6,
        listOf(67, 71, 74).mapIndexed { i, n -> Voice(i * 0.42, note(n), 1.8, listOf(1.0 to 1.0, 2.0 to 0.18, 3.0 to 0.05), decay = 2.2, attack = 0.03) },
        chirp = false, level = 0.35,
    )

    private fun mixDown(seconds: Double, list: List<Voice>, chirp: Boolean, level: Double): ShortArray {
        val total = (seconds * RATE).toInt()
        val mix = DoubleArray(total)
        for (v in list) {
            val from = (v.start * RATE).toInt()
            val count = min((v.length * RATE).toInt(), total - from)
            for (i in 0 until count) {
                val t = i.toDouble() / RATE
                val env = min(1.0, t / v.attack) * exp(-v.decay * t)
                val f = if (chirp) v.freq * (1.0 + 0.45 * t / v.length) else v.freq
                var s = 0.0
                for ((ratio, amp) in v.partials) s += amp * sin(2 * PI * f * ratio * t)
                mix[from + i] += s * env
            }
        }
        // Fade the very end so the loop has no click.
        val fade = min(total, RATE / 20)
        for (i in 0 until fade) mix[total - 1 - i] *= i.toDouble() / fade
        val peak = mix.maxOfOrNull { kotlin.math.abs(it) }?.takeIf { it > 0 } ?: 1.0
        return ShortArray(total) { (mix[it] / peak * level * Short.MAX_VALUE).toInt().toShort() }
    }

    /** A playable WAV file (PCM, mono, 16-bit). */
    fun wav(samples: ShortArray, rate: Int = RATE): ByteArray {
        val data = samples.size * 2
        val out = ByteArrayOutputStream(44 + data)
        fun int(v: Int) { out.write(v and 0xff); out.write(v shr 8 and 0xff); out.write(v shr 16 and 0xff); out.write(v shr 24 and 0xff) }
        fun short(v: Int) { out.write(v and 0xff); out.write(v shr 8 and 0xff) }
        out.write("RIFF".toByteArray()); int(36 + data); out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray()); int(16); short(1); short(1); int(rate); int(rate * 2); short(2); short(16)
        out.write("data".toByteArray()); int(data)
        for (s in samples) short(s.toInt())
        return out.toByteArray()
    }
}
