package com.minimaltv.launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.palette.graphics.Palette
import com.minimaltv.launcher.model.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

data class RawInstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
    val accentColor: Color,
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val isLeanback: Boolean
)

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        trySend(Unit)
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    suspend fun loadInstalledApps(): List<RawInstalledApp> = withContext(Dispatchers.IO) {
        val ownPackage = context.packageName

        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standardIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackResolved = queryActivitiesSafe(leanbackIntent)
        val standardResolved = queryActivitiesSafe(standardIntent)

        // Prefer Leanback entry when an app exposes both Leanback and standard launcher activities.
        val byPackage = LinkedHashMap<String, Pair<ResolveInfo, Boolean>>()
        for (info in leanbackResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage) continue
            byPackage.putIfAbsent(pkg, info to true)
        }
        for (info in standardResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage) continue
            byPackage.putIfAbsent(pkg, info to false)
        }

        byPackage.values
            .mapNotNull { (resolveInfo, isLeanback) ->
                runCatching { buildRawApp(resolveInfo, isLeanback) }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun readSystemUsageTimestamps(): Map<String, Long> {
        if (!hasUsageStatsPermission()) return emptyMap()
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()

        val end = System.currentTimeMillis()
        val start = end - TimeUnit.DAYS.toMillis(30)
        val stats = runCatching {
            usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, end)
        }.getOrNull() ?: return emptyMap()

        val result = mutableMapOf<String, Long>()
        for (stat in stats) {
            val pkg = stat.packageName ?: continue
            val lastUsed = stat.lastTimeUsed
            if (lastUsed > 0L) {
                val prev = result[pkg] ?: 0L
                if (lastUsed > prev) result[pkg] = lastUsed
            }
        }
        return result
    }

    fun launchApp(packageName: String): Result<Unit> = runCatching {
        val intent = packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: packageManager.getLaunchIntentForPackage(packageName)
            ?: throw IllegalStateException("No launch intent for $packageName")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAppInfo(packageName: String): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openSystemSettings(): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openUsageAccessSettings(): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun queryActivitiesSafe(intent: Intent): List<ResolveInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
    }

    private fun buildRawApp(info: ResolveInfo, isLeanback: Boolean): RawInstalledApp {
        val activityInfo = info.activityInfo
        val pkg = activityInfo.packageName
        val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty().ifBlank { pkg }

        val bannerDrawable = runCatching {
            activityInfo.loadBanner(packageManager) ?: activityInfo.applicationInfo.loadBanner(packageManager)
        }.getOrNull()

        val iconDrawable = runCatching {
            activityInfo.loadIcon(packageManager) ?: activityInfo.applicationInfo.loadIcon(packageManager)
        }.getOrNull()

        val bannerBitmap = bannerDrawable?.let { drawableToBitmap(it, 320, 180) }
        val iconBitmap = iconDrawable?.let { drawableToBitmap(it, 160, 160) }

        val sourceForPalette = bannerBitmap ?: iconBitmap
        val accent = extractAccentColor(sourceForPalette, pkg)
        val gradientStart = lerp(Color(0xFF141925), accent, 0.34f)
        val gradientEnd = lerp(Color(0xFF0A0D14), accent, 0.10f)

        return RawInstalledApp(
            packageName = pkg,
            activityName = activityInfo.name,
            label = label,
            banner = bannerBitmap?.asImageBitmap(),
            icon = iconBitmap?.asImageBitmap(),
            accentColor = accent,
            cardGradientStart = gradientStart,
            cardGradientEnd = gradientEnd,
            isLeanback = isLeanback
        )
    }

    private fun drawableToBitmap(drawable: Drawable, defaultWidth: Int, defaultHeight: Int): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(480) ?: defaultWidth
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(270) ?: defaultHeight
        return runCatching {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun extractAccentColor(bitmap: Bitmap?, fallbackSeed: String): Color {
        if (bitmap != null) {
            val palette = runCatching { Palette.from(bitmap).generate() }.getOrNull()
            val swatch = palette?.vibrantSwatch
                ?: palette?.lightVibrantSwatch
                ?: palette?.mutedSwatch
                ?: palette?.dominantSwatch
            if (swatch != null) {
                return Color(swatch.rgb)
            }
        }
        val fallbackPalette = listOf(
            Color(0xFF3B82F6),
            Color(0xFF6366F1),
            Color(0xFF0EA5E9),
            Color(0xFF10B981),
            Color(0xFFF43F5E),
            Color(0xFF8B5CF6)
        )
        val index = (fallbackSeed.hashCode() and Int.MAX_VALUE) % fallbackPalette.size
        return fallbackPalette[index]
    }

    companion object {
        /**
         * Curated minimalist Home row applications in exact display order:
         * YouTube, Stremio, Tuner, Netflix, Paramètres (Settings).
         */
        val HOME_APP_PACKAGES = listOf(
            "com.google.android.youtube.tv",
            "com.stremio.one",
            "com.iptvstreamer.tv",
            "com.netflix.ninja",
            "com.android.tv.settings"
        )
    }
}

fun RawInstalledApp.toAppItem(lastUsedMillis: Long, isPinned: Boolean): AppItem = AppItem(
    packageName = packageName,
    activityName = activityName,
    label = label,
    banner = banner,
    icon = icon,
    accentColor = accentColor,
    cardGradientStart = cardGradientStart,
    cardGradientEnd = cardGradientEnd,
    lastUsedMillis = lastUsedMillis,
    isPinned = isPinned,
    isLeanback = isLeanback
)
