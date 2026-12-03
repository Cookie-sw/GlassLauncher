package com.glasslauncher

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

data class AppInfo(val label: String, val pkg: String, val intent: Intent)

fun loadApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val result = LinkedHashMap<String, AppInfo>()
    for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(cat)
        for (ri in pm.queryIntentActivities(query, 0)) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == ctx.packageName) continue
            if (result.containsKey(ai.packageName)) continue
            val intent = Intent(Intent.ACTION_MAIN)
                .addCategory(cat)
                .setClassName(ai.packageName, ai.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            result[ai.packageName] = AppInfo(ri.loadLabel(pm).toString(), ai.packageName, intent)
        }
    }
    return result.values.sortedBy { it.label.lowercase() }
}

/** Приложения, которые по умолчанию стоят в ленте, пока пользователь не выбрал свои. */
fun defaultFavorites(apps: List<AppInfo>, hidden: Set<String>): List<String> =
    apps.filter { it.pkg !in hidden }.take(8).map { it.pkg }

object IconCache {
    private val map = ConcurrentHashMap<String, ImageBitmap>()

    fun get(pkg: String): ImageBitmap? = map[pkg]

    fun load(ctx: Context, app: AppInfo): ImageBitmap? {
        map[app.pkg]?.let { return it }
        val pm = ctx.packageManager
        val d = runCatching { pm.getActivityIcon(app.intent) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
            ?: return null
        val bmp = d.toBitmap(128, 128).asImageBitmap()
        map[app.pkg] = bmp
        return bmp
    }
}
