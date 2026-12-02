package com.example.voiceassistant.stt

import android.content.Context
import android.os.SystemClock
import com.example.voiceassistant.config.SttConfig
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer

/** Offline Vosk (Kaldi) streaming recogniser; provides per-word confidence for the fallback rule. */
class VoskEngine(
    private val context: Context,
    private val cfg: SttConfig
) : SttEngine {

    override val name = "vosk"

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    @Volatile private var listener: SttListener? = null
    @Volatile private var vocabulary: List<String> = emptyList()

    private val pending = StringBuilder()
    private val confidences = mutableListOf<Float>()
    private var lastPartial = ""
    private var lastEmitAt = 0L

    override fun load(): Boolean {
        val dir = ModelLocator.resolve(context, cfg.voskModelPath) ?: return false
        return try {
            LibVosk.setLogLevel(LogLevel.WARNINGS)
            model = Model(dir.absolutePath)
            recognizer = newRecognizer()
            true
        } catch (t: Throwable) {
            model = null
            recognizer = null
            false
        }
    }

    private fun newRecognizer(): Recognizer? {
        val m = model ?: return null
        return Recognizer(m, cfg.sampleRate.toFloat()).also { it.setWords(true) }
    }

    @Synchronized
    override fun start(listener: SttListener) {
        this.listener = listener
        resetState()
    }

    @Synchronized
    override fun acceptAudio(pcm: ShortArray) {
        val r = recognizer ?: return
        try {
            val endpointReached = r.acceptWaveForm(pcm, pcm.size)
            if (endpointReached) {
                collect(r.result)
            } else {
                val now = SystemClock.uptimeMillis()
                if (now - lastEmitAt >= cfg.partialIntervalMs) {
                    lastEmitAt = now
                    val partial = JSONObject(r.partialResult).optString("partial").trim()
                    if (partial.isNotEmpty() && partial != lastPartial) {
                        lastPartial = partial
                        val shown = (pending.toString() + " " + partial).trim()
                        listener?.onPartial(shown)
                    }
                }
            }
        } catch (t: Throwable) {
            listener?.onError(t)
        }
    }

    @Synchronized
    override fun finalizeUtterance() {
        val r = recognizer ?: return
        try {
            collect(r.finalResult)
            val text = VocabularyInjector.snap(pending.toString().trim().lowercase(), vocabulary)
            val conf = if (confidences.isEmpty()) -1f else confidences.average().toFloat()
            resetState()
            listener?.onFinal(text, conf)
        } catch (t: Throwable) {
            listener?.onError(t)
        }
    }

    private fun collect(json: String) {
        val obj = JSONObject(json)
        val text = obj.optString("text").trim()
        if (text.isEmpty()) return
        if (pending.isNotEmpty()) pending.append(' ')
        pending.append(text)
        val words = obj.optJSONArray("result")
        if (words != null) {
            for (i in 0 until words.length()) {
                confidences += words.getJSONObject(i).optDouble("conf", 1.0).toFloat()
            }
        }
    }

    private fun resetState() {
        pending.setLength(0)
        confidences.clear()
        lastPartial = ""
        recognizer?.reset()
    }

    @Synchronized
    override fun reset() = resetState()

    override fun setVocabulary(words: List<String>) {
        vocabulary = words
    }

    @Synchronized
    override fun close() {
        runCatching { recognizer?.close() }
        runCatching { model?.close() }
        recognizer = null
        model = null
        listener = null
    }

}
