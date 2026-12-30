package de.rueckdisplay.app;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Display;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.Locale;

/**
 * Dynamische Geräte- und Rückdisplay-Erkennung (Xiaomi 17 Pro, 17 Pro Max, 18 Pro, 18 Pro Max)
 * sowie Akku-, Lade-, Ruhezeit- und Energiespar-Prüfungen komplett ohne Shizuku oder Root.
 */
final class RearDevice {
    static final int MODEL_UNKNOWN = 0;
    static final int MODEL_17_PRO = 1;
    static final int MODEL_17_PRO_MAX = 2;
    static final int MODEL_18_PRO = 3;
    static final int MODEL_18_PRO_MAX = 4;

    private static final String[] MARKET_PROPS = {
        "ro.product.marketname",
        "ro.product.odm.marketname",
        "ro.product.vendor.marketname",
        "ro.product.system.marketname",
    };

    private static int cachedModel = -1;

    static int model() {
        if (cachedModel >= 0) return cachedModel;
        int m = detectModel();
        cachedModel = m;
        return m;
    }

    static String modelName() {
        switch (model()) {
            case MODEL_17_PRO: return "Xiaomi 17 Pro";
            case MODEL_17_PRO_MAX: return "Xiaomi 17 Pro Max";
            case MODEL_18_PRO: return "Xiaomi 18 Pro";
            case MODEL_18_PRO_MAX: return "Xiaomi 18 Pro Max";
            default: return Build.MODEL != null && Build.MODEL.length() > 0 ? Build.MODEL : "Xiaomi Rear";
        }
    }

    static boolean isCompactPro() {
        int m = model();
        return m == MODEL_17_PRO || m == MODEL_18_PRO;
    }

    private static int detectModel() {
        for (int i = 0; i < MARKET_PROPS.length; i++) {
            String n = readProp(MARKET_PROPS[i]).toLowerCase(Locale.ROOT);
            int hit = matchMarketName(n);
            if (hit != MODEL_UNKNOWN) return hit;
        }
        String rawModel = Build.MODEL == null ? "" : Build.MODEL.trim();
        int hit = matchMarketName(rawModel.toLowerCase(Locale.ROOT));
        if (hit != MODEL_UNKNOWN) return hit;

        String up = rawModel.toUpperCase(Locale.ROOT);
        if (up.startsWith("2611FPNFA")) return MODEL_18_PRO_MAX;
        if (up.startsWith("2609BPN61")) return MODEL_18_PRO;
        if (up.startsWith("2509FPN0B")) return MODEL_17_PRO_MAX;
        if (up.startsWith("25098PN5A")) return MODEL_17_PRO;

        String[] codes = { Build.DEVICE == null ? "" : Build.DEVICE, Build.PRODUCT == null ? "" : Build.PRODUCT };
        for (int i = 0; i < codes.length; i++) {
            String code = codes[i].trim().toLowerCase(Locale.ROOT);
            if (code.equals("madrid") || code.startsWith("madrid_")) return MODEL_18_PRO_MAX;
            if (code.equals("hongkong") || code.startsWith("hongkong_")) return MODEL_18_PRO;
            if (code.equals("popsicle") || code.startsWith("popsicle_")) return MODEL_17_PRO_MAX;
            if (code.equals("pandora") || code.startsWith("pandora_")) return MODEL_17_PRO;
        }
        return MODEL_UNKNOWN;
    }

    private static int matchMarketName(String s) {
        if (s == null || s.length() == 0) return MODEL_UNKNOWN;
        if (s.indexOf("18 pro max") >= 0) return MODEL_18_PRO_MAX;
        if (s.indexOf("18 pro") >= 0) return MODEL_18_PRO;
        if (s.indexOf("17 pro max") >= 0) return MODEL_17_PRO_MAX;
        if (s.indexOf("17 pro") >= 0) return MODEL_17_PRO;
        return MODEL_UNKNOWN;
    }

