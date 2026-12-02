package com.example.voiceassistant.macro
import android.accessibilityservice.AccessibilityService
import com.example.voiceassistant.automation.ActionDispatcher
import com.example.voiceassistant.automation.NodeTargetSpec
import com.example.voiceassistant.automation.SelectorResolver
import com.example.voiceassistant.automation.WaitConditions
class MacroReplayer(
private val selectorResolver: SelectorResolver,
private val actionDispatcher: ActionDispatcher
) {
suspend fun replay(
serviceProvider: () -> AccessibilityService?,
patch: MacroPatch,
slots: Map<String, String> = emptyMap()
): Boolean {
for (step in patch.steps) {
val service = serviceProvider() ?: return false
val resolvedValue = substituteSlots(step.value, slots)
val resolvedText = substituteSlots(step.targetText, slots)
when (step.action.lowercase()) {
"click" -> {
val target = selectorResolver.resolve(
service.rootInActiveWindow,
NodeTargetSpec(
idSuffix = step.targetIdSuffix,
text = resolvedText,
desc = step.targetDesc
)
)
val res = actionDispatcher.clickNode(service, target.node)
if (!res.ok) return false
}
"type_text" -> {
val target = selectorResolver.resolve(
service.rootInActiveWindow,
NodeTargetSpec(
idSuffix = step.targetIdSuffix,
text = resolvedText,
desc = step.targetDesc
)
)
val res = actionDispatcher.typeText(service, target.node, resolvedValue ?: "")
if (!res.ok) return false
}
"scroll_down", "scroll_up" -> {
val dir = if (step.action.endsWith("up")) "up" else "down"
val res = actionDispatcher.scroll(service, dir)
if (!res.ok) return false
}
}
if (step.waitFor == "text_appeared" && !resolvedText.isNullOrBlank()) {
WaitConditions.awaitCondition(serviceProvider, timeoutMs = step.timeoutMs) { holder ->
holder.containsText(resolvedText)
}
}
}
return true
}
private fun substituteSlots(raw: String?, slots: Map<String, String>): String? {
if (raw == null) return null
var out = raw
for ((k, v) in slots) {
out = out.replace("{$k}", v)
}
return out
}
}
