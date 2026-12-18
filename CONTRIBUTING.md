# Contributing

1. Keep all date calculations in platform-local time; do not convert dates through UTC midnight.
2. Add regression tests for Persian-calendar year boundaries, leap years, and each supported format.
3. Do not fetch weather unless the user explicitly enables it.
4. Preserve the one-attempt-per-local-day weather sync guard.
5. Do not add analytics, ads, location collection, or always-on foreground services without a clear opt-in and documentation.
6. Do not add fonts, icons, or screenshots unless their redistribution license is recorded in `THIRD_PARTY_NOTICES.md`.
7. Run `python -m pytest windows/tests -q` and build Android with Gradle before opening a pull request.
