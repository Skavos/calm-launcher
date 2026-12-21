package io.github.skavos.calmlauncher.data.usage

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidUsageRepository(private val context: Context) : UsageRepository {

    private val usageStats = context.getSystemService(UsageStatsManager::class.java)
    private val appOps = context.getSystemService(AppOpsManager::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    @Volatile
    private var lastValid: UsageSnapshot? = null

    override fun hasPermission(): Boolean {
        val mode = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    override suspend fun today(): UsageSnapshot? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val today = LocalDate.now()
        // Before the first unlock the usage database is unreadable: keep the last value.
        if (!userManager.isUserUnlocked) return@withContext lastValid?.takeIf { it.day == today }

        val from = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val to = System.currentTimeMillis()
        val fresh = UsageSnapshot(
            day = today,
            perPackage = UsageAggregator.foregroundMillis(
                events = readEvents(from, to),
                fromMillis = from,
                toMillis = to,
                excluded = setOf(context.packageName, SYSTEM_UI),
            ),
        )
        UsageSnapshot.merge(lastValid, fresh).also { lastValid = it }
    }

    private fun readEvents(from: Long, to: Long): List<UsageEventLite> {
        val result = ArrayList<UsageEventLite>()
        val events = usageStats.queryEvents(from, to) ?: return result
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventLite.Type.Resumed
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventLite.Type.Paused
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN,
                UsageEvents.Event.DEVICE_SHUTDOWN,
                -> UsageEventLite.Type.ScreenOff
                else -> null
            } ?: continue
            result += UsageEventLite(event.packageName.orEmpty(), event.className.orEmpty(), type, event.timeStamp)
        }
        return result
    }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
    }
}
