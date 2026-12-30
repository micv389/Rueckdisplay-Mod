# Rueckdisplay-Mod

[Deutsche Version](README.md)

Fork of [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT License) — an enhanced, **100% Shizuku-free and root-free** rear display app for **Xiaomi 17 Pro, 17 Pro Max, 18 Pro, and 18 Pro Max** featuring dynamic display/cutout adaptation, built-in Web/Server Manager, Countdown & Weather scenes, upgraded clock, and HyperOS protection.

> **Permissions & network note:** Unlike the upstream repo, this fork requests `INTERNET` (`usesCleartextTraffic="true"`) so local server IPs (e.g. `http://192.168.x.x:port`), websites, Open-Meteo weather, and GitHub Release checks work natively without Shizuku, root, or companion apps.
> **Beta — use at your own risk.** Unofficial community project, not affiliated with Xiaomi.

## What's enhanced over upstream (v1.32)
- **Automatic 4-Device & Display Adaptation:** Automatically detects **Xiaomi 17 Pro, 17 Pro Max, 18 Pro, and 18 Pro Max** via display metrics, real cutout insets, and model identification (`RearDevice`), adapting card aspect ratios, web safe-areas, scene picker, clock layout, and HTML scenes dynamically.
- **15 Built-in Scenes incl. Countdown & Weather:** Now bundles a fully responsive **Countdown** scene (with an inline **Countdown Manager**: add, edit via native date/time pickers, yearly repeat, 8 accent colors, reorder `↑/↓`, delete), a dynamic **Weather** scene (Open-Meteo via **manual city name** or optional **automatic coarse location**), and **Lava lamp**.
- **Upgraded Clock (3×3 Grid, Seconds, Battery & Weather):** Edge-safe 3×3 anchor grid, optional seconds (awake only), battery icon with percentage & wattage, weather line, and a compact 5s charging pill when plugged in.
- **Customizable 4-Way Rear Gestures:** Freely assign Left, Right, Up, and Down swipes (*Camera, Next/Previous scene, Scene switcher, Dim/AOD, Xiaomi screen,* or *Off*). Long press (0.42s) opens the switcher cleanly without WebView text selection.
- **Web/Server Manager:** Add, edit, and remove local server IPs or URLs with Auto-Zoom, Soft/Focus/Off layout optimization, Auto-Reload, dynamic camera safe-area, and clock toggle.
- **Quiet Hours, Low-Battery Protection & JSON Backup:** Nightly quiet hours (AOD off), low-battery AOD cutoff, 6-hour background release check, and clipboard JSON export/import.

## Credits & Licenses
- **Code License:** [MIT](LICENSE) — thanks to [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) and all contributors.
- **Fonts:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · see also [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt).
