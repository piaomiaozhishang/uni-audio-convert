package com.musicconvert.decrypt

import java.io.File
import java.io.RandomAccessFile

/**
 * 解密出来的裸流没有容器标签，只能靠魔数猜真实扩展名。
 * ffmpeg 靠内容识别，所以这个值主要用于文件命名和 UI 展示。
 */
object AudioSniffer {

    /** 直通需要确定的容器/编码；未知数据、AAC/ADTS、MP4 都交给 FFmpeg。 */
    fun detectCopySafeExt(file: File): String? = runCatching {
        RandomAccessFile(file, "r").use { input ->
            val head = ByteArray(12)
            if (input.read(head) < 12) return@use null
            fun tag(offset: Int, text: String) = text.indices.all {
                head[offset + it] == text[it].code.toByte()
            }
            when {
                tag(0, "fLaC") -> "flac"
                tag(0, "RIFF") && tag(8, "WAVE") -> "wav"
                tag(0, "FORM") && tag(8, "AIFF") -> "aiff"
                else -> {
                    if (tag(0, "ID3")) {
                        if ((6..9).any { head[it].toInt() and 0x80 != 0 }) return@use null
                        var tagSize = 0L
                        for (i in 6..9) tagSize = (tagSize shl 7) or head[i].toLong()
                        val footer = if (head[3].toInt() == 4 && head[5].toInt() and 0x10 != 0) 10 else 0
                        input.seek(10 + tagSize + footer)
                        if (input.read(head) < 4) return@use null
                    }
                    val b0 = head[0].toInt() and 0xFF
                    val b1 = head[1].toInt() and 0xFF
                    val b2 = head[2].toInt() and 0xFF
                    // MPEG Layer III；AAC ADTS 的 layer 位为 00，不可误判成 MP3。
                    if (b0 == 0xFF && b1 and 0xE0 == 0xE0 &&
                        b1 and 0x06 == 0x02 && b1 and 0x18 != 0x08 &&
                        b2 and 0xF0 != 0xF0 && b2 and 0x0C != 0x0C
                    ) "mp3" else null
                }
            }
        }
    }.getOrNull()

    fun detectExt(file: File): String {
        val head = ByteArray(16)
        val n = try {
            RandomAccessFile(file, "r").use { it.read(head) }
        } catch (_: Exception) {
            return "bin"
        }
        return detectExt(head, n)
    }

    fun detectExt(head: ByteArray, length: Int = head.size): String {
        if (length < 4) return "bin"
        fun at(i: Int) = head[i].toInt() and 0xFF
        return when {
            at(0) == 0x66 && at(1) == 0x4C && at(2) == 0x61 && at(3) == 0x43 -> "flac"
            at(0) == 0x4F && at(1) == 0x67 && at(2) == 0x67 && at(3) == 0x53 -> "ogg"
            at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 -> "wav"
            length >= 5 && at(0) == 0x23 && at(1) == 0x21 && at(2) == 0x41 && at(3) == 0x4D -> "ape"
            length >= 8 && at(4) == 0x66 && at(5) == 0x74 && at(6) == 0x79 && at(7) == 0x70 -> "m4a"
            at(0) == 0x49 && at(1) == 0x44 && at(2) == 0x33 -> "mp3"
            at(0) == 0xFF && (at(1) and 0xE0) == 0xE0 -> "mp3"
            else -> "mp3"
        }
    }
}
