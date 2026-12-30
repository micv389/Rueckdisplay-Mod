package de.rueckdisplay.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Verwaltet eigene Countdown-Termine für die integrierte Countdown-Szene (Hinzufügen, Bearbeiten,
 * Sortieren, Löschen & Zurücksetzen) — lokal gespeichert in SharedPreferences.
 */
final class CountdownStore {
    static final String[] COLORS = {
        "#38bdf8", "#fbbf24", "#34d399", "#a78bfa",
        "#fb7185", "#fb923c", "#60a5fa", "#f8fafc",
    };

    static final class Item {
        final String id, title, dateIso, timeHm, colorHex;
        final boolean repeatYearly;

        Item(String id, String title, String dateIso, String timeHm, String colorHex, boolean repeatYearly) {
            this.id = id;
            this.title = title;
            this.dateIso = dateIso;
            this.timeHm = timeHm;
            this.colorHex = colorHex;
            this.repeatYearly = repeatYearly;
        }
    }

    static boolean isCustomized(Context c) {
        return App.prefs(c).getBoolean("countdown_custom", false);
    }

    static List<Item> defaults() {
        int y = Calendar.getInstance().get(Calendar.YEAR);
        int ny = y + 1;
        List<Item> out = new ArrayList<Item>();
        out.add(new Item("cd_silvester", "Silvester", String.format(Locale.US, "%04d-01-01", ny), "00:00", "#38bdf8", true));
        out.add(new Item("cd_sommer", "Sommeranfang", String.format(Locale.US, "%04d-06-21", ny), "00:00", "#fbbf24", true));
        out.add(new Item("cd_weihnachten", "Weihnachten", String.format(Locale.US, "%04d-12-24", y), "18:00", "#34d399", true));
        return out;
    }

    static List<Item> list(Context c) {
        SharedPreferences p = App.prefs(c);
        if (!p.getBoolean("countdown_custom", false)) return defaults();
        List<Item> out = new ArrayList<Item>();
        try {
            JSONArray a = new JSONArray(p.getString("countdown_events", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                if (id.length() == 0) id = "cd_" + i;
                String title = o.optString("title", "Countdown");
                String date = normalizeDate(o.optString("dateIso", ""));
                String time = normalizeTime(o.optString("timeHm", "00:00"));
                String col = normalizeColor(o.optString("colorHex", COLORS[0]));
                boolean rep = o.optBoolean("repeatYearly", false);
                out.add(new Item(id, title, date, time, col, rep));
            }
        } catch (Exception e) {
            App.log("Countdowns lesen: " + e);
            return defaults();
        }
        return out;
    }

    static String toJson(Context c) {
        return encode(list(c)).toString();
    }

    private static JSONArray encode(List<Item> list) {
        JSONArray a = new JSONArray();
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            try {
                a.put(new JSONObject()
                        .put("id", it.id)
                        .put("title", it.title)
                        .put("dateIso", it.dateIso)
                        .put("timeHm", it.timeHm)
                        .put("colorHex", it.colorHex)
                        .put("repeatYearly", it.repeatYearly));
            } catch (Exception ignored) {}
        }
        return a;
    }

    private static void write(Context c, List<Item> list) {
        App.prefs(c).edit()
                .putString("countdown_events", encode(list).toString())
                .putBoolean("countdown_custom", true)
                .commit();
    }

    static synchronized void save(Context c, Item raw) {
        List<Item> l = new ArrayList<Item>(list(c));
        String id = (raw.id == null || raw.id.trim().length() == 0)
                ? ("cd_" + UUID.randomUUID().toString().substring(0, 8))
                : raw.id.trim();
        String title = (raw.title == null || raw.title.trim().length() == 0) ? "Countdown" : raw.title.trim();
        Item clean = new Item(id, title, normalizeDate(raw.dateIso), normalizeTime(raw.timeHm), normalizeColor(raw.colorHex), raw.repeatYearly);
        boolean replaced = false;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).id.equals(id)) { l.set(i, clean); replaced = true; break; }
        }
        if (!replaced) l.add(clean);
        write(c, l);
    }

    static synchronized void delete(Context c, String id) {
        List<Item> l = new ArrayList<Item>();
        for (Item it : list(c)) if (!it.id.equals(id)) l.add(it);
        write(c, l);
    }

    static synchronized void move(Context c, int index, int delta) {
        List<Item> l = new ArrayList<Item>(list(c));
        int target = index + delta;
        if (index < 0 || index >= l.size() || target < 0 || target >= l.size()) return;
        Item moved = l.remove(index);
        l.add(target, moved);
        write(c, l);
    }

    static synchronized void reset(Context c) {
        App.prefs(c).edit()
                .remove("countdown_events")
                .putBoolean("countdown_custom", false)
                .commit();
    }

    static String normalizeDate(String raw) {
        if (raw != null) {
            String[] p = raw.trim().split("-");
            if (p.length == 3) {
                try {
                    int y = Math.max(2000, Math.min(2199, Integer.parseInt(p[0])));
                    int m = Math.max(1, Math.min(12, Integer.parseInt(p[1])));
                    int d = Math.max(1, Math.min(31, Integer.parseInt(p[2])));
                    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d);
                } catch (Exception ignored) {}
            }
        }
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 30);
        return String.format(Locale.US, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    static String normalizeTime(String raw) {
        if (raw != null) {
            String[] p = raw.trim().split(":");
            if (p.length == 2) {
                try {
                    int h = Math.max(0, Math.min(23, Integer.parseInt(p[0])));
                    int m = Math.max(0, Math.min(59, Integer.parseInt(p[1])));
                    return String.format(Locale.US, "%02d:%02d", h, m);
                } catch (Exception ignored) {}
            }
        }
        return "00:00";
    }

    static String normalizeColor(String raw) {
        if (raw != null) {
            String s = raw.trim();
            if (s.length() == 7 && s.charAt(0) == '#') {
                boolean ok = true;
                for (int i = 1; i < 7; i++) {
                    char ch = s.charAt(i);
                    boolean hex = (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F');
                    if (!hex) { ok = false; break; }
                }
                if (ok) return s.toLowerCase(Locale.US);
            }
        }
        return COLORS[0];
    }

    static int parseColorInt(String hex) {
        try { return android.graphics.Color.parseColor(normalizeColor(hex)); }
        catch (Throwable ignored) { return 0xFF38BDF8; }
    }

    static String formatSubtitle(Item it) {
        String datePart = it.dateIso;
        String[] p = it.dateIso.split("-");
        if (p.length == 3) {
            if (it.repeatYearly) {
                datePart = Lang.german() ? (p[2] + "." + p[1] + ".") : (p[1] + "/" + p[2]);
            } else {
                datePart = Lang.german() ? (p[2] + "." + p[1] + "." + p[0]) : it.dateIso;
            }
        }
        return datePart + " · " + it.timeHm + (it.repeatYearly ? Lang.of(" · Jährlich", " · Yearly") : "");
    }

    private CountdownStore() {}
}
