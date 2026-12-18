package app.rooz.widget

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.LocalDate

object WeatherRepository {
    private const val PREFS = "rooz_settings"
    private val descriptions = mapOf(
        0 to "صاف", 1 to "عمدتاً صاف", 2 to "نیمه‌ابری", 3 to "ابری",
        45 to "مه‌آلود", 48 to "مه یخ‌زده", 51 to "نم‌نم باران", 53 to "باران نم‌نم",
        55 to "باران ریز شدید", 56 to "باران یخ‌زده", 57 to "باران یخ‌زده شدید",
        61 to "باران خفیف", 63 to "بارانی", 65 to "باران شدید", 66 to "باران یخ‌زده",
        67 to "باران یخ‌زده شدید", 71 to "برف خفیف", 73 to "برفی", 75 to "برف شدید",
        77 to "دانه‌های برف", 80 to "رگبار خفیف", 81 to "رگبار", 82 to "رگبار شدید",
        85 to "رگبار برف", 86 to "رگبار برف شدید", 95 to "رعدوبرق", 96 to "رعدوبرق و تگرگ",
        99 to "رعدوبرق و تگرگ شدید"
    )

    fun sync(context: Context, city: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val query = city.trim()
        var placeName = prefs.getString("weather_place", query) ?: query
        val cachedQuery = prefs.getString("weather_query", "")
        val cachedLat = prefs.getString("weather_lat", null)?.toDoubleOrNull()
        val cachedLon = prefs.getString("weather_lon", null)?.toDoubleOrNull()
        val lat: Double
        val lon: Double
        if (cachedQuery == query && cachedLat != null && cachedLon != null) {
            lat = cachedLat
            lon = cachedLon
        } else {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val geo = request("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=fa&format=json")
            val results = geo.optJSONArray("results") ?: throw IllegalStateException("شهر پیدا نشد")
            if (results.length() == 0) throw IllegalStateException("شهر پیدا نشد")
            val place = results.getJSONObject(0)
            lat = place.getDouble("latitude")
            lon = place.getDouble("longitude")
            placeName = place.optString("name", query)
            prefs.edit()
                .putString("weather_query", query)
                .putString("weather_lat", lat.toString())
                .putString("weather_lon", lon.toString())
                .putString("weather_place", placeName)
                .apply()
        }
        val forecast = request(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=2&timezone=auto"
        )
        val daily = forecast.getJSONObject("daily")
        val codes = daily.getJSONArray("weather_code")
        val highs = daily.getJSONArray("temperature_2m_max")
        val lows = daily.getJSONArray("temperature_2m_min")
        val today = line("امروز", codes.getInt(0), lows.getDouble(0), highs.getDouble(0))
        val tomorrow = line("فردا", codes.getInt(1), lows.getDouble(1), highs.getDouble(1))
        prefs.edit()
            .putString("weather_city", placeName)
            .putString("weather_today", today)
            .putString("weather_tomorrow", tomorrow)
            .putString("weather_attribution", "داده‌های هواشناسی: Open-Meteo.com")
            .putString("weather_updated_on", LocalDate.now().toString())
            .apply()
    }

    private fun line(label: String, code: Int, low: Double, high: Double): String =
        "$label: ${descriptions[code] ?: "وضعیت نامشخص"} · ${low.toInt()}° تا ${high.toInt()}°"

    private fun request(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        connection.requestMethod = "GET"
        return try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("پاسخ هواشناسی معتبر نبود")
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}
