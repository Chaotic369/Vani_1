package com.example.voiceassistant.security
import android.view.accessibility.AccessibilityNodeInfo
class SensitiveScreenPolicy {
private val alwaysSensitivePackages = setOf(
"com.phonepe.app",
"net.one97.paytm",
"com.google.android.apps.nbu.paisa.user"
)
fun isScreenBlocked(root: AccessibilityNodeInfo?, packageName: String? = null): Boolean {
val pkg = (packageName ?: root?.packageName?.toString()).orEmpty().lowercase()
if (pkg in alwaysSensitivePackages) return true
if (root == null) return false
return hasPasswordField(root)
}
private fun hasPasswordField(node: AccessibilityNodeInfo): Boolean {
if (node.isPassword) return true
for (i in 0 until node.childCount) {
node.getChild(i)?.let { child ->
if (hasPasswordField(child)) return true
}
}
return false
}
}
