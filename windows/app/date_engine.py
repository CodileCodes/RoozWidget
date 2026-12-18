"""Date formatting and occasion matching for Rooz Widget."""
from __future__ import annotations
from dataclasses import dataclass
from datetime import date, timedelta
import jdatetime
from hijridate import Gregorian

PERSIAN_MONTHS = ("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
PERSIAN_WEEKDAYS = ("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه")
_TRANSLATION = str.maketrans("0123456789", "۰۱۲۳۴۵۶۷۸۹")

def fa_digits(value: object) -> str:
    return str(value).translate(_TRANSLATION)

@dataclass(frozen=True)
class DateInfo:
    gregorian: date
    jalali_year: int
    jalali_month: int
    jalali_day: int
    hijri_month: int
    hijri_day: int
    @property
    def weekday(self) -> str:
        return PERSIAN_WEEKDAYS[self.gregorian.weekday()]
    @property
    def jalali_month_name(self) -> str:
        return PERSIAN_MONTHS[self.jalali_month - 1]

def date_info(value: date | None = None) -> DateInfo:
    value = value or date.today()
    jalali = jdatetime.date.fromgregorian(date=value)
    hijri = Gregorian(value.year, value.month, value.day).to_hijri()
    return DateInfo(value, jalali.year, jalali.month, jalali.day, hijri.month, hijri.day)

DATE_FORMATS = {
    "jalali_full": "شمسی کامل — دوشنبه ۹ آذر ۱۴۰۵",
    "jalali_short": "شمسی ساده — ۹ آذر ۱۴۰۵",
    "jalali_numeric": "شمسی عددی — ۱۴۰۵/۰۹/۰۹",
    "gregorian_full": "میلادی کامل — Monday, November 30, 2026",
    "gregorian_short": "میلادی کوتاه — 30 Nov 2026",
    "gregorian_us": "میلادی عددی — 11/30/2026",
    "gregorian_iso": "میلادی استاندارد — 2026-11-30",
    "both": "شمسی کامل + میلادی عددی",
    "both_numeric": "شمسی و میلادی عددی",
}

def format_date(info: DateInfo, mode: str = "jalali_full") -> tuple[str, str | None]:
    g = info.gregorian
    jday, jyear = fa_digits(info.jalali_day), fa_digits(info.jalali_year)
    jalali_full = f"{info.weekday} {jday} {info.jalali_month_name} {jyear}"
    jalali_short = f"{jday} {info.jalali_month_name} {jyear}"
    jalali_numeric = f"{jyear}/{fa_digits(f'{info.jalali_month:02d}')}/{fa_digits(f'{info.jalali_day:02d}')}"
    gregorian_us = f"{g.month:02d}/{g.day:02d}/{g.year:04d}"
    gregorian_iso = g.isoformat()
    en_weekdays = ("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    en_months = ("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    gregorian_full = f"{en_weekdays[g.weekday()]}, {en_months[g.month - 1]} {g.day}, {g.year}"
    gregorian_short = f"{g.day:02d} {en_months[g.month - 1][:3]} {g.year}"
    values = {
        "jalali_full": (jalali_full, None),
        "jalali_short": (jalali_short, None),
        "jalali_numeric": (jalali_numeric, None),
        "gregorian_full": (gregorian_full, None),
        "gregorian_short": (gregorian_short, None),
        "gregorian_us": (gregorian_us, None),
        "gregorian_iso": (gregorian_iso, None),
        "both": (jalali_full, gregorian_us),
        "both_numeric": (jalali_numeric, gregorian_iso),
    }
    return values.get(mode, values["jalali_full"])

# Lunar dates use Umm al-Qura conversion and may differ by one day from
# the officially observed Iranian calendar in some years.
SOLAR_EVENTS = {
    (1, 1): "نوروز", (1, 12): "روز جمهوری اسلامی ایران", (1, 13): "روز طبیعت",
    (2, 12): "روز معلم", (9, 16): "روز دانشجو", (9, 30): "شب یلدا",
    (11, 22): "پیروزی انقلاب اسلامی",
}
LUNAR_EVENTS = {
    (6, 20): "روز مادر", (7, 13): "روز پدر", (1, 10): "عاشورا",
    (3, 17): "میلاد پیامبر اکرم (ص)",
}

def event_for(info: DateInfo) -> str | None:
    return SOLAR_EVENTS.get((info.jalali_month, info.jalali_day)) or LUNAR_EVENTS.get((info.hijri_month, info.hijri_day))

def occasion_message(today: date | None = None) -> str | None:
    today = today or date.today()
    today_event = event_for(date_info(today))
    tomorrow_event = event_for(date_info(today + timedelta(days=1)))
    if tomorrow_event:
        return f"فردا {tomorrow_event} است"
    if today_event:
        return f"امروز {today_event} است"
    return None
