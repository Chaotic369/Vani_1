package com.example.voiceassistant.stt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
class VoskEngine(private val modelPath: String) : SttEngine {
override val id: String = "vosk"
private val _events = MutableSharedFlow<SttEvent>(extraBufferCapacity = 64)
override val events: Flow<SttEvent> = _events.asSharedFlow()
private var active = false
override fun startSession() {
active = true
}
override fun acceptPcm16kMono(samples: ShortArray, count: Int) {
if (!active || count <= 0) return
}
override fun finishUtterance() {
if (!active) return
active = false
_events.tryEmit(SttEvent.Error("Vosk native model not bundled at $modelPath", recoverable = true))
}
override fun cancel() {
active = false
}
}
