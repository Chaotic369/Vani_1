package com.example.voiceassistant.automation
import android.view.accessibility.AccessibilityNodeInfo
class PopupDismisser {
private val dismissTexts = listOf(
"dismiss", "close", "no thanks", "not now", "skip", "skip ad",
"cancel", "later", "deny", "allow while using the app", "got it", "ok"
)
fun tryDismissPopup(root: AccessibilityNodeInfo?): Boolean {
if (root == null) return false
val queue = ArrayDeque<AccessibilityNodeInfo>()
queue.add(root)
while (queue.isNotEmpty()) {
val node = queue.removeFirst()
val txt = (node.text ?: "").toString().trim().lowercase()
val desc = (node.contentDescription ?: "").toString().trim().lowercase()
val combined = "txtdesc"
if (node.isClickable && dismissTexts.any { combined == it || combined.startsWith("$it ") }) {
if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
return true
}
}
for (i in 0 until node.childCount) {
node.getChild(i)?.let { queue.add(it) }
}
}
return false
}
}
