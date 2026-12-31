<div align="center">

![Rueckdisplay-Mod Titelbanner](bilder/banner-rueckdisplay-mod.jpg)


# Rueckdisplay-Mod — Rückdisplay-App ohne Shizuku

**[Deutsch](README.md)** · **[English](README.en.md)**

### Fork von *Dustnator/rueckdisplay* · komplett ohne Shizuku, ohne Root & ohne Zusatz-Apps
#### Dynamische 4-Geräte-Anpassung · 15 Szenen (Countdown & Wetter) · Web-/Server-Manager · 3×3-Uhr · 1-Klick-In-App-Updater · HyperOS-Schutz

[![Version](https://img.shields.io/github/v/release/micv389/Rueckdisplay-Mod?include_prereleases&style=flat-square&color=3b82f6&label=Version)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Downloads](https://img.shields.io/github/downloads/micv389/Rueckdisplay-Mod/total?style=flat-square&color=8b5cf6&label=Downloads)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Lizenz](https://img.shields.io/github/license/micv389/Rueckdisplay-Mod?style=flat-square&color=10b981&label=Lizenz)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20%7C%20HyperOS-ff6900?style=flat-square&logo=android&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Ohne Shizuku](https://img.shields.io/badge/Einrichtung-Ohne%20Shizuku%20%26%20Root-10b981?style=flat-square)](#installation--einrichtung)
[![Sprachen](https://img.shields.io/badge/Sprachen-Deutsch%20%7C%20English-0ea5e9?style=flat-square)](README.en.md)

<br>

[![Download](https://img.shields.io/badge/Download-Releases%20%26%20APKs-2563eb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)

Die leichte, unkomplizierte Rückdisplay-App für **Xiaomi 17 Pro, 17 Pro Max, 18 Pro und 18 Pro Max** — einfach installieren, einrichten und loslegen, ganz **ohne Shizuku oder Root**.

> Du suchst noch mehr System-Funktionen (Liquid Glass, App-Drawer, Kontrollzentrum, 1 Hz AOD)? Schau dir [**Backdisplay**](https://github.com/micv389/Backdisplay) *(benötigt Shizuku)* an.

<table align="center">
  <tr>
    <td align="center"><img src="bilder/kopf.jpg" alt="Rückdisplay-Mod Vorschau" width="240"><br><sub><b>Rückdisplay-Vorschau</b></sub></td>
    <td align="center"><img src="bilder/app.jpg" alt="Szenen & Web-Manager" width="240"><br><sub><b>Szenen & Steuerung</b></sub></td>
    <td align="center"><img src="bilder/uhr.jpg" alt="Uhr und Datum anpassen" width="240"><br><sub><b>Uhr & Design</b></sub></td>
  </tr>
</table>

</div>

---

> **Hinweis zu Berechtigungen & Netzverkehr:** Im Gegensatz zum Originalprojekt nutzt dieser Fork `INTERNET` (`usesCleartextTraffic="true"`), damit lokale Server-IPs (z. B. `http://192.168.x.x:Port`), Webseiten, Open-Meteo-Wetter und der GitHub-Update-Check funktionieren. Die Standort-Berechtigung (`ACCESS_COARSE_LOCATION`) ist **komplett optional** und wird nur bei aktiviertem *Auto-Standort* fürs Wetter abgefragt.  
> *Beta, Nutzung auf eigene Gefahr — inoffizielles Community-Projekt, nicht mit Xiaomi verbunden.*

---

## Unterstützte Geräte

`RearDevice` erkennt dein Xiaomi-Modell automatisch über Display-Metriken, Kamera-Cutout und Modellkennung und passt Karten-Seitenverhältnis, Web-Safe-Area, Picker, Uhr und HTML-Szenen dynamisch an:

| Gerät | Display | Anpassung |
| :--- | :--- | :--- |
| **Xiaomi 17 Pro** / **Xiaomi 18 Pro** | 904×572 px | Dynamischer Kamera-Cutout (~32,7 %) & angepasstes Seitenverhältnis |
| **Xiaomi 17 Pro Max** / **Xiaomi 18 Pro Max** | 976×596 px | Dynamischer Kamera-Cutout (~30,3 %) & volle Breite bis an die Linsen |

---

## Funktionsumfang (Stand v1.35)

- **Eigene Paket-ID (`de.micv.rueckdisplay`) & Android 15 (`targetSdkVersion 35`):** Kein Paket-Konflikt mit dem Original, saubere Lade-Pille beim Anstecken und dynamische Versionserkennung direkt aus dem Android-`PackageManager`.

- **15 eingebaute Szenen inkl. Countdown & Wetter:**
  - **12 interaktive Animationen:** *Fuchs, Quallen, Sternenflug, Sternschnuppen, Galaxie, Seidenband, Nordlicht, Winternacht, Feuerwerk, Himmelswal, Neonfahrt, Zauberwald* + **Lavalampe**.
  - **Countdown + Countdown-Manager:** Responsiv für alle 4 Displays; sobald *Countdown* aktiv ist, erscheint direkt unter der Galerie der Manager zum Anlegen, Bearbeiten (Datums-/Uhrzeit-Picker, Jährlich-Schalter, 8 Akzentfarben), Sortieren (`↑/↓`) und Löschen — sofort live.
  - **Wetter (Manuell oder Auto-Standort):** Animierte Wetter-Szene mit 4-Stunden-Vorhersage über Open-Meteo — wahlweise **Manuell** per Ortsnamen (ohne Standort-Freigabe) oder optional per **Auto-Standort** (`ACCESS_COARSE_LOCATION`, Stadt-Genauigkeit) sowie °C/°F.
- **Web-/Server-Manager, eigene Dateien & Ordner:** Lokale Server-IPs (Home Assistant, ZimaOS usw.) und Webseiten direkt in der App verwalten (Auto-Zoom, *Sanft / Fokus / Aus*, Auto-Reload, dynamische Kamera-Safe-Area) — plus eigene Bilder, GIFs, Videos, HTML-Dateien oder ganze Ordner.
- **Erweiterte Uhr & Lade-Anzeige:** 12 Schriften + Import eigener `.ttf`/`.otf`-Dateien, randgenaues **3×3-Positionsraster**, optionale **Sekunden** (im Wachzustand), **Akku-Symbol mit Prozent & Ladeleistung**, optionale **Wetter-Zeile** und kompakte 5-Sekunden-**Lade-Pille** beim Anstecken.
- **Frei belegbare 4-Wege-Wischgesten:** Links, Rechts, Hoch und Runter frei wählbar (*Kamera, Nächste/Vorherige Szene, Screen-Wechsler, Display abdunkeln/AOD, Xiaomi-Anzeige* oder *Aus*); 0,42 s gedrückt halten öffnet überall ohne WebView-Textauswahl den Screen-Wechsler.
- **1-Klick-In-App-Update & Push-Benachrichtigung:** Prüft automatisch GitHub Releases, meldet neue Versionen per Push und lädt & startet die neue APK direkt per Klick auf **Jetzt direkt updaten** über den nativen Android-Installer.
- **HyperOS-Schutz, Ruhezeit, Akku-Schutz & Backup:** Aktives Zurückholen bei Überschreibung durch die Xiaomi-Uhr, **Nacht-Ruhezeit** (AOD aus), **Akku-Untergrenze** (`10–25 %`), **JSON-Backup** (Export/Import per Zwischenablage) und automatischer **6h-GitHub-Update-Check** mit nahtlosen Updates.

---

## Gesten auf dem Rückdisplay (anpassbar im Zahnrad-Menü)

| Geste | Standard-Aktion |
| :--- | :--- |
| **Nach rechts wischen** | Kamera öffnen *(frei belegbar)* |
| **Nach links wischen** | Nächste Szene *(frei belegbar)* |
| **Nach unten wischen** | Screen-Wechsler öffnen *(frei belegbar)* |
| **Nach oben wischen** | Gesperrt *(oder frei belegbar, z. B. Xiaomi-Anzeige / Vorherige Szene)* |
| **Lange drücken (0,4 s)** | Screen-Wechsler öffnen |
| **Tippen / Doppeltippen** | Animation reagiert / Display aus oder an |

---

## Installation & Einrichtung

1. Aktuelle signierte **`Rueckdisplay-Mod_v*.apk`** aus den [**GitHub Releases**](https://github.com/micv389/Rueckdisplay-Mod/releases) herunterladen, installieren und öffnen *(Updates lassen sich direkt drüberinstallieren — deine Einstellungen bleiben erhalten)*.
2. Auf **Dauerhaft einrichten** tippen und alle drei HyperOS-Punkte erlauben (*Über anderen Apps einblenden*, *Fenster im Hintergrund öffnen*, *Autostart*).
3. In den Android-Einstellungen unter **Apps → Rückdisplay-Mod → Akku** nach Möglichkeit **Keine Beschränkungen** wählen.
4. Szene wählen (oder über **+ Web / Server** eine Adresse anlegen) und **Auf Rückdisplay zeigen** tippen — fertig!

---

## Häufige Fragen (FAQ)

- **Brauche ich Shizuku, ADB oder Root?** Nein — Rueckdisplay-Mod funktioniert komplett eigenständig ohne Zusatz-Apps.
- **Braucht die Wetter-Funktion Standortzugriff?** Nein — unter **Zahnrad → Wetter & Standort** kannst du einfach deinen Ort manuell eintragen. *Auto-Standort* ist rein optional.
- **Wie sichere ich meine Web-Adressen und Countdowns?** Unter **Zahnrad → Backup exportieren / importieren** kannst du alle Einstellungen jederzeit als JSON kopieren und wiederherstellen.

---

## Credits & Lizenz

- **Fork & Erweiterungen:** [micv389/Rueckdisplay-Mod](https://github.com/micv389/Rueckdisplay-Mod)
- **Originalprojekt:** [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) — vielen Dank an die ursprünglichen Entwickler und Mitwirkenden!
- **Code-Lizenz:** [MIT](LICENSE)
- **Schriften:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · siehe auch [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt)
