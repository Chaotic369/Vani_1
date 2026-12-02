package com.example.voiceassistant.stt

import android.content.Context
import android.os.SystemClock
import com.example.voiceassistant.config.SttConfig
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File

/**
 * Streaming Zipformer/Conformer transducer via sherpa-onnx. Endpointing is done by our VAD
 * ([com.example.voiceassistant.audio.UtteranceSegmenter]), so the recogniser's own endpointing
 * is disabled. Partial transcripts are throttled to `partial_interval_ms`.
 */
class SherpaOnnxEngine(
    private val context: Context,
    private val cfg: SttConfig
) : SttEngine {

    override val name = "sherpa-onnx"

    private var recognizer: OnlineRecognizer? = null
    private var stream: OnlineStream? = null
    @Volatile private var listener: SttListener? = null
    @Volatile private var vocabulary: List<String> = emptyList()
    private var lastText = ""
    private var lastEmitAt = 0L

    override fun load(): Boolean {
        val dir = ModelLocator.resolve(context, cfg.modelPath) ?: return false
        val files = dir.listFiles()?.toList() ?: return false

        fun pick(prefix: String): File? {
            val candidates = files.filter { it.name.startsWith(prefix) && it.extension == "onnx" }
            return candidates.firstOrNull { it.name.contains("int8") } ?: candidates.firstOrNull()
        }

        val encoder = pick("encoder") ?: return false
        val decoder = pick("decoder") ?: return false
        val joiner = pick("joiner") ?: return false
        val tokens = File(dir, "tokens.txt").takeIf { it.exists() } ?: return false

        return try {
            val modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = encoder.absolutePath,
                    decoder = decoder.absolutePath,
                    joiner = joiner.absolutePath
                ),
                tokens = tokens.absolutePath,
                numThreads = 2,
                provider = "cpu",
                debug = false
            )
            val config = OnlineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = cfg.sampleRate, featureDim = 80),
                modelConfig = modelConfig,
                enableEndpoint = false,
                decodingMethod = "greedy_search"
            )
            recognizer = OnlineRecognizer(null, config)
            true
        } catch (t: Throwable) {
            recognizer = null
            false
        }
    }

    @Synchronized
    override fun start(listener: SttListener) {
        this.listener = listener
        stream?.release()
        stream = recognizer?.createStream()
        lastText = ""
    }

    @Synchronized
    override fun acceptAudio(pcm: ShortArray) {
        val r = recognizer ?: return
        val s = stream ?: return
        try {
            s.acceptWaveform(pcm.toFloats(), cfg.sampleRate)
            while (r.isReady(s)) r.decode(s)

            val now = SystemClock.uptimeMillis()
            if (now - lastEmitAt >= cfg.partialIntervalMs) {
                val text = r.getResult(s).text.trim()
                lastEmitAt = now
                if (text.isNotEmpty() && text != lastText) {
                    lastText = text
                    listener?.onPartial(text)
                }
            }
        } catch (t: Throwable) {
            listener?.onError(t)
        }
    }

    @Synchronized
    override fun finalizeUtterance() {
        val r = recognizer ?: return
        val s = stream ?: return
        try {
            // Tail padding lets the transducer flush its last frames.
            s.acceptWaveform(FloatArray(cfg.sampleRate * 3 / 10), cfg.sampleRate)
            s.inputFinished()
            while (r.isReady(s)) r.decode(s)
            val text = r.getResult(s).text.trim()

            s.release()
            stream = r.createStream()
            lastText = ""

            val snapped = VocabularyInjector.snap(text.lowercase(), vocabulary)
            listener?.onFinal(snapped, -1f)
        } catch (t: Throwable) {
            listener?.onError(t)
        }
    }

    @Synchronized
    override fun reset() {
        val r = recognizer ?: return
        stream?.release()
        stream = r.createStream()
        lastText = ""
    }

    override fun setVocabulary(words: List<String>) {
        vocabulary = words
    }

    @Synchronized
    override fun close() {
        runCatching { stream?.release() }
        runCatching { recognizer?.release() }
        stream = null
        recognizer = null
        listener = null
    }
}
