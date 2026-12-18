package app.rooz.widget

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("rooz_settings", MODE_PRIVATE) }
    private lateinit var dateFormat: Spinner
    private lateinit var theme: Spinner
    private lateinit var holidays: Switch
    private lateinit var weather: Switch
    private lateinit var city: EditText

    private val formatKeys = listOf("jalali_full", "jalali_short", "jalali_numeric", "gregorian_full", "gregorian_short", "gregorian_us", "gregorian_iso", "both", "both_numeric")
    private val formatTitles = listOf(
        "دوشنبه ۹ آذر ۱۴۰۵ — شمسی کامل",
        "۹ آذر ۱۴۰۵ — شمسی ساده",
        "۱۴۰۵/۰۹/۰۹ — شمسی عددی",
        "Monday, November 30, 2026 — میلادی کامل",
        "30 Nov 2026 — میلادی کوتاه",
        "11/30/2026 — میلادی عددی",
        "2026-11-30 — میلادی استاندارد",
        "شمسی کامل + میلادی عددی",
        "شمسی و میلادی عددی"
    )
    private val themeKeys = listOf("system", "light", "dark")
    private val themeTitles = listOf("هماهنگ با سیستم", "روشن", "تیره")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(248, 247, 245)) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(28))
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)

        val title = TextView(this).apply {
            text = "روز"
            textSize = 30f
            setTextColor(Color.rgb(36, 35, 42))
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        root.addView(title)
        val subtitle = TextView(this).apply {
            text = "تاریخ دلخواهت، بدون شلوغی."
            textSize = 14f
            setTextColor(Color.rgb(119, 115, 125))
            setPadding(0, dp(4), 0, dp(18))
        }
        root.addView(subtitle)

        section(root, "نمایش تاریخ", "یکی از فرمت‌های تاریخ را انتخاب کن.")
        dateFormat = addSpinner(root, formatTitles).apply { selectByKey(formatKeys, prefs.getString("date_format", "jalali_full")) }

        section(root, "اطلاعات اختیاری", "هرکدام را نمی‌خواهی خاموش نگه دار.")
        holidays = addSwitch(root, "مناسبت‌ها", "مثلاً امروز روز مادر است یا فردا شب یلداست.", prefs.getBoolean("show_holidays", false))
        weather = addSwitch(root, "پیش‌بینی آب‌وهوا", "خلاصه وضعیت امروز و فردا، فقط با همگام‌سازی روزانه.", prefs.getBoolean("show_weather", false))
        city = EditText(this).apply {
            hint = "نام شهر برای آب‌وهوا، مثلاً تهران یا Paris"
            textSize = 14f
            setSingleLine(true)
            setText(prefs.getString("city", ""))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(Color.WHITE, Color.rgb(232, 229, 224))
        }
        root.addView(city, matchWidth().apply { topMargin = dp(8) })

        section(root, "ظاهر", "پوسته‌ی ویجت را انتخاب کن.")
        theme = addSpinner(root, themeTitles).apply { selectByKey(themeKeys, prefs.getString("theme", "system")) }

        val note = TextView(this).apply {
            text = "تاریخ روی خود دستگاه محاسبه می‌شود و اینترنت لازم ندارد. آب‌وهوا فقط با انتخاب تو و حداکثر روزی یک‌بار دریافت می‌شود. اندروید از فونت فارسی سیستم استفاده می‌کند؛ فونت Yekan Bakh داخل برنامه توزیع نشده است."
            textSize = 12f
            setTextColor(Color.rgb(119, 115, 125))
            setPadding(0, dp(18), 0, dp(18))
        }
        root.addView(note)

        val save = Button(this).apply {
            text = "ذخیره تنظیمات"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(45, 43, 53), Color.rgb(45, 43, 53))
            setOnClickListener { saveSettings() }
        }
        root.addView(save, matchWidth())
        setContentView(scroll)
    }

    private fun saveSettings() {
        val dateIndex = dateFormat.selectedItemPosition.coerceIn(formatKeys.indices)
        val themeIndex = theme.selectedItemPosition.coerceIn(themeKeys.indices)
        val previousCity = prefs.getString("city", "")?.trim().orEmpty()
        val previousWeather = prefs.getBoolean("show_weather", false)
        val newCity = city.text.toString().trim()
        val shouldSyncNow = weather.isChecked && newCity.isNotBlank() &&
            (!previousWeather || previousCity != newCity || prefs.getString("last_weather_sync", "").isNullOrBlank())

        val editor = prefs.edit()
            .putString("date_format", formatKeys[dateIndex])
            .putString("theme", themeKeys[themeIndex])
            .putBoolean("show_holidays", holidays.isChecked)
            .putBoolean("show_weather", weather.isChecked)
            .putString("city", newCity)
        if (shouldSyncNow) editor.remove("last_weather_sync")
        editor.apply()

        if (weather.isChecked && newCity.isNotBlank()) {
            DailySyncScheduler.schedule(this, runNow = shouldSyncNow)
        } else {
            DailySyncScheduler.stop(this)
        }
        CalendarWidgetProvider.updateAll(this)
        Toast.makeText(this, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
    }

    private fun section(parent: LinearLayout, heading: String, description: String) {
        val h = TextView(this).apply {
            text = heading; textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(36, 35, 42)); setPadding(0, dp(20), 0, dp(3))
        }
        val d = TextView(this).apply {
            text = description; textSize = 12f; setTextColor(Color.rgb(119, 115, 125))
            setPadding(0, 0, 0, dp(8))
        }
        parent.addView(h); parent.addView(d)
    }

    private fun addSpinner(parent: LinearLayout, values: List<String>): Spinner {
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, values)
        parent.addView(spinner, matchWidth())
        return spinner
    }

    private fun Spinner.selectByKey(keys: List<String>, key: String?) {
        val index = keys.indexOf(key).takeIf { it >= 0 } ?: 0
        setSelection(index)
    }

    private fun addSwitch(parent: LinearLayout, heading: String, helper: String, checked: Boolean): Switch {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, Color.rgb(232, 229, 224))
            setPadding(dp(13), dp(10), dp(13), dp(10))
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val label = TextView(this).apply {
            text = heading; textSize = 15f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(36, 35, 42))
        }
        val toggle = Switch(this).apply { isChecked = checked }
        row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(toggle)
        val desc = TextView(this).apply {
            text = helper; textSize = 11f; setTextColor(Color.rgb(119, 115, 125))
            setPadding(0, dp(2), 0, 0)
        }
        container.addView(row); container.addView(desc)
        parent.addView(container, matchWidth().apply { bottomMargin = dp(8) })
        return toggle
    }

    private fun rounded(fill: Int, stroke: Int): GradientDrawable = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(14).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matchWidth() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
