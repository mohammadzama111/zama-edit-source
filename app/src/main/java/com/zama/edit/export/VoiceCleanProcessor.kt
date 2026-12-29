package com.zama.edit.export

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Media3 audio processor that runs [VoiceCleanCore] over the clip's audio during export. */
class VoiceCleanProcessor : AudioProcessor {

    private var format: AudioFormat = AudioFormat.NOT_SET
    private var core: VoiceCleanCore? = null
    private var pending: ByteBuffer = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
    private var inputEnded = false

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        format = inputAudioFormat
        core = VoiceCleanCore(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        pending = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
        inputEnded = false
        return inputAudioFormat
    }

    override fun isActive(): Boolean = format != AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bytes = ByteArray(inputBuffer.remaining())
        inputBuffer.get(bytes)
        val samples = ShortArray(bytes.size / 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
        core?.process(samples, samples.size)
        val out = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
        out.asShortBuffer().put(samples)
        out.flip()
        pending = out
    }

    override fun getOutput(): ByteBuffer = pending

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun isEnded(): Boolean = inputEnded && !pending.hasRemaining()

    override fun flush() {
        pending = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
        inputEnded = false
        core?.reset()
    }

    override fun reset() {
        flush()
        format = AudioFormat.NOT_SET
        core = null
    }
}
