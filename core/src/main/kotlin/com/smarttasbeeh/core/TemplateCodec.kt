package com.smarttasbeeh.core

import java.nio.ByteBuffer

object TemplateCodec {
    fun encode(t: VoiceTemplate): ByteArray {
        val width = t.frames[0].size
        val b = ByteBuffer.allocate(8 + t.frames.size * width * 4).putInt(t.frames.size).putInt(width)
        t.frames.forEach { f -> f.forEach { b.putFloat(it) } }
        return b.array()
    }
    fun decode(dhikrId: String, data: ByteArray): VoiceTemplate {
        val b = ByteBuffer.wrap(data)
        val n = b.int
        val width = b.int
        return VoiceTemplate(dhikrId, Array(n) { FloatArray(width) { b.float } })
    }
}
