package com.ubeat.app

import com.ubeat.app.audio.SoundSlot
import com.ubeat.app.audio.WavParser
import com.ubeat.app.model.InstrumentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream

class WavParserTest {

    @Test
    fun parseWavDecodesValid16BitMonoPcm() {
        val wav = buildTestMonoWav(sampleRate = 44100, samples = shortArrayOf(0, 16384, -16384, 32767))
        val decoded = WavParser.parseWav(wav)
        assertNotNull(decoded)
        assertEquals(44100, decoded!!.sampleRate)
        assertEquals(4, decoded.samples.size)
        assertEquals(0.0f, decoded.samples[0], 0.001f)
        assertEquals(0.5f, decoded.samples[1], 0.001f)
        assertEquals(-0.5f, decoded.samples[2], 0.001f)
    }

    @Test
    fun parseWavRejectsInvalidHeader() {
        assertNull(WavParser.parseWav(byteArrayOf(1, 2, 3, 4)))
        assertNull(WavParser.parseWav("NOT_A_WAV_FILE_HEADER_AT_ALL_1234567890".toByteArray()))
    }

    @Test
    fun soundSlotMapsAllCategoriesSafely() {
        InstrumentCategory.entries.forEach { category ->
            val slot = SoundSlot.resolve(category, lane = 0)
            assert(slot.id in 0..12)
        }
    }

    private fun buildTestMonoWav(sampleRate: Int, samples: ShortArray): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArrayOutputStream()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(36 + dataSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2)
        writeShortLE(2)
        writeShortLE(16)
        writeAscii("data")
        writeIntLE(dataSize)
        samples.forEach { s -> writeShortLE(s.toInt()) }
        return out.toByteArray()
    }
}
