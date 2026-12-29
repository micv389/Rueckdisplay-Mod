<div align="center">

![Rueckdisplay-Mod Header Banner](bilder/banner-rueckdisplay-mod.jpg)

# Rueckdisplay-Mod

**[Deutsch](README.md)** · **[English](README.en.md)**

[![Latest Release](https://img.shields.io/github/v/release/micv389/Rueckdisplay-Mod?style=flat-square&color=10b981)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![License](https://img.shields.io/github/license/micv389/Rueckdisplay-Mod?style=flat-square&color=3b82f6)](LICENSE)
[![Android](https://img.shields.io/badge/Android-HyperOS%20%7C%20Xiaomi%2018%20Pro-ff6900?style=flat-square&logo=android&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![No Root](https://img.shields.io/badge/Root%20%26%20Shizuku-Not%20Required-14b8a6?style=flat-square)](#installation--setup)

Custom animations, videos, images, HTML scenes, and **local server & web dashboards** on the rear display of the **Xiaomi 18 Pro** and **Xiaomi 18 Pro Max** — **no root, no Shizuku, and no USB debugging required.**

*Extended fork of [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT License), maintained by **micv389**.*

</div>

> **Beta — use at your own risk.** Unofficial hobby project, not affiliated with Xiaomi.
> **Permissions & network note:** Unlike the upstream project, this fork enables the `INTERNET` permission (`usesCleartextTraffic="true"`) so you can display local LAN server IPs (e.g. `http://192.168.x.x:port` for Home Assistant, ZimaOS, Grafana, etc.), web URLs, and use the built-in GitHub update checker.

![Three phones from behind, each running a different main screen](bilder/kopf_en.jpg)

---

## Table of Contents

- [What's New in Rueckdisplay-Mod (v1.30)](#whats-new-in-rueckdisplay-mod-v130)
- [All Features at a Glance](#all-features-at-a-glance)
- [Installation & Setup](#installation--setup)
- [Rear Display Gestures](#rear-display-gestures)
- [Web & Server Manager in Detail](#web--server-manager-in-detail)
- [Clock & Date](#clock--date)
- [Creating Custom HTML Scenes](#creating-custom-html-scenes)
- [Permissions & Privacy](#permissions--privacy)
- [Known Limitations](#known-limitations)
- [Building from Source & Music Card](#building-from-source--music-card)
- [Credits & License](#credits--license)

---

## What's New in Rueckdisplay-Mod (v1.30)

- **Built-in Web & Server Manager:** Add, edit, and remove multiple local server IPs (`http://192.168.x.x:port`) or web pages directly in the app — with **Auto-Zoom / CSS zoom**, **Auto-Reload**, **Camera Safe Area**, and per-site **Clock position** (*Top / Bottom / Off*).
- **Web Page Optimization Modes:** Choose between **Soft** (hide scrollbars, tighten margins), **Focus** (hide headers and footers), or **Off** (original layout) per URL.
- **Scene Management & Filters:** Quick filter bar (*All* / *Web & Custom* / *Animations*), action bar (`+ Web / Server`, `+ File`, `+ Folder`), and `×` remove/hide controls (hidden stock scenes can be restored anytime via the gear menu).
- **Clean Gear Menu:** Consolidates settings, music & notices (when built with `musik`), hidden scenes, language toggle (DE/EN), gesture overview, update check, and diagnostic logs.
- **HyperOS Anti-Overlay Protection:** Active recovery whenever Xiaomi's stock clock attempts to take over (`onPause`/`onResume` + `Brain`), optional swipe-up lock to prevent accidental switches while scrolling, plus `setShowWhenLocked` / `setTurnScreenOn`.
- **Built-in Update Check & Seamless Updates:** Automatic (every 24 h) and manual GitHub Release checks with a dismissible in-app banner, one-time push notification, and direct release link. Signed with a fixed developer key so future updates install directly over existing versions without losing settings.
- **Extra Offline Scene & Clean Versioning:** Includes the extra offline scene `szenen/Countdown.html` (alongside `szenen/Lavalampe.html`), consistent versioning, and a subtle app footer (`Rückdisplay-Mod · micv389 · v1.30`).

---

## All Features at a Glance

- **12 interactive built-in animations** that react to touch: *Fox, Galaxy, Aurora, Fireworks, Jellyfish, Snow, Whale, Fireflies, Meteors, Neon, Silk,* and *Stars* — plus `Lavalampe` & `Countdown`.
- **Custom Media & Folders:** Add videos, images, GIFs, and custom HTML scenes individually or from an entire folder.
- **Web & Local Server Dashboards:** Run smart-home panels, server status monitors, or websites tuned for the rear screen.
- **Customizable Clock & Date:** 12 clock styles, custom TTF/OTF/ZIP fonts, full color picker (including background-sampled colors & hex codes), size, date, and positioning.
- **Global or Per-Scene Clock:** Apply one look to all screens or tailor clock style, font, color, and position per scene.
- **Rear Long-Press Switcher:** Long-press directly on the rear display to switch scenes with thumbnail previews.
- **Auto-Start & Bilingual UI:** Automatically resumes after device reboot; switchable between **German** and **English**.
- **Optional Self-Build Add-on:** [Music card & notification alerts](#music-card-and-notices) for media controls, calls, timers, navigation, and messages.

![The app: home screen, scene picker, fonts, and custom color picker](bilder/app_en.jpg)

---

## Installation & Setup

1. Download, install, and open the latest signed **`Rueckdisplay-Mod_v*.apk`** from [**GitHub Releases**](https://github.com/micv389/Rueckdisplay-Mod/releases).
2. Tap **Permanent setup** and grant all three HyperOS permissions (*Display over other apps*, *Open windows in background*, and *Autostart*). Without these, HyperOS may revert to Xiaomi's default clock when the screen turns off.
3. In Android settings under **Apps → Rueckdisplay-Mod → Battery**, select **No restrictions**.
4. Choose a scene (or add a URL via **+ Web / Server**) and tap **Show on rear display**.

> **Seamless Updates:** Starting with **v1.30**, install future releases straight on top of the existing app — all settings, URLs, and clock configurations stay intact. Shizuku is not required.

> **Optional Pro Tip (Hide Xiaomi's Stock Rear App):** To stop HyperOS from briefly flashing its stock clock, you can hide it once via PC ADB or Brevent for your user (persists across reboots, no permanent Shizuku needed):
> ```bash
> adb shell pm uninstall -k --user 0 com.xiaomi.subscreencenter
> # Restore anytime with:
> adb shell pm install-existing --user 0 com.xiaomi.subscreencenter
> ```

---

## Rear Display Gestures

| Gesture | Action |
| :--- | :--- |
| **Long press** | Switch main screen / scene directly on the rear display |
| **Tap** | Animation reacts (or interact with web content) |
| **Double tap** | Turn rear display off or on |
| **Swipe sideways** | Open Camera |
| **Swipe up** | Locked by default to prevent accidental triggers while scrolling (accessible via notification; toggleable in settings) |

---

## Web & Server Manager in Detail

| Setting | Description |
| :--- | :--- |
| **Title & URL** | Custom label and target URL (`http://...` or `https://...`, including local LAN IPs with port) |
| **Zoom / Scale** | **Auto-Zoom** (~415 px target width) or manual percentage zoom |
| **Optimization Mode** | **Soft** (hide scrollbars, tighten margins), **Focus** (hide headers/footers), or **Off** (original) |
| **Auto-Reload** | Automatically refreshes dashboards at configurable intervals |
| **Camera Safe Area** | Keeps content clear of the left camera lens cutout |
| **Clock Position** | Display clock **Top**, **Bottom**, or **Off** over the web page |

---

## Clock & Date

Configure under **Clock & Date** in the app, or long-press a scene and choose **Customize clock for this scene**. Both preview and rear display update live.

![Six main screens, each with its own font and color](bilder/uhr_en.jpg)

- **Global or Per-Scene:** Switch at the top between editing all scenes or just the selected one.
- **Custom Fonts:** Import `.ttf`, `.otf`, or `.zip` font archives (such as downloads from [Google Fonts](https://fonts.google.com)). Long-press a custom font to remove it.
- **Custom Colors:** Full color picker with automatic colors sampled from the current scene plus direct hex input (e.g. `#FFD492`).
- **Match Background:** Subtly tints the clock to match what's behind it and switches to dark text on bright scenes (evaluated locally on-device; nothing is saved).

---

## Creating Custom HTML Scenes

Place any standalone `.html` file into your chosen scenes folder — see [`szenen/Lavalampe.html`](szenen/Lavalampe.html) and [`szenen/Countdown.html`](szenen/Countdown.html) as templates.

- **Resolution:** `976 × 596 px` (camera lenses cover roughly `300 px` on the left).
- **Optional `<head>` metadata:**

```html
<title>My Scene</title>
<meta name="uhr" content="oben"> <!-- oben (top), unten (bottom), or aus (off) -->
```

---

## Permissions & Privacy

- **Internet (`INTERNET` + LAN cleartext):** Used exclusively for your configured Web/Server URLs and the GitHub update check. No ads, no analytics, no telemetry.
- **No Notification Access in standard releases:** Only included if you compile with `./build.sh musik`.
- **Three HyperOS permissions:** *Display over other apps*, *Open windows in background*, and *Autostart* — used by `KeeperService.java` to keep your rear display active. Revocable anytime.
- **Local storage:** Custom files, fonts, and logs stay strictly on your device.

---

## Known Limitations

- Cannot register inside Xiaomi's built-in system rear-screen list (requires root).
- Without hiding `com.xiaomi.subscreencenter`, Xiaomi's default clock may briefly flash while using the main screen; after a reboot, the scene resumes by the second unlock at the latest.
- Future HyperOS updates may alter rear display behavior at any time.

---

## Building from Source & Music Card

On Debian/Ubuntu:

```bash
sudo apt install default-jdk aapt dalvik-exchange zipalign apksigner libandroid-23-java zip
./build.sh && ./test.sh
```

Without a custom `key.jks`, `build.sh` generates a local signing key (self-signed builds cannot overwrite official releases). Built-in scenes are generated via `python3 scenes/build.py`, fonts via `fonts/build.py`.

### Music Card and Notices

```bash
./build.sh musik
```

Adds a compact media card over animations (album art, track title, playback controls for Spotify & other players) plus individually toggleable alerts for calls, timers, navigation, and messages. Omitted from standard releases on purpose because Android requires **Notification Access** (which often triggers Play Protect blocks on sideloaded APKs). When enabled, `Inbox.java` reads only enabled categories live and stores nothing.

---

## Credits & License

- **Fork & Enhancements:** [micv389/Rueckdisplay-Mod](https://github.com/micv389/Rueckdisplay-Mod)
- **Upstream Project:** [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) — huge thanks to the original authors and contributors!
- **Code License:** [MIT](LICENSE)
- **Fonts:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · see [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt)
