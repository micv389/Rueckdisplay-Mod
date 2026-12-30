package de.rueckdisplay.app;

import android.app.Application;
import android.app.Notification;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Display;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Gemeinsame Helfer: Einstellungen, Protokoll, Rückdisplay finden. Als Application steht damit auch die Sprache fest, bevor etwas zu sehen ist. */
public final class App extends Application {
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final StringBuilder LOG = new StringBuilder();
    static Runnable logListener;

    @Override public void onCreate() {
        super.onCreate();
        try {
            String vn = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (vn != null) {
                vn = vn.trim();
                if (vn.startsWith("v") || vn.startsWith("V")) vn = vn.substring(1).trim();
                if (!vn.isEmpty()) MainActivity.VERSION = vn;
            }
        } catch (Throwable ignored) {}
        CrashActivity.watch(this);
        Lang.use(prefs(this).getString("lang", ""));
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("s", Context.MODE_PRIVATE); }
    static int rotation(Context c) { return prefs(c).getInt("rot", 0); }
    static boolean fill(Context c) { return prefs(c).getBoolean("fill", true); }
    static boolean lit(Context c) { return prefs(c).getBoolean("lit", false); }
    static boolean avoidCamera(Context c) { return prefs(c).getBoolean("cut", false); }
    static boolean aod(Context c) { return prefs(c).getBoolean("aod", true); }
    static boolean auto(Context c) { return prefs(c).getBoolean("auto", true); }
    static boolean pin(Context c) { return prefs(c).getBoolean("pin", true); }
    static boolean lockXiaomi(Context c) { return prefs(c).getBoolean("lock_xiaomi", true); }
    static boolean music(Context c) { return prefs(c).getBoolean("music", true); }
    static boolean live(Context c) { return prefs(c).getBoolean("live", true); }
    static boolean messages(Context c) { return prefs(c).getBoolean("messages", true); }
    static boolean messageText(Context c) { return prefs(c).getBoolean("messagetext", false); }

    // Konfigurierbare Wischgesten hinten (komplett ohne Shizuku)
    static final String G_CAMERA = "camera", G_NEXT = "next", G_PREV = "prev",
            G_PICKER = "picker", G_SLEEP = "sleep", G_XIAOMI = "xiaomi", G_NONE = "none";
    static String gestureRight(Context c) { return prefs(c).getString("g_right", G_CAMERA); }
    static String gestureLeft(Context c) { return prefs(c).getString("g_left", G_NEXT); }
    static String gestureUp(Context c) {
        SharedPreferences p = prefs(c);
        if (p.contains("g_up")) return p.getString("g_up", G_NONE);
        return lockXiaomi(c) ? G_NONE : G_XIAOMI;
    }
    static String gestureDown(Context c) { return prefs(c).getString("g_down", G_PICKER); }

    // Ruhezeit, Akku-Untergrenze & Lade-Anzeige
    static boolean quietOn(Context c) { return prefs(c).getBoolean("quiet_on", false); }
    static int quietStartMin(Context c) { return prefs(c).getInt("quiet_start", 23 * 60); }
    static int quietEndMin(Context c) { return prefs(c).getInt("quiet_end", 6 * 60); }
    static int lowBattLimit(Context c) { return prefs(c).getInt("low_batt", 0); }
    static boolean chargeOverlay(Context c) { return prefs(c).getBoolean("charge_overlay", true); }

    static void log(final String s) {
        MAIN.post(new Runnable() { public void run() {
            LOG.append(new SimpleDateFormat("HH:mm:ss", Locale.GERMANY).format(new Date())).append("  ").append(s).append('\n');
            if (LOG.length() > 12000) LOG.delete(0, LOG.length() - 9000);
            if (logListener != null) logListener.run();
        }});
    }
    static String logText() { return LOG.toString(); }
    static void clearLog() { LOG.setLength(0); if (logListener != null) logListener.run(); }

    static String describe(Display d) {
        DisplayMetrics m = new DisplayMetrics();
        d.getRealMetrics(m);
        return "Display " + d.getDisplayId() + " (" + m.widthPixels + "x" + m.heightPixels + ", Status " + d.getState() + ")";
    }

    /** Registriert System-Broadcasts Android-14/15-konform mit RECEIVER_EXPORTED (ohne Compile-SDK-Zwang). */
    static void registerSystemReceiver(Context c, BroadcastReceiver r, IntentFilter f) {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                Context.class.getMethod("registerReceiver", BroadcastReceiver.class, IntentFilter.class, int.class)
                        .invoke(c, r, f, 2); // Context.RECEIVER_EXPORTED
                return;
            } catch (Throwable ignored) {}
        }
        c.registerReceiver(r, f);
    }

    /** Startet den Vordergrunddienst Android-14/15-konform mit FOREGROUND_SERVICE_TYPE_DATA_SYNC (1). */
    static void startForegroundDataSync(Service s, int id, Notification n) {
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                Service.class.getMethod("startForeground", int.class, Notification.class, int.class)
                        .invoke(s, id, n, 1); // ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                return;
            } catch (Throwable ignored) {}
        }
        s.startForeground(id, n);
    }

    /** Das Rückdisplay: ein kleines, nicht privates Zweitdisplay. */
    static Display rear(Context c) {
        DisplayManager dm = (DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE);
        Display fallback = null;
        for (Display d : dm.getDisplays()) {
            if (d.getDisplayId() == Display.DEFAULT_DISPLAY || (d.getFlags() & Display.FLAG_PRIVATE) != 0) continue;
            DisplayMetrics m = new DisplayMetrics();
            d.getRealMetrics(m);
            int a = Math.max(m.widthPixels, m.heightPixels), b = Math.min(m.widthPixels, m.heightPixels);
            if (a >= 880 && a <= 1000 && b >= 550 && b <= 620) return d;
            if (d.getDisplayId() == 1) fallback = d;
        }
        return fallback;
    }
}
