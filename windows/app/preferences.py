"""JSON preferences. No account, telemetry, or always-running network service."""
from __future__ import annotations
import json, os
from pathlib import Path
DEFAULTS = {
    "date_format": "jalali_full", "show_holidays": False, "show_weather": False, "city": "",
    "theme": "system", "font_family": "Yekan Bakh", "always_on_top": True,
    "run_at_login": False, "weather": {}, "last_weather_sync": "",
}
def settings_path() -> Path:
    base = Path(os.environ.get("APPDATA", Path.home())) / "RoozWidget"
    base.mkdir(parents=True, exist_ok=True)
    return base / "settings.json"
class Preferences:
    def __init__(self) -> None:
        self.path = settings_path()
        try:
            self.data = {**DEFAULTS, **json.loads(self.path.read_text(encoding="utf-8"))}
        except (OSError, ValueError, TypeError):
            self.data = dict(DEFAULTS)
    def save(self) -> None:
        self.path.write_text(json.dumps(self.data, ensure_ascii=False, indent=2), encoding="utf-8")
