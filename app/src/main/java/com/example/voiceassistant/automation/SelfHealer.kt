package com.example.voiceassistant.automation
import android.view.accessibility.AccessibilityNodeInfo
import com.example.voiceassistant.ai.AiOrchestrator
import com.example.voiceassistant.ai.AiRequest
import com.google.gson.JsonParser
data class HealedSelectorResult(
val healed: Boolean,
val spec: NodeTargetSpec? = null,
val explanation: String = ""
)
class SelfHealer(
private val aiOrchestrator: AiOrchestrator,
private val treeDumper: NodeTreeDumper,
private val maxRetries: Int = 2
) {
suspend fun heal(
root: AccessibilityNodeInfo?,
stepName: String,
failedSpec: NodeTargetSpec,
attempt: Int = 1
): HealedSelectorResult {
if (attempt > maxRetries) {
return HealedSelectorResult(false, explanation = "Max self-heal retries exceeded")
}
val compactTree = treeDumper.toCompactPromptString(treeDumper.flatten(root), maxItems = 45)
val prompt = """
A UI automation step failed to locate its target node.
Step: stepName
Failed selector: idSuffix={failedSpec.idSuffix}, text={failedSpec.text}, textContains={failedSpec.textContains}, desc={failedSpec.desc}, classIndex={failedSpec.classIndex}
Current screen nodes:
$compactTree
Return ONLY valid JSON:
{"idSuffix": null, "text": null, "desc": null, "x": null, "y": null, "reason": "short"}
""".trimIndent()
val resp = aiOrchestrator.complete(
poolName = "agent_and_config_compiler",
request = AiRequest(
prompt = prompt,
systemPrompt = "You repair broken Android UI selectors from screen hierarchies. Output JSON only.",
jsonMode = true,
maxTokens = 256
)
)
if (!resp.success || resp.text.isNullOrBlank()) {
return HealedSelectorResult(false, explanation = resp.error ?: "AI heal failed")
}
return try {
val cleaned = resp.text.trim().removePrefix("json").removePrefix("").removeSuffix("```").trim()
val obj = JsonParser.parseString(cleaned).asJsonObject
val newSpec = NodeTargetSpec(
idSuffix = obj.get("idSuffix")?.takeIf { !it.isJsonNull }?.asString,
text = obj.get("text")?.takeIf { !it.isJsonNull }?.asString,
desc = obj.get("desc")?.takeIf { !it.isJsonNull }?.asString,
x = obj.get("x")?.takeIf { !it.isJsonNull }?.asFloat,
y = obj.get("y")?.takeIf { !it.isJsonNull }?.asFloat
)
val reason = obj.get("reason")?.takeIf { !it.isJsonNull }?.asString ?: "AI suggested selector"
HealedSelectorResult(true, spec = newSpec, explanation = reason)
} catch (e: Exception) {
HealedSelectorResult(false, explanation = "Parse error: ${e.message}")
}
}
}
