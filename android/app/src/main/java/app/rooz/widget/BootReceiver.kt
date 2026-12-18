package app.rooz.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("rooz_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("show_weather", false) && !prefs.getString("city", "").isNullOrBlank()) {
            DailySyncScheduler.schedule(context, runNow = false)
        } else {
            DailySyncScheduler.stop(context)
        }
        CalendarWidgetProvider.updateAll(context)
    }
}
