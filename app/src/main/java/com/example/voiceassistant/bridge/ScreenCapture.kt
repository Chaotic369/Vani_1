package com.example.voiceassistant.bridge
import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.view.Display
import com.example.voiceassistant.security.SensitiveScreenPolicy
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
class ScreenCapture(
private val serviceProvider: () -> AccessibilityService?,
private val sensitiveScreenPolicy: SensitiveScreenPolicy
) {
suspend fun captureScreen(): Bitmap? {
val service = serviceProvider() ?: return null
if (sensitiveScreenPolicy.isScreenBlocked(service.rootInActiveWindow)) {
return null
}
if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
return null
}
return suspendCancellableCoroutine { cont ->
service.takeScreenshot(
Display.DEFAULT_DISPLAY,
service.mainExecutor,
object : AccessibilityService.TakeScreenshotCallback {
override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
val hwBitmap = screenshot.hardwareBuffer?.let { buffer ->
Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
}
val copy = hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)
hwBitmap?.recycle()
screenshot.hardwareBuffer?.close()
if (cont.isActive) cont.resume(copy)
}
override fun onFailure(errorCode: Int) {
if (cont.isActive) cont.resume(null)
}
}
)
}
}
}
