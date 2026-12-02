package com.example.voiceassistant.config
import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
class ConfigManager(context: Context) {
private val appContext = context.applicationContext
private val store = AtomicJsonStore(File(appContext.filesDir, "config_store"))
private val merger = ConfigMerger()
private val versioning = ConfigVersioning(File(appContext.filesDir, "config_history"))
@Volatile
private var cachedGlobal: JsonObject? = null
fun loadGlobalConfig(): JsonObject {
cachedGlobal?.let { return it }
val assetJson = readAssetJson("config/global.json")
val localJson = store.readText("global.json")?.let { parseJsonObject(it) }
val overridesJson = store.readText("overrides.json")?.let { parseJsonObject(it) }
val merged = merger.merge(
merger.merge(assetJson, localJson),
overridesJson
)
cachedGlobal = merged
return merged
}
fun saveAppConfig(packageName: String, jsonObject: JsonObject): Boolean {
val safeName = packageName.replace(Regex("[^a-zA-Z0-9.*-]"), "*")
val relPath = "apps/$safeName.json"
val serialized = jsonObject.toString()
versioning.snapshot(relPath, serialized)
return store.writeAtomic(relPath, serialized)
}
fun loadAppConfig(packageName: String): JsonObject {
val safeName = packageName.replace(Regex("[^a-zA-Z0-9.*-]"), "*")
val relPath = "apps/$safeName.json"
val assetApp = readAssetJson("config/$relPath")
val localApp = store.readText(relPath)?.let { parseJsonObject(it) }
val overridesJson = store.readText("overrides.json")?.let { parseJsonObject(it) }
return merger.merge(
merger.merge(assetApp, localApp),
overridesJson
)
}
fun readAssetJson(assetPath: String): JsonObject {
return try {
val raw = appContext.assets.open(assetPath).bufferedReader().use { it.readText() }
parseJsonObject(raw)
} catch (_: Exception) {
JsonObject()
}
}
private fun parseJsonObject(raw: String): JsonObject {
return try {
val el = JsonParser.parseString(raw)
if (el.isJsonObject) el.asJsonObject else JsonObject()
} catch (_: Exception) {
JsonObject()
}
}
}
