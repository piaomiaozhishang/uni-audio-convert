package com.musicconvert.decrypt

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class DirectCopyDetectionTest {
    private fun detect(vararg bytes: Int): String? {
        val file = File.createTempFile("audio", ".mp3")
        return try {
            file.writeBytes(bytes.map { it.toByte() }.toByteArray())
            AudioSniffer.detectCopySafeExt(file)
        } finally { file.delete() }
    }

    @Test fun unknownOrAacDataIsNeverCopiedAsMp3() {
        assertNull(detect(1, 2, 3))
        assertNull(detect(*IntArray(20)))
        assertNull(detect(0xFF, 0xF1, 0x50, 0x80, 0, 0, 0, 0, 0, 0, 0, 0))
        assertNull(detect(0, 0, 0, 20, 102, 116, 121, 112, 77, 52, 65, 32))
    }

    @Test fun checksRiffTypeAndRecognizesFlacAndMp3() {
        assertEquals("wav", detect(82, 73, 70, 70, 0, 0, 0, 0, 87, 65, 86, 69))
        assertNull(detect(82, 73, 70, 70, 0, 0, 0, 0, 87, 69, 66, 80))
        assertEquals("flac", detect(102, 76, 97, 67, 0, 0, 0, 0, 0, 0, 0, 0))
        assertEquals("mp3", detect(0xFF, 0xFB, 0x90, 0, 0, 0, 0, 0, 0, 0, 0, 0))
    }

    @Test fun id3RequiresAnActualMpegLayerThreeFrameAfterTheTag() {
        val tag = intArrayOf(73, 68, 51, 3, 0, 0, 0, 0, 0, 2, 0, 0)
        assertEquals("mp3", detect(*tag, 0xFF, 0xFB, 0x90, 0))
        assertNull(detect(*tag, 0xFF, 0xF1, 0x50, 0x80))
        assertNull(detect(*tag))
    }
}
