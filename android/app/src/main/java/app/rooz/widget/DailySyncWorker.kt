package app.rooz.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class DailySyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    companion object { private val syncLock = Any() }
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("rooz_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("show_weather", false)) return Result.success()
        val city = prefs.getString("city", "")?.trim().orEmpty()
        if (city.isBlank()) return Result.success()
        val today = LocalDate.now().toString()
        val mayRun = synchronized(syncLock) {
            if (prefs.getString("last_weather_sync", "") == today) {
                false
            } else {
                // Record the attempt before networking so overlapping one-time and periodic jobs cannot duplicate it.
                prefs.edit().putString("last_weather_sync", today).commit()
            }
        }
        if (!mayRun) return Result.success()
        return try {
            WeatherRepository.sync(applicationContext, city)
            CalendarWidgetProvider.updateAll(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.success() // Cached date/event data remains available; retry on the next day.
        }
    }
}

object DailySyncScheduler {
    private const val PERIODIC_NAME = "rooz_daily_weather_sync"
    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
        WorkManager.getInstance(context).cancelUniqueWork("rooz_weather_now")
    }

    fun schedule(context: Context, runNow: Boolean = false) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val periodic = PeriodicWorkRequestBuilder<DailySyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, periodic
        )
        if (runNow) {
            val immediate = OneTimeWorkRequestBuilder<DailySyncWorker>().setConstraints(constraints).build()
            WorkManager.getInstance(context).enqueueUniqueWork("rooz_weather_now", ExistingWorkPolicy.REPLACE, immediate)
        }
    }
}
