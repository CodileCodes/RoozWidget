from __future__ import annotations
from PySide6.QtCore import Qt
from PySide6.QtWidgets import QCheckBox, QComboBox, QDialog, QDialogButtonBox, QFormLayout, QLineEdit, QVBoxLayout, QLabel
from date_engine import DATE_FORMATS

class SettingsDialog(QDialog):
    def __init__(self, prefs, parent=None):
        super().__init__(parent)
        self.prefs = prefs
        self.setWindowTitle("تنظیمات روز")
        self.setLayoutDirection(Qt.LayoutDirection.RightToLeft)
        self.setMinimumWidth(360)
        root = QVBoxLayout(self)
        intro = QLabel("فقط چیزهایی را روشن کن که واقعاً لازم داری.")
        root.addWidget(intro)
        form = QFormLayout()
        self.format_box = QComboBox()
        for key, title in DATE_FORMATS.items(): self.format_box.addItem(title, key)
        self._select(self.format_box, prefs.data.get("date_format", "jalali_full"))
        form.addRow("نمایش تاریخ", self.format_box)
        self.holidays = QCheckBox("نمایش مناسبت امروز یا فردا")
        self.holidays.setChecked(bool(prefs.data.get("show_holidays")))
        form.addRow("مناسبت‌ها", self.holidays)
        self.weather = QCheckBox("نمایش پیش‌بینی امروز و فردا")
        self.weather.setChecked(bool(prefs.data.get("show_weather")))
        form.addRow("آب‌وهوا", self.weather)
        self.city = QLineEdit(str(prefs.data.get("city", "")))
        self.city.setPlaceholderText("مثلاً تهران یا Paris")
        form.addRow("شهر آب‌وهوا", self.city)
        self.theme = QComboBox()
        for key, title in (("system", "هماهنگ با سیستم"), ("light", "روشن"), ("dark", "تیره")):
            self.theme.addItem(title, key)
        self._select(self.theme, prefs.data.get("theme", "system"))
        form.addRow("پوسته", self.theme)
        self.font = QComboBox()
        for key in ("Yekan Bakh", "Vazirmatn", "Segoe UI", "Tahoma"): self.font.addItem(key, key)
        self._select(self.font, prefs.data.get("font_family", "Yekan Bakh"))
        form.addRow("فونت", self.font)
        self.on_top = QCheckBox("همیشه روی پنجره‌های دیگر باشد")
        self.on_top.setChecked(bool(prefs.data.get("always_on_top", True)))
        form.addRow("کارت شناور", self.on_top)
        self.autostart = QCheckBox("با ورود به Windows اجرا شود")
        self.autostart.setChecked(bool(prefs.data.get("run_at_login", False)))
        form.addRow("شروع خودکار", self.autostart)
        root.addLayout(form)
        note = QLabel("برای نمایش آب‌وهوا، نام شهر لازم است. پیش‌بینی روزی یک‌بار دریافت می‌شود.")
        note.setWordWrap(True)
        root.addWidget(note)
        buttons = QDialogButtonBox(QDialogButtonBox.StandardButton.Save | QDialogButtonBox.StandardButton.Cancel)
        buttons.accepted.connect(self.accept); buttons.rejected.connect(self.reject)
        root.addWidget(buttons)
    @staticmethod
    def _select(box: QComboBox, value: str) -> None:
        index = box.findData(value)
        if index >= 0: box.setCurrentIndex(index)
    def save_to_preferences(self) -> None:
        self.prefs.data.update({
            "date_format": self.format_box.currentData(), "show_holidays": self.holidays.isChecked(),
            "show_weather": self.weather.isChecked(), "city": self.city.text().strip(),
            "theme": self.theme.currentData(), "font_family": self.font.currentData(),
            "always_on_top": self.on_top.isChecked(), "run_at_login": self.autostart.isChecked(),
        })
        self.prefs.save()
