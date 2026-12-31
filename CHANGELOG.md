# Verlauf / Changelog

## v1.35 (31.12.2026)

### Deutsch
- **1-Klick-In-App-APK-Update (`UpdateCheck.java`, `ApkUpdateProvider.java`, `MainActivity.java`, `AndroidManifest.xml`):**
  - Ein Klick auf **Jetzt direkt updaten** im Update-Banner, im Update-Menü oder direkt in der Push-Benachrichtigung lädt die passende Release-APK automatisch in die App herunter und startet sofort den nativen Android-Installer (`ApkUpdateProvider` ohne AndroidX + `REQUEST_INSTALL_PACKAGES`).
- **Lizenz, README & Workflow vereinheitlicht:**
  - `LICENSE` um `Copyright (c) 2026 micv389 (Rueckdisplay-Mod)` ergänzt.
  - Prominenter **Download**-Button (`Releases & APKs`) sowie Update-Beschreibung in `README.md` und `README.en.md` ergänzt, Titelbanner-Alt-Text korrigiert und Job-Timeout (`20 Min.`) in `.github/workflows/release-apk.yml` gesetzt.

### English
- **1-Click In-App APK Self-Updater (`UpdateCheck.java`, `ApkUpdateProvider.java`, `MainActivity.java`, `AndroidManifest.xml`):**
  - Tapping **Update now** in the banner, update sheet, or push notification automatically downloads the release APK inside the app and launches Android's PackageInstaller (`ApkUpdateProvider` + `REQUEST_INSTALL_PACKAGES`).
- **Unified license, READMEs & workflow:** Added `micv389` attribution to `LICENSE`, added the prominent **Download** button to both `README.md` and `README.en.md`, and added a 20-minute job timeout to `.github/workflows/release-apk.yml`.

## v1.34 (30.12.2026)

### Deutsch
- **Eigene Versionserkennung & Update-Prüfung repariert (`MainActivity.java`, `App.java`):**
  - Ursache behoben: `MainActivity.VERSION` war in `v1.33` noch fest auf `"1.32"` gesetzt, weshalb die App nach dem Update dauerhaft ein verfügbares Update auf `v1.33` meldete.
  - `App.onCreate()` liest jetzt beim Start automatisch die tatsächliche `versionName` direkt aus dem Android-`PackageManager` aus und gleicht `MainActivity.VERSION` ab — damit können Manifest-Version und Update-Prüfung künftig nicht mehr auseinanderlaufen.

### English
- **Fixed self-version detection & update check (`MainActivity.java`, `App.java`):**
  - Fixed the root cause where `MainActivity.VERSION` was still hardcoded to `"1.32"` in `v1.33`, causing a permanent update prompt for `v1.33`.
  - `App.onCreate()` now dynamically reads the installed `versionName` from Android's `PackageManager` on startup so the app version and update check can never drift out of sync again.

## v1.33 (30.12.2026)

### Deutsch
- **Eigene Paket-ID `de.micv.rueckdisplay` & Android 15 / Google Play Vorbereitung (`targetSdkVersion 35` & AAB-Build):**
  - Paket-ID für APK und AAB über `--rename-manifest-package de.micv.rueckdisplay` (inkl. vollqualifizierter Komponenten-Namen im Manifest) sauber auf `de.micv.rueckdisplay` umgestellt — keine Überschneidung mehr mit dem Original-Paket `de.rueckdisplay.app` (bei bestehender Vorversion bitte vorher Backup sichern und alte Version deinstallieren).
  - `AndroidManifest.xml` auf `targetSdkVersion="35"` angehoben, `FOREGROUND_SERVICE_DATA_SYNC` sowie `android:foregroundServiceType="dataSync"` für `KeeperService` ergänzt.
  - `App.registerSystemReceiver()` und `App.startForegroundDataSync()` sichern `registerReceiver` (`RECEIVER_EXPORTED`) und `startForeground` per API-Check/Reflection ab — kein Crash mehr unter Android 14/15/16.
  - GitHub Actions baut neben `Rueckdisplay-Mod_v1.33.apk` jetzt auch das signierte Google-Play-Bundle `Rueckdisplay-Mod_v1.33.aab` (`Rueckdisplay-Mod-Play-AAB` ausschließlich als Actions-Artifact, nicht im öffentlichen Release).
