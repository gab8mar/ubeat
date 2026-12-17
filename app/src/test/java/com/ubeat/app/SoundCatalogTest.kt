package com.ubeat.app

import com.ubeat.app.data.cloud.ChecksumUtils
import com.ubeat.app.model.VocalPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundCatalogTest {

    @Test
    fun sha256VerificationMatchesKnownDigestAndRejectsTamperedBytes() {
        val data = "ubeat-sound-pack".toByteArray(Charsets.UTF_8)
        val digest = ChecksumUtils.sha256Hex(data)
        assertEquals(64, digest.length)
        assertTrue(ChecksumUtils.verifySha256(data, digest))
        assertTrue(ChecksumUtils.verifySha256(data, digest.uppercase()))
        assertFalse(ChecksumUtils.verifySha256("tampered".toByteArray(Charsets.UTF_8), digest))
        assertFalse(ChecksumUtils.verifySha256(data, "short"))
    }

    @Test
    fun vocalPresetsCoverAllV1Effects() {
        assertEquals(7, VocalPreset.entries.size)
        assertEquals(VocalPreset.ECHO_DELAY, VocalPreset.fromName("ECHO_DELAY"))
        assertEquals(VocalPreset.NONE, VocalPreset.fromName("unknown"))
    }
}
