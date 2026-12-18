"""Daily, opt-in weather fetcher using the Open-Meteo public API."""
from __future__ import annotations
from datetime import date
import requests

GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
WMO_FA = {
    0: "صاف", 1: "عمدتاً صاف", 2: "نیمه‌ابری", 3: "ابری", 45: "مه‌آلود", 48: "مه یخ‌زده",
    51: "نم‌نم باران", 53: "باران نم‌نم", 55: "باران ریز شدید", 56: "باران یخ‌زده", 57: "باران یخ‌زده شدید",
    61: "باران خفیف", 63: "بارانی", 65: "باران شدید", 66: "باران یخ‌زده", 67: "باران یخ‌زده شدید",
    71: "برف خفیف", 73: "برفی", 75: "برف شدید", 77: "دانه‌های برف", 80: "رگبار خفیف", 81: "رگبار",
    82: "رگبار شدید", 85: "رگبار برف", 86: "رگبار برف شدید", 95: "رعدوبرق", 96: "رعدوبرق و تگرگ", 99: "رعدوبرق و تگرگ شدید",
}

def fetch_forecast(city: str, cached_location: dict | None = None) -> dict[str, str]:
    city = city.strip()
    if not city:
        raise ValueError("نام شهر وارد نشده است")
    if cached_location and cached_location.get("query") == city and cached_location.get("latitude") is not None:
        latitude = float(cached_location["latitude"])
        longitude = float(cached_location["longitude"])
        place_name = str(cached_location.get("name") or city)
    else:
        geo = requests.get(GEOCODING_URL, params={"name": city, "count": 1, "language": "fa", "format": "json"}, timeout=12)
        geo.raise_for_status()
        results = geo.json().get("results") or []
        if not results:
            raise ValueError("شهر پیدا نشد")
        place = results[0]
        latitude = float(place["latitude"])
        longitude = float(place["longitude"])
        place_name = str(place.get("name", city))
    forecast = requests.get(FORECAST_URL, params={
        "latitude": latitude, "longitude": longitude,
        "daily": "weather_code,temperature_2m_max,temperature_2m_min", "forecast_days": 2, "timezone": "auto",
    }, timeout=12)
    forecast.raise_for_status()
    daily = forecast.json().get("daily", {})
    codes, highs, lows = daily.get("weather_code", []), daily.get("temperature_2m_max", []), daily.get("temperature_2m_min", [])
    if min(len(codes), len(highs), len(lows)) < 2:
        raise ValueError("پیش‌بینی کامل دریافت نشد")
    def line(label: str, i: int) -> str:
        return f"{label}: {WMO_FA.get(int(codes[i]), 'وضعیت نامشخص')} · {round(lows[i])}° تا {round(highs[i])}°"
    return {"city": place_name, "today": line("امروز", 0), "tomorrow": line("فردا", 1),
            "updated_on": date.today().isoformat(), "attribution": "Weather data by Open-Meteo",
            "location": {"query": city, "name": place_name, "latitude": latitude, "longitude": longitude}}