- **Zuverlässigere Lade-Anzeige beim Anstecken (`RearActivity`, `ContentView`):**
  - Erkennt das Anstecken zusätzlich per Flanke auf `ACTION_BATTERY_CHANGED` (mit 1,2-Sekunden-Deduplizierung), holt die Anzeige beim Aufwachen aus dem AOD/Dimmer nach und zeigt auch auf Szenen ohne Uhr eine kompakte 5-Sekunden-Lade-Pille an.

### English
- **Dedicated package ID `de.micv.rueckdisplay` & Android 15 / Google Play readiness (`targetSdkVersion 35` & AAB build):**
  - Switched package ID to `de.micv.rueckdisplay` via `--rename-manifest-package` (with fully qualified manifest components) for clean Google Play publishing alongside the original package.
  - Raised `targetSdkVersion` to `35` and added `FOREGROUND_SERVICE_DATA_SYNC` + `foregroundServiceType="dataSync"` for `KeeperService`.
  - Added API-safe `App.registerSystemReceiver()` (`RECEIVER_EXPORTED`) and `App.startForegroundDataSync()` helpers to prevent Android 14/15/16 runtime crashes.
  - GitHub Actions now builds a signed Google Play `Rueckdisplay-Mod_v1.33.aab` as a dedicated Actions artifact (kept out of public releases).
- **More reliable charging pill (`RearActivity`, `ContentView`):**
  - Added `ACTION_BATTERY_CHANGED` edge detection (1.2s deduplication), wake-from-dim catch-up, and a standalone 5-second pill fallback on clockless scenes.

## v1.32 (30.12.2026)

### Deutsch
- **Optionale Standortabfrage fürs Wetter (Manuell / Auto-Standort):** Im Dialog **Wetter & Standort** lässt sich jetzt direkt zwischen **Manuell** (Ortsname wie bisher, ganz ohne Standort-Berechtigung) und **Auto-Standort** (optional per `ACCESS_COARSE_LOCATION`, Stadt-Genauigkeit) umschalten.
  - Der automatische Modus liest zuerst den letzten bekannten Standort und fragt bei Bedarf einmalig eine frische Position ab; den Ortsnamen ermittelt die App lokal über Androids `Geocoder` (Fallback: *Aktueller Standort*).
  - Manuelle Orte und automatischer Standort werden getrennt gespeichert; fällt die Standortabfrage aus, springt die App sauber auf einen gespeicherten manuellen Ort zurück.

### English
- **Optional automatic location for Weather (Manual / Auto location):** Added a **Manual / Auto location** toggle in **Weather & location**. Manual city search continues to work with zero location permission, while optional auto mode uses `ACCESS_COARSE_LOCATION` (city-level only).
  - Reuses the freshest cached fix first and requests a single update only when needed; resolves city names locally via Android `Geocoder` (falling back to *Current location*).
  - Keeps manual city and auto-location stored separately, cleanly falling back to a saved manual city if location services are unavailable.

## v1.31 (30.12.2026)

