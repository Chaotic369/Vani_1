package com.example.voiceassistant.config
import com.google.gson.JsonObject
class ConfigMerger {
fun merge(base: JsonObject, overlay: JsonObject?): JsonObject {
val result = base.deepCopy()
if (overlay == null) return result
for ((key, value) in overlay.entrySet()) {
val existing = result.get(key)
if (existing != null && existing.isJsonObject && value.isJsonObject) {
result.add(key, merge(existing.asJsonObject, value.asJsonObject))
} else {
result.add(key, value.deepCopy())
}
}
return result
}
}
