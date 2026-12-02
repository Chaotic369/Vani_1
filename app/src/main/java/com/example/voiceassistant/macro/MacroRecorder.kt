package com.example.voiceassistant.macro
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
class MacroRecorder {
private var recording = false
private val recordedSteps = ArrayList<MacroStep>()
private var stepCounter = 1
fun startRecording() {
recordedSteps.clear()
stepCounter = 1
recording = true
}
fun stopRecording(): List<MacroStep> {
recording = false
return recordedSteps.toList()
}
fun isRecording(): Boolean = recording
fun onAccessibilityEvent(event: AccessibilityEvent, source: AccessibilityNodeInfo?) {
if (!recording) return
val bounds = Rect()
source?.getBoundsInScreen(bounds)
val idSuffix = source?.viewIdResourceName?.substringAfterLast('/')
val text = source?.text?.toString()?.takeIf { it.isNotBlank() }
val desc = source?.contentDescription?.toString()?.takeIf { it.isNotBlank() }
when (event.eventType) {
AccessibilityEvent.TYPE_VIEW_CLICKED -> {
recordedSteps.add(
MacroStep(
step = stepCounter++,
name = "click_{text ?: desc ?: idSuffix ?: "node"}",
action = "click",
targetIdSuffix = idSuffix,
targetText = text,
targetDesc = desc,
waitFor = "window_update",
timeoutMs = 3000L
)
)
}
AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
val typed = event.text?.joinToString("")?.trim().orEmpty()
if (typed.isNotEmpty()) {
recordedSteps.add(
MacroStep(
step = stepCounter++,
name = "type_{idSuffix ?: "field"}",
action = "type_text",
targetIdSuffix = idSuffix,
targetText = text,
value = typed,
waitFor = "none",
timeoutMs = 2000L
)
)
}
}
}
}
}
