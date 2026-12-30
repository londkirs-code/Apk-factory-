package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.SoundStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSynthTest {
    @Test
    fun everySynthStyleProducesALoudButSafeLoop() {
        for (style in listOf(SoundStyle.CHIMES, SoundStyle.MARIMBA, SoundStyle.GLOW, SoundStyle.BIRDS)) {
            val samples = ToneSynth.render(style)
            assertTrue("$style too short", samples.size > ToneSynth.RATE)
            val peak = samples.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("$style too quiet", peak > Short.MAX_VALUE / 2)
            assertTrue("$style clips", peak < Short.MAX_VALUE)
            assertEquals("$style loop end", 0, samples.last().toInt())
        }
    }

    @Test
    fun wavHeaderIsValid() {
        val bytes = ToneSynth.wav(ShortArray(10) { 100 })
        assertEquals(44 + 20, bytes.size)
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals("WAVE", String(bytes, 8, 4))
        assertEquals("data", String(bytes, 36, 4))
    }

    @Test
    fun habitMelodyIsShortAndSoft() {
        val m = ToneSynth.habitMelody()
        assertTrue(m.size in ToneSynth.RATE * 2..ToneSynth.RATE * 3)
        val peak = m.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("too loud: $peak", peak <= Short.MAX_VALUE * 0.36)
        assertTrue("silent", peak > Short.MAX_VALUE * 0.3)
    }
}
