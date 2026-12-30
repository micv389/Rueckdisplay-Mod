package de.rueckdisplay.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Lokales Wetter über Open-Meteo (komplett ohne Shizuku):
 * Wahlweise mit manuellem Ortsnamen (ohne Standort-Freigabe) oder optional mit
 * automatischem Handy-Standort (ACCESS_COARSE_LOCATION, Stadt-Genauigkeit).
 */
final class WeatherStore {
    interface Done { void result(boolean ok, String msg); }

    static final String PERM_LOCATION = "android.permission.ACCESS_COARSE_LOCATION";
    private static final String PERM_FINE = "android.permission.ACCESS_FINE_LOCATION";
    private static final long REFRESH_MS = 30L * 60L * 1000L;
    private static final long CACHED_FIX_MAX_AGE_MS = 20L * 60L * 1000L;
    private static final long FIX_TIMEOUT_MS = 8_000L;
    private static volatile boolean busy = false;

    static boolean useDeviceLocation(Context c) {
        return App.prefs(c).getBoolean("weather_auto", false);
    }

    static void setUseDeviceLocation(Context c, boolean on) {
        App.prefs(c).edit().putBoolean("weather_auto", on).commit();
    }

    static boolean hasLocationPermission(Context c) {
        try {
            return c.checkSelfPermission(PERM_LOCATION) == PackageManager.PERMISSION_GRANTED
                    || c.checkSelfPermission(PERM_FINE) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean hasManualCity(Context c) {
        SharedPreferences p = App.prefs(c);
        return p.getString("weather_city", "").trim().length() > 0 && p.contains("weather_lat");
    }

    static boolean autoActive(Context c) {
        return useDeviceLocation(c) && hasLocationPermission(c);
    }

    static boolean configured(Context c) {
        return autoActive(c) || hasManualCity(c);
    }

    static String manualCityLabel(Context c) {
        SharedPreferences p = App.prefs(c);
        String lbl = p.getString("weather_label", "").trim();
        if (lbl.length() > 0) return lbl;
        return p.getString("weather_city", "").trim();
    }

    static String autoCityLabel(Context c) {
        return App.prefs(c).getString("weather_auto_label", "").trim();
    }

    static String cityLabel(Context c) {
        SharedPreferences p = App.prefs(c);
        boolean autoSrc = "auto".equals(p.getString("weather_src", ""));
        if (autoActive(c) && (autoSrc || !hasManualCity(c))) {
            String autoLbl = p.getString("weather_auto_label", "").trim();
            return autoLbl.length() > 0 ? autoLbl : Lang.of("Aktueller Standort", "Current location");
        }
        String manual = manualCityLabel(c);
        if (manual.length() > 0) return manual;
        if (autoActive(c)) {
            String autoLbl = p.getString("weather_auto_label", "").trim();
            return autoLbl.length() > 0 ? autoLbl : Lang.of("Aktueller Standort", "Current location");
        }
        return "";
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

    /** Speichert einen manuell eingegebenen Ort und schaltet auf manuellen Modus um. */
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
                        .putBoolean("weather_auto", false)
                        .putString("weather_src", "manual")
                        .putString("weather_city", city)
                        .putString("weather_label", name)
                        .putString("weather_lat", String.valueOf(lat))
                        .putString("weather_lon", String.valueOf(lon))
                        .commit();
                App.log("Wetter-Ort (manuell): " + name + (admin.length() > 0 ? ", " + admin : "") + " (" + country + ")");
                fetchForecastSync(app, lat, lon, "manual");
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
        refresh(context, force, true, cb);
    }

    static void refresh(final Context context, final boolean force, final boolean allowActiveLocation, final Done cb) {
        final Context app = context.getApplicationContext();
        final SharedPreferences p = App.prefs(app);
        if (!configured(app)) {
            postDone(cb, false, Lang.of("Kein Ort oder Standort eingerichtet", "No city or location set"));
            return;
        }
        long elapsed = System.currentTimeMillis() - p.getLong("weather_at", 0L);
        if (!force && elapsed >= 0L && elapsed < REFRESH_MS) {
            postDone(cb, true, cityLabel(app));
            return;
        }
        if (busy) return;
        busy = true;
        Thread th = new Thread(new Runnable() { public void run() {
            try {
                boolean wantAuto = autoActive(app);
                double lat = 0.0, lon = 0.0;
                String src = "manual";
                boolean haveCoords = false;

                if (wantAuto) {
                    Location loc = findDeviceLocation(app, allowActiveLocation);
                    if (loc != null) {
                        lat = loc.getLatitude();
                        lon = loc.getLongitude();
                        src = "auto";
                        haveCoords = true;
                        String resolvedName = reverseGeocodeCity(app, lat, lon);
                        App.prefs(app).edit()
                                .putString("weather_auto_lat", String.valueOf(lat))
                                .putString("weather_auto_lon", String.valueOf(lon))
                                .putString("weather_auto_label", resolvedName)
                                .commit();
                        App.log("Standort erkannt: " + (resolvedName.length() > 0 ? resolvedName : "Koordinaten"));
                    } else if (p.contains("weather_auto_lat") && p.contains("weather_auto_lon")) {
                        lat = parseDoubleSafe(p.getString("weather_auto_lat", "0"));
                        lon = parseDoubleSafe(p.getString("weather_auto_lon", "0"));
                        if (lat != 0.0 || lon != 0.0) {
                            src = "auto";
                            haveCoords = true;
                        }
                    }
                }

                if (!haveCoords && hasManualCity(app)) {
                    lat = parseDoubleSafe(p.getString("weather_lat", "0"));
                    lon = parseDoubleSafe(p.getString("weather_lon", "0"));
                    src = "manual";
                    haveCoords = (lat != 0.0 || lon != 0.0);
                    if (wantAuto && haveCoords) {
                        App.log("Standort nicht verfügbar – nutze gespeicherten Ort: " + manualCityLabel(app));
                    }
                }

                if (!haveCoords) {
                    postDone(cb, false, Lang.of("Standort konnte nicht ermittelt werden (Standortdienste an?)",
                            "Could not determine location (is Location turned on?)"));
                    return;
                }

                fetchForecastSync(app, lat, lon, src);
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

    private static double parseDoubleSafe(String s) {
        try { return Double.parseDouble(s); } catch (Exception ignored) { return 0.0; }
    }

    /** Liest den ungefähren Handy-Standort (zuletzt bekannten Fix zuerst, sonst einmaliges Update mit Timeout). */
    private static Location findDeviceLocation(Context app, boolean allowActiveRequest) {
        if (!hasLocationPermission(app)) return null;
        final LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;

        String[] providers = { "fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER };
        Location bestCached = null;
        for (int i = 0; i < providers.length; i++) {
            try {
                Location l = lm.getLastKnownLocation(providers[i]);
                if (l != null && (bestCached == null || l.getTime() > bestCached.getTime())) {
                    bestCached = l;
                }
            } catch (Throwable ignored) {}
        }
        if (bestCached != null && (System.currentTimeMillis() - bestCached.getTime()) < CACHED_FIX_MAX_AGE_MS) {
            return bestCached;
        }
        if (!allowActiveRequest || Looper.myLooper() == Looper.getMainLooper()) {
            return bestCached;
        }

        final AtomicReference<Location> freshRef = new AtomicReference<Location>(null);
        final CountDownLatch latch = new CountDownLatch(1);
        final LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location loc) {
                if (loc != null && freshRef.compareAndSet(null, loc)) {
                    latch.countDown();
                }
            }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
            @Override public void onProviderEnabled(String provider) {}
            @Override public void onProviderDisabled(String provider) {}
        };

        final String[] reqProviders = { "fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER };
        final boolean[] requestedAny = { false };
        final CountDownLatch regLatch = new CountDownLatch(1);
        App.MAIN.post(new Runnable() { public void run() {
            try {
                for (int i = 0; i < reqProviders.length; i++) {
                    String pr = reqProviders[i];
                    try {
                        if ("fused".equals(pr) || lm.isProviderEnabled(pr)) {
                            lm.requestLocationUpdates(pr, 0L, 0f, listener, Looper.getMainLooper());
                            requestedAny[0] = true;
                        }
                    } catch (Throwable ignored) {}
                }
            } finally {
                regLatch.countDown();
            }
        }});
        try { regLatch.await(1500L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
        if (requestedAny[0]) {
            try { latch.await(FIX_TIMEOUT_MS, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
            App.MAIN.post(new Runnable() { public void run() {
                try { lm.removeUpdates(listener); } catch (Throwable ignored) {}
            }});
        }
        Location fresh = freshRef.get();
        return fresh != null ? fresh : bestCached;
    }

    /** Löst Koordinaten über Androids integrierten Geocoder in einen Ortsnamen auf (Fallback: ""). */
    private static String reverseGeocodeCity(Context app, double lat, double lon) {
        try {
            if (!Geocoder.isPresent()) return "";
            Geocoder gc = new Geocoder(app, Lang.locale());
            List<Address> list = gc.getFromLocation(lat, lon, 1);
            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                String name = a.getLocality();
                if (name == null || name.trim().length() == 0) name = a.getSubAdminArea();
                if (name == null || name.trim().length() == 0) name = a.getAdminArea();
                if (name != null) return name.trim();
            }
        } catch (Throwable ignored) {}
        return "";
    }

    private static void fetchForecastSync(Context app, double lat, double lon, String src) throws Exception {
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
                .putString("weather_src", src)
                .putFloat("weather_temp_c", tempC)
                .putFloat("weather_min_c", minC)
                .putFloat("weather_max_c", maxC)
                .putInt("weather_code", code)
                .putBoolean("weather_day", isDay)
                .putString("weather_hourly", next4.toString())
                .putLong("weather_at", System.currentTimeMillis())
                .commit();
        App.log("Wetter aktualisiert (" + src + "): " + Math.round(tempC) + "°C (" + describe(code) + ")");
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
