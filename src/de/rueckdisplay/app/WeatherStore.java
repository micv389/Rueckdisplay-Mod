package de.rueckdisplay.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Lokales Wetter über Open-Meteo (ohne GPS-Zwang und ohne Shizuku):
 * Nutzer trägt seinen Ort ein, Geocoding findet die Koordinaten, Forecast holt aktuelle Temperatur,
 * Zustand, Min/Max und 4-Stunden-Vorhersage für die Uhr-Zeile und die Wetter-Szene.
 */
final class WeatherStore {
    interface Done { void result(boolean ok, String msg); }

    private static final long REFRESH_MS = 30L * 60L * 1000L;
    private static volatile boolean busy = false;

    static boolean configured(Context c) {
        SharedPreferences p = App.prefs(c);
        return p.getString("weather_city", "").trim().length() > 0 && p.contains("weather_lat");
    }

    static String cityLabel(Context c) {
        SharedPreferences p = App.prefs(c);
        String lbl = p.getString("weather_label", "").trim();
        if (lbl.length() > 0) return lbl;
        return p.getString("weather_city", "").trim();
    }

    static boolean isFahrenheit(Context c) {
        return "F".equals(App.prefs(c).getString("weather_unit", "C"));
    }

    static void setFahrenheit(Context c, boolean f) {
        App.prefs(c).edit().putString("weather_unit", f ? "F" : "C").apply();
    }

    static boolean hasFreshData(Context c) {
        SharedPreferences p = App.prefs(c);
        long at = p.getLong("weather_at", 0L);
        return at > 0L && (System.currentTimeMillis() - at) < 6L * 3600L * 1000L && p.contains("weather_temp_c");
    }

    private static float toUnit(float tempC, boolean f) {
        return f ? (tempC * 9f / 5f + 32f) : tempC;
    }

    static String summary(Context c) {
        if (!hasFreshData(c)) return "";
        SharedPreferences p = App.prefs(c);
        boolean f = isFahrenheit(c);
        float t = toUnit(p.getFloat("weather_temp_c", 0f), f);
        int code = p.getInt("weather_code", 2);
        boolean day = p.getBoolean("weather_day", true);
        String city = cityLabel(c);
        String deg = Math.round(t) + (f ? "°F" : "°");
        String sym = glyph(code, day);
        return city.length() > 0 ? (sym + " " + deg + " · " + city) : (sym + " " + deg);
    }

    static JSONObject toEnvJson(Context c) {
        JSONObject o = new JSONObject();
        SharedPreferences p = App.prefs(c);
        boolean f = isFahrenheit(c);
        boolean fresh = hasFreshData(c);
        try {
            o.put("hasData", fresh);
            o.put("city", cityLabel(c));
            o.put("unit", f ? "F" : "C");
            if (fresh) {
                float tempC = p.getFloat("weather_temp_c", 0f);
                float minC = p.getFloat("weather_min_c", tempC);
                float maxC = p.getFloat("weather_max_c", tempC);
                int code = p.getInt("weather_code", 2);
                boolean day = p.getBoolean("weather_day", true);
                o.put("temp", toUnit(tempC, f));
                o.put("min", toUnit(minC, f));
                o.put("max", toUnit(maxC, f));
                o.put("code", code);
                o.put("isDay", day);
                o.put("desc", describe(code));
                JSONArray rawH = new JSONArray(p.getString("weather_hourly", "[]"));
                JSONArray outH = new JSONArray();
                for (int i = 0; i < rawH.length(); i++) {
                    JSONObject h = rawH.optJSONObject(i);
                    if (h == null) continue;
                    outH.put(new JSONObject()
                            .put("t", h.optString("t", ""))
                            .put("v", toUnit((float) h.optDouble("vc", tempC), f))
                            .put("c", h.optInt("c", code))
                            .put("d", h.optBoolean("d", day)));
                }
                o.put("hourly", outH);
            }
        } catch (Exception ignored) {}
        return o;
    }

