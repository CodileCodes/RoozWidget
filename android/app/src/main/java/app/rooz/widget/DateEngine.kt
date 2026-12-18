
package app.rooz.widget

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.ULocale
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

data class DateInfo(
    val date: LocalDate,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val hijriMonth: Int,
    val hijriDay: Int
) {
    val weekday: String get() = DateEngine.WEEKDAYS[date.dayOfWeek.value - 1]
    val jalaliMonthName: String get() = DateEngine.MONTHS[jalaliMonth - 1]
}

object DateEngine {
    val MONTHS = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    val WEEKDAYS = listOf(
        "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه"
    )

    fun info(date: LocalDate = LocalDate.now()): DateInfo {
        val millis = date.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val jalali = IcuCalendar.getInstance(
            ULocale("fa_IR@calendar=persian")
        ).apply {
            timeInMillis = millis
        }

        val hijri = IcuCalendar.getInstance(
            ULocale("ar_SA@calendar=islamic-umalqura")
        ).apply {
            timeInMillis = millis
        }

        return DateInfo(
            date = date,
            jalaliYear = jalali.get(IcuCalendar.YEAR),
            jalaliMonth = jalali.get(IcuCalendar.MONTH) + 1,
            jalaliDay = jalali.get(IcuCalendar.DAY_OF_MONTH),
            hijriMonth = hijri.get(IcuCalendar.MONTH) + 1,
            hijriDay = hijri.get(IcuCalendar.DAY_OF_MONTH)
        )
    }

    fun fa(value: Int, width: Int = 0): String {
        val raw = if (width > 0) {
            value.toString().padStart(width, '0')
        } else {
            value.toString()
        }

        return raw.map { ch ->
            if (ch in '0'..'9') {
                ('۰'.code + (ch - '0')).toChar()
            } else {
                ch
            }
        }.joinToString("")
    }

    fun format(info: DateInfo, mode: String): Pair<String, String?> {
        val jFull =
            "${info.weekday} ${fa(info.jalaliDay)} ${info.jalaliMonthName} ${fa(info.jalaliYear)}"

        val jShort =
            "${fa(info.jalaliDay)} ${info.jalaliMonthName} ${fa(info.jalaliYear)}"

        val jNumeric =
            "${fa(info.jalaliYear)}/${fa(info.jalaliMonth, 2)}/${fa(info.jalaliDay, 2)}"

        val g = info.date

        val gUs = String.format(
            Locale.US,
            "%02d/%02d/%04d",
            g.monthValue,
            g.dayOfMonth,
            g.year
        )

        val gIso = g.toString()

        val englishWeekdays = listOf(
            "Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday", "Sunday"
        )

        val englishMonths = listOf(
            "January", "February", "March", "April",
            "May", "June", "July", "August",
            "September", "October", "November", "December"
        )

        val gFull =
            "${englishWeekdays[g.dayOfWeek.value - 1]}, " +
            "${englishMonths[g.monthValue - 1]} ${g.dayOfMonth}, ${g.year}"

        val gShort = String.format(
            Locale.US,
            "%02d %s %04d",
            g.dayOfMonth,
            englishMonths[g.monthValue - 1].take(3),
            g.year
        )

        return when (mode) {
            "jalali_short" -> jShort to null
            "jalali_numeric" -> jNumeric to null
            "gregorian_full" -> gFull to null
            "gregorian_short" -> gShort to null
            "gregorian_us" -> gUs to null
            "gregorian_iso" -> gIso to null
            "both" -> jFull to gUs
            "both_numeric" -> jNumeric to gIso
            else -> jFull to null
        }
    }
}

object HolidayEngine {
    private val solar = mapOf(
        (1 to 1) to "نوروز",
        (1 to 12) to "روز جمهوری اسلامی ایران",
        (1 to 13) to "روز طبیعت",
        (2 to 12) to "روز معلم",
        (9 to 16) to "روز دانشجو",
        (9 to 30) to "شب یلدا",
        (11 to 22) to "پیروزی انقلاب اسلامی"
    )

    private val lunar = mapOf(
        (6 to 20) to "روز مادر",
        (7 to 13) to "روز پدر",
        (1 to 10) to "عاشورا",
        (3 to 17) to "میلاد پیامبر اکرم (ص)"
    )

    private fun event(info: DateInfo): String? =
        solar[info.jalaliMonth to info.jalaliDay]
            ?: lunar[info.hijriMonth to info.hijriDay]

    fun message(date: LocalDate = LocalDate.now()): String? {
        val today = event(DateEngine.info(date))
        val tomorrow = event(DateEngine.info(date.plusDays(1)))

        return when {
            tomorrow != null -> "فردا $tomorrow است"
            today != null -> "امروز $today است"
            else -> null
        }
    }
}
