from __future__ import annotations
from datetime import date
from PySide6.QtCore import Qt, QPoint, QThread, Signal, QTimer
from PySide6.QtGui import QFont, QMouseEvent, QPalette, QFontDatabase
from PySide6.QtWidgets import QApplication, QFrame, QLabel, QMenu, QVBoxLayout, QHBoxLayout, QSystemTrayIcon
from date_engine import date_info, format_date, occasion_message
from weather import fetch_forecast

class WeatherWorker(QThread):
    completed = Signal(dict)
    failed = Signal(str)
    def __init__(self, city: str, cached_location: dict | None = None):
        super().__init__(); self.city = city; self.cached_location = cached_location
    def run(self):
        try: self.completed.emit(fetch_forecast(self.city, self.cached_location))
        except Exception as exc: self.failed.emit(str(exc))

class Overlay(QFrame):
    open_settings = Signal()
    exit_app = Signal()
    def __init__(self, prefs):
        super().__init__()
        self.prefs = prefs
        self._drag_offset: QPoint | None = None
        self._weather_worker: WeatherWorker | None = None
        self.setWindowTitle("روز")
        self.setWindowFlags(Qt.WindowType.FramelessWindowHint | Qt.WindowType.Tool | self._top_flag())
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, False)
        self.setMinimumWidth(310)
        self.setMaximumWidth(310)
        self.setMinimumHeight(130)
        self.setObjectName("card")
        self.root = QVBoxLayout(self)
        self.root.setContentsMargins(18, 14, 18, 14)
        self.root.setSpacing(5)
        self.date_label = QLabel(); self.date_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.date_label.setWordWrap(True)
        self.secondary_label = QLabel(); self.secondary_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.holiday_label = QLabel(); self.holiday_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.weather_label = QLabel(); self.weather_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.weather_label.setWordWrap(True)
        self.attribution_label = QLabel("داده‌های هواشناسی: Open-Meteo.com")
        self.attribution_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        for label in (self.date_label, self.secondary_label, self.holiday_label, self.weather_label, self.attribution_label):
            self.root.addWidget(label)
        self.apply_theme(); self.refresh()
        self.move(70, 70)

    def _top_flag(self):
        return Qt.WindowType.WindowStaysOnTopHint if self.prefs.data.get("always_on_top", True) else Qt.WindowType(0)

    def apply_window_flags(self):
        self.setWindowFlags(Qt.WindowType.FramelessWindowHint | Qt.WindowType.Tool | self._top_flag())
        self.show()

    def apply_theme(self):
        theme = self.prefs.data.get("theme", "system")
        if theme == "dark": dark = True
        elif theme == "light": dark = False
        else: dark = QApplication.palette().color(QPalette.ColorRole.Window).lightness() < 128
        if dark:
            self.setStyleSheet("QFrame#card{background:#202127;border:1px solid #343641;border-radius:22px;} QLabel{color:#f4f3f7;} QLabel#muted{color:#b4b4c0;}")
        else:
            self.setStyleSheet("QFrame#card{background:#fbfaf8;border:1px solid #e8e5e0;border-radius:22px;} QLabel{color:#24232a;} QLabel#muted{color:#77737d;}")
        font_name = str(self.prefs.data.get("font_family", "Yekan Bakh"))
        installed = set(QFontDatabase.families())
        if font_name not in installed:
            font_name = "Vazirmatn" if "Vazirmatn" in installed else ("Segoe UI" if "Segoe UI" in installed else "Tahoma")
        for label in (self.date_label, self.secondary_label, self.holiday_label, self.weather_label):
            label.setFont(QFont(font_name, 11))
        self.date_label.setFont(QFont(font_name, 17, QFont.Weight.DemiBold))
        self.secondary_label.setObjectName("muted")
        self.weather_label.setObjectName("muted")

    def refresh(self):
        info = date_info(date.today())
        primary, secondary = format_date(info, self.prefs.data.get("date_format", "jalali_full"))
        self.date_label.setText(primary)
        self.secondary_label.setText(secondary or "")
        show_holidays = bool(self.prefs.data.get("show_holidays"))
        self.holiday_label.setText(occasion_message() if show_holidays else "")
        self.holiday_label.setVisible(show_holidays and bool(self.holiday_label.text()))
        weather = self.prefs.data.get("weather", {})
        show_weather = bool(self.prefs.data.get("show_weather"))
        if show_weather and weather.get("updated_on") == date.today().isoformat():
            self.weather_label.setText(f"{weather.get('today', '')}\n{weather.get('tomorrow', '')}")
        else:
            self.weather_label.setText("")
        self.weather_label.setVisible(show_weather and bool(self.weather_label.text()))
        self.attribution_label.setVisible(show_weather and bool(self.weather_label.text()))
        self.secondary_label.setVisible(bool(secondary))
        self.adjustSize()

    def begin_daily_sync(self, force: bool = False):
        if not self.prefs.data.get("show_weather") or not self.prefs.data.get("city"):
            return
        today = date.today().isoformat()
        if not force and self.prefs.data.get("last_weather_sync") == today:
            return
        if self._weather_worker and self._weather_worker.isRunning(): return
        self.prefs.data["last_weather_sync"] = today
        self.prefs.save()
        self._weather_worker = WeatherWorker(self.prefs.data["city"], self.prefs.data.get("weather_location"))
        self._weather_worker.completed.connect(self._weather_ready)
        self._weather_worker.failed.connect(lambda _error: None)
        self._weather_worker.start()

    def _weather_ready(self, result: dict):
        self.prefs.data["weather_location"] = result.pop("location", None)
        self.prefs.data["weather"] = result
        self.prefs.save(); self.refresh()

    def mousePressEvent(self, event: QMouseEvent):
        if event.button() == Qt.MouseButton.LeftButton:
            self._drag_offset = event.globalPosition().toPoint() - self.frameGeometry().topLeft()
    def mouseMoveEvent(self, event: QMouseEvent):
        if self._drag_offset is not None and event.buttons() & Qt.MouseButton.LeftButton:
            self.move(event.globalPosition().toPoint() - self._drag_offset)
    def mouseReleaseEvent(self, event: QMouseEvent):
        if event.button() == Qt.MouseButton.LeftButton: self._drag_offset = None
    def mouseDoubleClickEvent(self, event: QMouseEvent):
        if event.button() == Qt.MouseButton.LeftButton: self.open_settings.emit()
    def contextMenuEvent(self, event):
        menu = QMenu(self)
        open_action = menu.addAction("تنظیمات")
        top_action = menu.addAction("همیشه روی صفحه")
        top_action.setCheckable(True); top_action.setChecked(bool(self.prefs.data.get("always_on_top", True)))
        sync_action = menu.addAction("همگام‌سازی آب‌وهوا")
        menu.addSeparator(); quit_action = menu.addAction("خروج")
        chosen = menu.exec(event.globalPos())
        if chosen == open_action: self.open_settings.emit()
        elif chosen == top_action:
            self.prefs.data["always_on_top"] = not self.prefs.data.get("always_on_top", True)
            self.prefs.save(); self.apply_window_flags()
        elif chosen == sync_action: self.begin_daily_sync(force=True)
        elif chosen == quit_action: self.exit_app.emit()
