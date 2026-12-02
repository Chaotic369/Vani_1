package com.example.voiceassistant.automation
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
data class CompactNode(
val index: Int,
val className: String,
val idSuffix: String?,
val text: String?,
val desc: String?,
val clickable: Boolean,
val editable: Boolean,
val scrollable: Boolean,
val bounds: Rect,
val treePath: String
)
class NodeTreeDumper {
fun flatten(root: AccessibilityNodeInfo?, maxNodes: Int = 200): List<CompactNode> {
if (root == null) return emptyList()
val result = ArrayList<CompactNode>(minOf(maxNodes, 64))
var counter = 0
fun walk(node: AccessibilityNodeInfo?, path: String) {
if (node == null || result.size >= maxNodes) return
val simpleClass = node.className?.toString()?.substringAfterLast('.') ?: "View"
val currentPath = if (path.isEmpty()) simpleClass else "$path/$simpleClass"
val fullId = node.viewIdResourceName
val idSuffix = fullId?.substringAfterLast('/')
val text = node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
val desc = node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }
val bounds = Rect().also { node.getBoundsInScreen(it) }
val interesting = node.isClickable || node.isEditable || node.isScrollable ||
text != null || desc != null || idSuffix != null
if (interesting && !bounds.isEmpty) {
result.add(
CompactNode(
index = counter++,
className = simpleClass,
idSuffix = idSuffix,
text = text,
desc = desc,
clickable = node.isClickable,
editable = node.isEditable,
scrollable = node.isScrollable,
bounds = bounds,
treePath = currentPath
)
)
}
for (i in 0 until node.childCount) {
if (result.size >= maxNodes) break
node.getChild(i)?.let { child ->
walk(child, "$currentPath[$i]")
}
}
}
walk(root, "")
return result
}
fun toCompactPromptString(nodes: List<CompactNode>, maxItems: Int = 60): String {
if (nodes.isEmpty()) return "[]"
return nodes.take(maxItems).joinToString(separator = "\n") { n ->
buildString {
append("#").append(n.index)
append(" [").append(n.className).append("]")
n.idSuffix?.let { append(" id=").append(it) }
n.text?.let { append(" txt="").append(it.take(40)).append(""") }
n.desc?.let { append(" desc="").append(it.take(40)).append(""") }
if (n.clickable) append(" (click)")
if (n.editable) append(" (edit)")
append(" @(")
.append(n.bounds.centerX()).append(",")
.append(n.bounds.centerY()).append(")")
}
}
}
}
