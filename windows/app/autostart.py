"""Optional per-user Windows startup registration."""
from __future__ import annotations
import sys
from pathlib import Path

VALUE_NAME = "RoozWidget"
RUN_KEY = r"Software\Microsoft\Windows\CurrentVersion\Run"

def _command() -> str:
    if getattr(sys, "frozen", False):
        return f'"{Path(sys.executable).resolve()}"'
    script = Path(sys.argv[0]).resolve()
    return f'"{Path(sys.executable).resolve()}" "{script}"'

def set_enabled(enabled: bool) -> None:
    if sys.platform != "win32":
        return
    import winreg
    with winreg.OpenKey(winreg.HKEY_CURRENT_USER, RUN_KEY, 0, winreg.KEY_SET_VALUE) as key:
        if enabled:
            winreg.SetValueEx(key, VALUE_NAME, 0, winreg.REG_SZ, _command())
        else:
            try:
                winreg.DeleteValue(key, VALUE_NAME)
            except FileNotFoundError:
                pass
