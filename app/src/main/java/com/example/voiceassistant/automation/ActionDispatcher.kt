package com.example.voiceassistant.automation
import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import com.example.voiceassistant.bridge.ShizukuBridge
import com.example.voiceassistant.security.SafetyGuard
data class DispatchResult(
val ok: Boolean,
val method: String,
val detail: String = ""
)
class ActionDispatcher(
private val gestureHelper: GestureHelper,
private val shizukuBridge: ShizukuBridge,
private val safetyGuard: SafetyGuard
) {
fun clickNode(service: AccessibilityService, node: AccessibilityNodeInfo?): DispatchResult {
if (node == null) return DispatchResult(false, "none", "Target node is null")
val label = (node.text ?: node.contentDescription ?: "").toString()
if (!safetyGuard.isActionAllowed("click", label)) {
return DispatchResult(false, "blocked", "Blocked by safety guard: $label")
}
if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
return DispatchResult(true, "accessibility_click", label)
}
var parent = node.parent
while (parent != null) {
if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
return DispatchResult(true, "parent_accessibility_click", label)
}
parent = parent.parent
}
val rect = android.graphics.Rect()
node.getBoundsInScreen(rect)
if (!rect.isEmpty) {
val cx = rect.exactCenterX()
val cy = rect.exactCenterY()
if (gestureHelper.tap(service, cx, cy)) {
return DispatchResult(true, "gesture_tap", "($cx,$cy)")
}
if (shizukuBridge.tap(cx.toInt(), cy.toInt())) {
return DispatchResult(true, "shizuku_tap", "($cx,$cy)")
}
}
return DispatchResult(false, "failed", "Unable to click node")
}
fun typeText(service: AccessibilityService, node: AccessibilityNodeInfo?, text: String): DispatchResult {
if (!safetyGuard.isTextInputAllowed(node, text)) {
return DispatchResult(false, "blocked", "Blocked sensitive or restricted text input")
}
val target = node ?: findFocusedEditable(service.rootInActiveWindow)
?: return DispatchResult(false, "none", "No editable node found")
target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
val args = Bundle().apply {
putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
}
if (target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
return DispatchResult(true, "accessibility_set_text", text)
}
if (shizukuBridge.typeText(text)) {
return DispatchResult(true, "shizuku_input_text", text)
}
return DispatchResult(false, "failed", "Could not inject text")
}
fun scroll(service: AccessibilityService, direction: String): DispatchResult {
val root = service.rootInActiveWindow ?: return DispatchResult(false, "none", "No root window")
val scrollable = findScrollable(root)
when (direction.lowercase()) {
"down", "next" -> {
if (scrollable?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true) {
return DispatchResult(true, "accessibility_scroll_forward")
}
val h = service.resources.displayMetrics.heightPixels
val w = service.resources.displayMetrics.widthPixels
val ok = gestureHelper.swipe(service, w * 0.5f, h * 0.72f, w * 0.5f, h * 0.28f, 260L)
return DispatchResult(ok, "gesture_swipe_down")
}
"up", "previous" -> {
if (scrollable?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) == true) {
return DispatchResult(true, "accessibility_scroll_backward")
}
val h = service.resources.displayMetrics.heightPixels
val w = service.resources.displayMetrics.widthPixels
val ok = gestureHelper.swipe(service, w * 0.5f, h * 0.28f, w * 0.5f, h * 0.72f, 260L)
return DispatchResult(ok, "gesture_swipe_up")
}
else -> return DispatchResult(false, "invalid", "Unknown scroll direction: $direction")
}
}
private fun findFocusedEditable(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
if (root == null) return null
val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
if (focused != null && focused.isEditable) return focused
fun dfs(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
if (node.isEditable && (node.isFocused || node.isAccessibilityFocused)) return node
for (i in 0 until node.childCount) {
node.getChild(i)?.let { child ->
dfs(child)?.let { return it }
}
}
return null
}
return dfs(root)
}
private fun findScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
if (root.isScrollable) return root
for (i in 0 until root.childCount) {
root.getChild(i)?.let { child ->
findScrollable(child)?.let { return it }
}
}
return null
}
}
