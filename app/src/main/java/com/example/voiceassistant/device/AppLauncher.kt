package com.example.voiceassistant.device
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
data class InstalledAppInfo(
val packageName: String,
val label: String
)
class AppLauncher(
private val context: Context,
private val aliasManager: AliasManager
) {
fun listInstalledApps(): List<InstalledAppInfo> {
val pm = context.packageManager
val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
} else {
@Suppress("DEPRECATION")
pm.queryIntentActivities(intent, 0)
}
return activities.mapNotNull { ri ->
val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
val lbl = ri.loadLabel(pm)?.toString()?.trim().orEmpty()
InstalledAppInfo(pkg, lbl.ifEmpty { pkg })
}.distinctBy { it.packageName }
}
fun findPackageByNameOrAlias(query: String): InstalledAppInfo? {
val q = query.trim().lowercase()
if (q.isEmpty()) return null
val aliased = aliasManager.resolve(q)?.lowercase() ?: q
val apps = listInstalledApps()
return apps.firstOrNull { it.label.lowercase() == aliased || it.packageName.lowercase() == aliased }
?: apps.firstOrNull { it.label.lowercase().contains(aliased) || it.packageName.lowercase().contains(aliased) }
}
fun launchPackage(packageName: String): Boolean {
val intent = context.packageManager.getLaunchIntentForPackage(packageName)
?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
?: return false
return try {
context.startActivity(intent)
true
} catch (_: Exception) {
false
}
}
}
