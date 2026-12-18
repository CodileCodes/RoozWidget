package app.rooz.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> updateAll(context)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CalendarWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("rooz_settings", Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.widget_date)
            val info = DateEngine.info(LocalDate.now())
            val mode = prefs.getString("date_format", "jalali_full") ?: "jalali_full"
            val (primary, secondary) = DateEngine.format(info, mode)
            views.setTextViewText(R.id.date_primary, primary)
            views.setTextViewText(R.id.date_secondary, secondary ?: "")
            views.setViewVisibility(R.id.date_secondary, if (secondary.isNullOrBlank()) View.GONE else View.VISIBLE)

            val showHolidays = prefs.getBoolean("show_holidays", false)
            val holiday = if (showHolidays) HolidayEngine.message() else null
            views.setTextViewText(R.id.holiday_text, holiday ?: "")
            views.setViewVisibility(R.id.holiday_text, if (holiday.isNullOrBlank()) View.GONE else View.VISIBLE)

            val weatherEnabled = prefs.getBoolean("show_weather", false)
            val weatherDate = prefs.getString("weather_updated_on", "")
            val weatherToday = prefs.getString("weather_today", "").orEmpty()
            val weatherTomorrow = prefs.getString("weather_tomorrow", "").orEmpty()
            val weatherAttribution = prefs.getString("weather_attribution", "داده‌های هواشناسی: Open-Meteo.com").orEmpty()
            val weatherText = if (weatherEnabled && weatherDate == LocalDate.now().toString() && weatherToday.isNotBlank()) {
                "$weatherToday\n$weatherTomorrow"
            } else ""
            views.setTextViewText(R.id.weather_text, weatherText)
            views.setViewVisibility(R.id.weather_text, if (weatherText.isBlank()) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.weather_attribution, weatherAttribution)
            views.setViewVisibility(R.id.weather_attribution, if (weatherText.isBlank()) View.GONE else View.VISIBLE)

            val theme = prefs.getString("theme", "system") ?: "system"
            val dark = when (theme) {
                "dark" -> true
                "light" -> false
                else -> (context.resources.configuration.uiMode and 0x30) == 0x20
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", if (dark) R.drawable.widget_background_dark else R.drawable.widget_background)
            val primaryColor = if (dark) 0xFFF3F2F7.toInt() else 0xFF24232A.toInt()
            val secondaryColor = if (dark) 0xFFB7B5C0.toInt() else 0xFF77737D.toInt()
            views.setTextColor(R.id.date_primary, primaryColor)
            views.setTextColor(R.id.date_secondary, secondaryColor)
            views.setTextColor(R.id.holiday_text, secondaryColor)
            views.setTextColor(R.id.weather_text, secondaryColor)
            views.setTextColor(R.id.weather_attribution, secondaryColor)

            val open = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 10, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
