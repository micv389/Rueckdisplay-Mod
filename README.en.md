<div align="center">

![Rueckdisplay-Mod Header Banner](bilder/banner-rueckdisplay-mod-en.jpg)

# Rueckdisplay-Mod — Rear Display App Without Shizuku

**[Deutsch](README.md)** · **[English](README.en.md)**

### Fork of *Dustnator/rueckdisplay* · 100% Shizuku-Free, Root-Free & Zero Extra Apps
#### Dynamic 4-Device Adaptation · 15 Scenes (Countdown & Weather) · Web/Server Manager · 3×3 Clock · 1-Click In-App Updater · HyperOS Protection

[![Release](https://img.shields.io/github/v/release/micv389/Rueckdisplay-Mod?include_prereleases&style=flat-square&color=3b82f6&label=Release)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Downloads](https://img.shields.io/github/downloads/micv389/Rueckdisplay-Mod/total?style=flat-square&color=8b5cf6&label=Downloads)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![License](https://img.shields.io/github/license/micv389/Rueckdisplay-Mod?style=flat-square&color=10b981&label=License)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20%7C%20HyperOS-ff6900?style=flat-square&logo=android&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![No Shizuku](https://img.shields.io/badge/Setup-No%20Shizuku%20%26%20No%20Root-10b981?style=flat-square)](#installation--setup)
[![Languages](https://img.shields.io/badge/Languages-Deutsch%20%7C%20English-0ea5e9?style=flat-square)](README.md)

<br>

[![Download](https://img.shields.io/badge/Download-Releases%20%26%20APKs-2563eb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)

The lightweight, hassle-free rear display app for **Xiaomi 17 Pro, 17 Pro Max, 18 Pro, and 18 Pro Max** — just install, allow three permissions, and go, **without Shizuku or root**.

> Want deeper system integration (Liquid Glass, App Drawer, Control Center, 1Hz AOD)? Check out [**Backdisplay**](https://github.com/micv389/Backdisplay) *(requires Shizuku)*.

<table align="center">
  <tr>
    <td align="center"><img src="bilder/kopf_en.jpg" alt="Rueckdisplay-Mod preview" width="240"><br><sub><b>Rear Display Preview</b></sub></td>
    <td align="center"><img src="bilder/app_en.jpg" alt="Scenes & Web Manager" width="240"><br><sub><b>Scenes & Controls</b></sub></td>
    <td align="center"><img src="bilder/uhr_en.jpg" alt="Clock & date customization" width="240"><br><sub><b>Clock & Styling</b></sub></td>
  </tr>
</table>

</div>

---

> **Permissions & network note:** Unlike upstream, this fork requests `INTERNET` (`usesCleartextTraffic="true"`) so local server IPs (e.g. `http://192.168.x.x:port`), websites, Open-Meteo weather, and GitHub Release checks work directly. Coarse location (`ACCESS_COARSE_LOCATION`) is **completely optional** and only requested if you choose *Auto location* for Weather.  
> *Beta — use at your own risk. Unofficial community project, not affiliated with Xiaomi.*

---

## Supported Devices

`RearDevice` automatically detects your Xiaomi model via display metrics, real cutout insets, and model codes, dynamically adapting card aspect ratios, web safe-areas, scene picker, clock layout, and HTML scenes:

| Device | Display | Adaptation |
| :--- | :--- | :--- |
| **Xiaomi 17 Pro** / **Xiaomi 18 Pro** | 904×572 px | Dynamic camera cutout (~32.7%) & matched card ratio |
| **Xiaomi 17 Pro Max** / **Xiaomi 18 Pro Max** | 976×596 px | Dynamic camera cutout (~30.3%) & full usable width |

---

## Features (v1.35)

- **Dedicated Package ID (`de.micv.rueckdisplay`) & Android 15 (`targetSdkVersion 35`):** Zero package clash with the upstream app, reliable charging pill on plug-in, and dynamic version detection via Android's `PackageManager`.

- **15 Built-in Scenes incl. Countdown & Weather:**
  - **12 interactive animations:** *Fox, Jellyfish, Star flight, Shooting stars, Galaxy, Silk ribbon, Northern lights, Winter night, Fireworks, Sky whale, Neon drive, Enchanted forest* + **Lava lamp**.
  - **Countdown + Countdown Manager:** Responsive across all 4 displays; selecting *Countdown* reveals an inline manager below the gallery to add, edit (native date/time pickers, yearly repeat, 8 accent colors), reorder (`↑/↓`), and delete events live.
  - **Weather (Manual or Auto location):** Animated weather scene with 4-hour forecast via Open-Meteo — choose **Manual** city lookup (zero location permission) or optional **Auto location** (`ACCESS_COARSE_LOCATION`, city-level only) plus °C/°F.
- **Web/Server Manager, Own Files & Folders:** Manage local LAN server IPs (Home Assistant, ZimaOS, etc.) and websites right in the app (Auto-Zoom, *Soft / Focus / Off* modes, Auto-Reload, dynamic camera safe-area) — plus your own photos, GIFs, videos, HTML files, or entire folders.
- **Upgraded Clock & Charging Pill:** 12 fonts + custom `.ttf`/`.otf` import, edge-safe **3×3 position grid**, optional **seconds** (awake only), **battery icon with percentage & wattage**, optional **weather line**, and a compact 5-second **charging pill** when plugged in.
- **Customizable 4-Way Rear Gestures:** Freely assign Left, Right, Up, and Down swipes (*Camera, Next/Previous scene, Scene switcher, Dim/AOD, Xiaomi screen,* or *Off*); holding 0.42s opens the switcher cleanly without WebView text selection.
- **1-Click In-App Update & Push Notification:** Automatically checks GitHub Releases, notifies on new versions, and downloads & opens the APK directly via Android's native installer when tapping **Update now**.
- **HyperOS Protection, Quiet Hours, Battery Guard & Backup:** Active reclaim when HyperOS overlays Xiaomi's clock, nightly **quiet hours** (AOD off), **low-battery AOD cutoff** (`10–25%`), clipboard **JSON backup** (export/import), and automatic **6h GitHub update check** with seamless in-place updates.

---

## Rear Display Gestures (Customizable in Settings)

| Gesture | Default Action |
| :--- | :--- |
| **Swipe right** | Open Camera *(customizable)* |
| **Swipe left** | Next scene *(customizable)* |
| **Swipe down** | Open Scene Switcher *(customizable)* |
| **Swipe up** | Blocked *(or customizable, e.g. Xiaomi screen / Previous scene)* |
| **Long press (0.4s)** | Open Scene Switcher |
| **Tap / Double-tap** | Animation reacts / Display off or on |

---

## Installation & Setup

1. Download, install, and open the latest signed **`Rueckdisplay-Mod_v*.apk`** from [**GitHub Releases**](https://github.com/micv389/Rueckdisplay-Mod/releases) *(updates install directly over older versions without losing settings)*.
2. Tap **Set up permanently** and allow all three HyperOS permissions (*Display over other apps*, *Open new windows while running in the background*, *Autostart*).
3. In Android Settings under **Apps → Rueckdisplay-Mod → Battery**, select **No restrictions** if available.
4. Pick a scene (or add a URL via **+ Web / Server**) and tap **Show on rear display** — done!

---

## FAQ

- **Do I need Shizuku, ADB, or root?** No — Rueckdisplay-Mod works completely standalone with no companion apps.
- **Does Weather require location permission?** No — under **Gear → Weather & location** you can simply enter a city manually. *Auto location* is strictly optional.
- **How do I back up my URLs and countdowns?** Under **Gear → Export / import backup (JSON)** you can copy and restore all settings via clipboard anytime.

---

## Credits & License

- **Fork & Enhancements:** [micv389/Rueckdisplay-Mod](https://github.com/micv389/Rueckdisplay-Mod)
- **Original Project:** [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) — huge thanks to the original developers and contributors!
- **Code License:** [MIT](LICENSE)
- **Fonts:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · see also [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt)
