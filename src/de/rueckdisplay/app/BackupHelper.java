package de.rueckdisplay.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/** Exportiert und importiert alle App-Einstellungen (Web-URLs, Countdowns, Wetter, Uhr, Gesten, Ruhezeit) als JSON. */
final class BackupHelper {
    private static final Set<String> ALLOWED_KEYS = new HashSet<String>(Arrays.asList(
        "scene", "lang", "filter", "rot", "fill", "lit", "cut", "aod", "auto", "pin", "lock_xiaomi",
        "music", "live", "messages", "messagetext", "player",
        "clock", "look", "ink", "size", "date", "pos", "anchor", "seconds", "battery", "weather", "looks",
        "webs", "hidden_scenes",
        "countdown_events", "countdown_custom",
        "weather_auto", "weather_city", "weather_label", "weather_lat", "weather_lon", "weather_unit",
        "g_left", "g_right", "g_up", "g_down",
        "quiet_on", "quiet_start", "quiet_end", "low_batt", "charge_overlay"
    ));

    static String exportJson(Context c) {
        try {
            SharedPreferences p = App.prefs(c);
            JSONObject root = new JSONObject();
            root.put("app", "Rueckdisplay-Mod");
            root.put("version", MainActivity.VERSION);
            JSONObject data = new JSONObject();
            Map<String, ?> all = p.getAll();
            for (Map.Entry<String, ?> e : all.entrySet()) {
                String k = e.getKey();
                if (!ALLOWED_KEYS.contains(k)) continue;
                Object v = e.getValue();
                if (v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof String) {
                    data.put(k, v);
                }
            }
            root.put("prefs", data);
            return root.toString(2);
        } catch (Exception e) {
            App.log("Backup-Export: " + e);
            return "{}";
        }
    }

    static int importJson(Context c, String raw) throws Exception {
        if (raw == null || raw.trim().length() == 0) {
            throw new Exception(Lang.of("Zwischenablage ist leer", "Clipboard is empty"));
        }
        JSONObject root = new JSONObject(raw.trim());
        JSONObject data = root.has("prefs") ? root.getJSONObject("prefs") : root;
        SharedPreferences.Editor ed = App.prefs(c).edit();
        int count = 0;
        for (Iterator<String> it = data.keys(); it.hasNext(); ) {
            String k = it.next();
            if (!ALLOWED_KEYS.contains(k)) continue;
            Object v = data.opt(k);
            if (v instanceof Boolean) { ed.putBoolean(k, ((Boolean) v).booleanValue()); count++; }
            else if (v instanceof Number) { ed.putInt(k, ((Number) v).intValue()); count++; }
            else if (v instanceof String) { ed.putString(k, (String) v); count++; }
        }
        if (count == 0) {
            throw new Exception(Lang.of("Keine gültigen Einstellungen im JSON gefunden", "No valid settings found in JSON"));
        }
        ed.commit();
        Lang.use(App.prefs(c).getString("lang", ""));
        Thumbs.stale();
        App.log("Backup importiert (" + count + " Einträge)");
        return count;
    }

    private BackupHelper() {}
}
