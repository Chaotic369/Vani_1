package com.example.voiceassistant.audio

import android.content.Context
import com.example.voiceassistant.stt.ModelLocator
import com.example.voiceassistant.stt.toFloats
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig

/**
 * Silero VAD executed through the sherpa-onnx runtime. The Silero model consumes 512-sample
 * windows internally, so the 20 ms (320-sample) frames are buffered by the native side.
 *
 * Returns null from [create] when the model file or native library is unavailable, in which
 * case callers should use [EnergyVad].
 */
class SileroVad private constructor(modelPath: String, threshold: Float) : VadEngine {

    private val vad = Vad(
        null,
        VadModelConfig(
            sileroVadModelConfig = SileroVadModelConfig(
                model = modelPath,
                threshold = threshold,
                minSilenceDuration = 0.1f,
                minSpeechDuration = 0.05f,
                windowSize = 512
            ),
            sampleRate = 16_000,
            numThreads = 1,
            provider = "cpu",
            debug = false
        )
    )

    override fun isSpeech(frame: ShortArray): Boolean {
        vad.acceptWaveform(frame.toFloats())
        // Drain completed segments so the native queue does not grow without bound.
        while (!vad.empty()) vad.pop()
        return vad.isSpeechDetected()
    }

    override fun reset() {
        vad.reset()
    }

    override fun close() {
        vad.release()
    }

    companion object {
        fun create(context: Context, threshold: Float): VadEngine? {
            val file = ModelLocator.resolveFile(context, "models/silero_vad.onnx") ?: return null
            return try {
                SileroVad(file.absolutePath, threshold)
            } catch (t: Throwable) {
                null
            }
        }
    }
}
