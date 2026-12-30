package app.lockit.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

data class AppEntry(val packageName: String, val label: String, val icon: Bitmap)

object Apps {
    /** Every app with a launcher icon, except Lockit itself, sorted by name. */
    fun loadLaunchable(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val iconPx = (48 * context.resources.displayMetrics.density).toInt()
        return pm.queryLaunchers(intent)
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { ai ->
                AppEntry(
                    packageName = ai.packageName,
                    label = ai.loadLabel(pm).toString(),
                    icon = ai.loadIcon(pm).toBitmap(iconPx),
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun label(context: Context, pkg: String): String = try {
        val pm = context.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }

    fun icon(context: Context, pkg: String, sizePx: Int): Bitmap? = try {
        context.packageManager.getApplicationIcon(pkg).toBitmap(sizePx)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}

@Suppress("DEPRECATION")
private fun PackageManager.queryLaunchers(intent: Intent) =
    if (android.os.Build.VERSION.SDK_INT >= 33) queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    else queryIntentActivities(intent, 0)

fun Drawable.toBitmap(size: Int): Bitmap {
    if (this is BitmapDrawable && bitmap != null && bitmap.width == size && bitmap.height == size) return bitmap
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, size, size)
    draw(canvas)
    return bmp
}
