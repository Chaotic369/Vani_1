package com.example.voiceassistant.stt
import com.example.voiceassistant.device.AliasManager
import com.example.voiceassistant.device.AppLauncher
import com.example.voiceassistant.device.ContactsResolver
class VocabularyInjector(
private val contactsResolver: ContactsResolver,
private val appLauncher: AppLauncher,
private val aliasManager: AliasManager
) {
fun buildRuntimeVocabulary(): Set<String> {
val vocab = LinkedHashSet<String>()
vocab.addAll(aliasManager.listAliases().keys)
vocab.addAll(aliasManager.listAliases().values)
appLauncher.listInstalledApps().forEach { info ->
vocab.add(info.label.lowercase())
}
try {
contactsResolver.findMatches("").forEach { c ->
vocab.add(c.name.lowercase())
}
} catch (_: Exception) {
}
return vocab.filter { it.isNotBlank() }.toSet()
}
}
