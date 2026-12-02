package com.example.voiceassistant.stt
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
class SystemSpeechFallback(private val context: Context) : SttEngine {
override val id: String = "system-speech"
private val mainHandler = Handler(Looper.getMainLooper())
private val _events = MutableSharedFlow<SttEvent>(extraBufferCapacity = 32)
override val events: Flow<SttEvent> = _events.asSharedFlow()
private var recognizer: SpeechRecognizer? = null
override fun startSession() {
mainHandler.post {
if (!SpeechRecognizer.isRecognitionAvailable(context)) {
_events.tryEmit(SttEvent.Error("System SpeechRecognizer unavailable", recoverable = false))
return@post
}
recognizer?.destroy()
val sr = SpeechRecognizer.createSpeechRecognizer(context)
sr.setRecognitionListener(object : RecognitionListener {
override fun onReadyForSpeech(params: Bundle?) = Unit
override fun onBeginningOfSpeech() = Unit
override fun onRmsChanged(rmsdB: Float) = Unit
override fun onBufferReceived(buffer: ByteArray?) = Unit
override fun onEndOfSpeech() = Unit
override fun onError(error: Int) {
_events.tryEmit(SttEvent.Error("SpeechRecognizer error code: $error", recoverable = true))
}
override fun onResults(results: Bundle?) {
val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
val top = matches?.firstOrNull().orEmpty()
val conf = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.firstOrNull() ?: 0.85f
_events.tryEmit(SttEvent.Final(top, conf))
}
override fun onPartialResults(partialResults: Bundle?) {
val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
val top = matches?.firstOrNull().orEmpty()
if (top.isNotBlank()) {
_events.tryEmit(SttEvent.Partial(top, 0.65f))
}
}
override fun onEvent(eventType: Int, params: Bundle?) = Unit
})
val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
}
recognizer = sr
sr.startListening(intent)
}
}
override fun acceptPcm16kMono(samples: ShortArray, count: Int) {
// System SpeechRecognizer manages its own audio input.
}
override fun finishUtterance() {
mainHandler.post {
recognizer?.stopListening()
}
}
override fun cancel() {
mainHandler.post {
recognizer?.cancel()
recognizer?.destroy()
recognizer = null
}
}
}
