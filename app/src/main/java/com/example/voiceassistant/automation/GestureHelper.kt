package com.example.voiceassistant.automation
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
class GestureHelper {
private val mainHandler = Handler(Looper.getMainLooper())
fun tap(service: AccessibilityService, x: Float, y: Float, durationMs: Long = 60L): Boolean {
val path = Path().apply { moveTo(x, y) }
val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(20L))
return dispatch(service, GestureDescription.Builder().addStroke(stroke).build())
}
fun longPress(service: AccessibilityService, x: Float, y: Float, durationMs: Long = 700L): Boolean {
val path = Path().apply { moveTo(x, y) }
val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(400L))
return dispatch(service, GestureDescription.Builder().addStroke(stroke).build())
}
fun doubleTap(service: AccessibilityService, x: Float, y: Float): Boolean {
val first = tap(service, x, y, 50L)
if (!first) return false
try {
Thread.sleep(90L)
} catch (_: InterruptedException) {
Thread.currentThread().interrupt()
}
return tap(service, x, y, 50L)
}
fun swipe(
service: AccessibilityService,
startX: Float,
startY: Float,
endX: Float,
endY: Float,
durationMs: Long = 300L
): Boolean {
val path = Path().apply {
moveTo(startX, startY)
lineTo(endX, endY)
}
val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(80L))
return dispatch(service, GestureDescription.Builder().addStroke(stroke).build())
}
private fun dispatch(service: AccessibilityService, gesture: GestureDescription): Boolean {
val latch = CountDownLatch(1)
var completed = false
val callback = object : AccessibilityService.GestureResultCallback() {
override fun onCompleted(gestureDescription: GestureDescription?) {
completed = true
latch.countDown()
}
override fun onCancelled(gestureDescription: GestureDescription?) {
completed = false
latch.countDown()
}
}
mainHandler.post {
val dispatched = service.dispatchGesture(gesture, callback, mainHandler)
if (!dispatched) {
completed = false
latch.countDown()
}
}
return try {
latch.await(1500L, TimeUnit.MILLISECONDS) && completed
} catch (_: InterruptedException) {
Thread.currentThread().interrupt()
false
}
}
}
