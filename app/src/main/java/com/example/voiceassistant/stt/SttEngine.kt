package com.example.voiceassistant.stt
import kotlinx.coroutines.flow.Flow
sealed interface SttEvent {
data class Partial(val text: String, val confidence: Float = 0.75f) : SttEvent
data class Final(val text: String, val confidence: Float = 0.90f) : SttEvent
data class Error(val message: String, val recoverable: Boolean = true) : SttEvent
}
interface SttEngine {
val id: String
val events: Flow<SttEvent>
fun startSession()
fun acceptPcm16kMono(samples: ShortArray, count: Int)
fun finishUtterance()
fun cancel()
}
