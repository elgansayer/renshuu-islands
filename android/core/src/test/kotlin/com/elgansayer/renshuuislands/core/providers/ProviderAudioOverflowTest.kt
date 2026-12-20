package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Security review finding: a chunk size near Int.MAX_VALUE wrapped the parser position and crashed. */
class ProviderAudioOverflowTest {
    @Test fun hugeChunkSizeIsRejectedAsCorruptAudioNotACrash() {
        val b = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(56); b.put("WAVE".toByteArray())
        b.put("junk".toByteArray()); b.putInt(0x7FFFFFEB)
        assertThrows(SpeechFailure.CorruptAudio::class.java) { ProviderAudioDecoder.fromWav(b.array(), "Test voice") }
    }
}
