package com.example.voiceassistant.config
import java.io.File
import java.nio.charset.StandardCharsets
class AtomicJsonStore(private val rootDir: File) {
init {
if (!rootDir.exists()) rootDir.mkdirs()
}
fun writeAtomic(relativePath: String, jsonContent: String): Boolean {
return try {
val target = File(rootDir, relativePath)
target.parentFile?.let { if (!it.exists()) it.mkdirs() }
val temp = File(target.parentFile, "{target.name}.tmp.{System.nanoTime()}")
temp.writeText(jsonContent, StandardCharsets.UTF_8)
if (target.exists()) {
val backup = File(target.parentFile, "${target.name}.bak")
target.copyTo(backup, overwrite = true)
}
if (!temp.renameTo(target)) {
temp.copyTo(target, overwrite = true)
temp.delete()
}
true
} catch (_: Exception) {
false
}
}
fun readText(relativePath: String): String? {
val target = File(rootDir, relativePath)
if (!target.exists() || !target.isFile) return null
return try {
target.readText(StandardCharsets.UTF_8)
} catch (_: Exception) {
null
}
}
fun exists(relativePath: String): Boolean = File(rootDir, relativePath).exists()
}
