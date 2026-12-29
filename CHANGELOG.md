# Verlauf / Changelog

## v1.30 (29.12.2026)
- **Feste APK-Signierung per GitHub Secrets:** `.github/workflows/release-apk.yml` und `build.sh` unterstützen nun dieselben 4 einheitlichen Secrets wie Backdisplay (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) inkl. Keystore-Prüfung vor dem Build — damit lassen sich künftige Updates direkt drüberinstallieren, ohne die App vorher zu deinstallieren.

## v1.29 (29.12.2026)
- **Einheitliche Versionsnummer ohne doppeltes `-Mod`:** Versionsname in App, Manifest, Footer, Update-Check, README und Workflow auf klares `v1.29` bereinigt (Name bleibt `Rückdisplay-Mod`, Asset heißt konsistent `Rueckdisplay-Mod_v1.29.apk`).

## v1.28-Mod (29.12.2026)
- **Kompilier- & Workflow-Fix:** Unbeendeten Zeilenumbruch-String in `MainActivity.java` (`openUpdateSheet`) korrigiert, Lifecycle-Schutz (`isFinishing`/`isDestroyed`) im Update-Callback ergänzt und in `.github/workflows/release-apk.yml` sichergestellt, dass immer die fertig signierte `./Rueckdisplay.apk` (nie `out/base.apk`) als dynamisches Release-Asset `Rueckdisplay-Mod_v<Version>.apk` verpackt wird.

## v1.27-Mod (29.12.2026)
- **Integrierter Update-Check (`UpdateCheck.java`):** Automatische Pruefung alle 24 Stunden + manueller Check im Zahnrad-Menue, wegdrueckbares Top-Banner in der App sowie einmalige Android-Push-Benachrichtigung (inkl. *Release oeffnen*-Aktion).
- **App-Footer & Kennzeichnung:** Unten in der App und im Einstellungs-Menue steht nun dynamisch `Rückdisplay-Mod · micv389 · v1.27-Mod`.
- **Dynamischer GitHub-Workflow (`.github/workflows/release-apk.yml`):** Auf `actions/checkout@v5` und `actions/upload-artifact@v5` aktualisiert; erzeugt dynamisch `Rueckdisplay-Mod_v<Version>.apk` ohne doppelte Workflow-Laeufe.

## v1.26-Mod (29.12.2026)
- **GitHub-Actions-Build repariert (`.github/workflows/release-apk.yml`):** Installiert jetzt `dalvik-exchange`, erkennt `android.jar` unter `$ANDROID_HOME` und laedt die fertige APK zusaetzlich als Workflow-Artifact hoch.
- **Robusteres `build.sh`:** Automatischer Fallback auf `d8`, falls `dalvik-exchange` auf einem Build-System nicht installiert ist.
- **Dokumentation bereinigt:** Defekten `LICENSE`-Link in `README.md` und `README.en.md` korrigiert.

## v1.25-Mod (29.12.2026)
- **Benennung & Herkunft in der App:** Im Footer und Einstellungs-Menue steht jetzt *Rueckdisplay-Mod 1.25-Mod* inklusive Verweis auf den Fork-Ursprung (`Dustnator/rueckdisplay`, MIT-Lizenz), ohne „Pro“.

## v1.24 (29.12.2026)
- **Xiaomi-Uhr aktiv blocken (neu, Standard: ein):** Erkennt ueber `onPause()`/`onResume()` (Multi-Resume) sofort jedes Ueberschreiben durch HyperOS und holt das eigene Rueckdisplay innerhalb von ~220 ms zurueck.
- **Wischen zu Xiaomi sperren (neu, Standard: ein):** Verhindert versehentliches Zurueckspringen zur Xiaomi-Standarduhr beim Tippen und Scrollen von Webseiten; ueber die laufende Benachrichtigung weiterhin erreichbar.
- Beide Schutz-Schalter direkt unter *Zahnrad -> Anzeige & Verhalten* umschaltbar.
- Moderne `setShowWhenLocked()` / `setTurnScreenOn()`-Aufrufe ergaenzt.

## v1.23 (29.12.2026)
- **Echter Auto-Zoom (`Auto (Einpassen)`)** per CSS-`zoom` fuer responsive Webseiten (~415 px Zielbreite) auf dem kleinen Rueckdisplay.
- **Darstellungs-Modus pro Web-Eintrag:** `Sanft` (Scrollbalken aus, Raender gestrafft), `Fokus` (Kopf-/Fusszeilen ausgeblendet) und `Aus` (Original).
- **Web-Vorschaukachel gefixt:** Ueberlappender URL-Text im Vorschaubild entfernt, Globus sauber zentriert.

## v1.22 (29.12.2026)
- **Filter-Highlight gefixt:** Aktive Registerkarte (*Alle* / *Web & Eigene* / *Animationen*) wird sofort markiert und gespeichert.
- **Zahnrad-Menue bereinigt:** Doppelte Eintraege entfernt; kompakte 3er-Schnellleiste (`+ Web / Server` · `+ Datei` · `+ Ordner`) oberhalb der symmetrischen 2-Spalten-Galerie.
- Sichtbare Trennlinien in Einstellungs-Sheets (`#222226`) und sauberere WebView-Skalierung in der Vorschau.

## v1.21 (29.12.2026)
- Neutraler Web-/Server-Editor ohne fest codierte Server-IPs (mit Praefix-Chips `http://192.168.`, `http://`, `https://`).
- Ueberfluessige Vorlagen-Dateien entfernt.

## v1.20 (29.12.2026)
- **Eingebauter Web-/Server-Manager:** Beliebig viele lokale Server-IPs oder Webadressen direkt in der App anlegen, bearbeiten und loeschen (inkl. Zoom, Auto-Reload, Kamera-Safe-Area und Uhr-Position).
- **Szenen direkt aufraeumen:** Standard- und eigene Szenen per `x`-Button ausblenden bzw. entfernen; ausgeblendete Standard-Szenen lassen sich im Zahnrad-Menue wiederherstellen.
- **Neues Zahnrad-Menue oben rechts:** Anzeige & Verhalten, Musik & Hinweise, Ausgeblendete Szenen, Sprache, Gesten hinten und Protokoll & Diagnose.
- Offline-Szene `szenen/Countdown.html` beigelegt.
