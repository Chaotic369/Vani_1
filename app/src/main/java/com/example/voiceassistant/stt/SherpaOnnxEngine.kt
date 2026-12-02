package com.example.voiceassistant.stt
import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
class SherpaOnnxEngine(
private val context: Context,
private val modelPath: String
) : SttEngine {
override val id: String = "sherpa-onnx"
private val _events = MutableSharedFlow<SttEvent>(extraBufferCapacity = 64)
override val events: Flow<SttEvent> = _events.asSharedFlow()
private val pcmBuffer = ArrayList<Short>(16000 * 4)
private var running = false
override fun startSession() {
pcmBuffer.clear()
running = true
_events.tryEmit(SttEvent.Partial("", confidence = 0.0f))
}
override fun acceptPcm16kMono(samples: ShortArray, count: Int) {
if (!running || count <= 0) return
val limit = minOf(count, samples.size)
for (i in 0 until limit) {
pcmBuffer.add(samples[i])
}
if (pcmBuffer.size % 1600 == 0) {
_events.tryEmit(SttEvent.Partial("", confidence = 0.5f))
}
}
override fun finishUtterance() {
if (!running) return
running = false
pcmBuffer.clear()
_events.tryEmit(SttEvent.Error("Sherpa-ONNX native model not bundled at $modelPath; using fallback", recoverable = true))
}
override fun cancel() {
running = false
pcmBuffer.clear()
}
}