    static String glyph(int code, boolean day) {
        if (code == 0) return day ? "☀" : "☾";
        if (code == 1 || code == 2) return day ? "⛅" : "☁";
        if (code == 3) return "☁";
        if (code == 45 || code == 48) return "〰";
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return "☂";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "❄";
        if (code >= 95) return "⚡";
        return "⛅";
    }

    static String describe(int code) {
        if (code == 0) return Lang.of("Klar", "Clear");
        if (code == 1) return Lang.of("Meist klar", "Mostly clear");
        if (code == 2) return Lang.of("Leicht bewölkt", "Partly cloudy");
        if (code == 3) return Lang.of("Bewölkt", "Overcast");
        if (code == 45 || code == 48) return Lang.of("Nebel", "Fog");
        if (code >= 51 && code <= 57) return Lang.of("Nieselregen", "Drizzle");
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return Lang.of("Regen", "Rain");
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return Lang.of("Schnee", "Snow");
        if (code >= 95) return Lang.of("Gewitter", "Thunderstorm");
        return Lang.of("Wechselhaft", "Cloudy");
    }

    static void searchAndSave(final Context context, final String rawCity, final Done cb) {
        final String city = rawCity == null ? "" : rawCity.trim();
        if (city.length() == 0) {
            postDone(cb, false, Lang.of("Bitte einen Ort eingeben", "Please enter a city"));
            return;
        }
        final Context app = context.getApplicationContext();
        Thread th = new Thread(new Runnable() { public void run() {
            try {
                String lang = Lang.german() ? "de" : "en";
                String url = "https://geocoding-api.open-meteo.com/v1/search?name="
                        + URLEncoder.encode(city, "UTF-8") + "&count=1&language=" + lang + "&format=json";
                JSONObject root = new JSONObject(httpGet(url));
                JSONArray res = root.optJSONArray("results");
                if (res == null || res.length() == 0) {
                    postDone(cb, false, Lang.of("Ort nicht gefunden: ", "City not found: ") + city);
                    return;
                }
                JSONObject hit = res.getJSONObject(0);
                double lat = hit.getDouble("latitude");
                double lon = hit.getDouble("longitude");
                String name = hit.optString("name", city);
                String admin = hit.optString("admin1", "");
                String country = hit.optString("country_code", "");
                App.prefs(app).edit()
                        .putString("weather_city", city)
                        .putString("weather_label", name)
                        .putString("weather_lat", String.valueOf(lat))
                        .putString("weather_lon", String.valueOf(lon))
                        .commit();
                App.log("Wetter-Ort: " + name + (admin.length() > 0 ? ", " + admin : "") + " (" + country + ")");
                fetchForecastSync(app, lat, lon);
                App.MAIN.post(new Runnable() { public void run() {
                    RearActivity.refreshEnv();
                    RearActivity.restyle();
                }});
                postDone(cb, true, name);
            } catch (Throwable t) {
                String m = t.getMessage() != null ? t.getMessage() : t.toString();
                App.log("Wetter-Suche: " + m);
                postDone(cb, false, m);
            }
        }}, "weather-geo");
        th.setDaemon(true);
        th.start();
    }

    static void refresh(final Context context, final boolean force, final Done cb) {
        final Context app = context.getApplicationContext();
        SharedPreferences p = App.prefs(app);
        if (!configured(app)) {
            postDone(cb, false, "");
            return;
        }
        long elapsed = System.currentTimeMillis() - p.getLong("weather_at", 0L);
        if (!force && elapsed >= 0L && elapsed < REFRESH_MS) {
            postDone(cb, true, cityLabel(app));
            return;
        }
        if (busy) return;
        busy = true;
        final double lat, lon;
        try {
            lat = Double.parseDouble(p.getString("weather_lat", "0"));
            lon = Double.parseDouble(p.getString("weather_lon", "0"));
        } catch (Exception e) {
            busy = false;
            return;
        }
        Thread th = new Thread(new Runnable() { public void run() {
            try {
                fetchForecastSync(app, lat, lon);
                App.MAIN.post(new Runnable() { public void run() {
                    RearActivity.refreshEnv();
                    RearActivity.restyle();
                }});
                postDone(cb, true, cityLabel(app));
            } catch (Throwable t) {
                String m = t.getMessage() != null ? t.getMessage() : t.toString();
                App.log("Wetter-Abruf: " + m);
                postDone(cb, false, m);
            } finally {
                busy = false;
            }
        }}, "weather-fetch");
        th.setDaemon(true);
        th.start();
    }