### Deutsch
- **Automatische Geräte- & Display-Anpassung (17 Pro, 17 Pro Max, 18 Pro, 18 Pro Max):** Neue `RearDevice`-Erkennung liest reale Display-Auflösung und Kamera-Cutout dynamisch aus (statt fest `976×596` / `30,3 %`) und passt Web-Safe-Area, Picker, Karten, Uhr und HTML-Szenen automatisch an das erkannte Gerät an – komplett ohne Shizuku.
- **Countdown-Szene & Countdown-Manager integriert:** Responsives `s_countdown.html` fest in der App enthalten inkl. eigener Verwaltung direkt unter der Szene (Hinzufügen, Bearbeiten mit Datums-/Uhrzeit-Picker, Jährlich-Schalter, 8 Farben, Sortieren `↑/↓`, Löschen) und sofortiger Live-Aktualisierung.
- **Wetter-Szene & Wetter-Zeile (Open-Meteo ohne GPS-Zwang):** Neue `s_weather.html`-Szene mit dynamischem Himmel & 4-Stunden-Vorhersage sowie optionale Wetter-Zeile unter der Uhr (einfach per Ortsnamen im Menü einstellbar, °C/°F) plus **Lavalampe** fest integriert.
- **Erweiterte Uhr & Lade-Anzeige:** Neues randgenaues **3×3-Positionsraster**, optionale **Sekunden**, **Akku-Symbol mit Prozent & Ladeleistung** über der Uhr sowie kompakte 5-Sekunden-**Lade-Pille** beim Anstecken.
- **Frei belegbare 4-Wege-Wischgesten:** Links, Rechts, Hoch und Runter lassen sich im Zahnrad-Menü frei belegen (*Kamera, Nächste/Vorherige Szene, Screen-Wechsler, Display abdunkeln/AOD, Xiaomi-Anzeige* oder *Aus*); WebView-Long-Click sauber unterdrückt.
- **Ruhezeit, Akku-Untergrenze, 6h-Update-Check & JSON-Backup:** Nacht-Ruhezeit (AOD aus), Akku-Untergrenze, automatischer 6-Stunden-Hintergrund-Update-Check im `KeeperService` sowie Backup-Export/-Import per Zwischenablage.

### English
- **Dynamic 4-device & display adaptation (17 Pro, 17 Pro Max, 18 Pro, 18 Pro Max):** New `RearDevice` helper dynamically reads rear display dimensions and camera cutout insets (replacing hardcoded `976×596` / `30.3%`) across web safe-area, picker, cards, clock, and HTML scenes — zero Shizuku required.
- **Built-in Countdown scene & manager:** Bundled responsive `s_countdown.html` with an inline Countdown manager (add, edit via date/time pickers, yearly repeat, 8 colors, reorder `↑/↓`, delete) and instant live sync.
- **Weather scene & clock weather line (Open-Meteo, no GPS required):** Added animated `s_weather.html` with 4-hour forecast, optional clock weather line (°C/°F via city search), and bundled **Lava lamp**.
- **Upgraded clock & charging pill:** Edge-safe 3×3 anchor grid, optional seconds, battery icon with percentage & wattage, and a 5s charging pill on plug-in.
- **Configurable 4-way rear gestures:** Assign Left, Right, Up, and Down swipes freely in Settings (*Camera, Next/Prev scene, Switcher, Dim/AOD, Xiaomi screen,* or *Off*) with cleaner WebView long-press handling.
- **Quiet hours, low-battery AOD cutoff, 6h update check & JSON backup:** Nightly quiet hours, low-battery AOD cutoff, periodic background update checks in `KeeperService`, and clipboard JSON export/import.

## v1.30 (29.12.2026)

### Deutsch
- **Nahtlose App-Updates:** Künftige Updates lassen sich jetzt direkt über die bestehende App installieren, ohne sie vorher deinstallieren zu müssen (Einstellungen bleiben erhalten).

### English
- **Seamless app updates:** Future updates can now be installed directly over the existing app without uninstalling it first (your settings stay intact).

## v1.29 (29.12.2026)

### Deutsch
- **Aufgeräumte Versionsanzeige:** Einheitliche Versionsnummern in App, Footer und Downloads ohne doppelte Bezeichnungen.

### English
- **Cleaner versioning:** Consistent version labels across the app, footer, and release downloads.

## v1.28 (29.12.2026)

### Deutsch
- **Stabilitäts-Update:** Fehlerbehebungen rund um den Update-Dialog und die Release-Pakete.

### English
- **Stability update:** Fixes for the update dialog and release packaging.

## v1.27 (29.12.2026)

### Deutsch
- **Integrierter Update-Check:** Prüft automatisch und manuell auf neue Versionen – mit wegdrückbarem Hinweis-Banner und Benachrichtigung.
- **App-Footer:** Anzeige von App-Name und aktueller Version im Menü und am Seitenende.

### English
- **Built-in update check:** Checks automatically and manually for new releases, with a dismissible banner and notification.
- **App footer:** Displays app name and current version in the menu and at the bottom of the screen.
