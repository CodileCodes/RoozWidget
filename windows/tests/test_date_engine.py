import sys
from datetime import date, timedelta
import jdatetime
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parents[1] / "app"))
from date_engine import date_info, format_date, occasion_message

def test_reference_date_2026_11_30():
    info = date_info(date(2026, 11, 30))
    assert (info.jalali_year, info.jalali_month, info.jalali_day) == (1405, 9, 9)
    assert info.weekday == "دوشنبه"
    assert format_date(info)[0] == "دوشنبه ۹ آذر ۱۴۰۵"
    assert format_date(info, "gregorian_us")[0] == "11/30/2026"

def test_nowruz_conversion():
    info = date_info(date(2025, 3, 21))
    assert (info.jalali_year, info.jalali_month, info.jalali_day) == (1404, 1, 1)

def test_leap_year_last_day():
    info = date_info(date(2025, 3, 20))
    assert (info.jalali_year, info.jalali_month, info.jalali_day) == (1403, 12, 30)

def test_mothers_day_reference_date():
    info = date_info(date(2026, 11, 30))
    assert (info.hijri_month, info.hijri_day) == (6, 20)
    assert occasion_message(date(2026, 11, 30)) == "امروز روز مادر است"
    assert occasion_message(date(2026, 11, 29)) == "فردا روز مادر است"

def test_day_of_student_is_16_azar():
    target = jdatetime.date(1405, 9, 16).togregorian()
    assert occasion_message(target - timedelta(days=1)) == "فردا روز دانشجو است"

def test_format_both():
    primary, secondary = format_date(date_info(date(2026, 11, 30)), "both")
    assert primary == "دوشنبه ۹ آذر ۱۴۰۵"
    assert secondary == "11/30/2026"
