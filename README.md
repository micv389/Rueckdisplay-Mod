# Rueckdisplay-Mod

[English version](README.en.md)

Fork von [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT-Lizenz) – angepasste Version fuer das Rueckdisplay des **Xiaomi 18 Pro und Xiaomi 18 Pro Max** mit eingebautem Web-/Server-Manager, aufgeraeumter Oberflaeche und Anti-Ueberdeckungs-Schutz fuer HyperOS.

> **Hinweis zu Berechtigungen & Netzverkehr:** Im Gegensatz zum Originalprojekt nutzt dieser Fork die `INTERNET`-Berechtigung (`usesCleartextTraffic="true"`), damit lokale Server-IPs (z. B. `http://192.168.x.x:Port`) und Webadressen direkt auf dem Rueckdisplay angezeigt werden koennen.
> **Beta, Nutzung auf eigene Gefahr.** Inoffizielles Hobbyprojekt, nicht mit Xiaomi verbunden.

## Was gegenueber dem Original geaendert wurde (Stand v1.28-Mod)
- **Web-/Server-Manager in der App:** Mehrere lokale Server-IPs oder Webadressen direkt anlegen, bearbeiten und entfernen (inkl. Auto-Zoom / CSS-`zoom`, Auto-Reload, Kamera-Safe-Area und Uhr-Position).
- **Darstellungs-Optimierung fuer Webseiten:** Modi *Sanft* (Scrollbalken aus, Raender gestrafft), *Fokus* (Kopf-/Fusszeilen ausblenden) und *Aus* (Original).
- **Szenen-Verwaltung & Filter:** Filter (*Alle* / *Web & Eigene* / *Animationen*), Schnellleiste (`+ Web / Server`, `+ Datei`, `+ Ordner`) und `×`-Aktion zum Ausblenden/Entfernen (ausgeblendete Standard-Szenen lassen sich im Menue wiederherstellen).
- **Zahnrad-Menue:** Einstellungen, Musik & Hinweise (falls mit `musik` gebaut), ausgeblendete Szenen, Sprache (DE/EN), Gesten und Protokoll gebuendelt.
- **HyperOS-Schutz:** Aktives Zurueckholen bei Ueberschreibung durch die Xiaomi-Uhr (`onPause`/`onResume` + `Brain`), optionale Sperre fuer das Wischen zu Xiaomi beim Scrollen sowie `setShowWhenLocked` / `setTurnScreenOn`.
- **Integrierter Update-Check:** Automatische (24 h) und manuelle Pruefung auf neue GitHub-Releases mit wegdrueckbarem Banner in der App, einmaliger Push-Benachrichtigung und direktem Release-Link.
- **Zusaetzliche Szene:** Offline-Szene `szenen/Countdown.html`.

## Installation & Einrichtung
1. Signierte APK aus den [Releases](https://github.com/micv389/Rueckdisplay-Mod/releases) laden, installieren und oeffnen.
2. **Dauerhaft einrichten** tippen und alle drei HyperOS-Punkte erlauben (*Ueber anderen Apps einblenden*, *Fenster im Hintergrund oeffnen*, *Autostart*).
3. In den Android-Einstellungen unter **Apps -> Rueckdisplay-Mod -> Akku** nach Moeglichkeit **Keine Beschraenkungen** waehlen.
4. Szene waehlen (oder ueber **+ Web / Server** eine Adresse hinterlegen) und **Auf Rueckdisplay zeigen** tippen.

## Bedienung hinten
| Geste | Wirkung |
|---|---|
| lange druecken | Hauptscreen waehlen |
| tippen | Animation reagiert |
| doppelt tippen | Display aus oder an |
| seitlich wischen | Kamera |
| nach oben wischen | Standardmaessig gesperrt (ueber Benachrichtigung erreichbar, umschaltbar) |

## Lizenzen & Hinweise
- Code-Basis: MIT License ([LICENSE](LICENSE)) – Dank an die urspruenglichen Mitwirkenden von [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay).
- Schriften: SIL Open Font License 1.1 (`assets/schriften/LIZENZ.txt`, `THIRD_PARTY_NOTICES.txt`).


> Aktueller Release-Stand: **v1.28** – Rueckdisplay-Mod v1.28 (29.12.2026)