    private static void fetchForecastSync(Context app, double lat, double lon) throws Exception {
        String url = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,weather_code,is_day"
                        + "&hourly=temperature_2m,weather_code,is_day"
                        + "&daily=temperature_2m_max,temperature_2m_min"
                        + "&forecast_days=2&timezone=auto",
                lat, lon);
        JSONObject root = new JSONObject(httpGet(url));
        JSONObject cur = root.getJSONObject("current");
        float tempC = (float) cur.getDouble("temperature_2m");
        int code = cur.optInt("weather_code", 2);
        boolean isDay = cur.optInt("is_day", 1) != 0;

        float minC = tempC, maxC = tempC;
        JSONObject daily = root.optJSONObject("daily");
        if (daily != null) {
            JSONArray mins = daily.optJSONArray("temperature_2m_min");
            JSONArray maxs = daily.optJSONArray("temperature_2m_max");
            if (mins != null && mins.length() > 0) minC = (float) mins.optDouble(0, tempC);
            if (maxs != null && maxs.length() > 0) maxC = (float) maxs.optDouble(0, tempC);
        }

        JSONArray next4 = new JSONArray();
        JSONObject hourly = root.optJSONObject("hourly");
        if (hourly != null) {
            JSONArray times = hourly.optJSONArray("time");
            JSONArray temps = hourly.optJSONArray("temperature_2m");
            JSONArray codes = hourly.optJSONArray("weather_code");
            JSONArray days = hourly.optJSONArray("is_day");
            if (times != null && temps != null && codes != null) {
                Calendar nowCal = Calendar.getInstance();
                String nowPrefix = String.format(Locale.US, "%04d-%02d-%02dT%02d",
                        nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH) + 1,
                        nowCal.get(Calendar.DAY_OF_MONTH), nowCal.get(Calendar.HOUR_OF_DAY));
                int startIdx = 0;
                for (int i = 0; i < times.length(); i++) {
                    if (times.optString(i, "").compareTo(nowPrefix) >= 0) { startIdx = i + 1; break; }
                }
                for (int k = 0; k < 4 && (startIdx + k) < times.length(); k++) {
                    int idx = startIdx + k;
                    String iso = times.optString(idx, "");
                    int tPos = iso.indexOf('T');
                    String hhmm = (tPos >= 0 && tPos + 6 <= iso.length()) ? iso.substring(tPos + 1, tPos + 6) : "";
                    boolean hDay = days == null ? isDay : (days.optInt(idx, 1) != 0);
                    next4.put(new JSONObject()
                            .put("t", hhmm)
                            .put("vc", temps.optDouble(idx, tempC))
                            .put("c", codes.optInt(idx, code))
                            .put("d", hDay));
                }
            }
        }

        App.prefs(app).edit()
                .putFloat("weather_temp_c", tempC)
                .putFloat("weather_min_c", minC)
                .putFloat("weather_max_c", maxC)
                .putInt("weather_code", code)
                .putBoolean("weather_day", isDay)
                .putString("weather_hourly", next4.toString())
                .putLong("weather_at", System.currentTimeMillis())
                .commit();
        App.log("Wetter aktualisiert: " + Math.round(tempC) + "°C (" + describe(code) + ")");
    }

    private static String httpGet(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "Rueckdisplay-Mod/" + MainActivity.VERSION);
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            conn.disconnect();
        }
    }

    private static void postDone(final Done cb, final boolean ok, final String msg) {
        if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.result(ok, msg); }});
    }

    private WeatherStore() {}
}