    private static String readProp(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            Object v = get.invoke(null, key, "");
            return v instanceof String ? ((String) v).trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** Echte Breite des Rückdisplays im Querformat (z. B. 904 beim 17/18 Pro, 976 beim Pro Max). */
    static int widthPx(Context c) {
        Display d = App.rear(c);
        if (d != null) {
            DisplayMetrics m = new DisplayMetrics();
            d.getRealMetrics(m);
            int w = Math.max(m.widthPixels, m.heightPixels);
            if (w >= 600 && w <= 1600) return w;
        }
        return isCompactPro() ? 904 : 976;
    }

    /** Echte Höhe des Rückdisplays im Querformat (z. B. 572 beim 17/18 Pro, 596 beim Pro Max). */
    static int heightPx(Context c) {
        Display d = App.rear(c);
        if (d != null) {
            DisplayMetrics m = new DisplayMetrics();
            d.getRealMetrics(m);
            int h = Math.min(m.widthPixels, m.heightPixels);
            if (h >= 360 && h <= 1200) return h;
        }
        return isCompactPro() ? 572 : 596;
    }

    /** Dynamische Kartenhöhe passend zum erkannten Rückdisplay-Seitenverhältnis. */
    static int aspectHeight(Context c, int cardWidthPx) {
        int rw = widthPx(c);
        int rh = heightPx(c);
        return Math.max(1, Math.round(cardWidthPx * (float) rh / (float) rw));
    }

    /**
     * Anteil der linken Kameralinsen-Spalte an der Rückdisplay-Breite (0.28..0.38).
     * Liest zuerst den echten DisplayCutout per Reflection (Android 10+) und nutzt sonst
     * das exakte Verhältnis des erkannten Displays (296/904 ≈ 0.327 für Pro, 296/976 ≈ 0.303 für Pro Max).
     */
    static float cameraFraction(Context c) {
        int rw = widthPx(c);
        Display d = App.rear(c);
        if (d != null) {
            int inset = readCutoutLeft(d);
            if (inset > 0 && rw > 0) {
                float f = (float) inset / (float) rw;
                if (f >= 0.25f && f <= 0.42f) return f;
            }
        }
        float raw = 296f / (float) rw;
        if (raw < 0.28f) raw = 0.28f;
        if (raw > 0.38f) raw = 0.38f;
        return raw;
    }

    static String cutoutCssPercent(Context c) {
        float pct = cameraFraction(c) * 100f + 1.0f;
        if (pct < 30.5f) pct = 30.5f;
        if (pct > 37.0f) pct = 37.0f;
        return String.format(Locale.US, "%.1f%%", pct);
    }

    private static int readCutoutLeft(Display d) {
        try {
            Method gm = Display.class.getMethod("getCutout");
            Object cutout = gm.invoke(d);
            if (cutout == null) return 0;
            Method left = cutout.getClass().getMethod("getSafeInsetLeft");
            Object v = left.invoke(cutout);
            return v instanceof Integer ? ((Integer) v).intValue() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    static int batteryPercent(Context c) {
        try {
            Intent i = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (lv >= 0 && sc > 0) return Math.max(0, Math.min(100, lv * 100 / sc));
            }
        } catch (Throwable ignored) {}
        try {
            BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int p = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                if (p >= 0 && p <= 100) return p;
            }
        } catch (Throwable ignored) {}
        return -1;
    }

    static boolean isCharging(Context c) {
        try {
            Intent i = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                int pl = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                return pl != 0 || st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    static int chargingWatts(Context c) {
        if (!isCharging(c)) return 0;
        try {
            Intent i = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int mv = i == null ? 0 : i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
            if (bm == null || mv <= 0) return 0;
            int ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            int abs = Math.abs(ua);
            float ma = abs > 20000 ? (abs / 1000f) : (float) abs;
            float w = (ma * mv) / 1000000f;
            int rw = Math.round(w);
            return rw >= 1 && rw <= 240 ? rw : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    static boolean isQuietNow(Context c) {
        SharedPreferences p = App.prefs(c);
        if (!p.getBoolean("quiet_on", false)) return false;
        int start = p.getInt("quiet_start", 23 * 60);
        int end = p.getInt("quiet_end", 6 * 60);
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        return inQuietWindow(now, start, end);
    }

    static boolean inQuietWindow(int nowMin, int startMin, int endMin) {
        if (startMin == endMin) return false;
        if (startMin < endMin) return nowMin >= startMin && nowMin < endMin;
        return nowMin >= startMin || nowMin < endMin;
    }

    static boolean isLowBatteryBlock(Context c) {
        int lim = App.lowBattLimit(c);
        if (lim <= 0) return false;
        if (isCharging(c)) return false;
        int pct = batteryPercent(c);
        return pct >= 0 && pct <= lim;
    }

    static boolean aodTextAllowed(Context c) {
        return App.aod(c) && !isQuietNow(c) && !isLowBatteryBlock(c);
    }

    static String formatMinutes(int totalMin) {
        int m = ((totalMin % 1440) + 1440) % 1440;
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    private RearDevice() {}
}
