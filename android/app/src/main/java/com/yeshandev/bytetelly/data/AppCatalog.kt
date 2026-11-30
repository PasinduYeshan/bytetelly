package com.yeshandev.bytetelly.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.yeshandev.bytetelly.core.Owner

/** What the UI shows for an [Owner]. */
data class OwnerInfo(
    val label: String,
    val detail: String,
    /** Package whose icon represents the owner, if any. */
    val packageName: String?,
    val isSystem: Boolean,
)

/**
 * Resolves UIDs to app names and icons.
 *
 * With Android 11+ package visibility, only launchable apps (declared in the manifest's <queries>)
 * can be resolved. Other UIDs are shown as "Unknown app" with their UID rather than guessed.
 * Labels are cached until [invalidate]; icons are kept in a small LRU cache.
 */
class AppCatalog(context: Context) {

    private val pm = context.packageManager
    private val labels = HashMap<Owner, OwnerInfo>()
    private val icons = LruCache<String, ImageBitmap>(64)

    @Synchronized
    fun invalidate() {
        labels.clear()
    }

    @Synchronized
    fun describe(owner: Owner): OwnerInfo = labels.getOrPut(owner) { resolve(owner) }

    /** Loads (and caches) a launcher icon. Call off the main thread. */
    fun icon(packageName: String, sizePx: Int): ImageBitmap? {
        icons.get(packageName)?.let { return it }
        return try {
            pm.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap()
                .also { icons.put(packageName, it) }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun resolve(owner: Owner): OwnerInfo = when (owner) {
        Owner.System -> OwnerInfo("Android system", "Platform services such as DNS, media and updates", null, true)
        Owner.RemovedApps -> OwnerInfo("Removed apps", "Traffic from apps that were uninstalled", null, false)
        Owner.Tethering -> OwnerInfo("Tethering", "Devices sharing this TV's connection", null, true)
        is Owner.App -> resolveApp(owner.uid)
    }

    private fun resolveApp(uid: Int): OwnerInfo {
        val packages = try {
            pm.getPackagesForUid(uid)?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
        val infos = packages.mapNotNull { pkg ->
            try {
                pm.getApplicationInfo(pkg, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
        if (infos.isEmpty()) {
            return OwnerInfo("Unknown app · UID $uid", "Not visible to ByteTelly (no launcher entry)", null, false)
        }
        // Prefer a package the user can launch: that is the name they recognise.
        val primary = infos.firstOrNull { isLaunchable(it.packageName) } ?: infos.first()
        val label = pm.getApplicationLabel(primary).toString()
        val shared = infos.size - 1
        val detail = if (shared > 0) "${primary.packageName} + $shared shared" else primary.packageName
        val isSystem = primary.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return OwnerInfo(label, detail, primary.packageName, isSystem)
    }

    private fun isLaunchable(pkg: String): Boolean =
        pm.getLeanbackLaunchIntentForPackage(pkg) != null || pm.getLaunchIntentForPackage(pkg) != null
}
