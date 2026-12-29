# Rueckdisplay-Mod

[Deutsche Version](README.md)

Fork of [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT License) – customized build for the rear display of the **Xiaomi 18 Pro and Xiaomi 18 Pro Max** with a built-in web/server manager, cleaner UI, and HyperOS overlay protection.

> **Permissions & network note:** Unlike the upstream project, this fork uses the `INTERNET` permission (`usesCleartextTraffic="true"`) so local server IPs (e.g. `http://192.168.x.x:port`) and web URLs can be shown directly on the rear display.
> **Beta, use at your own risk.** Unofficial hobby project, not affiliated with Xiaomi.

## Changes compared to upstream (v1.28-Mod)
- **Built-in web/server manager:** Add, edit, and remove multiple local server IPs or web addresses (including auto-zoom / CSS `zoom`, auto-reload, camera safe area, and clock position).
- **Web page rendering modes:** *Soft* (hide scrollbars, tighten margins), *Focus* (hide headers/footers), and *Off* (original).
- **Scene management & filters:** Filters (*All* / *Web & Custom* / *Animations*), quick bar (`+ Web / Server`, `+ File`, `+ Folder`), and `×` hide/remove actions (hidden stock scenes can be restored from the menu).
- **Gear menu:** Settings, music & notices (when built with `musik`), hidden scenes, language (DE/EN), gestures, and logs grouped together.
- **HyperOS protection:** Active recovery when overridden by the Xiaomi clock (`onPause`/`onResume` + `Brain`), optional lock for swipe-to-Xiaomi while scrolling, plus `setShowWhenLocked` / `setTurnScreenOn`.
- **Built-in update check:** Automatic (24 h) and manual check against GitHub Releases with a dismissible in-app banner, one-time push notification, and direct release link.
- **Extra scene:** Offline `szenen/Countdown.html` scene.

## Installation & setup
1. Download, install, and open a signed APK from [Releases](https://github.com/micv389/Rueckdisplay-Mod/releases).
2. Tap **Dauerhaft einrichten** and grant all three HyperOS permissions (*Display over other apps*, *Open windows in background*, *Autostart*).
3. In Android settings under **Apps -> Rueckdisplay-Mod -> Battery**, select **No restrictions** if available.
4. Pick a scene (or add a URL via **+ Web / Server**) and tap **Auf Rueckdisplay zeigen**.

## Rear display gestures
| Gesture | Action |
|---|---|
| long press | Choose main screen |
| tap | Animation reacts |
| double tap | Toggle display off/on |
| swipe sideways | Camera |
| swipe up | Locked by default (accessible via notification, toggleable) |

## Licenses & notices
- Base code: MIT License ([LICENSE](LICENSE)) – thanks to the original contributors of [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay).
- Fonts: SIL Open Font License 1.1 (`assets/schriften/LIZENZ.txt`, `THIRD_PARTY_NOTICES.txt`).
