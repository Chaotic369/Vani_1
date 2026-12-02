package com.example.voiceassistant.device
import android.content.Context
import android.provider.ContactsContract
data class ContactMatch(
val name: String,
val phone: String
)
class ContactsResolver(
private val context: Context,
private val aliasManager: AliasManager
) {
fun findMatches(query: String): List<ContactMatch> {
val trimmed = query.trim()
if (trimmed.isEmpty()) return emptyList()
val resolvedQuery = aliasManager.resolve(trimmed) ?: trimmed
val qLower = resolvedQuery.lowercase()
val matches = ArrayList<ContactMatch>()
val cursor = context.contentResolver.query(
ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
arrayOf(
ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
ContactsContract.CommonDataKinds.Phone.NUMBER
),
null,
null,
ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
) ?: return emptyList()
cursor.use { c ->
val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
while (c.moveToNext()) {
val name = if (nameIdx >= 0) c.getString(nameIdx)?.trim().orEmpty() else ""
val num = if (numIdx >= 0) c.getString(numIdx)?.trim().orEmpty() else ""
if (name.isNotEmpty() && num.isNotEmpty() && name.lowercase().contains(qLower)) {
matches.add(ContactMatch(name = name, phone = num))
}
}
}
return matches.distinctBy { "{it.name}:{it.phone}" }
}
}
