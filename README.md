<div align="center">

![Rückdisplay-Mod Titelbanner](bilder/banner-rueckdisplay-mod.jpg)

# Rückdisplay-Mod

**[Deutsch](README.md)** · **[English](README.en.md)**

[![Letztes Release](https://img.shields.io/github/v/release/micv389/Rueckdisplay-Mod?style=flat-square&color=10b981)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Lizenz](https://img.shields.io/github/license/micv389/Rueckdisplay-Mod?style=flat-square&color=3b82f6)](LICENSE)
[![Android](https://img.shields.io/badge/Android-HyperOS%20%7C%20Xiaomi%2018%20Pro-ff6900?style=flat-square&logo=android&logoColor=white)](https://github.com/micv389/Rueckdisplay-Mod/releases)
[![Ohne Root](https://img.shields.io/badge/Root%20%26%20Shizuku-Nicht%20erforderlich-14b8a6?style=flat-square)](#installation--einrichtung)

Eigene Animationen, Videos, Bilder, HTML-Szenen sowie **lokale Server- & Web-Dashboards** auf dem Rückdisplay des **Xiaomi 18 Pro** und **Xiaomi 18 Pro Max** — **ohne Root, ohne Shizuku und ohne USB-Debugging.**

*Erweiterter Fork von [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT-Lizenz), gepflegt von **micv389**.*

</div>

> **Beta, Nutzung auf eigene Gefahr.** Inoffizielles Hobbyprojekt, nicht mit Xiaomi verbunden.
> **Hinweis zu Berechtigungen & Netzverkehr:** Anders als das Originalprojekt nutzt dieser Fork die `INTERNET`-Berechtigung (`usesCleartextTraffic="true"`), damit du lokale Server-IPs (z. B. `http://192.168.x.x:Port` für Home Assistant, ZimaOS, Grafana o. Ä.), Webadressen und den integrierten GitHub-Update-Check direkt in der App nutzen kannst.

![Drei Handys von hinten, auf jedem läuft ein anderer Hauptscreen](bilder/kopf.jpg)

---

## Inhaltsverzeichnis

- [Neu in Rückdisplay-Mod (Stand v1.30)](#neu-in-rückdisplay-mod-stand-v130)
- [Alle Funktionen im Überblick](#alle-funktionen-im-überblick)
- [Installation & Einrichtung](#installation--einrichtung)
- [Bedienung hinten (Gesten)](#bedienung-hinten-gesten)
- [Web- & Server-Manager im Detail](#web--server-manager-im-detail)
- [Uhr und Datum](#uhr-und-datum)
- [Eigene HTML-Szenen erstellen](#eigene-html-szenen-erstellen)
- [Was die App darf (Datenschutz & Rechte)](#was-die-app-darf-datenschutz--rechte)
- [Bekannte Grenzen](#bekannte-grenzen)
- [Selbst bauen & Musikkarte / Hinweise](#selbst-bauen--musikkarte--hinweise)
- [Credits & Lizenz](#credits--lizenz)

---

## Neu in Rückdisplay-Mod (Stand v1.30)

- **Eingebauter Web- & Server-Manager:** Lege beliebig viele lokale Server-IPs (`http://192.168.x.x:Port`) oder Webseiten direkt in der App an, bearbeite sie und zeige sie auf dem Rückdisplay an — inklusive **Auto-Zoom / CSS-Zoom**, **Auto-Reload**, **Kamera-Safe-Area** und individueller **Uhr-Position** (*Oben / Unten / Aus*).
- **Darstellungs-Optimierung für Webseiten:** Wähle pro URL zwischen **Sanft** (Scrollbalken ausblenden, Ränder straffen), **Fokus** (Kopf- und Fußzeilen ausblenden) oder **Aus** (Originalansicht).
- **Szenen-Verwaltung & Filter:** Filter-Leiste (*Alle* / *Web & Eigene* / *Animationen*), Schnellleiste (`+ Web / Server`, `+ Datei`, `+ Ordner`) und `×`-Button zum Entfernen oder Ausblenden (ausgeblendete Standard-Szenen lassen sich jederzeit im Zahnrad-Menü wiederherstellen).
- **Aufgeräumtes Zahnrad-Menü:** Bündelt Einstellungen, Musik & Hinweise (bei `musik`-Build), ausgeblendete Szenen, Sprache (DE/EN), Gesten-Übersicht, Update-Check und Diagnose-Protokoll.
- **HyperOS-Anti-Überdeckungs-Schutz:** Aktives Zurückholen des Rückdisplays, falls Xiaomis Standard-Uhr dazwischenfunkt (`onPause`/`onResume` + `Brain`), optionale Sperre für das versehentliche Hochwischen zu Xiaomi beim Scrollen sowie sauberes Verhalten am Sperrbildschirm (`setShowWhenLocked` / `setTurnScreenOn`).
- **Integrierter Update-Check & nahtlose App-Updates:** Automatische (alle 24 Stunden) und manuelle Prüfung auf neue GitHub-Releases mit wegdrückbarem Hinweis-Banner in der App, einmaliger Push-Benachrichtigung und direktem Release-Link. Dank festem Release-Signaturschlüssel lassen sich künftige Updates direkt drüberinstallieren, ohne dass Einstellungen verloren gehen.
- **Zusätzliche Offline-Szene & aufgeräumtes Branding:** Neue Offline-Szene `szenen/Countdown.html` (neben `szenen/Lavalampe.html`), saubere Versionsanzeige ohne doppelte Suffixe und dezenter App-Footer (`Rückdisplay-Mod · micv389 · v1.30`).

---

## Alle Funktionen im Überblick

- **12 interaktive Standard-Animationen**, die auf Antippen reagieren: *Fuchs, Galaxie, Nordlicht, Feuerwerk, Quallen, Schnee, Wal, Glühwürmchen, Meteore, Neon, Seide* und *Sterne* — plus `Lavalampe` & `Countdown`.
- **Eigene Medien & Ordner:** Videos, Bilder, GIFs und eigene HTML-Szenen — einzeln hinzufügen oder einen kompletten Ordner einbinden.
- **Eigene Web- & Server-Dashboards:** Lokale Smart-Home-Oberflächen, Server-Monitore oder beliebige Webseiten optimiert fürs Rückdisplay.
- **Uhr nach deinem Geschmack:** 12 Stile, eigene TTF/OTF/ZIP-Schriften, freie Farbwahl (inkl. Farben aus dem Hintergrund & Hex-Code), Größe, Datum und Position.
- **Global oder pro Szene:** Ein Design für alle Screens oder für jede Szene eine eigene Uhr-Einstellung.
- **Direkte Auswahl auf der Rückseite:** Langes Drücken hinten öffnet den Szenen-Wechsler mit Vorschaubildern.
- **Autostart & Zweisprachigkeit:** Startet nach einem Neustart automatisch neu; komplett auf **Deutsch** und **Englisch** umschaltbar.
- **Optional im Selbstbau:** [Musikkarte mit Cover & Steuerung sowie Hinweise](#musikkarte-und-hinweise) für Anrufe, Timer, Navigation und Nachrichten.

![Die App: Startseite, Auswahl der Hauptscreens, Schriften und freie Farbwahl](bilder/app.jpg)

---

## Installation & Einrichtung

1. Aktuelle signierte **`Rueckdisplay-Mod_v*.apk`** aus den [**GitHub Releases**](https://github.com/micv389/Rueckdisplay-Mod/releases) laden, installieren und öffnen.
2. **Dauerhaft einrichten** tippen und alle drei HyperOS-Berechtigungen erlauben (*Über anderen Apps einblenden*, *Fenster im Hintergrund öffnen* und *Autostart*). Andernfalls blendet HyperOS nach dem Ausschalten wieder Xiaomis Standard-Uhr ein.
3. In den Android-Einstellungen unter **Apps → Rückdisplay-Mod → Akku** die Option **Keine Beschränkungen** wählen.
4. Eine Szene wählen (oder über **+ Web / Server** eine Adresse hinterlegen) und **Auf Rückdisplay zeigen** tippen.

> **Updates:** Ab **v1.30** lassen sich neue Versionen einfach direkt über die bestehende App installieren — alle Szenen, URLs und Uhr-Einstellungen bleiben erhalten. Shizuku wird nicht benötigt.

> **Optionaler Profi-Tipp (Xiaomis Standard-Uhr dauerhaft ausblenden):** Wenn du möchtest, dass HyperOS niemals kurz seine eigene Uhr dazwischenschiebt, kannst du sie einmalig per PC-ADB oder Brevent für deinen Benutzer ausblenden (bleibt nach Neustarts erhalten, kein dauerhaftes Shizuku nötig):
> ```bash
> adb shell pm uninstall -k --user 0 com.xiaomi.subscreencenter
> # Jederzeit wiederherstellbar mit:
> adb shell pm install-existing --user 0 com.xiaomi.subscreencenter
> ```

---

## Bedienung hinten (Gesten)

| Geste | Wirkung |
| :--- | :--- |
| **Lange drücken** | Hauptscreen / Szene direkt hinten wechseln |
| **Tippen** | Interaktive Animation reagiert (oder Interaktion auf Webseiten) |
| **Doppelt tippen** | Rückdisplay aus- oder einschalten |
| **Seitlich wischen** | Kamera öffnen |
| **Nach oben wischen** | Standardmäßig gesperrt (verhindert ungewolltes Wegwischen beim Scrollen; über Benachrichtigung erreichbar und in den Einstellungen umschaltbar) |

---

## Web- & Server-Manager im Detail

Über **+ Web / Server** richtest du beliebig viele Dashboards oder Webseiten ein:

| Option | Beschreibung |
| :--- | :--- |
| **Titel & URL** | Freier Anzeigename und Zieladresse (`http://...` oder `https://...`, auch lokale LAN-IPs mit Port) |
| **Zoom / Skalierung** | **Auto-Zoom** (skaliert Seiten automatisch auf ~415 px Zielbreite) oder manueller Prozent-Zoom |
| **Optimierungsmodus** | **Sanft** (Scrollbalken aus, kompaktere Ränder), **Fokus** (blendet Header/Footer aus) oder **Aus** (Original) |
| **Auto-Reload** | Lädt Dashboards auf Wunsch automatisch in festen Intervallen neu |
| **Kamera-Safe-Area** | Hält den linken Bereich rund um die Kameralinsen frei, damit nichts verdeckt wird |
| **Uhr-Position** | Uhr über der Webseite **Oben**, **Unten** oder komplett **Aus** |

---

## Uhr und Datum

In der App unter **Uhr und Datum** oder per langem Druck auf eine Szene (**Uhr dafür anpassen**). Vorschau und Rückdisplay aktualisieren sich sofort live.

![Sechs Hauptscreens, jeder mit eigener Schrift und Farbe](bilder/uhr.jpg)

- **Für alle oder nur für einen:** Oben umschalten, ob Änderungen global oder nur für die aktive Szene gelten.
- **Eigene Schrift:** **Eigene Schrift** antippen und eine `.ttf`-, `.otf`- oder `.zip`-Datei (z. B. direkt von [Google Fonts](https://fonts.google.com)) laden. Größe und Datum passt die App automatisch an. Lange auf eine eigene Schrift drücken entfernt sie wieder.
- **Eigene Farbe:** Bunter Farbring für freie Farbwahl, automatisch erkannte Farben aus dem aktuellen Hintergrund sowie direktes Hex-Feld (z. B. `#FFD492`).
- **Passend zum Hintergrund:** Tönt die Schrift dezent passend zum Hintergrund hinter der Uhr und schaltet auf hellem Grund automatisch auf dunkle Schrift um (lokale Auswertung des eigenen Fensters, nichts wird gespeichert).

---

## Eigene HTML-Szenen erstellen

Lege eine eigenständige HTML-Datei in deinen gewählten Szenen-Ordner — fertige Beispiele findest du unter [`szenen/Lavalampe.html`](szenen/Lavalampe.html) und [`szenen/Countdown.html`](szenen/Countdown.html).

- **Auflösung:** `976 × 596 Pixel` (die Kameralinsen verdecken links ca. `300 px`).
- **Optionale Meta-Tags im `<head>`:**

```html
<title>Mein Titel</title>
<meta name="uhr" content="oben"> <!-- oben, unten oder aus -->
```

---

## Was die App darf (Datenschutz & Rechte)

- **Internet (`INTERNET` + Klartext für lokales LAN):** Ausschließlich für die von dir angelegten Web-/Server-URLs (z. B. lokale Heimnetz-IPs) sowie den GitHub-Update-Check. Keine Werbung, kein Tracking, keine Telemetrie.
- **Kein Benachrichtigungszugriff in den Standard-Releases:** Nur vorhanden, wenn du die App selbst mit `./build.sh musik` baust.
- **Drei HyperOS-Freigaben beim Einrichten:** *Über anderen Apps einblenden*, *Fenster im Hintergrund öffnen* und *Autostart* — damit holt `KeeperService.java` dein Rückdisplay zuverlässig zurück. Alle drei Rechte sind jederzeit widerrufbar.
- **Lokale Speicherung:** Eigene Medien, Schriften und Protokolle bleiben vollständig lokal auf dem Gerät.

---

## Bekannte Grenzen

- Kein Eintrag in Xiaomis offizieller System-Liste (dafür wäre Root erforderlich).
- Ohne ausgeblendete System-App (`com.xiaomi.subscreencenter`) kann beim Blick nach hinten kurz Xiaomis Standard-Uhr aufblitzen, während das Hauptdisplay aktiv ist; nach einem Neustart greift die Animation spätestens beim zweiten Entsperren.
- Künftige HyperOS-Systemupdates können das Verhalten des Rückdisplays jederzeit verändern.

---

## Selbst bauen & Musikkarte / Hinweise

Voraussetzungen unter Debian/Ubuntu:

```bash
sudo apt install default-jdk aapt dalvik-exchange zipalign apksigner libandroid-23-java zip
./build.sh && ./test.sh
```

Ohne eigene `key.jks` erzeugt `build.sh` automatisch einen lokalen Schlüssel (so gebaute APKs lassen sich nicht über die offiziellen Releases drüberinstallieren). Die eingebauten Szenen werden per `python3 scenes/build.py` aus `scenes/*.js` erzeugt, die Schriften per `fonts/build.py`.

### Musikkarte und Hinweise

```bash
./build.sh musik
```

Baut zusätzlich eine kompakte Karte über der Animation ein: Albumcover, Titel und Steuerungstasten für Spotify & andere Musik-Apps sowie einzeln abschaltbare Hinweise zu Anrufen, Timern, Navigation und neuen Nachrichten. In den Standard-Releases fehlt dieses Modul bewusst, da Android dafür die Berechtigung **Zugriff auf Mitteilungen** verlangt (was Play Protect bei Sideloading häufiger blockiert). Bei aktivierter Funktion wertet `Inbox.java` nur die eingeschalteten Kategorien live aus und speichert nichts.

---

## Credits & Lizenz

- **Fork & Erweiterungen:** [micv389/Rueckdisplay-Mod](https://github.com/micv389/Rueckdisplay-Mod)
- **Originalprojekt:** [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) — vielen Dank an die ursprünglichen Entwickler und Mitwirkenden!
- **Code-Lizenz:** [MIT](LICENSE)
- **Schriften:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · siehe auch [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt)
