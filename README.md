# Rueckdisplay-Mod

[English version](README.en.md)

Fork von [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) (MIT-Lizenz) – erweiterte, **komplett Shizuku- und Root-freie** Rückdisplay-App für **Xiaomi 17 Pro, 17 Pro Max, 18 Pro und 18 Pro Max** mit dynamischer Display-/Cutout-Erkennung, eingebautem Web-/Server-Manager, Countdown- & Wetter-Szenen, erweiterter Uhr und HyperOS-Schutz.

> **Hinweis zu Berechtigungen & Netzverkehr:** Im Gegensatz zum Originalprojekt nutzt dieser Fork die `INTERNET`-Berechtigung (`usesCleartextTraffic="true"`), damit lokale Server-IPs (z. B. `http://192.168.x.x:Port`), Webadressen, Open-Meteo-Wetter und der GitHub-Update-Check direkt funktionieren – ganz ohne Shizuku, Root oder Zusatz-Apps.
> **Beta, Nutzung auf eigene Gefahr.** Inoffizielles Hobbyprojekt, nicht mit Xiaomi verbunden.

## Was gegenüber dem Original erweitert wurde (Stand v1.32)
- **Automatische Geräte- & Display-Erkennung (alle 4 Modelle):** Erkennt **Xiaomi 17 Pro, 17 Pro Max, 18 Pro und 18 Pro Max** automatisch über Display-Metriken, Kamera-Cutout und Modellkennung (`RearDevice`) und passt Karten-Seitenverhältnis, Web-Safe-Area, Picker, Uhr und HTML-Szenen dynamisch an (kein festes `976×596` mehr).
- **15 eingebaute Offline-/Live-Szenen inkl. Countdown & Wetter:** Neben den 12 Animationen jetzt fest integriert: voll responsive **Countdown-Szene** (mit eigenem **Countdown-Manager** direkt unter der Szene: Hinzufügen, Bearbeiten per Datums-/Uhrzeit-Picker, Jährlich-Schalter, 8 Farben, Sortieren `↑/↓`, Löschen), dynamische **Wetter-Szene** (Open-Meteo wahlweise per **manuellem Ortsnamen** oder optional per **automatischem Standort** über `ACCESS_COARSE_LOCATION`) sowie **Lavalampe**.
- **Erweiterte Uhr (3×3-Position, Sekunden, Akku & Wetter):** Randgenaues 3×3-Positionsraster, optionale Sekunden (nur im Wachzustand), Akku-Symbol mit Prozent & Ladeleistung, Wetter-Zeile unter dem Datum sowie ein kompaktes 5-Sekunden-Lade-Overlay beim Anstecken.
- **Frei belegbare 4-Wege-Wischgesten:** Links, Rechts, Hoch und Runter lassen sich im Menü frei belegen (*Kamera, Nächste/Vorherige Szene, Screen-Wechsler, Display abdunkeln/AOD, Xiaomi-Anzeige* oder *Aus*). 0,42 s gedrückt halten öffnet überall ohne WebView-Textauswahl den Screen-Wechsler.
- **Web-/Server-Manager in der App:** Mehrere lokale Server-IPs oder Webadressen direkt anlegen, bearbeiten und entfernen (inkl. Auto-Zoom, Sanft-/Fokus-Modus, Auto-Reload, dynamischer Kamera-Safe-Area und Uhr-Option).
- **Ruhezeit, Akku-Schutz & JSON-Backup:** Nacht-Ruhezeit (AOD komplett aus), Akku-Untergrenze für das gedimmte Display, automatischer Hintergrund-Update-Check alle 6 Stunden sowie JSON-Backup-Export & -Import per Zwischenablage.
- **HyperOS-Schutz:** Aktives Zurückholen bei Überschreibung durch die Xiaomi-Uhr (`onPause`/`onResume` + `Brain`) sowie `setShowWhenLocked` / `setTurnScreenOn`.

## Installation & Einrichtung
1. Signierte APK aus den [Releases](https://github.com/micv389/Rueckdisplay-Mod/releases) laden, installieren und öffnen.
2. **Dauerhaft einrichten** tippen und alle drei HyperOS-Punkte erlauben (*Über anderen Apps einblenden*, *Fenster im Hintergrund öffnen*, *Autostart*).
3. In den Android-Einstellungen unter **Apps → Rückdisplay-Mod → Akku** nach Möglichkeit **Keine Beschränkungen** wählen.
4. Szene wählen (oder über **+ Web / Server** eine Adresse hinterlegen) und **Auf Rückdisplay zeigen** tippen.

## Lizenzen & Hinweise
- **Code-Lizenz:** [MIT](LICENSE) – Dank an [Dustnator/rueckdisplay](https://github.com/Dustnator/rueckdisplay) und alle Mitwirkenden.
- **Schriften:** [SIL Open Font License 1.1](assets/schriften/LIZENZ.txt) · siehe auch [`THIRD_PARTY_NOTICES.txt`](THIRD_PARTY_NOTICES.txt).


> Aktueller Release-Stand: **v1.32** – Rueckdisplay-Mod v1.32 (30.12.2026)
