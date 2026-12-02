package com.example.voiceassistant.stt

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * One-shot recognition through Android's own [SpeechRecognizer]. Used when the local engine is
 * missing, faults, or returns confidence below the configured threshold. It deliberately avoids
 * binding to this app's own [com.example.voiceassistant.service.AssistantRecognitionService]
 * to prevent recursion when the user has set it as the system voice-input provider.
 */
class SystemSpeechFallback(private val context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    /** Callable from any thread; [onResult] is invoked on the main thread exactly once. */
    fun recognize(languageTag: String, onResult: (String?) -> Unit) {
        main.post {
            var done = false
            fun finish(result: String?) {
                if (done) return
                done = true
                runCatching { recognizer?.destroy() }
                recognizer = null
                onResult(result)
            }

            val sr = createRecognizer()
            if (sr == null) {
                finish(null)
                return@post
            }
            recognizer = sr

            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onError(error: Int) = finish(null)
                override fun onResults(results: Bundle?) {
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    finish(list?.firstOrNull())
                }
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            try {
                sr.startListening(intent)
            } catch (t: Throwable) {
                finish(null)
                return@post
            }
            main.postDelayed({ finish(null) }, TIMEOUT_MS)
        }
    }

    private fun createRecognizer(): SpeechRecognizer? {
        return try {
            val defaultService = Settings.Secure.getString(context.contentResolver, "voice_recognition_service")
            val defaultIsOurs = defaultService?.startsWith(context.packageName) == true

            if (!defaultIsOurs) {
                if (!SpeechRecognizer.isRecognitionAvailable(context)) return null
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                val services = context.packageManager.queryIntentServices(
                    Intent(RecognitionService.SERVICE_INTERFACE), 0
                ).mapNotNull { it.serviceInfo }
                    .filter { it.packageName != context.packageName }
                val chosen = services.firstOrNull { it.packageName.contains("google") } ?: services.firstOrNull()
                    ?: return null
                SpeechRecognizer.createSpeechRecognizer(
                    context, ComponentName(chosen.packageName, chosen.name)
                )
            }
        } catch (t: Throwable) {
            null
        }
    }

    companion object {
        private const val TIMEOUT_MS = 10_000L
    }
}
