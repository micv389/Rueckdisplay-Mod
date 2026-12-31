package de.rueckdisplay.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.widget.DatePicker;
import android.widget.TimePicker;
import java.util.Calendar;
import java.util.Locale;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Die App auf dem großen Display: oben das Handy von hinten und Zahnrad-Menü, darunter kompakte Hauptscreen-Auswahl
 * (Web/Server, Dateien, Ordner & Animationen) und die Uhr-Kachel – alles ohne doppelte Einträge.
 */
public class MainActivity extends Page {
    private static final int PICK = 7, FOLDER = 8, REQ_LOCATION = 2;
    static volatile String VERSION = "1.35";
    private static final List<String> LOOKS = Arrays.asList("fill", "cut", "player", "rot", "file", "web", "countdown", "weather");
    private static final int[] WEB_SCALES = {0, 50, 60, 70, 85, 100};
    private static final int[] WEB_RELOADS = {0, 15, 30, 60, 300};
    private static final String[] WEB_CLOCKS = {"aus", "oben", "unten"};
    private static final String[] WEB_OPTS = {"soft", "focus", "off"};

    static Runnable onScene; // hinten wurde ein anderer Hauptscreen gewählt
    private ScrollView all;
    private Phone phone;
    private FrameLayout gearBtn;
    private Choice filterChoice;
    private int filterMode = 0; // 0 = Alle, 1 = Web & Eigene, 2 = Animationen
    private LinearLayout setup, updateBanner, quickBar, gallery, sceneExtras;
    private UpdateCheck.State updateState;
    private TextView name, state, start, stop, busy, quickFolderBtn;
    private FrameLayout clock;
    private final Map<String, Card> cards = new LinkedHashMap<String, Card>();
    private String shown = "";
    private Scene now;
    private Sheet permits;
    private TextView activeLogView;
    private boolean asked;
    private boolean front, due;
    private final Runnable refresh = new Runnable() { public void run() { due = false; refresh(); }};
    private final Runnable soon = new Runnable() { public void run() { if (due) return; due = true; App.MAIN.postDelayed(refresh, 120); }};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!CrashActivity.report.isEmpty()) { startActivity(new Intent(this, CrashActivity.class)); finish(); return; }
        Scene.migrate(this);
        filterMode = Math.max(0, Math.min(2, App.prefs(this).getInt("filter", 0)));
        hero();

        head(t("Hauptscreen wählen", "Choose a scene"));
        String[] fNames = {t("Alle", "All"), t("Web & Eigene", "Web & Own"), t("Animationen", "Animations")};
        filterChoice = add(new Choice(this, fNames, fNames, new Choice.Pick() { public void at(int i) {
            setFilterMode(i);
        }}), 12);
        filterChoice.set(filterMode);

        quickBar = add(new LinearLayout(this), 10);
        quickBar.setOrientation(LinearLayout.HORIZONTAL);
        buildQuickBar();

        busy = text("");
        gallery = add(new LinearLayout(this), 12);
        gallery.setOrientation(LinearLayout.VERTICAL);
        text(t("Tippe auf × zum Entfernen/Ausblenden · Lang drücken für Uhr & Bearbeiten.",
               "Tap × to remove/hide · Long press for clock & edit."));

        sceneExtras = add(new LinearLayout(this), 12);
        sceneExtras.setOrientation(LinearLayout.VERTICAL);
        sceneExtras.setVisibility(View.GONE);

        head(t("Uhr und Datum", "Clock and date"));
        clock = add(new FrameLayout(this), 14);

        TextView foot = add(Ui.label(this, "Rückdisplay-Mod · micv389 · v" + VERSION + "\nFork von Dustnator/rueckdisplay (MIT)", 13, Ui.GRAY, Fonts.plain(this)), 32);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, 0, 0, dp(30));

        all = new ScrollView(this);
        all.addView(root);
        all.setOnScrollChangeListener(new View.OnScrollChangeListener() { public void onScrollChange(View v, int x, int y, int ox, int oy) { animate(); }});
        fill(all);
        UpdateCheck.ensureChannel(this);
        updateState = UpdateCheck.state(this);
        refreshUpdateBanner();
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        if (b == null) {
            Display r = App.rear(this);
            App.log("App-Version " + VERSION + " · Fork von Dustnator/rueckdisplay");
            App.log("Gerät: " + RearDevice.modelName() + " · " + RearDevice.widthPx(this) + "x" + RearDevice.heightPx(this) + " · Cutout " + RearDevice.cutoutCssPercent(this));
            App.log(r == null ? "Kein Rückdisplay gefunden" : "Rückdisplay: " + App.describe(r));
        }
    }

    private void setFilterMode(int mode) {
        int m = Math.max(0, Math.min(2, mode));
        filterMode = m;
        App.prefs(this).edit().putInt("filter", m).apply();
        if (filterChoice != null) filterChoice.set(m);
        shown = "";
        fillGallery();
    }

    private TextView quickActionBtn(String label, final Runnable r) {
        TextView tv = Ui.label(this, label, 13, Ui.TEXT, Fonts.bold(this));
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setMinHeight(dp(44));
        tv.setPadding(dp(8), dp(10), dp(8), dp(10));
        tv.setBackground(Ui.plate(Ui.TILE, dp(14)));
        tv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); }});
        Ui.press(tv);
        return tv;
    }

    private void buildQuickBar() {
        quickBar.removeAllViews();
        int gap = dp(8);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1.15f);
        p1.rightMargin = gap;
        quickBar.addView(quickActionBtn(t("+ Web / Server", "+ Web / Server"), new Runnable() { public void run() { openWebEditor(null); }}), p1);

        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, .85f);
        p2.rightMargin = gap;
        quickBar.addView(quickActionBtn(t("+ Datei", "+ File"), new Runnable() { public void run() { pick(); }}), p2);

        quickFolderBtn = quickActionBtn(t("Ordner", "Folder"), new Runnable() { public void run() { askFolder(); }});
        quickBar.addView(quickFolderBtn, new LinearLayout.LayoutParams(0, -2, 1f));
        updateQuickBar();
    }

    private void updateQuickBar() {
        if (quickBar == null) return;
        quickBar.setVisibility(filterMode == 2 ? View.GONE : View.VISIBLE);
        if (quickFolderBtn != null) {
            boolean dir = Folder.chosen(this);
            int n = dir ? Folder.scenes(this).size() : 0;
            quickFolderBtn.setText(dir ? (Folder.name(this) + " (" + n + ")") : t("+ Ordner", "+ Folder"));
        }
    }

    // Aufbau der Startseite

    private void hero() {
        FrameLayout f = new FrameLayout(this);
        phone = new Phone(this, false);
        phone.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { preview(); }});
        f.addView(phone, new FrameLayout.LayoutParams(-1, -2));

        int btnSz = dp(42);
        gearBtn = new FrameLayout(this);
        gearBtn.setBackground(Ui.plate(Ui.TILE, btnSz / 2));
        gearBtn.setContentDescription(t("Einstellungen & Menü", "Settings & Menu"));
        gearBtn.addView(new Icon(this, Icon.GEAR), new FrameLayout.LayoutParams(-1, -1));
        gearBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openSettingsMenu(); }});
        Ui.press(gearBtn);
        f.addView(gearBtn, new FrameLayout.LayoutParams(btnSz, btnSz, Gravity.TOP | Gravity.RIGHT));
        root.addView(f, new LinearLayout.LayoutParams(-1, -2));

        name = add(Ui.label(this, "", 32, Ui.TEXT, Fonts.title(this)), -26);
        name.setGravity(Gravity.CENTER);
        state = add(Ui.label(this, "", 15, Ui.GRAY, Fonts.plain(this)), 4);
        state.setGravity(Gravity.CENTER);
        LinearLayout two = add(new LinearLayout(this), 20);
        stop = Ui.pill(this, t("Stoppen", "Stop"), false, new Runnable() { public void run() {
            startService(new Intent(MainActivity.this, KeeperService.class).setAction(KeeperService.STOP));
            App.MAIN.postDelayed(refresh, 500);
        }});
        start = Ui.pill(this, "", true, new Runnable() { public void run() { show(); }});
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.rightMargin = dp(10);
        two.addView(stop, p);
        two.addView(start, new LinearLayout.LayoutParams(0, -2, 1));

        setup = tile();
        setup.setPadding(dp(20), dp(20), dp(20), dp(20));
        setup.addView(Ui.label(this, t("Noch ein Schritt", "One more step"), 20, Ui.TEXT, Fonts.title(this)));
        TextView why = Ui.label(this, t("Erlaube drei Dinge, dann ist dein Hauptscreen auch nach dem Ausschalten von selbst wieder da.",
                "Allow three things and your scene comes back by itself, even after the display turns off."), 15, Ui.GRAY, Fonts.plain(this));
        why.setPadding(0, dp(6), 0, dp(16));
        setup.addView(why);
        setup.addView(Ui.pill(this, t("Dauerhaft einrichten", "Set up permanently"), true, new Runnable() { public void run() { onSetup(); }}), new LinearLayout.LayoutParams(-1, -2));

        updateBanner = new LinearLayout(this);
        updateBanner.setOrientation(LinearLayout.VERTICAL);
        updateBanner.setBackground(Ui.plate(0xFF13263F, dp(20)));
        updateBanner.setPadding(dp(18), dp(14), dp(18), dp(14));
        updateBanner.setVisibility(View.GONE);
        add(updateBanner, 14);
    }

    private void refreshUpdateBanner() {
        if (updateBanner == null) return;
        final UpdateCheck.State st = updateState != null ? updateState : UpdateCheck.state(this);
        if (!st.hasNewer() || st.isDismissed() || st.release == null) {
            updateBanner.setVisibility(View.GONE);
            return;
        }
        final UpdateCheck.Release rel = st.release;
        updateBanner.removeAllViews();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.label(this,
                t("Neue Version verfügbar: ", "New version available: ") + UpdateCheck.displayTag(rel.tag),
                16, Ui.TEXT, Fonts.bold(this));
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView closeX = Ui.label(this, "×", 20, Ui.GRAY, Fonts.bold(this));
        closeX.setPadding(dp(10), dp(2), dp(4), dp(2));
        closeX.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            UpdateCheck.dismiss(MainActivity.this, rel.tag);
            updateState = UpdateCheck.state(MainActivity.this);
            refreshUpdateBanner();
        }});
        top.addView(closeX, new LinearLayout.LayoutParams(-2, -2));
        updateBanner.addView(top, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = Ui.label(this,
                t("Installiert: v" + VERSION + " · Einmal wegdrückbar.", "Installed: v" + VERSION + " · Dismissible."),
                13, Ui.GRAY, Fonts.plain(this));
        sub.setPadding(0, dp(4), 0, dp(12));
        updateBanner.addView(sub, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1);
        p1.rightMargin = dp(8);
        String updBtnLbl = (rel.apkUrl != null && !rel.apkUrl.isEmpty())
                ? t("Jetzt direkt updaten", "Update now")
                : t("Release öffnen", "View release");
        btns.addView(Ui.pill(this, updBtnLbl, true, new Runnable() { public void run() {
            startDirectUpdate(rel);
        }}), p1);
        btns.addView(Ui.pill(this, t("Ausblenden", "Dismiss"), false, new Runnable() { public void run() {
            UpdateCheck.dismiss(MainActivity.this, rel.tag);
            updateState = UpdateCheck.state(MainActivity.this);
            refreshUpdateBanner();
        }}), new LinearLayout.LayoutParams(0, -2, 1));
        updateBanner.addView(btns, new LinearLayout.LayoutParams(-1, -2));
        updateBanner.setVisibility(View.VISIBLE);
    }

    private java.io.File pendingInstallApkFile;

    private void startDirectUpdate(final UpdateCheck.Release rel) {
        if (rel == null) return;
        if (rel.apkUrl == null || rel.apkUrl.isEmpty()) {
            openReleaseUrl(rel.url);
            return;
        }
        startDirectApkUrl(rel.apkUrl, rel.tag, rel.url);
    }

    private void startDirectApkUrl(final String apkUrl, final String tag, final String fallbackUrl) {
        Toast.makeText(this, t("Lade Update herunter…", "Downloading update…"), Toast.LENGTH_SHORT).show();
        UpdateCheck.downloadApk(this, apkUrl, tag, new UpdateCheck.DownloadCallback() {
            @Override public void onProgress(int pct, String text) {
                if (pct == 25 || pct == 60 || pct == 90) {
                    Toast.makeText(MainActivity.this, text, Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onReady(java.io.File apkFile) {
                if (isFinishing() || isDestroyed()) return;
                if (!UpdateCheck.canInstallPackages(MainActivity.this)) {
                    pendingInstallApkFile = apkFile;
                    Toast.makeText(MainActivity.this,
                            t("Bitte einmalig „Aus dieser Quelle zulassen“ aktivieren", "Please allow installing from this source once"),
                            Toast.LENGTH_LONG).show();
                    try {
                        Intent perm = new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName()));
                        startActivityForResult(perm, 9401);
                    } catch (Throwable ignored) {
                        launchApkFile(apkFile);
                    }
                    return;
                }
                launchApkFile(apkFile);
            }
            @Override public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(MainActivity.this, t("Update-Download fehlgeschlagen: ", "Update download failed: ") + message, Toast.LENGTH_LONG).show();
                if (fallbackUrl != null && !fallbackUrl.isEmpty()) openReleaseUrl(fallbackUrl);
            }
        });
    }

    private void launchApkFile(java.io.File apkFile) {
        try {
            startActivity(UpdateCheck.installIntent(this, apkFile));
        } catch (Throwable t) {
            Toast.makeText(this, t("Installer konnte nicht geöffnet werden", "Could not open installer"), Toast.LENGTH_LONG).show();
        }
    }

    private void handleUpdateIntent(Intent intent) {
        if (intent == null) return;
        String url = intent.getStringExtra(UpdateCheck.EXTRA_AUTO_APK_URL);
        String tag = intent.getStringExtra(UpdateCheck.EXTRA_AUTO_APK_TAG);
        if (url != null && url.startsWith("https://")) {
            intent.removeExtra(UpdateCheck.EXTRA_AUTO_APK_URL);
            startDirectApkUrl(url, tag != null ? tag : "", "");
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleUpdateIntent(intent);
    }

    private void openReleaseUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, t("Kein Browser verfügbar", "No browser available"), Toast.LENGTH_SHORT).show();
        }
    }

    private void checkUpdates(boolean force, final Runnable after) {
        UpdateCheck.check(this, force, new UpdateCheck.Callback() { public void onResult(UpdateCheck.State st) {
            if (isFinishing() || isDestroyed()) return;
            updateState = st;
            refreshUpdateBanner();
            if (after != null) after.run();
        }});
    }

    @Override void inset(int top) {
        phone.space(top + dp(44));
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) gearBtn.getLayoutParams();
        p.setMargins(0, top + dp(6), dp(SIDE), 0);
        gearBtn.setLayoutParams(p);
    }

    private void preview() { startActivity(new Intent(this, PreviewActivity.class)); }

    private void speak(boolean german) {
        String s = Lang.choice(german);
        App.prefs(this).edit().putString("lang", s).apply();
        Lang.use(s);
        App.log("Sprache: " + (german ? "Deutsch" : "Englisch"));
        RearActivity.restyle();
        KeeperService.relabel();
        recreate();
    }

    // =========================================================================
    // ZAHNRAD-MENÜ (aufgeräumt, ohne doppelte Funktionen der Startseite)
    // =========================================================================
    private void openSettingsMenu() {
        List<Scene> hid = Scene.hiddenBuiltins(this);
        UpdateCheck.State st = updateState != null ? updateState : UpdateCheck.state(this);
        String sub = "Rückdisplay-Mod · v" + VERSION + " · " + RearDevice.modelName()
                + " (" + RearDevice.widthPx(this) + "×" + RearDevice.heightPx(this) + ")";
        Sheet q = new Sheet(this, t("Einstellungen", "Settings"), sub);
        String updLabel = st.hasNewer() && st.release != null
                ? t("Update verfügbar: ", "Update available: ") + UpdateCheck.displayTag(st.release.tag) + "  ›"
                : t("Nach Updates suchen", "Check for updates") + "  ›";
        q.row(updLabel, st.hasNewer() ? Ui.GREEN : Ui.TEXT, false, new Runnable() { public void run() { openUpdateSheet(false); }});
        q.row(t("Anzeige, Ruhezeit & Akku", "Display, quiet hours & battery") + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openDisplaySettings(); }});
        q.row(t("Gesten hinten anpassen", "Configure rear gestures") + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openGesturesSheet(); }});
        String wSub = WeatherStore.configured(this)
                ? (" (" + (WeatherStore.autoActive(this) ? t("Auto · ", "Auto · ") : "") + WeatherStore.cityLabel(this) + ")")
                : "";
        q.row(t("Wetter & Standort", "Weather & location") + wSub + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openWeatherSheet(); }});
        q.row(t("Countdown-Termine", "Countdown events") + " (" + CountdownStore.list(this).size() + ")  ›", Ui.TEXT, false, new Runnable() { public void run() { openCountdownsSheet(); }});
        if (Inbox.built(this)) {
            q.row(t("Musik & Hinweise", "Music & notices") + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openMusicSettings(); }});
        }
        if (!hid.isEmpty()) {
            q.row(t("Ausgeblendete Szenen (", "Hidden scenes (") + hid.size() + ")  ›", Ui.TEXT, false, new Runnable() { public void run() { openHiddenScenes(); }});
        }
        q.row(t("Backup exportieren / importieren", "Export / import backup (JSON)") + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openBackupSheet(); }});
        q.row(t("Sprache: ", "Language: ") + (Lang.german() ? "Deutsch  ›" : "English  ›"), Ui.TEXT, false, new Runnable() { public void run() { speak(!Lang.german()); }});
        q.row(t("Protokoll & Diagnose", "Log & diagnostics") + "  ›", Ui.TEXT, false, new Runnable() { public void run() { openLogSheet(); }});
        ask(q.button(t("Schließen", "Close"), false, null));
    }

    private LinearLayout sheetTile() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Ui.plate(0xFF222226, dp(16)));
        return l;
    }

    private void openUpdateSheet(boolean autoCheck) {
        UpdateCheck.State st = updateState != null ? updateState : UpdateCheck.state(this);
        String summary;
        if (UpdateCheck.isChecking()) {
            summary = t("Suche nach Updates auf GitHub…", "Checking GitHub Releases…");
        } else if (st.error != null) {
            summary = t("Prüfung fehlgeschlagen: ", "Check failed: ") + st.error;
        } else if (st.hasNewer() && st.release != null) {
            String notes = UpdateCheck.plain(st.release.notes);
            if (notes.length() > 260) notes = notes.substring(0, 260) + "…";
            summary = t("Neue Version ", "New version ") + UpdateCheck.displayTag(st.release.tag)
                    + t(" verfügbar (installiert: v" + VERSION + ").", " available (installed: v" + VERSION + ").")
                    + (notes.isEmpty() ? "" : "\n\n" + notes);
        } else if (st.release != null || st.checked) {
            String latest = st.release != null ? UpdateCheck.displayTag(st.release.tag) : ("v" + VERSION);
            summary = t("Du bist auf dem neuesten Stand (" + latest + ").", "You're up to date (" + latest + ").");
        } else {
            summary = t("Installiert: v" + VERSION + " · Prüfe GitHub Releases auf neue Versionen.",
                    "Installed: v" + VERSION + " · Check GitHub Releases for updates.");
        }
        Sheet q = new Sheet(this, t("Updates", "Updates"), summary);
        if (st.hasNewer() && st.release != null) {
            final UpdateCheck.Release rel = st.release;
            if (rel.apkUrl != null && !rel.apkUrl.isEmpty()) {
                q.button(t("Jetzt direkt updaten", "Update now"), true, new Runnable() { public void run() { startDirectUpdate(rel); }});
                q.row(t("GitHub Release im Browser öffnen", "Open GitHub Release in browser"), Ui.GRAY, false, new Runnable() { public void run() { openReleaseUrl(rel.url); }});
            } else {
                q.button(t("Release öffnen", "View release"), true, new Runnable() { public void run() { openReleaseUrl(rel.url); }});
            }
            if (!st.isDismissed()) {
                q.row(t("Hinweis für diese Version ausblenden", "Dismiss banner for this version"), Ui.GRAY, false, new Runnable() { public void run() {
                    UpdateCheck.dismiss(MainActivity.this, rel.tag);
                    updateState = UpdateCheck.state(MainActivity.this);
                    refreshUpdateBanner();
                }});
            }
        }
        q.row(t("Jetzt nach Updates suchen", "Check for updates now"), Ui.TEXT, false, new Runnable() { public void run() {
            Toast.makeText(MainActivity.this, t("Suche nach Updates…", "Checking for updates…"), Toast.LENGTH_SHORT).show();
            checkUpdates(true, new Runnable() { public void run() { openUpdateSheet(false); }});
        }});
        ask(q.button(t("Schließen", "Close"), false, null));
        if (autoCheck) {
            checkUpdates(true, new Runnable() { public void run() { openUpdateSheet(false); }});
        }
    }

    private void openDisplaySettings() {
        Sheet q = new Sheet(this, t("Anzeige & Verhalten", "Display & behavior"), null);
        LinearLayout l = sheetTile();
        check(l, t("Xiaomi-Uhr aktiv blocken", "Block Xiaomi watchface"), t("Holt deinen Screen sofort zurück, falls HyperOS ihn überdeckt", "Immediately reclaims the rear display if HyperOS overrides it"), "pin", true);
        check(l, t("Wischen zu Xiaomi sperren", "Block swipe to Xiaomi"), t("Verhindert versehentliches Zurückspringen beim Tippen & Scrollen", "Prevents accidental exit while tapping or scrolling"), "lock_xiaomi", true);
        check(l, t("Rückdisplay anlassen", "Keep the rear display on"), t("Braucht mehr Akku", "Uses more battery"), "lit", false);
        check(l, t("Von selbst starten", "Start by itself"), t("Nach einem Neustart des Handys", "After the phone restarts"), "auto", true);
        check(l, t("Bildschirm füllen", "Fill the screen"), t("Sonst mit Rand", "Otherwise with borders"), "fill", true);
        check(l, t("Kamerabereich aussparen", "Keep the camera area clear"), null, "cut", false);
        check(l, t("Anderer Videoplayer", "Other video player"), t("Falls Videos schwarz bleiben", "If videos stay black"), "player", false);
        final TextView[] rotRef = new TextView[1];
        rotRef[0] = row(l, t("Drehen", "Rotate"), null, new Runnable() { public void run() {
            App.prefs(MainActivity.this).edit().putInt("rot", (App.rotation(MainActivity.this) + 90) % 360).apply();
            if (rotRef[0] != null) rotRef[0].setText(App.rotation(MainActivity.this) + "°  ›");
            changed("rot");
        }});
        rotRef[0].setText(App.rotation(this) + "°  ›");
        check(l, t("Lade-Anzeige beim Anstecken", "Charging pill when plugged in"), t("Zeigt kurz Akkustand & Ladeleistung (Watt)", "Briefly shows battery level & wattage"), "charge_overlay", true);
        q.add(l, 14);

        LinearLayout qTile = sheetTile();
        check(qTile, t("Ruhezeit (AOD nachts aus)", "Quiet hours (AOD off at night)"), t("Blendet die gedimmte Uhr im Zeitraum komplett aus", "Keeps dimmed rear screen completely black during quiet hours"), "quiet_on", false);
        final TextView[] qStartRef = new TextView[1];
        qStartRef[0] = row(qTile, t("Ruhezeit Beginn", "Quiet hours start"), null, new Runnable() { public void run() {
            int cur = App.quietStartMin(MainActivity.this);
            new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                @Override public void onTimeSet(TimePicker view, int h, int m) {
                    int v = h * 60 + m;
                    App.prefs(MainActivity.this).edit().putInt("quiet_start", v).apply();
                    if (qStartRef[0] != null) qStartRef[0].setText(RearDevice.formatMinutes(v) + "  ›");
                    changed("quiet");
                }
            }, cur / 60, cur % 60, true).show();
        }});
        qStartRef[0].setText(RearDevice.formatMinutes(App.quietStartMin(this)) + "  ›");

        final TextView[] qEndRef = new TextView[1];
        qEndRef[0] = row(qTile, t("Ruhezeit Ende", "Quiet hours end"), null, new Runnable() { public void run() {
            int cur = App.quietEndMin(MainActivity.this);
            new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                @Override public void onTimeSet(TimePicker view, int h, int m) {
                    int v = h * 60 + m;
                    App.prefs(MainActivity.this).edit().putInt("quiet_end", v).apply();
                    if (qEndRef[0] != null) qEndRef[0].setText(RearDevice.formatMinutes(v) + "  ›");
                    changed("quiet");
                }
            }, cur / 60, cur % 60, true).show();
        }});
        qEndRef[0].setText(RearDevice.formatMinutes(App.quietEndMin(this)) + "  ›");

        final int[] lowLimits = {0, 10, 15, 20, 25};
        final TextView[] lowRef = new TextView[1];
        lowRef[0] = row(qTile, t("Akku-Untergrenze (AOD aus)", "Low-battery AOD cutoff"), t("Schaltet gedimmte Uhr unter dem Limit ab", "Turns off dimmed clock below threshold"), new Runnable() { public void run() {
            int cur = App.lowBattLimit(MainActivity.this);
            int idx = findIdx(lowLimits, cur, 0);
            int next = lowLimits[(idx + 1) % lowLimits.length];
            App.prefs(MainActivity.this).edit().putInt("low_batt", next).apply();
            if (lowRef[0] != null) lowRef[0].setText((next <= 0 ? t("Aus", "Off") : (next + " %")) + "  ›");
            changed("low_batt");
        }});
        int curLow = App.lowBattLimit(this);
        lowRef[0].setText((curLow <= 0 ? t("Aus", "Off") : (curLow + " %")) + "  ›");
        q.add(qTile, 12);

        ask(q.button(t("Fertig", "Done"), true, null));
    }

    private void openMusicSettings() {
        boolean listens = Inbox.allowed(this);
        String desc = listens
                ? t("Läuft Musik, erscheint hinten eine Karte mit Cover und Tasten. Antippen vergrößert sie.",
                    "While music is playing, a card with cover and controls appears on the back. Tap it to enlarge it.")
                : t("Zeigt über der Animation Musik, Anrufe, Timer, Navigation und neue Nachrichten. Dafür wird Zugriff auf Mitteilungen benötigt.",
                    "Shows music, calls, timers, navigation and new messages on top of the animation. Requires notification access.");
        Sheet q = new Sheet(this, t("Musik & Hinweise", "Music & notices"), desc);
        if (!listens) {
            q.add(Ui.pill(this, t("Zugriff erlauben", "Allow access"), true, new Runnable() { public void run() { onInbox(); }}), 14);
        }
        LinearLayout l = sheetTile();
        check(l, t("Musik zeigen und steuern", "Show and control music"), null, "music", true);
        check(l, t("Anrufe, Timer und Navigation", "Calls, timers and navigation"), null, "live", true);
        check(l, t("Neue Nachrichten kurz zeigen", "Briefly show new messages"), t("Nur App und Absender", "App and sender only"), "messages", true);
        check(l, t("Auch den Text der Nachrichten", "Also show the message text"), t("Hinten kann jeder mitlesen", "Anyone can read along on the back"), "messagetext", false);
        q.add(l, 16);
        ask(q.button(t("Fertig", "Done"), false, null));
    }

    private void openHiddenScenes() {
        List<Scene> hid = Scene.hiddenBuiltins(this);
        Sheet q = new Sheet(this, t("Ausgeblendete Szenen", "Hidden scenes"),
                t("Tippe auf eine Szene, um sie wieder in der Auswahl einzublenden.", "Tap a scene to restore it to the selection."));
        for (final Scene s : hid) {
            q.row("+  " + s.title(), Ui.TEXT, false, new Runnable() { public void run() {
                Scene.unhideBuiltin(MainActivity.this, s.id);
                shown = "";
                fillGallery();
                Toast.makeText(MainActivity.this, s.title() + t(" wiederhergestellt", " restored"), Toast.LENGTH_SHORT).show();
            }});
        }
        if (hid.size() > 1) {
            q.button(t("Alle wiederherstellen", "Restore all"), true, new Runnable() { public void run() {
                Scene.unhideAllBuiltins(MainActivity.this);
                shown = "";
                fillGallery();
                Toast.makeText(MainActivity.this, t("Alle Standard-Szenen wiederhergestellt", "All built-in scenes restored"), Toast.LENGTH_SHORT).show();
            }});
        }
        ask(q.button(t("Schließen", "Close"), false, null));
    }

    private static final String[] GESTURE_CHOICES = {
        App.G_CAMERA, App.G_NEXT, App.G_PREV, App.G_PICKER, App.G_SLEEP, App.G_XIAOMI, App.G_NONE
    };

    private String gestureName(String act) {
        if (App.G_CAMERA.equals(act)) return t("Kamera öffnen", "Open camera");
        if (App.G_NEXT.equals(act)) return t("Nächste Szene", "Next scene");
        if (App.G_PREV.equals(act)) return t("Vorherige Szene", "Previous scene");
        if (App.G_PICKER.equals(act)) return t("Screen-Wechsler", "Scene switcher");
        if (App.G_SLEEP.equals(act)) return t("Display abdunkeln (AOD)", "Dim display (AOD)");
        if (App.G_XIAOMI.equals(act)) return t("Xiaomi-Anzeige", "Xiaomi's screen");
        return t("Aus", "Off");
    }

    private void openGesturesSheet() {
        Sheet q = new Sheet(this, t("Gesten hinten", "Rear gestures"),
                t("Tippe auf eine Wischrichtung, um die Aktion zu ändern. Langes Drücken (0,4 s) öffnet immer den Screen-Wechsler.",
                  "Tap a swipe direction to change its action. Long press (0.4s) always opens the scene switcher."));
        LinearLayout l = sheetTile();
        gestureRow(l, t("Nach rechts wischen", "Swipe right"), "g_right", App.gestureRight(this));
        gestureRow(l, t("Nach links wischen", "Swipe left"), "g_left", App.gestureLeft(this));
        gestureRow(l, t("Nach oben wischen", "Swipe up"), "g_up", App.gestureUp(this));
        gestureRow(l, t("Nach unten wischen", "Swipe down"), "g_down", App.gestureDown(this));
        q.add(l, 14);
        LinearLayout info = sheetTile();
        gesture(info, t("Lange drücken (0,4 s)", "Long press (0.4s)"), t("Screen-Wechsler", "Scene switcher"));
        gesture(info, t("Doppelt tippen", "Double tap"), t("Display aus oder an", "Display off or on"));
        if (Inbox.built(this)) gesture(info, t("Musikkarte antippen", "Tap music card"), t("Große Steuerung", "Large controls"));
        q.add(info, 12);
        ask(q.button(t("Fertig", "Done"), true, null));
    }

    private void gestureRow(LinearLayout l, String title, final String prefKey, String curAct) {
        final String[] cur = { curAct };
        final TextView[] valRef = new TextView[1];
        valRef[0] = row(l, title, null, new Runnable() { public void run() {
            int idx = findIdx(GESTURE_CHOICES, cur[0], 0);
            String next = GESTURE_CHOICES[(idx + 1) % GESTURE_CHOICES.length];
            cur[0] = next;
            App.prefs(MainActivity.this).edit().putString(prefKey, next).apply();
            if (valRef[0] != null) valRef[0].setText(gestureName(next) + "  ›");
        }});
        valRef[0].setText(gestureName(curAct) + "  ›");
    }
    private void gesture(LinearLayout l, String what, String effect) { row(l, what, null, Ui.label(this, effect, 14, Ui.GRAY, Fonts.plain(this)), null); }

    // =========================================================================
    // WETTER & STANDORT (Manueller Ort ODER optionaler automatischer Standort)
    // =========================================================================
    private void fetchWeatherWithToast(final String loadingMsg, final String okPrefix) {
        Toast.makeText(MainActivity.this, loadingMsg, Toast.LENGTH_SHORT).show();
        WeatherStore.refresh(MainActivity.this, true, true, new WeatherStore.Done() {
            @Override public void result(boolean ok, String msg) {
                phone.refreshEnv();
                phone.restyle();
                fillSceneExtras();
                Toast.makeText(MainActivity.this,
                        ok ? (okPrefix + WeatherStore.summary(MainActivity.this)) : msg,
                        ok ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openWeatherSheet() {
        final boolean hasLocPerm = WeatherStore.hasLocationPermission(this);
        final boolean[] autoMode = { WeatherStore.useDeviceLocation(this) };

        String curSummary = WeatherStore.hasFreshData(this)
                ? (t("Aktuell: ", "Current: ") + WeatherStore.summary(this)
                    + (WeatherStore.autoActive(this) ? t(" (Auto-Standort)", " (Auto location)") : t(" (Manuell)", " (Manual)")))
                : t("Wähle zwischen manuellem Ortsnamen oder optionalem automatischen Handy-Standort (ungefähre Position, ohne GPS-Zwang).",
                    "Choose a manual city name or optional automatic device location (coarse position only, no GPS required).");

        final Sheet q = new Sheet(this, t("Wetter & Standort", "Weather & location"), curSummary);

        final LinearLayout manualBox = new LinearLayout(this);
        manualBox.setOrientation(LinearLayout.VERTICAL);
        final EditText inpCity = styledInput(t("Ort (z. B. Neuenhaus, Berlin)", "City (e.g. Berlin, London)"), WeatherStore.manualCityLabel(this), false);
        manualBox.addView(Ui.label(this, t("Ort", "City"), 13, Ui.GRAY, Fonts.bold(this)));
        LinearLayout.LayoutParams ipLp = new LinearLayout.LayoutParams(-1, -2);
        ipLp.topMargin = dp(6);
        manualBox.addView(inpCity, ipLp);

        final LinearLayout autoBox = new LinearLayout(this);
        autoBox.setOrientation(LinearLayout.VERTICAL);
        autoBox.setBackground(Ui.plate(Ui.LINE, dp(14)));
        autoBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        String autoStatus = hasLocPerm
                ? (WeatherStore.autoCityLabel(this).length() > 0
                    ? t("Standort-Freigabe aktiv · Erkannter Ort: ", "Location access granted · Detected: ") + WeatherStore.autoCityLabel(this)
                    : t("Standort-Freigabe aktiv · Bereit zum Abrufen des lokalen Wetters.", "Location access granted · Ready to fetch local weather."))
                : t("Optional: Die App fragt nur den ungefähren Handy-Standort (Stadt-Genauigkeit) für Open-Meteo ab.",
                    "Optional: Requests approximate location (city-level only) for Open-Meteo weather.");
        autoBox.addView(Ui.label(this,
                hasLocPerm ? t("Automatischer Standort bereit", "Automatic location ready")
                        : t("Standort-Freigabe optional", "Location access optional"),
                14, hasLocPerm ? Ui.GREEN : Ui.TEXT, Fonts.bold(this)));
        TextView autoInfo = Ui.label(this, autoStatus, 13, Ui.GRAY, Fonts.plain(this));
        LinearLayout.LayoutParams aiLp = new LinearLayout.LayoutParams(-1, -2);
        aiLp.topMargin = dp(4);
        autoBox.addView(autoInfo, aiLp);

        final TextView primaryBtn = Ui.pill(this, "", true, new Runnable() { public void run() {}});
        final String[] modeNames = { t("Manuell", "Manual"), t("Auto-Standort", "Auto location") };
        final Choice[] choiceRef = new Choice[1];
        final Runnable syncModeUi = new Runnable() { public void run() {
            boolean isAuto = autoMode[0];
            if (choiceRef[0] != null) choiceRef[0].set(isAuto ? 1 : 0);
            manualBox.setVisibility(isAuto ? View.GONE : View.VISIBLE);
            autoBox.setVisibility(isAuto ? View.VISIBLE : View.GONE);
            if (isAuto) {
                primaryBtn.setText(hasLocPerm
                        ? t("Standort & Wetter laden", "Refresh location & weather")
                        : t("Standort freigeben & laden", "Allow location & load"));
            } else {
                primaryBtn.setText(t("Ort speichern & laden", "Save & load city"));
            }
        }};
        choiceRef[0] = new Choice(this, modeNames, modeNames, new Choice.Pick() { public void at(int i) {
            autoMode[0] = (i == 1);
            syncModeUi.run();
        }});
        q.add(choiceRef[0], 12);
        q.add(manualBox, 12);
        q.add(autoBox, 12);
        syncModeUi.run();

        final int rUnit = q.rowCount();
        q.row(t("Einheit: ", "Unit: ") + (WeatherStore.isFahrenheit(this) ? "°F" : "°C"), Ui.TEXT, true, new Runnable() { public void run() {
            boolean nextF = !WeatherStore.isFahrenheit(MainActivity.this);
            WeatherStore.setFahrenheit(MainActivity.this, nextF);
            q.rename(rUnit, t("Einheit: ", "Unit: ") + (nextF ? "°F" : "°C"));
            phone.refreshEnv();
            phone.restyle();
            RearActivity.refreshEnv();
            RearActivity.restyle();
        }});

        if (WeatherStore.configured(this)) {
            q.row(t("Wetter jetzt aktualisieren", "Refresh weather now"), Ui.TEXT, false, new Runnable() { public void run() {
                fetchWeatherWithToast(t("Lade Wetter…", "Loading weather…"), t("Aktualisiert: ", "Updated: "));
            }});
        }

        primaryBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (autoMode[0]) {
                q.close();
                if (WeatherStore.hasLocationPermission(MainActivity.this)) {
                    WeatherStore.setUseDeviceLocation(MainActivity.this, true);
                    fetchWeatherWithToast(t("Suche Standort & Wetter…", "Fetching location & weather…"), t("Wetter geladen: ", "Weather loaded: "));
                } else {
                    requestPermissions(new String[]{ WeatherStore.PERM_LOCATION }, REQ_LOCATION);
                }
            } else {
                String city = inpCity.getText().toString().trim();
                if (city.length() == 0) {
                    Toast.makeText(MainActivity.this, t("Bitte einen Ort eingeben", "Please enter a city"), Toast.LENGTH_SHORT).show();
                    return;
                }
                q.close();
                Toast.makeText(MainActivity.this, t("Suche Ort…", "Looking up city…"), Toast.LENGTH_SHORT).show();
                WeatherStore.searchAndSave(MainActivity.this, city, new WeatherStore.Done() {
                    @Override public void result(boolean ok, String msg) {
                        phone.refreshEnv();
                        phone.restyle();
                        fillSceneExtras();
                        Toast.makeText(MainActivity.this, ok ? (t("Wetter geladen: ", "Weather loaded: ") + WeatherStore.summary(MainActivity.this)) : msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }});
        q.add(primaryBtn, 16);
        ask(q.button(t("Abbrechen", "Cancel"), false, null));
    }

    // =========================================================================
    // COUNTDOWN-MANAGER (inline unter der Galerie & im Menü)
    // =========================================================================
    private void openCountdownsSheet() {
        Sheet q = new Sheet(this, t("Countdown-Termine", "Countdown events"),
                t("Eigene Termine hinzufügen, bearbeiten, sortieren oder löschen.", "Add, edit, reorder, or delete countdown dates."));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        populateCountdownRows(box, true);
        q.add(box, 12);
        q.button(t("+ Neuer Countdown", "+ Add countdown"), true, new Runnable() { public void run() { openCountdownEditor(null); }});
        if (CountdownStore.isCustomized(this)) {
            q.row(t("Standard-Termine wiederherstellen", "Restore default events"), Ui.GRAY, false, new Runnable() { public void run() {
                CountdownStore.reset(MainActivity.this);
                onCountdownsChanged();
                Toast.makeText(MainActivity.this, t("Standard wiederhergestellt", "Defaults restored"), Toast.LENGTH_SHORT).show();
            }});
        }
        ask(q.button(t("Schließen", "Close"), false, null));
    }

    private void onCountdownsChanged() {
        fillSceneExtras();
        phone.refreshEnv();
        RearActivity.refreshEnv();
    }

    private void populateCountdownRows(LinearLayout container, final boolean reopenSheet) {
        container.removeAllViews();
        final List<CountdownStore.Item> list = CountdownStore.list(this);
        if (list.isEmpty()) {
            TextView empty = Ui.label(this, t("Noch keine Termine. Tippe auf „+ Neuer Countdown“.", "No events yet. Tap “+ Add countdown”."), 13, Ui.GRAY, Fonts.plain(this));
            empty.setPadding(dp(8), dp(10), dp(8), dp(10));
            container.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            final int idx = i;
            final CountdownStore.Item ev = list.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.plate(Ui.LINE, dp(14)));
            row.setPadding(dp(12), dp(10), dp(8), dp(10));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) rp.topMargin = dp(8);

            View dot = new View(this);
            dot.setBackground(Ui.plate(CountdownStore.parseColorInt(ev.colorHex), dp(6)));
            LinearLayout.LayoutParams dpLp = new LinearLayout.LayoutParams(dp(11), dp(11));
            dpLp.rightMargin = dp(10);
            row.addView(dot, dpLp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView tvTitle = Ui.label(this, ev.title, 15, Ui.TEXT, Fonts.bold(this));
            tvTitle.setSingleLine(true);
            tvTitle.setEllipsize(TextUtils.TruncateAt.END);
            TextView tvSub = Ui.label(this, CountdownStore.formatSubtitle(ev), 12, Ui.GRAY, Fonts.plain(this));
            tvSub.setSingleLine(true);
            col.addView(tvTitle);
            col.addView(tvSub);
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openCountdownEditor(ev); }});

            // Move Up
            TextView upBtn = Ui.label(this, "↑", 15, idx > 0 ? Ui.TEXT : Ui.RAISED, Fonts.bold(this));
            upBtn.setGravity(Gravity.CENTER);
            upBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
            if (idx > 0) {
                upBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    CountdownStore.move(MainActivity.this, idx, -1);
                    onCountdownsChanged();
                    if (reopenSheet) openCountdownsSheet();
                }});
            }
            row.addView(upBtn);

            // Move Down
            TextView dnBtn = Ui.label(this, "↓", 15, idx < list.size() - 1 ? Ui.TEXT : Ui.RAISED, Fonts.bold(this));
            dnBtn.setGravity(Gravity.CENTER);
            dnBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
            if (idx < list.size() - 1) {
                dnBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    CountdownStore.move(MainActivity.this, idx, 1);
                    onCountdownsChanged();
                    if (reopenSheet) openCountdownsSheet();
                }});
            }
            row.addView(dnBtn);

            // Delete
            TextView delBtn = Ui.label(this, "×", 18, Ui.RED, Fonts.bold(this));
            delBtn.setGravity(Gravity.CENTER);
            delBtn.setPadding(dp(8), dp(4), dp(8), dp(4));
            delBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                CountdownStore.delete(MainActivity.this, ev.id);
                onCountdownsChanged();
                if (reopenSheet) openCountdownsSheet();
            }});
            row.addView(delBtn);

            container.addView(row, rp);
        }
    }

    private void openCountdownEditor(final CountdownStore.Item editing) {
        final boolean isEdit = editing != null;
        Calendar defCal = Calendar.getInstance();
        defCal.add(Calendar.DAY_OF_YEAR, 30);
        String defDate = String.format(Locale.US, "%04d-%02d-%02d",
                defCal.get(Calendar.YEAR), defCal.get(Calendar.MONTH) + 1, defCal.get(Calendar.DAY_OF_MONTH));
        final String[] dateIso = { isEdit ? CountdownStore.normalizeDate(editing.dateIso) : defDate };
        final String[] timeHm = { isEdit ? CountdownStore.normalizeTime(editing.timeHm) : "00:00" };
        final String[] colorHex = { isEdit ? CountdownStore.normalizeColor(editing.colorHex)
                : CountdownStore.COLORS[CountdownStore.list(this).size() % CountdownStore.COLORS.length] };
        final boolean[] repeat = { isEdit && editing.repeatYearly };

        final Sheet q = new Sheet(this,
                isEdit ? t("Countdown bearbeiten", "Edit countdown") : t("Neuer Countdown", "New countdown"),
                null);
        final EditText inpTitle = styledInput(t("Name (z. B. Urlaub, Geburtstag)", "Title (e.g. Vacation, Birthday)"), isEdit ? editing.title : "", false);
        q.add(Ui.label(this, t("Name", "Title"), 13, Ui.GRAY, Fonts.bold(this)), 12);
        q.add(inpTitle, 6);

        final int rDate = q.rowCount();
        q.row(t("Zieldatum: ", "Target date: ") + dateIso[0], Ui.TEXT, true, new Runnable() { public void run() {
            String[] p = dateIso[0].split("-");
            int y = p.length == 3 ? Integer.parseInt(p[0]) : 2027;
            int mo = p.length == 3 ? Integer.parseInt(p[1]) : 1;
            int d = p.length == 3 ? Integer.parseInt(p[2]) : 1;
            new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                @Override public void onDateSet(DatePicker view, int py, int pm, int pd) {
                    dateIso[0] = String.format(Locale.US, "%04d-%02d-%02d", py, pm + 1, pd);
                    q.rename(rDate, t("Zieldatum: ", "Target date: ") + dateIso[0]);
                }
            }, y, mo - 1, d).show();
        }});

        final int rTime = q.rowCount();
        q.row(t("Uhrzeit: ", "Target time: ") + timeHm[0], Ui.TEXT, true, new Runnable() { public void run() {
            String[] p = timeHm[0].split(":");
            int h = p.length == 2 ? Integer.parseInt(p[0]) : 0;
            int m = p.length == 2 ? Integer.parseInt(p[1]) : 0;
            new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                @Override public void onTimeSet(TimePicker view, int ph, int pm) {
                    timeHm[0] = String.format(Locale.US, "%02d:%02d", ph, pm);
                    q.rename(rTime, t("Uhrzeit: ", "Target time: ") + timeHm[0]);
                }
            }, h, m, true).show();
        }});

        // Schnell-Uhrzeiten
        LinearLayout tChips = new LinearLayout(this);
        tChips.setOrientation(LinearLayout.HORIZONTAL);
        String[] presets = {"00:00", "08:00", "12:00", "18:00", "20:00"};
        for (int i = 0; i < presets.length; i++) {
            final String pr = presets[i];
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) lp.leftMargin = dp(6);
            tChips.addView(miniChip(pr, new Runnable() { public void run() {
                timeHm[0] = pr;
                q.rename(rTime, t("Uhrzeit: ", "Target time: ") + timeHm[0]);
            }}), lp);
        }
        q.add(tChips, 10);

        final int rRep = q.rowCount();
        q.row(t("Jährlich wiederholen: ", "Repeat yearly: ") + (repeat[0] ? t("Ein", "On") : t("Aus", "Off")), Ui.TEXT, true, new Runnable() { public void run() {
            repeat[0] = !repeat[0];
            q.rename(rRep, t("Jährlich wiederholen: ", "Repeat yearly: ") + (repeat[0] ? t("Ein", "On") : t("Aus", "Off")));
        }});

        // 8 Akzentfarben
        q.add(Ui.label(this, t("Akzentfarbe", "Accent color"), 13, Ui.GRAY, Fonts.bold(this)), 12);
        LinearLayout cRow = new LinearLayout(this);
        cRow.setOrientation(LinearLayout.HORIZONTAL);
        final View[] swatches = new View[CountdownStore.COLORS.length];
        for (int i = 0; i < CountdownStore.COLORS.length; i++) {
            final int ci = i;
            final String hex = CountdownStore.COLORS[i];
            View sw = new View(this);
            swatches[i] = sw;
            boolean sel = hex.equalsIgnoreCase(colorHex[0]);
            sw.setBackground(Ui.plate(CountdownStore.parseColorInt(hex), dp(16)));
            sw.setAlpha(sel ? 1f : .42f);
            sw.setScaleX(sel ? 1.15f : 1f);
            sw.setScaleY(sel ? 1.15f : 1f);
            sw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                colorHex[0] = hex;
                for (int j = 0; j < swatches.length; j++) {
                    boolean active = (j == ci);
                    swatches[j].setAlpha(active ? 1f : .42f);
                    swatches[j].setScaleX(active ? 1.15f : 1f);
                    swatches[j].setScaleY(active ? 1.15f : 1f);
                }
            }});
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(28), dp(28));
            if (i > 0) sp.leftMargin = dp(8);
            cRow.addView(sw, sp);
        }
        q.add(cRow, 8);

        q.button(t("Speichern", "Save"), true, new Runnable() { public void run() {
            String title = inpTitle.getText().toString().trim();
            if (title.length() == 0) title = t("Mein Countdown", "My countdown");
            CountdownStore.save(MainActivity.this, new CountdownStore.Item(
                    isEdit ? editing.id : "", title, dateIso[0], timeHm[0], colorHex[0], repeat[0]));
            onCountdownsChanged();
            Toast.makeText(MainActivity.this, title + t(" gespeichert", " saved"), Toast.LENGTH_SHORT).show();
        }});
        ask(q.button(t("Abbrechen", "Cancel"), false, null));
    }

    private void fillSceneExtras() {
        if (sceneExtras == null || now == null) return;
        sceneExtras.removeAllViews();
        if (Scene.ID_COUNTDOWN.equals(now.id)) {
            sceneExtras.setVisibility(View.VISIBLE);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.plate(Ui.TILE, dp(20)));
            card.setPadding(dp(16), dp(14), dp(16), dp(16));

            LinearLayout headRow = new LinearLayout(this);
            headRow.setOrientation(LinearLayout.HORIZONTAL);
            headRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = Ui.label(this, t("Countdown-Termine", "Countdown events"), 17, Ui.TEXT, Fonts.title(this));
            headRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
            if (CountdownStore.isCustomized(this)) {
                TextView rst = Ui.label(this, t("Standard", "Reset"), 12, Ui.GRAY, Fonts.bold(this));
                rst.setPadding(dp(8), dp(4), dp(4), dp(4));
                rst.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    CountdownStore.reset(MainActivity.this);
                    onCountdownsChanged();
                }});
                headRow.addView(rst);
            }
            card.addView(headRow);

            LinearLayout addBtnWrap = new LinearLayout(this);
            addBtnWrap.setPadding(0, dp(10), 0, dp(10));
            addBtnWrap.addView(Ui.pill(this, t("+ Neuer Countdown", "+ Add countdown"), true, new Runnable() { public void run() { openCountdownEditor(null); }}),
                    new LinearLayout.LayoutParams(-1, -2));
            card.addView(addBtnWrap);

            LinearLayout rows = new LinearLayout(this);
            rows.setOrientation(LinearLayout.VERTICAL);
            populateCountdownRows(rows, false);
            card.addView(rows);

            sceneExtras.addView(card, new LinearLayout.LayoutParams(-1, -2));
        } else if (Scene.ID_WEATHER.equals(now.id)) {
            sceneExtras.setVisibility(View.VISIBLE);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.plate(Ui.TILE, dp(20)));
            card.setPadding(dp(16), dp(14), dp(16), dp(16));
            card.addView(Ui.label(this, t("Wetter-Szene", "Weather scene"), 17, Ui.TEXT, Fonts.title(this)));
            String srcTag = WeatherStore.autoActive(this) ? t(" · Auto-Standort", " · Auto") : t(" · Manuell", " · Manual");
            String stTxt = WeatherStore.hasFreshData(this)
                    ? (WeatherStore.summary(this) + " (" + (WeatherStore.isFahrenheit(this) ? "°F" : "°C") + ")" + srcTag)
                    : t("Noch kein Ort oder Standort festgelegt – tippe unten.", "No city or location set yet — tap below.");
            TextView sub = Ui.label(this, stTxt, 13, Ui.GRAY, Fonts.plain(this));
            sub.setPadding(0, dp(4), 0, dp(12));
            card.addView(sub);
            card.addView(Ui.pill(this, t("Wetter & Standort einstellen", "Weather & location settings"), true, new Runnable() { public void run() { openWeatherSheet(); }}),
                    new LinearLayout.LayoutParams(-1, -2));
            sceneExtras.addView(card, new LinearLayout.LayoutParams(-1, -2));
        } else {
            sceneExtras.setVisibility(View.GONE);
        }
    }

    // =========================================================================
    // JSON BACKUP EXPORT / IMPORT (Zwischenablage)
    // =========================================================================
    private void openBackupSheet() {
        Sheet q = new Sheet(this, t("Backup & Wiederherstellen", "Backup & restore"),
                t("Sichert Web-Adressen, Countdowns, Wetter-Ort, Uhr-Design, Gesten und Ruhezeiten als JSON in die Zwischenablage.",
                  "Exports web URLs, countdowns, weather city, clock style, gestures and quiet hours as JSON via clipboard."));
        q.button(t("Einstellungen kopieren (Export)", "Copy settings (Export)"), true, new Runnable() { public void run() {
            String data = BackupHelper.exportJson(MainActivity.this);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Rueckdisplay-Mod Backup", data));
            Toast.makeText(MainActivity.this, t("Backup in Zwischenablage kopiert", "Backup copied to clipboard"), Toast.LENGTH_SHORT).show();
        }});
        q.row(t("Aus Zwischenablage importieren", "Import from clipboard"), Ui.TEXT, false, new Runnable() { public void run() {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                ClipData clip = cm == null ? null : cm.getPrimaryClip();
                String raw = (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getText() != null)
                        ? clip.getItemAt(0).getText().toString() : "";
                int count = BackupHelper.importJson(MainActivity.this, raw);
                shown = "";
                fillGallery();
                phone.restyle();
                phone.refreshEnv();
                changed("web");
                Toast.makeText(MainActivity.this, count + t(" Einstellungen importiert", " settings imported"), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                say(t("Import fehlgeschlagen", "Import failed"), e.getMessage() != null ? e.getMessage() : e.toString());
            }
        }});
        ask(q.button(t("Schließen", "Close"), false, null));
    }

    private void openLogSheet() {
        Sheet q = new Sheet(this, t("Protokoll & Diagnose", "Log & diagnostics"),
                t("Bleibt lokal auf dem Handy. Nützlich zur Fehlersuche.", "Stays locally on your phone. Useful for troubleshooting."));
        q.row(t("Protokoll kopieren", "Copy log"), Ui.TEXT, true, new Runnable() { public void run() { copyLog(); }});
        q.row(t("Protokoll leeren", "Clear log"), Ui.RED, true, new Runnable() { public void run() {
            App.clearLog();
            if (activeLogView != null) activeLogView.setText(t("(Protokoll ist leer)", "(Log is empty)"));
            Toast.makeText(MainActivity.this, t("Protokoll geleert", "Log cleared"), Toast.LENGTH_SHORT).show();
        }});
        String txt = App.logText();
        TextView tv = Ui.label(this, txt.isEmpty() ? t("(Protokoll ist leer)", "(Log is empty)") : txt, 11, Ui.GRAY, Typeface.MONOSPACE);
        tv.setPadding(dp(12), dp(12), dp(12), dp(12));
        tv.setBackground(Ui.plate(Ui.BLACK, dp(12)));
        activeLogView = tv;
        q.add(tv, 14);
        ask(q.button(t("Schließen", "Close"), false, new Runnable() { public void run() { activeLogView = null; }}));
    }

    // =========================================================================
    // WEB-SEITE / SERVER MANAGER DIREKT IN DER APP
    // =========================================================================
    private EditText styledInput(String hint, String value, boolean isUrl) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Ui.GRAY);
        et.setTextColor(Ui.TEXT);
        et.setTextSize(15);
        et.setTypeface(Fonts.plain(this));
        et.setSingleLine(true);
        et.setInputType(isUrl ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        et.setPadding(dp(14), dp(12), dp(14), dp(12));
        et.setBackground(Ui.plate(Ui.BLACK, dp(12)));
        if (value != null && !value.isEmpty()) et.setText(value);
        return et;
    }

    private TextView miniChip(String label, final Runnable r) {
        TextView tv = Ui.label(this, label, 12, Ui.TEXT, Fonts.bold(this));
        tv.setPadding(dp(11), dp(7), dp(11), dp(7));
        tv.setBackground(Ui.plate(Ui.LINE, dp(14)));
        tv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); }});
        Ui.press(tv);
        return tv;
    }

    private static int findIdx(int[] arr, int val, int def) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == val) return i;
        return def;
    }
    private static int findIdx(String[] arr, String val, int def) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(val)) return i;
        return def;
    }
    private String fmtReload(int sec) {
        if (sec <= 0) return t("Aus", "Off");
        if (sec >= 60 && sec % 60 == 0) return (sec / 60) + " Min.";
        return sec + " Sek.";
    }
    private String fmtClockMode(String cm) {
        if ("oben".equals(cm)) return t("Oben", "Top");
        if ("unten".equals(cm)) return t("Unten", "Bottom");
        return t("Aus", "Off");
    }
    private String fmtScale(int sc) {
        return sc <= 0 ? t("Auto (Einpassen)", "Auto (Fit)") : (sc + " %");
    }
    private String fmtOptMode(String om) {
        if ("focus".equals(om)) return t("Fokus (Kopf/Fuß aus)", "Focus (Hide header)");
        if ("off".equals(om)) return t("Aus (Original)", "Off (Original)");
        return t("Sanft (Auto-Fit)", "Soft (Auto-fit)");
    }

    private void openWebEditor(final Scene editing) {
        final boolean isEdit = (editing != null && editing.webUrl());
        final int[] scaleIdx = { isEdit ? findIdx(WEB_SCALES, editing.scale, 0) : 0 };
        final int[] optIdx = { isEdit ? findIdx(WEB_OPTS, editing.optMode, 0) : 0 };
        final int[] reloadIdx = { isEdit ? findIdx(WEB_RELOADS, editing.reloadSec, 0) : 0 };
        final boolean[] safeArea = { !isEdit || editing.safeArea };
        final int[] clockIdx = { isEdit ? findIdx(WEB_CLOCKS, editing.clockMode, 0) : 0 };

        final Sheet q = new Sheet(this,
                isEdit ? t("Web-Seite bearbeiten", "Edit web page") : t("Web-Seite / Server hinzufügen", "Add website / server"),
                t("Zeigt lokale Server (z. B. 192.168.x.x:Port) oder Webadressen direkt auf dem Rückdisplay.",
                  "Displays local servers (e.g. 192.168.x.x:port) or websites directly on the rear display."));

        final EditText inpName = styledInput(t("Name (z. B. Dashboard)", "Name (e.g. Dashboard)"), isEdit ? editing.title() : "", false);
        final EditText inpUrl = styledInput("http://192.168.x.x:Port/ oder https://…", isEdit ? editing.url : "", true);

        if (!isEdit) {
            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = dp(8);
            chips.addView(miniChip("http://192.168.", new Runnable() { public void run() {
                inpUrl.setText("http://192.168.");
                inpUrl.setSelection(inpUrl.getText().length());
                inpUrl.requestFocus();
            }}), cp);
            chips.addView(miniChip("http://", new Runnable() { public void run() {
                inpUrl.setText("http://");
                inpUrl.setSelection(7);
                inpUrl.requestFocus();
            }}), cp);
            chips.addView(miniChip("https://", new Runnable() { public void run() {
                inpUrl.setText("https://");
                inpUrl.setSelection(8);
                inpUrl.requestFocus();
            }}));
            q.add(chips, 14);
        }

        q.add(Ui.label(this, t("Name", "Name"), 13, Ui.GRAY, Fonts.bold(this)), 14);
        q.add(inpName, 6);
        q.add(Ui.label(this, t("Adresse (URL oder lokale IP:Port)", "Address (URL or local IP:port)"), 13, Ui.GRAY, Fonts.bold(this)), 12);
        q.add(inpUrl, 6);

        final int rScale = q.rowCount();
        q.row(t("Zoom: ", "Zoom: ") + fmtScale(WEB_SCALES[scaleIdx[0]]), Ui.TEXT, true, new Runnable() { public void run() {
            scaleIdx[0] = (scaleIdx[0] + 1) % WEB_SCALES.length;
            q.rename(rScale, t("Zoom: ", "Zoom: ") + fmtScale(WEB_SCALES[scaleIdx[0]]));
        }});
        final int rOpt = q.rowCount();
        q.row(t("Darstellung: ", "Layout: ") + fmtOptMode(WEB_OPTS[optIdx[0]]), Ui.TEXT, true, new Runnable() { public void run() {
            optIdx[0] = (optIdx[0] + 1) % WEB_OPTS.length;
            q.rename(rOpt, t("Darstellung: ", "Layout: ") + fmtOptMode(WEB_OPTS[optIdx[0]]));
        }});
        final int rReload = q.rowCount();
        q.row(t("Auto-Reload: ", "Auto-reload: ") + fmtReload(WEB_RELOADS[reloadIdx[0]]), Ui.TEXT, true, new Runnable() { public void run() {
            reloadIdx[0] = (reloadIdx[0] + 1) % WEB_RELOADS.length;
            q.rename(rReload, t("Auto-Reload: ", "Auto-reload: ") + fmtReload(WEB_RELOADS[reloadIdx[0]]));
        }});
        final int rSafe = q.rowCount();
        q.row(t("Kamerabereich links aussparen: ", "Avoid left camera area: ") + (safeArea[0] ? t("Ein", "On") : t("Aus", "Off")), Ui.TEXT, true, new Runnable() { public void run() {
            safeArea[0] = !safeArea[0];
            q.rename(rSafe, t("Kamerabereich links aussparen: ", "Avoid left camera area: ") + (safeArea[0] ? t("Ein", "On") : t("Aus", "Off")));
        }});
        final int rClock = q.rowCount();
        q.row(t("Uhr auf dieser Seite: ", "Clock on this page: ") + fmtClockMode(WEB_CLOCKS[clockIdx[0]]), Ui.TEXT, true, new Runnable() { public void run() {
            clockIdx[0] = (clockIdx[0] + 1) % WEB_CLOCKS.length;
            q.rename(rClock, t("Uhr auf dieser Seite: ", "Clock on this page: ") + fmtClockMode(WEB_CLOCKS[clockIdx[0]]));
        }});

        q.button(isEdit ? t("Speichern", "Save") : t("Speichern & anzeigen", "Save & show"), true, new Runnable() { public void run() {
            String rawUrl = inpUrl.getText().toString().trim();
            if (rawUrl.isEmpty()) {
                Toast.makeText(MainActivity.this, t("Bitte eine URL oder IP eingeben", "Please enter a URL or IP"), Toast.LENGTH_SHORT).show();
                return;
            }
            Scene saved = Scene.saveWeb(
                    MainActivity.this,
                    isEdit ? editing.id : null,
                    inpName.getText().toString(),
                    rawUrl,
                    WEB_SCALES[scaleIdx[0]],
                    WEB_RELOADS[reloadIdx[0]],
                    safeArea[0],
                    WEB_CLOCKS[clockIdx[0]],
                    WEB_OPTS[optIdx[0]]
            );
            Scene.select(MainActivity.this, saved);
            if (filterMode == 2) setFilterMode(0);
            else { shown = ""; fillGallery(); }
            changed("web");
            Toast.makeText(MainActivity.this, saved.title() + t(" gespeichert", " saved"), Toast.LENGTH_SHORT).show();
        }});
        ask(q.button(t("Abbrechen", "Cancel"), false, null));
    }

    // =========================================================================
    // KOMMEN UND GEHEN
    // =========================================================================
    private void animate() { phone.play(front && all.getScrollY() <= phone.getHeight() * 3 / 4); }
    @Override protected void onStart() { super.onStart(); front = true; animate(); }
    @Override protected void onStop() { super.onStop(); front = false; phone.rest(); Thumbs.trim(); }
    @Override protected void onDestroy() { super.onDestroy(); if (phone != null) phone.close(); }
    @Override protected void onResume() {
        super.onResume();
        App.logListener = soon;
        onScene = new Runnable() { public void run() { shown = ""; fillGallery(); }};
        Folder.onProgress = new Runnable() { public void run() { showBusy(Folder.progress); }};
        showBusy(Folder.progress);
        fillGallery();
        phone.restyle();
        refresh();
        if (asked && Inbox.allowed(this)) { asked = false; changed("inbox"); }
        if (permits != null) marks();
        readFolder(true);
        checkUpdates(false, null);
        handleUpdateIntent(getIntent());
        if (WeatherStore.configured(this)) WeatherStore.refresh(this, false, new WeatherStore.Done() {
            @Override public void result(boolean ok, String msg) { if (ok) { phone.refreshEnv(); fillSceneExtras(); } }
        });
    }
    @Override protected void onPause() {
        super.onPause();
        App.logListener = null; onScene = null; Folder.onProgress = null;
        App.MAIN.removeCallbacks(refresh);
        due = false;
    }

    private void refresh() {
        boolean rear = App.rear(this) != null, runs = KeeperService.running();
        state.setText(!rear ? t("Kein Rückdisplay gefunden", "No rear display found") : runs ? t("Läuft auf dem Rückdisplay", "Running on the rear display") : t("Noch nicht auf dem Rückdisplay", "Not on the rear display yet"));
        start.setText(runs ? t("Neu starten", "Restart") : t("Auf Rückdisplay zeigen", "Show on rear display"));
        Ui.tone(start, !runs);
        start.setEnabled(rear);
        start.setAlpha(rear ? 1 : .4f);
        stop.setVisibility(runs ? View.VISIBLE : View.GONE);
        setup.setVisibility(Permits.all(this) ? View.GONE : View.VISIBLE);
        if (activeLogView != null) {
            String txt = App.logText();
            activeLogView.setText(txt.isEmpty() ? t("(Protokoll ist leer)", "(Log is empty)") : txt);
        }
    }

    @Override void changed(String key) {
        if (key.equals("auto")) return;
        if (key.equals("pin") || key.equals("lock_xiaomi")) { KeeperService.syncSettings(); return; }
        refresh();
        if (LOOKS.contains(key)) phone.show(now, true);
        if (KeeperService.running() && !KeeperService.refreshed()) show();
    }
    private void show() { startService(new Intent(this, KeeperService.class)); App.MAIN.postDelayed(refresh, 400); }

    // =========================================================================
    // HAUPTSCREENS & GALERIE (symmetrische 2-Spalten-Galerie + eigene Quick-Bar)
    // =========================================================================
    private void fillGallery() {
        if (filterChoice != null) filterChoice.set(filterMode);
        updateQuickBar();

        List<Scene> allScenes = Scene.all(this);
        List<Scene> filtered = new ArrayList<Scene>();
        for (Scene s : allScenes) {
            if (filterMode == 1 && s.builtin()) continue;
            if (filterMode == 2 && !s.builtin()) continue;
            filtered.add(s);
        }

        StringBuilder ids = new StringBuilder().append(filterMode).append('|').append(Folder.name(this)).append(Folder.chosen(this));
        for (Scene s : filtered) {
            ids.append('\n').append(s.id).append('|').append(s.title()).append('|').append(s.url);
        }

        if (!shown.equals(ids.toString())) {
            shown = ids.toString();
            cards.clear();
            gallery.removeAllViews();

            if (filtered.isEmpty()) {
                TextView empty = Ui.label(this,
                        filterMode == 1
                                ? t("Noch keine eigenen Web-Seiten oder Dateien.\nTippe oben auf + Web / Server, + Datei oder + Ordner.",
                                    "No custom web pages or files yet.\nTap + Web / Server, + File or + Folder above.")
                                : t("Alle Standard-Animationen sind ausgeblendet.\nIm Zahnrad-Menü kannst du sie wiederherstellen.",
                                    "All built-in animations are hidden.\nYou can restore them in the gear menu."),
                        14, Ui.GRAY, Fonts.plain(this));
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(18), dp(22), dp(18), dp(22));
                empty.setBackground(Ui.plate(Ui.TILE, dp(18)));
                gallery.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            } else {
                for (int i = 0; i < filtered.size(); i++) {
                    final Scene s = filtered.get(i);
                    ImageView picture = new ImageView(this);
                    Thumbs.into(picture, s);
                    Card c = card(picture, s.title(), new Runnable() { public void run() { choose(s); }});
                    if (s.webUrl()) c.note(Scene.shortUrl(s.url));
                    c.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { askScene(s); return true; }});
                    if (!s.folder) {
                        c.onRemove(new Runnable() { public void run() { askRemove(s); }});
                    }
                    cards.put(s.id, c);
                    place(i, c);
                }
            }
        }

        String beforeKey = now == null ? "" : (now.id + "|" + now.url + "|" + now.scale + "|" + now.safeArea + "|" + now.reloadSec + "|" + now.clockMode + "|" + now.optMode);
        now = Scene.current(this);
        String afterKey = now.id + "|" + now.url + "|" + now.scale + "|" + now.safeArea + "|" + now.reloadSec + "|" + now.clockMode + "|" + now.optMode;
        for (Map.Entry<String, Card> e : cards.entrySet()) e.getValue().select(e.getKey().equals(now.id));
        if (!afterKey.equals(beforeKey)) {
            phone.show(now, true);
            phone.setContentDescription("Rückdisplay, " + now.title() + t(". Antippen für die Vorschau", ". Tap for the preview"));
        }
        name.setText(now.title());
        fillSceneExtras();
        fillClock();
    }

    private Card card(View inside, String title, final Runnable r) {
        Card c = new Card(this, inside, title, dp(20), dp(14), inside instanceof ImageView);
        c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); }});
        Ui.press(c);
        return c;
    }

    private void place(int i, Card c) {
        int gap = dp(12), w = (getResources().getDisplayMetrics().widthPixels - 2 * dp(SIDE) - gap) / 2;
        LinearLayout row = i % 2 == 0 ? new LinearLayout(this) : (LinearLayout) gallery.getChildAt(i / 2);
        if (i % 2 == 0) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) p.topMargin = gap;
            gallery.addView(row, p);
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, RearDevice.aspectHeight(this, w));
        if (i % 2 == 1) p.leftMargin = gap;
        row.addView(c, p);
    }

    private void choose(Scene s) {
        Scene.select(this, s);
        fillGallery();
        changed("scene");
    }

    private void fillClock() {
        Look l = Look.of(this, now);
        clock.removeAllViews();
        Card c = card(new Sample(this, l.style, l.ink, 1), t("Schrift, Farbe und Größe", "Font, color and size"), new Runnable() { public void run() { openClock(now); }});
        c.note((!l.show || now.noClock) ? t("Ausgeblendet", "Hidden") : l.style.name() + ", " + (Look.single(this, now) ? t("nur für ", "only for ") + now.title() : t("für alle Hauptscreens", "for all scenes")));
        clock.addView(c, new FrameLayout.LayoutParams(-1, dp(132)));
    }
    private void openClock(Scene s) { startActivity(new Intent(this, ClockActivity.class).putExtra("scene", s.id)); }

    private void askScene(final Scene s) {
        String sub = s.folder
                ? t("Diese Szene kommt aus deinem Ordner. Lösche oder verschiebe die Datei dort, dann verschwindet sie auch hier.",
                    "This scene comes from your folder. Delete or move the file there and it disappears here too.")
                : (s.webUrl() ? s.url : null);
        Sheet q = new Sheet(this, s.title(), sub);
        if (now == null || !s.id.equals(now.id)) {
            q.row(t("Auswählen", "Select"), Ui.TEXT, false, new Runnable() { public void run() { choose(s); }});
        }
        if (s.webUrl()) q.row(t("Adresse & Optionen bearbeiten", "Edit URL & options"), Ui.TEXT, false, new Runnable() { public void run() { openWebEditor(s); }});
        if (Scene.ID_COUNTDOWN.equals(s.id)) q.row(t("Countdown-Termine bearbeiten", "Edit countdown events"), Ui.TEXT, false, new Runnable() { public void run() { openCountdownsSheet(); }});
        if (Scene.ID_WEATHER.equals(s.id)) q.row(t("Wetter & Standort einstellen", "Weather & location settings"), Ui.TEXT, false, new Runnable() { public void run() { openWeatherSheet(); }});
        q.row(t("Uhr dafür anpassen", "Customize its clock"), Ui.TEXT, false, new Runnable() { public void run() { openClock(s); }});
        if (!s.folder) {
            q.row(s.builtin() ? t("Ausblenden", "Hide") : t("Entfernen", "Remove"), Ui.RED, false, new Runnable() { public void run() { askRemove(s); }});
        }
        ask(q.button(t("Abbrechen", "Cancel"), false, null));
    }

    private void askRemove(final Scene s) {
        String msg;
        String btnTxt;
        if (s.builtin()) {
            msg = t("Diese Standard-Szene aus der Auswahl ausblenden? Du kannst sie jederzeit im Zahnrad-Menü wiederherstellen.",
                    "Hide this built-in scene from the selection? You can restore it anytime from the gear menu.");
            btnTxt = t("Ausblenden", "Hide");
        } else if (s.webUrl()) {
            msg = t("Diese Web-/Server-Verknüpfung wirklich entfernen?", "Really remove this web/server entry?");
            btnTxt = t("Entfernen", "Remove");
        } else {
            msg = t("Aus der Auswahl entfernen? Deine Originaldatei bleibt erhalten.", "Remove it from the selection? Your original file is kept.");
            btnTxt = t("Entfernen", "Remove");
        }
        ask(new Sheet(this, s.title(), msg)
                .button(btnTxt, true, new Runnable() { public void run() {
                    boolean active = Scene.current(MainActivity.this).id.equals(s.id);
                    if (!Scene.remove(MainActivity.this, s)) {
                        Toast.makeText(MainActivity.this, t("Mindestens eine Szene muss sichtbar bleiben.", "At least one scene must remain visible."), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    shown = "";
                    fillGallery();
                    if (active) changed("scene");
                }}).button(t("Abbrechen", "Cancel"), false, null));
    }

    private void showBusy(String s) { busy.setText(s); busy.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE); }

    // Eigener Ordner

    private String scenes() { int n = Folder.scenes(this).size(); return n + (n == 1 ? t(" Szene", " scene") : t(" Szenen", " scenes")); }

    private void askFolder() {
        if (!Folder.chosen(this)) {
            ask(new Sheet(this, t("Eigener Ordner", "Your own folder"), t("Zeige auf einen Ordner mit Videos, Bildern, GIFs oder HTML-Szenen. Alles darin erscheint in der Auswahl.\n\nDen Ordner „Download“ selbst erlaubt Android nicht, einen Ordner darin schon.",
                    "Point the app to a folder with videos, images, GIFs or HTML scenes. Everything in it appears in the selection.\n\nAndroid does not allow the “Download” folder itself, but a folder inside it works."))
                    .button(t("Ordner wählen", "Choose a folder"), true, new Runnable() { public void run() { pickFolder(); }}).button(t("Abbrechen", "Cancel"), false, null));
            return;
        }
        int left = Folder.left(this);
        Sheet q = new Sheet(this, Folder.name(this), scenes() + (left > 0 ? ". " + left + t(" ältere Dateien sind zu viel und fehlen in der Auswahl", " older files exceed the limit and are missing from the selection") : "")
                + t(". Neue Dateien erscheinen, sobald du die App öffnest oder hinten lange drückst.", ". New files appear when you open the app or long press on the back."));
        q.row(t("Neu einlesen", "Refresh"), Ui.TEXT, false, new Runnable() { public void run() { readFolder(false); }});
        q.row(t("Anderen Ordner wählen", "Choose another folder"), Ui.TEXT, false, new Runnable() { public void run() { pickFolder(); }});
        q.row(t("Ordner entfernen", "Remove folder"), Ui.RED, false, new Runnable() { public void run() { forgetFolder(); }});
        ask(q.button(t("Abbrechen", "Cancel"), false, null));
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                .putExtra("android.provider.extra.INITIAL_URI", Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADocuments"));
        try { startActivityForResult(i, FOLDER); }
        catch (ActivityNotFoundException e) { say(t("Das ging nicht", "That didn't work"), t("Auf diesem Handy lässt sich keine Ordnerauswahl öffnen.", "This phone can't open a folder picker.")); }
    }

    private void readFolder(final boolean quiet) {
        Folder.sync(this, quiet, new Folder.Done() { public void done(boolean changed, String problem) {
            if (changed) { shown = ""; if (onScene != null) onScene.run(); if (Scene.current(MainActivity.this).folder) changed("file"); }
            if (problem != null && !quiet) say(t("Ordner lässt sich nicht lesen", "The folder can't be read"), problem);
            else if (!quiet) Toast.makeText(MainActivity.this, scenes() + t(" im Ordner", " in the folder"), Toast.LENGTH_SHORT).show();
        }});
    }

    private void forgetFolder() {
        ask(new Sheet(this, t("Ordner entfernen?", "Remove the folder?"), t("Die Szenen verschwinden aus der Auswahl. Deine Dateien im Ordner bleiben unverändert.",
                "Its scenes disappear from the selection. Your files in the folder stay as they are."))
                .button(t("Entfernen", "Remove"), true, new Runnable() { public void run() {
                    boolean active = Scene.current(MainActivity.this).folder;
                    Folder.forget(MainActivity.this);
                    shown = "";
                    fillGallery();
                    if (active) changed("scene");
                }}).button(t("Abbrechen", "Cancel"), false, null));
    }

    // Dauerhaft einrichten

    private void onSetup() {
        Sheet q = new Sheet(this, t("Bitte alle drei erlauben", "Please allow all three"), t("Antippen öffnet die passende Seite in den Einstellungen. Geh danach einfach zurück.", "Tapping opens the right page in the settings. Then simply go back."));
        for (int i = 0; i < Permits.COUNT; i++) {
            final int k = i;
            q.row(permit(i), Ui.TEXT, true, new Runnable() { public void run() { Permits.open(MainActivity.this, k); }});
        }
        permits = ask(q.button(t("Schließen", "Close"), false, new Runnable() { public void run() { permits = null; }}));
    }
    private String permit(int i) { return (Permits.has(this, i) ? "✓   " : "○   ") + Permits.name(i); }
    private void marks() {
        for (int i = 0; i < Permits.COUNT; i++) permits.rename(i, permit(i));
        if (!Permits.all(this)) return;
        permits.close();
        permits = null;
        Toast.makeText(this, t("Eingerichtet", "All set"), Toast.LENGTH_SHORT).show();
    }

    // Musik und Hinweise

    private void onInbox() {
        ask(new Sheet(this, t("Zugriff auf Mitteilungen", "Access to notifications"),
                t("Android gibt Titel und Tasten anderer Musik-Apps nur mit dieser Erlaubnis heraus. Die App kann damit alle Mitteilungen auf dem Handy lesen.\n\n"
                        + "Sie zeigt davon nur, was du hier einschaltest und speichert nichts.\n\n"
                        + "Hinten kann jeder mitlesen. Von Nachrichten erscheinen deshalb nur App und Absender, außer du schaltest den Text ein.",
                        "Android only shares titles and controls of other music apps with this permission. It lets the app read all notifications on this phone.\n\n"
                        + "The app only shows what you turn on here and stores nothing.\n\n"
                        + "Anyone can read along on the back. Messages therefore only show app and sender, unless you turn their text on."))
                .button(t("Erlauben", "Allow"), true, new Runnable() { public void run() { openInbox(); }}).button(t("Abbrechen", "Cancel"), false, null));
    }
    private void openInbox() {
        ask(new Sheet(this, t("In den Einstellungen erlauben", "Allow it in the settings"),
                t("Schalte auf der nächsten Seite „Rückdisplay“ ein.\n\nMeldet Android „Eingeschränkte Einstellung“: Öffne Einstellungen, Apps, Rückdisplay, tippe oben rechts auf die drei Punkte und dann auf „Eingeschränkte Einstellungen zulassen“. Danach klappt es.",
                        "Turn on “Rückdisplay” on the next page.\n\nIf Android says “Restricted setting”: open Settings, Apps, Rückdisplay, tap the three dots at the top right and then “Allow restricted settings”. After that it works."))
                .button(t("Weiter", "Continue"), true, new Runnable() { public void run() {
                    asked = true;
                    String me = new ComponentName(MainActivity.this, Inbox.class).flattenToString();
                    try { startActivity(new Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS").putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", me)); }
                    catch (Exception e) {
                        try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
                        catch (Exception e2) { App.log("Einstellungsseite: " + e2); say(t("Das ging nicht", "That didn't work"), t("Bitte suche in den Einstellungen nach „Benachrichtigungszugriff“.", "Please search the settings for “notification access”.")); }
                    }
                }}).button(t("Abbrechen", "Cancel"), false, null));
    }

    private void copyLog() {
        String s = RearDevice.modelName() + " (" + Build.MODEL + ", " + RearDevice.widthPx(this) + "x" + RearDevice.heightPx(this) + ", Cutout " + RearDevice.cutoutCssPercent(this) + "), Android " + Build.VERSION.RELEASE + ", " + Build.VERSION.INCREMENTAL + ", App " + VERSION
                + "\nErlaubt: " + Permits.state(this) + (Inbox.built(this) ? ", Mitteilungen " + Inbox.allowed(this) : ", ohne Musikkarte") + "\n" + App.logText();
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(t("Protokoll", "Log"), s));
        Toast.makeText(this, t("Kopiert", "Copied"), Toast.LENGTH_SHORT).show();
    }

    // Eigene Dateien

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "image/*", "text/html"}).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try { startActivityForResult(i, PICK); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, t("Keine Dateiauswahl gefunden", "No file picker found"), Toast.LENGTH_LONG).show(); }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            boolean granted = grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                WeatherStore.setUseDeviceLocation(this, true);
                fetchWeatherWithToast(
                        t("Standort freigegeben – lade Wetter…", "Location granted — loading weather…"),
                        t("Wetter geladen: ", "Weather loaded: ")
                );
            } else {
                boolean permDenied = false;
                try { permDenied = !shouldShowRequestPermissionRationale(WeatherStore.PERM_LOCATION); } catch (Throwable ignored) {}
                String msg = permDenied
                        ? t("Standort-Freigabe deaktiviert – aktiviere sie in den App-Einstellungen oder nutze „Manuell“.",
                            "Location access denied — enable it in App Info or use Manual city.")
                        : t("Kein Standort erlaubt – du kannst jederzeit einen Ort manuell eintragen.",
                            "Location not granted — you can enter a city manually anytime.");
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override protected void onActivityResult(int q, int r, Intent d) {
        if (q == 9401 && pendingInstallApkFile != null && pendingInstallApkFile.isFile()) {
            if (UpdateCheck.canInstallPackages(this)) {
                java.io.File f = pendingInstallApkFile;
                pendingInstallApkFile = null;
                launchApkFile(f);
            }
            return;
        }
        if (r != RESULT_OK || d == null) return;
        if (q == FOLDER && d.getData() != null) {
            try { Folder.choose(this, d.getData()); }
            catch (Exception e) { App.log("Ordner: " + e); say(t("Das ging nicht", "That didn't work"), t("Dieser Ordner lässt sich nicht freigeben. Bitte nimm einen anderen.", "This folder can't be shared. Please pick another one.")); return; }
            if (filterMode == 2) setFilterMode(0);
            else { shown = ""; fillGallery(); }
            readFolder(false);
            return;
        }
        if (q != PICK) return;
        final List<Uri> uris = new ArrayList<Uri>();
        ClipData c = d.getClipData();
        if (c != null) for (int i = 0; i < c.getItemCount(); i++) uris.add(c.getItemAt(i).getUri());
        else if (d.getData() != null) uris.add(d.getData());
        if (uris.isEmpty()) return;
        showBusy(t("Wird übernommen ...", "Adding ..."));
        new Thread() { public void run() {
            Scene last = null;
            final StringBuilder bad = new StringBuilder();
            for (Uri u : uris) {
                try {
                    last = FileImport.run(MainActivity.this, u, new FileImport.Progress() { public void at(final String s) { runOnUiThread(new Runnable() { public void run() { showBusy(s); }}); }});
                }
                catch (Exception e) {
                    String why = e.getMessage() != null ? e.getMessage() : e.toString();
                    App.log("Datei übernehmen: " + why);
                    bad.append(bad.length() > 0 ? "\n" : "").append(why);
                }
            }
            final Scene s = last;
            runOnUiThread(new Runnable() { public void run() {
                showBusy("");
                if (bad.length() > 0) say(t("Das ging nicht", "That didn't work"), bad.toString());
                if (s == null) { refresh(); return; }
                Scene.select(MainActivity.this, s);
                if (filterMode == 2) setFilterMode(0);
                else if (onScene != null) onScene.run();
                changed("scene");
            }});
        }}.start();
    }
}
