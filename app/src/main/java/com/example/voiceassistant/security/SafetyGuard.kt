package com.example.voiceassistant.security
import android.view.accessibility.AccessibilityNodeInfo
class SafetyGuard {
private val highRiskActions = setOf(
"call", "call_emergency", "send", "send_message", "send_email",
"pay", "send_funds", "transfer", "delete", "delete_file", "wipe_data"
)
private val blockedInputTokens = listOf(
"password", "pin", "upi", "otp", "cvv", "passcode"
)
fun requiresConfirmation(actionName: String, targetLabel: String = ""): Boolean {
val a = actionName.trim().lowercase()
val t = targetLabel.trim().lowercase()
if (highRiskActions.any { a == it || a.contains(it) }) return true
if (t.contains("pay ") || t.contains("send money") || t.contains("delete")) return true
return false
}
fun isActionAllowed(actionName: String, targetLabel: String = ""): Boolean {
val t = targetLabel.trim().lowercase()
if (blockedInputTokens.any { t.contains(it) }) return false
return true
}
fun isTextInputAllowed(node: AccessibilityNodeInfo?, text: String): Boolean {
if (node != null) {
if (node.isPassword) return false
val cls = node.className?.toString()?.lowercase().orEmpty()
val id = node.viewIdResourceName?.lowercase().orEmpty()
if (blockedInputTokens.any { cls.contains(it) || id.contains(it) }) {
return false
}
}
val lowerText = text.lowercase()
if (lowerText.startsWith("upi pin") || lowerText.startsWith("pin:")) {
return false
}
return true
}
}
