package com.example.voiceassistant.device
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Build
class SystemActions(private val context: Context) {
private var torchEnabled = false
fun setFlashlight(enabled: Boolean): Boolean {
return try {
val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
val cameraId = cm.cameraIdList.firstOrNull() ?: return false
cm.setTorchMode(cameraId, enabled)
torchEnabled = enabled
true
} catch (_: Exception) {
false
}
}
fun toggleFlashlight(): Boolean = setFlashlight(!torchEnabled)
fun performGlobal(service: AccessibilityService?, actionId: Int): Boolean {
if (service == null) return false
return try {
service.performGlobalAction(actionId)
} catch (_: Exception) {
false
}
}
fun openQuickSettings(service: AccessibilityService?): Boolean {
return if (service != null) {
performGlobal(service, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
} else {
val intent = Intent(android.provider.Settings.ACTION_QUICK_SETTINGS_PANEL)
.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
try {
context.startActivity(intent)
true
} catch (_: Exception) {
false
}
}
}
fun lockScreen(service: AccessibilityService?): Boolean {
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && service != null) {
return performGlobal(service, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
}
return false
}
}
