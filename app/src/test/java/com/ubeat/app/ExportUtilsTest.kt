package com.ubeat.app

import com.ubeat.app.export.ExportUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportUtilsTest {

    @Test
    fun sanitizeFileNameProducesValidMp3FileName() {
        assertEquals("Mi_Primer_Beat.mp3", ExportUtils.sanitizeFileName("Mi Primer Beat"))
        assertEquals("beat_01.mp3", ExportUtils.sanitizeFileName("beat_01.mp3"))
        assertEquals("ubeat_mix.mp3", ExportUtils.sanitizeFileName("   ///   "))
    }

    @Test
    fun normalizeBitrateOnlyAllows128_192_320() {
        assertEquals(128, ExportUtils.normalizeBitrate(128))
        assertEquals(192, ExportUtils.normalizeBitrate(192))
        assertEquals(320, ExportUtils.normalizeBitrate(320))
        assertEquals(192, ExportUtils.normalizeBitrate(999))
    }
}
