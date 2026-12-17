package com.ubeat.app.audio

import kotlin.math.min

data class DecodedAudio(
    val samples: FloatArray,
    val sampleRate: Int
)

object WavParser {

    fun parseAudio(bytes: ByteArray, fileName: String): DecodedAudio? {
        return if (fileName.endsWith(".sf2", ignoreCase = true)) {
            parseSf2FirstSample(bytes)
        } else {
            parseWav(bytes)
        }
    }

    fun parseWav(bytes: ByteArray): DecodedAudio? {
        if (bytes.size < 44) return null
        if (!matchesTag(bytes, 0, "RIFF") || !matchesTag(bytes, 8, "WAVE")) return null

        var channels = 0
        var sampleRate = 44100
        var bitsPerSample = 0
        var audioFormat = 0
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkSize = readIntLE(bytes, offset + 4)
            if (chunkSize < 0) return null
            val bodyStart = offset + 8
            if (matchesTag(bytes, offset, "fmt ")) {
                if (bodyStart + 16 > bytes.size) return null
                audioFormat = readShortLE(bytes, bodyStart)
                channels = readShortLE(bytes, bodyStart + 2)
                sampleRate = readIntLE(bytes, bodyStart + 4)
                bitsPerSample = readShortLE(bytes, bodyStart + 14)
            } else if (matchesTag(bytes, offset, "data")) {
                dataOffset = bodyStart
                dataSize = min(chunkSize, bytes.size - bodyStart)
                break
            }
            val paddedSize = chunkSize + (chunkSize and 1)
            offset = bodyStart + paddedSize
        }

        if (audioFormat != 1 || bitsPerSample != 16 || channels !in 1..2 || dataOffset < 0 || dataSize < 2) {
            return null
        }

        val pcm = decode16BitPcmToMono(bytes, dataOffset, dataSize, channels)
        if (pcm.isEmpty()) return null
        return DecodedAudio(samples = pcm, sampleRate = if (sampleRate > 0) sampleRate else 44100)
    }

    fun parseSf2FirstSample(bytes: ByteArray): DecodedAudio? {
        if (bytes.size < 44) return null
        if (!matchesTag(bytes, 0, "RIFF") || !matchesTag(bytes, 8, "sfbk")) return null

        var offset = 12
        while (offset + 12 <= bytes.size) {
            val chunkSize = readIntLE(bytes, offset + 4)
            if (chunkSize < 4) return null
            val bodyStart = offset + 8
            if (matchesTag(bytes, offset, "LIST") && matchesTag(bytes, bodyStart, "sdta")) {
                var subOffset = bodyStart + 4
                val listEnd = min(bytes.size, bodyStart + chunkSize)
                while (subOffset + 8 <= listEnd) {
                    val subSize = readIntLE(bytes, subOffset + 4)
                    if (subSize < 0) return null
                    val subBody = subOffset + 8
                    if (matchesTag(bytes, subOffset, "smpl")) {
                        val maxBytes = min(min(subSize, listEnd - subBody), 44100 * 2 * 2)
                        val pcm = decode16BitPcmToMono(bytes, subBody, maxBytes, 1)
                        if (pcm.isEmpty()) return null
                        return DecodedAudio(samples = pcm, sampleRate = 44100)
                    }
                    subOffset = subBody + subSize + (subSize and 1)
                }
            }
            offset = bodyStart + chunkSize + (chunkSize and 1)
        }
        return null
    }

    private fun decode16BitPcmToMono(
        bytes: ByteArray,
        offset: Int,
        byteCount: Int,
        channels: Int
    ): FloatArray {
        val bytesPerFrame = 2 * channels
        val frameCount = byteCount / bytesPerFrame
        if (frameCount <= 0) return FloatArray(0)
        val out = FloatArray(frameCount)
        var pos = offset
        for (i in 0 until frameCount) {
            val left = readSignedShortLE(bytes, pos) / 32768.0f
            if (channels == 1) {
                out[i] = left
            } else {
                val right = readSignedShortLE(bytes, pos + 2) / 32768.0f
                out[i] = (left + right) * 0.5f
            }
            pos += bytesPerFrame
        }
        return out
    }

    private fun matchesTag(bytes: ByteArray, offset: Int, tag: String): Boolean {
        if (offset + 4 > bytes.size) return false
        return bytes[offset] == tag[0].code.toByte() &&
            bytes[offset + 1] == tag[1].code.toByte() &&
            bytes[offset + 2] == tag[2].code.toByte() &&
            bytes[offset + 3] == tag[3].code.toByte()
    }

    private fun readShortLE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun readSignedShortLE(bytes: ByteArray, offset: Int): Short {
        return (((bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8))).toShort()
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
