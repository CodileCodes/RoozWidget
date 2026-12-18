from __future__ import annotations
import sys
from PySide6.QtCore import QTimer
from PySide6.QtGui import QIcon
from PySide6.QtWidgets import QApplication, QMenu, QSystemTrayIcon, QStyle
from preferences import Preferences
from overlay import Overlay
from settings_dialog import SettingsDialog
from autostart import set_enabled


def main():
    app = QApplication(sys.argv)
    app.setApplicationName("Rooz Widget")
    app.setOrganizationName("RoozWidget")
    app.setQuitOnLastWindowClosed(False)
    prefs = Preferences()
    icon = app.style().standardIcon(QStyle.StandardPixmap.SP_DesktopIcon)
    overlay = Overlay(prefs)
    overlay.show()

    tray = QSystemTrayIcon(icon, app)
    tray.setToolTip("روز | تاریخ و تقویم")
    menu = QMenu()
    open_action = menu.addAction("نمایش / مخفی کردن کارت")
    settings_action = menu.addAction("تنظیمات")
    menu.addSeparator(); quit_action = menu.addAction("خروج")
    tray.setContextMenu(menu); tray.show()

    def open_settings():
        previous_city = str(prefs.data.get("city", "")).strip()
        previous_weather = bool(prefs.data.get("show_weather"))
        dialog = SettingsDialog(prefs)
        if dialog.exec():
            dialog.save_to_preferences()
            weather_configuration_changed = (
                previous_city != str(prefs.data.get("city", "")).strip()
                or previous_weather != bool(prefs.data.get("show_weather"))
            )
            if weather_configuration_changed:
                prefs.data["last_weather_sync"] = ""
                prefs.save()
            set_enabled(bool(prefs.data.get("run_at_login", False)))
            overlay.apply_theme(); overlay.refresh(); overlay.apply_window_flags()
            overlay.begin_daily_sync()
    def toggle():
        overlay.setVisible(not overlay.isVisible())
    open_action.triggered.connect(toggle)
    settings_action.triggered.connect(open_settings)
    overlay.open_settings.connect(open_settings)
    overlay.exit_app.connect(app.quit)
    quit_action.triggered.connect(app.quit)

    timer = QTimer()
    timer.timeout.connect(overlay.refresh)
    timer.timeout.connect(overlay.begin_daily_sync)
    timer.start(60_000)
    overlay.begin_daily_sync()
    sys.exit(app.exec())

if __name__ == "__main__": main()
