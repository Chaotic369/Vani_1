package com.example.voiceassistant.automation
import android.accessibilityservice.AccessibilityService
import kotlinx.coroutines.delay
object WaitConditions {
suspend fun awaitCondition(
serviceProvider: () -> AccessibilityService?,
timeoutMs: Long = 3000L,
pollIntervalMs: Long = 120L,
predicate: (AccessibilityNodeInfoRootHolder) -> Boolean
): Boolean {
val deadline = System.currentTimeMillis() + timeoutMs.coerceAtLeast(200L)
while (System.currentTimeMillis() < deadline) {
val svc = serviceProvider()
val root = svc?.rootInActiveWindow
if (predicate(AccessibilityNodeInfoRootHolder(root))) {
return true
}
delay(pollIntervalMs)
}
return false
}
data class AccessibilityNodeInfoRootHolder(
val root: android.view.accessibility.AccessibilityNodeInfo?
) {
fun containsText(query: String): Boolean {
if (root == null || query.isBlank()) return false
val q = query.lowercase()
val queue = ArrayDeque<android.view.accessibility.AccessibilityNodeInfo>()
queue.add(root)
while (queue.isNotEmpty()) {
val n = queue.removeFirst()
val t = (n.text ?: "").toString().lowercase()
val d = (n.contentDescription ?: "").toString().lowercase()
if (t.contains(q) || d.contains(q)) return true
for (i in 0 until n.childCount) {
n.getChild(i)?.let { queue.add(it) }
}
}
return false
}
}
}
