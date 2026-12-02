package com.example.voiceassistant.device
import android.content.Context
import org.json.JSONObject
import java.io.File
class AliasManager(context: Context) {
private val file = File(context.applicationContext.filesDir, "aliases.json")
private val aliases: MutableMap<String, String> = linkedMapOf()
init {
load()
}
fun setAlias(spokenAlias: String, resolvedTarget: String) {
val key = spokenAlias.trim().lowercase()
if (key.isEmpty()) return
aliases[key] = resolvedTarget.trim()
persist()
}
fun removeAlias(spokenAlias: String): Boolean {
val removed = aliases.remove(spokenAlias.trim().lowercase()) != null
if (removed) persist()
return removed
}
fun resolve(spokenAlias: String): String? {
return aliases[spokenAlias.trim().lowercase()]
}
fun listAliases(): Map<String, String> = aliases.toMap()
private fun load() {
if (!file.exists()) return
try {
val obj = JSONObject(file.readText())
for (k in obj.keys()) {
aliases[k.lowercase()] = obj.optString(k, "")
}
} catch (_: Exception) {
}
}
private fun persist() {
try {
val obj = JSONObject()
for ((k, v) in aliases) obj.put(k, v)
file.writeText(obj.toString(2))
} catch (_: Exception) {
}
}
}
