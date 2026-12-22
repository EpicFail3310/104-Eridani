# 104 Eridani

Base 2–36 converter and base calculator featuring Project Hail Mary Eridian base-6 numerals (`ℓ ǀ V λ + ⩝`), smooth digit-morph animations, and up to 256-character Base 36 input.

## Downloads (GitHub Releases)

Push to `main` (or create a `v*` tag) to automatically build and attach downloads to the **Releases** tab:

- **Windows (no install needed):** `104-Eridani-Windows-Portable.zip` — unzip and run `104 Eridani.exe`
- **Windows installer:** `104-Eridani-Windows-Setup.msi`
- **Linux (Debian/Ubuntu):** `104-Eridani-Linux.deb`
- **Linux (portable):** `104-Eridani-Linux-Portable.tar.gz`
- **Android:** `104-Eridani.apk`

## PC Keyboard Shortcuts

- `0–9` / `A–Z` — Type digits valid for the active base (also accepts Eridian symbols in Base 6)
- `+` `-` `*` `/` `%` `^` `.` `(` `)` — Operators, radix point, and parentheses in the Calculator tab
- `Ctrl+D` — Cycle between Fraction, base-imal (Decimal / Senary / Binary / etc.), and Remainder modes in the Calculator tab
- `Enter` / `=` — Evaluate expression and save to history in the Calculator tab
- `Ctrl+1` / `Ctrl+2` / `Ctrl+Tab` — Switch between Converter and Calculator tabs
- `Ctrl+C` / `Ctrl+V` — Copy output/result or paste (auto-detects Eridian symbols `ℓ ǀ V λ + ⩝`)
- `Backspace` — Delete last digit or operator
- `Delete` / `Esc` — Clear input (or close active dialog / Settings)
- `Ctrl+R` — Replay digit morph animation (Converter)
- `Ctrl+E` — Toggle Eridian Numerology (when Base is 6)
- `Ctrl+Shift+S` — Swap source and target bases (Converter)
- `Ctrl+,` — Open Settings

## Run Desktop Locally

Requires JDK 21 and Gradle 9.3+:

```bash
cd desktop
gradle run
```
