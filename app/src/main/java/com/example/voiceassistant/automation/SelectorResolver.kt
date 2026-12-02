package com.example.voiceassistant.automation
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.example.voiceassistant.bridge.OcrBridge
import com.example.voiceassistant.bridge.ScreenCapture
data class NodeTargetSpec(
val idSuffix: String? = null,
val text: String? = null,
val textContains: String? = null,
val desc: String? = null,
val descContains: String? = null,
val classIndex: String? = null,
val treePath: String? = null,
val x: Float? = null,
val y: Float? = null,
val allowOcr: Boolean = true
)
data class ResolvedTarget(
val node: AccessibilityNodeInfo? = null,
val x: Float? = null,
val y: Float? = null,
val stageUsed: String
)
class SelectorResolver(
private val treeDumper: NodeTreeDumper,
private val ocrBridge: OcrBridge,
private val screenCapture: ScreenCapture,
private val resolutionOrder: List<String> = listOf(
"idSuffix", "text", "desc", "classIndex", "treePath", "ai", "ocr", "xy"
)
) {
suspend fun resolve(root: AccessibilityNodeInfo?, spec: NodeTargetSpec): ResolvedTarget {
val nodes = treeDumper.flatten(root)
for (stage in resolutionOrder) {
when (stage) {
"idSuffix" -> {
val targetId = spec.idSuffix?.lowercase()
if (!targetId.isNullOrBlank()) {
val match = nodes.firstOrNull { it.idSuffix?.lowercase() == targetId }
if (match != null) {
return ResolvedTarget(
node = findNodeByBounds(root, match.bounds),
x = match.bounds.exactCenterX(),
y = match.bounds.exactCenterY(),
stageUsed = "idSuffix"
)
}
}
}
"text" -> {
val exact = spec.text?.trim()?.lowercase()
val partial = spec.textContains?.trim()?.lowercase()
val match = when {
!exact.isNullOrBlank() -> nodes.firstOrNull { it.text?.lowercase() == exact }
!partial.isNullOrBlank() -> nodes.firstOrNull { it.text?.lowercase()?.contains(partial) == true }
else -> null
}
if (match != null) {
return ResolvedTarget(
node = findNodeByBounds(root, match.bounds),
x = match.bounds.exactCenterX(),
y = match.bounds.exactCenterY(),
stageUsed = "text"
)
}
}
"desc" -> {
val exact = spec.desc?.trim()?.lowercase()
val partial = spec.descContains?.trim()?.lowercase()
val match = when {
!exact.isNullOrBlank() -> nodes.firstOrNull { it.desc?.lowercase() == exact }
!partial.isNullOrBlank() -> nodes.firstOrNull { it.desc?.lowercase()?.contains(partial) == true }
else -> null
}
if (match != null) {
return ResolvedTarget(
node = findNodeByBounds(root, match.bounds),
x = match.bounds.exactCenterX(),
y = match.bounds.exactCenterY(),
stageUsed = "desc"
)
}
}
"classIndex" -> {
val ci = spec.classIndex?.trim()
if (!ci.isNullOrBlank()) {
val match = nodes.firstOrNull { "{it.className}[{it.index}]".equals(ci, ignoreCase = true) }
if (match != null) {
return ResolvedTarget(
node = findNodeByBounds(root, match.bounds),
x = match.bounds.exactCenterX(),
y = match.bounds.exactCenterY(),
stageUsed = "classIndex"
)
}
}
}
"treePath" -> {
val tp = spec.treePath?.trim()
if (!tp.isNullOrBlank()) {
val match = nodes.firstOrNull { it.treePath.equals(tp, ignoreCase = true) }
if (match != null) {
return ResolvedTarget(
node = findNodeByBounds(root, match.bounds),
x = match.bounds.exactCenterX(),
y = match.bounds.exactCenterY(),
stageUsed = "treePath"
)
}
}
}
"ocr" -> {
val query = spec.text ?: spec.textContains ?: spec.desc ?: spec.descContains
if (spec.allowOcr && !query.isNullOrBlank()) {
val bitmap = screenCapture.captureScreen()
if (bitmap != null) {
val hit = ocrBridge.findText(bitmap, query)
if (hit != null) {
return ResolvedTarget(
x = hit.bounds.exactCenterX(),
y = hit.bounds.exactCenterY(),
stageUsed = "ocr"
)
}
}
}
}
"xy" -> {
if (spec.x != null && spec.y != null) {
return ResolvedTarget(x = spec.x, y = spec.y, stageUsed = "xy")
}
}
}
}
return ResolvedTarget(stageUsed = "unresolved")
}
private fun findNodeByBounds(root: AccessibilityNodeInfo?, bounds: Rect): AccessibilityNodeInfo? {
if (root == null || bounds.isEmpty) return null
val queue = ArrayDeque<AccessibilityNodeInfo>()
queue.add(root)
while (queue.isNotEmpty()) {
val node = queue.removeFirst()
val b = Rect()
node.getBoundsInScreen(b)
if (b == bounds && (node.isClickable || node.isEditable)) {
return node
}
for (i in 0 until node.childCount) {
node.getChild(i)?.let { queue.add(it) }
}
}
return null
}
}
