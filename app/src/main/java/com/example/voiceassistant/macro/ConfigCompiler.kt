package com.example.voiceassistant.macro
import com.example.voiceassistant.ai.AiOrchestrator
import com.example.voiceassistant.ai.AiRequest
import com.example.voiceassistant.config.ConfigManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
class ConfigCompiler(
private val aiOrchestrator: AiOrchestrator,
private val configManager: ConfigManager,
private val patchValidator: PatchValidator
) {
private val gson = Gson()
suspend fun compileFromVoice(instruction: String): MacroPatch? {
val prompt = """
Convert this user instruction into a JSON macro definition with 3 to 5 Hindi/English/Hinglish trigger phrases.
Instruction: "$instruction"
Return ONLY JSON:
{
"id": "snake_case_id",
"name": "Readable Name",
"triggers": ["trigger 1", "trigger 2", "trigger 3"],
"slots": [],
"steps": [
{"step": 1, "name": "step_name", "action": "click", "targetText": "Target", "waitFor": "window_update", "timeoutMs": 3000}
]
}
""".trimIndent()
val resp = aiOrchestrator.complete(
poolName = "agent_and_config_compiler",
request = AiRequest(
prompt = prompt,
systemPrompt = "You compile voice instructions into deterministic Android automation macros. Output strict JSON.",
jsonMode = true,
maxTokens = 600
)
)
if (!resp.success || resp.text.isNullOrBlank()) return null
return try {
val clean = resp.text.trim().removePrefix("json").removePrefix("").removeSuffix("```").trim()
val patch = gson.fromJson(clean, MacroPatch::class.java)
if (patchValidator.isValid(patch)) patch else null
} catch (_: Exception) {
null
}
}
fun savePatchWithBackup(patch: MacroPatch): Boolean {
if (!patchValidator.isValid(patch)) return false
val root = configManager.loadGlobalConfig()
val macrosObj = if (root.has("macros") && root.get("macros").isJsonObject) {
root.getAsJsonObject("macros")
} else {
JsonObject()
}
macrosObj.add(patch.id, JsonParser.parseString(gson.toJson(patch)))
root.add("macros", macrosObj)
return configManager.saveAppConfig("macros_${patch.id}", root)
}
}
