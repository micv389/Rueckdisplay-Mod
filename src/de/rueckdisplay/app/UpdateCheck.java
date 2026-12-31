package de.rueckdisplay.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Prüft GitHub-Releases für micv389/Rueckdisplay-Mod (automatisch alle 24 h oder manuell),
 * merkt sich ausgeblendete Versionen und zeigt einmalig eine Push-Benachrichtigung.
 */
final class UpdateCheck {
    static final String REPO = "micv389/Rueckdisplay-Mod";
    private static final String API_URL = "https://api.github.com/repos/" + REPO + "/releases/latest";
    private static final String PREFS = "release_updates";
    private static final String K_CHECKED_AT = "checked_at";
    private static final String K_TAG = "release_tag";
    private static final String K_NAME = "release_name";
    private static final String K_NOTES = "release_notes";
    private static final String K_URL = "release_url";
    private static final String K_APK_URL = "release_apk_url";
    static final String EXTRA_AUTO_APK_URL = "extra_auto_apk_url";
    static final String EXTRA_AUTO_APK_TAG = "extra_auto_apk_tag";
    private static final AtomicBoolean downloading = new AtomicBoolean(false);
    private static final String K_DISMISSED = "dismissed_tag";
    private static final String K_NOTIFIED = "notified_tag";
    private static final String K_ETAG = "release_etag";
    private static final long CHECK_INTERVAL_MS = 30L * 60L * 1000L;
    private static final String CHANNEL_ID = "updates";
    private static final int NOTIFICATION_ID = 2;

    static final class Release {
        final String tag, name, notes, url, apkUrl;
        Release(String tag, String name, String notes, String url) {
            this(tag, name, notes, url, "");
        }
        Release(String tag, String name, String notes, String url, String apkUrl) {
            this.tag = tag; this.name = name; this.notes = notes; this.url = url;
            this.apkUrl = apkUrl != null ? apkUrl : "";
        }
    }

    interface DownloadCallback {
        void onProgress(int pct, String text);
        void onReady(File apkFile);
        void onError(String message);
    }

    static final class State {
        final boolean checked;
        final Release release;
        final String dismissedTag;
        final String error;
        State(boolean checked, Release release, String dismissedTag, String error) {
            this.checked = checked; this.release = release; this.dismissedTag = dismissedTag; this.error = error;
        }
        boolean hasNewer() { return release != null && newer(release.tag, MainActivity.VERSION); }
        boolean isDismissed() { return release != null && release.tag.equals(dismissedTag); }
    }

    interface Callback { void onResult(State state); }

    private static volatile boolean checking = false;

    static boolean isChecking() { return checking; }

    static State state(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return new State(p.getLong(K_CHECKED_AT, 0L) != 0L, cached(p), p.getString(K_DISMISSED, null), null);
    }

    static void dismiss(Context c, String tag) {
        if (tag == null) return;
        String clean = tag.trim();
        if (clean.isEmpty()) return;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_DISMISSED, clean).apply();
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIFICATION_ID);
        } catch (Throwable ignored) {}
    }

    static void clearDismissed(Context c) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(K_DISMISSED).apply();
    }

    static void check(final Context context, final boolean force, final Callback cb) {
        final Context app = context.getApplicationContext();
        SharedPreferences p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long elapsed = System.currentTimeMillis() - p.getLong(K_CHECKED_AT, 0L);
        if (!force && elapsed >= 0L && elapsed < CHECK_INTERVAL_MS) {
            final State st = state(app);
            if (st.hasNewer()) notifyIfNew(app, st.release, false);
            if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onResult(st); }});
            return;
        }
        if (checking) return;
        checking = true;
        Thread th = new Thread(new Runnable() { public void run() {
            State res;
            try {
                SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                String oldEtag = sp.getString(K_ETAG, null);
                FetchResult fr = fetch(oldEtag);
                if (fr.notModified) {
                    sp.edit().putLong(K_CHECKED_AT, System.currentTimeMillis()).apply();
                } else {
                    save(app, fr.release, fr.etag);
                }
                if (force) clearDismissed(app);
                res = state(app);
                if (res.hasNewer()) notifyIfNew(app, res.release, false);
                String logTag = res.release != null ? res.release.tag : "-";
                App.log("Update-Check: " + logTag + (fr.notModified ? " (304 unverändert)" : "") + (res.hasNewer() ? " (neu verfügbar)" : " (aktuell)"));
            } catch (Throwable t) {
                String msg = t.getMessage();
                if (msg == null || msg.trim().isEmpty()) {
                    msg = Lang.of("Update-Prüfung fehlgeschlagen", "Update check failed");
                }
                SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                res = new State(sp.getLong(K_CHECKED_AT, 0L) != 0L, cached(sp), sp.getString(K_DISMISSED, null), msg);
                App.log("Update-Check Fehler: " + msg);
            } finally {
                checking = false;
            }
            final State finalRes = res;
            if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onResult(finalRes); }});
        }}, "update-check");
        th.setDaemon(true);
        th.start();
    }

    private static final class FetchResult {
        final boolean notModified;
        final Release release;
        final String etag;
        FetchResult(boolean notModified, Release release, String etag) {
            this.notModified = notModified; this.release = release; this.etag = etag;
        }
    }

    private static FetchResult fetch(String etag) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(API_URL).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        conn.setRequestProperty("User-Agent", "Rueckdisplay-Mod/" + MainActivity.VERSION);
        if (etag != null && !etag.trim().isEmpty()) {
            conn.setRequestProperty("If-None-Match", etag.trim());
        }
        try {
            int code = conn.getResponseCode();
            if (code == 304) {
                return new FetchResult(true, null, etag);
            }
            if (code < 200 || code >= 300) {
                throw new Exception("GitHub HTTP " + code);
            }
            String newEtag = conn.getHeaderField("ETag");
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new FetchResult(false, parse(new String(out.toByteArray(), "UTF-8")), newEtag);
        } finally {
            conn.disconnect();
        }
    }

    static Release parse(String body) throws Exception {
        JSONObject o = new JSONObject(body);
        String tag = o.optString("tag_name", "").trim();
        String url = o.optString("html_url", "").trim();
        if (tag.isEmpty() || url.isEmpty()) throw new Exception("Ungültige Release-Antwort");
        URI uri = new URI(url);
        if (!"https".equals(uri.getScheme()) || !"github.com".equals(uri.getHost())
                || uri.getPath() == null || !uri.getPath().startsWith("/" + REPO + "/releases/")) {
            throw new Exception("Unerwarteter Release-Link");
        }
        String name = o.optString("name", "").trim();
        if (name.isEmpty()) name = tag;
        String notes = o.optString("body", "");
        String matchedApk = "";
        String fallbackApk = "";
        JSONArray assets = o.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) continue;
                String an = a.optString("name", "").trim();
                String au = a.optString("browser_download_url", "").trim();
                if (!an.toLowerCase(Locale.US).endsWith(".apk") || !au.startsWith("https://")) continue;
                if (fallbackApk.isEmpty()) fallbackApk = au;
                if (!an.toLowerCase(Locale.US).contains("musik")) {
                    matchedApk = au;
                    break;
                }
            }
        }
        return new Release(tag, name, notes, url, !matchedApk.isEmpty() ? matchedApk : fallbackApk);
    }

    private static void save(Context c, Release r, String etag) {
        SharedPreferences.Editor ed = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(K_CHECKED_AT, System.currentTimeMillis())
                .putString(K_TAG, r.tag)
                .putString(K_NAME, r.name)
                .putString(K_NOTES, r.notes)
                .putString(K_URL, r.url)
                .putString(K_APK_URL, r.apkUrl);
        if (etag != null && !etag.trim().isEmpty()) ed.putString(K_ETAG, etag.trim());
        ed.apply();
    }

    private static Release cached(SharedPreferences p) {
        String tag = p.getString(K_TAG, null);
        String url = p.getString(K_URL, null);
        if (tag == null || tag.trim().isEmpty() || url == null || url.trim().isEmpty()) return null;
        String name = p.getString(K_NAME, tag);
        String notes = p.getString(K_NOTES, "");
        String apkUrl = p.getString(K_APK_URL, "");
        return new Release(tag, name != null && !name.trim().isEmpty() ? name : tag, notes != null ? notes : "", url, apkUrl != null ? apkUrl : "");
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Class<?> chCls = Class.forName("android.app.NotificationChannel");
            Object ch = chCls.getConstructor(String.class, CharSequence.class, int.class)
                    .newInstance(CHANNEL_ID, Lang.of("App-Updates", "App updates"), 3); // IMPORTANCE_DEFAULT = 3
            NotificationManager.class.getMethod("createNotificationChannel", chCls).invoke(nm, ch);
        } catch (Throwable ignored) {}
    }

    static void notifyIfNew(Context c, Release r, boolean force) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!force && r.tag.equals(p.getString(K_DISMISSED, null))) return;
        if (!force && r.tag.equals(p.getString(K_NOTIFIED, null))) return;
        if (Build.VERSION.SDK_INT >= 33) {
            if (c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return;
        }
        try {
            ensureChannel(c);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(c, CHANNEL_ID);
            } else {
                b = new Notification.Builder(c);
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000; // FLAG_IMMUTABLE
            Intent openApp = new Intent(c, MainActivity.class);
            openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent appPi = PendingIntent.getActivity(c, NOTIFICATION_ID, openApp, flags);

            Intent openRel;
            String actLabel;
            if (r.apkUrl != null && r.apkUrl.startsWith("https://")) {
                openRel = new Intent(c, MainActivity.class);
                openRel.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                openRel.putExtra(EXTRA_AUTO_APK_URL, r.apkUrl);
                openRel.putExtra(EXTRA_AUTO_APK_TAG, r.tag);
                actLabel = Lang.of("Jetzt updaten", "Update now");
            } else {
                openRel = new Intent(Intent.ACTION_VIEW, Uri.parse(r.url));
                actLabel = Lang.of("Release öffnen", "View release");
            }
            PendingIntent relPi = PendingIntent.getActivity(c, NOTIFICATION_ID + 1, openRel, flags);

            String tagLabel = displayTag(r.tag);
            String title = Lang.of("Rückdisplay-Mod " + tagLabel + " verfügbar", "Rückdisplay-Mod " + tagLabel + " available");
            String text = Lang.of("Installiert: v" + MainActivity.VERSION + " · Tippen zum Öffnen",
                    "Installed: v" + MainActivity.VERSION + " · Tap to open");
            String preview = plain(r.notes);
            if (preview.length() > 160) preview = preview.substring(0, 160) + "…";
            String big = preview.isEmpty() ? text : (text + "\n" + preview);

            Notification n = b.setSmallIcon(R.drawable.ic_note)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(big))
                    .setContentIntent(appPi)
                    .addAction(new Notification.Action.Builder(R.drawable.ic_note,
                            actLabel, relPi).build())
                    .setAutoCancel(true)
                    .build();
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(NOTIFICATION_ID, n);
                p.edit().putString(K_NOTIFIED, r.tag).apply();
            }
        } catch (Throwable t) {
            App.log("Update-Mitteilung: " + t);
        }
    }

    static String displayTag(String tag) {
        if (tag == null) return "";
        String t = tag.trim();
        return t.startsWith("v") || t.startsWith("V") ? ("v" + t.substring(1)) : ("v" + t);
    }

    /** Vergleicht numerische Versionsteile (z. B. v1.29 > v1.28). */
    static boolean newer(String remoteTag, String localVersion) {
        List<Integer> r = nums(remoteTag);
        List<Integer> l = nums(localVersion);
        if (r.isEmpty() || l.isEmpty()) return false;
        int max = Math.max(r.size(), l.size());
        for (int i = 0; i < max; i++) {
            int rv = i < r.size() ? r.get(i) : 0;
            int lv = i < l.size() ? l.get(i) : 0;
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    private static List<Integer> nums(String raw) {
        List<Integer> out = new ArrayList<Integer>();
        if (raw == null) return out;
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        int cut = s.indexOf('-');
        if (cut >= 0) s = s.substring(0, cut);
        cut = s.indexOf('+');
        if (cut >= 0) s = s.substring(0, cut);
        String[] parts = s.split("\\.");
        for (String p : parts) {
            if (p.isEmpty()) return new ArrayList<Integer>();
            try { out.add(Integer.parseInt(p)); } catch (NumberFormatException e) { return new ArrayList<Integer>(); }
        }
        return out;
    }

    static String plain(String notes) {
        if (notes == null) return "";
        return notes
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("`([^`]*)`", "$1")
                .replaceAll("(?m)^#+[ \\t]*", "")
                .replaceAll("(?m)^[ \\t]*[-*][ \\t]+", "• ")
                .replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1")
                .trim();
    }


    static boolean isDownloading() { return downloading.get(); }

    static void downloadApk(final Context context, final String apkUrl, final String tag, final DownloadCallback cb) {
        if (apkUrl == null || !apkUrl.startsWith("https://")) {
            if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onError(Lang.of("Keine APK-URL gefunden", "No APK URL found")); }});
            return;
        }
        if (!downloading.compareAndSet(false, true)) {
            if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onError(Lang.of("Download läuft bereits…", "Download already running…")); }});
            return;
        }
        final Context app = context.getApplicationContext();
        Thread th = new Thread(new Runnable() { public void run() {
            try {
                File dir = new File(app.getCacheDir(), "updates");
                if (!dir.exists()) dir.mkdirs();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) f.delete();
                String cleanTag = (tag == null ? "latest" : tag.trim().replaceAll("[^A-Za-z0-9._-]", ""));
                if (cleanTag.isEmpty()) cleanTag = "latest";
                File tmp = new File(dir, "Rueckdisplay_" + cleanTag + ".apk.tmp");
                final File out = new File(dir, "Rueckdisplay_" + cleanTag + ".apk");

                String cur = apkUrl.trim();
                HttpURLConnection conn = null;
                for (int i = 0; i < 6; i++) {
                    conn = (HttpURLConnection) new URL(cur).openConnection();
                    conn.setInstanceFollowRedirects(false);
                    conn.setConnectTimeout(20000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("User-Agent", "Rueckdisplay-Mod/" + MainActivity.VERSION);
                    int code = conn.getResponseCode();
                    if (code >= 301 && code <= 308) {
                        String loc = conn.getHeaderField("Location");
                        conn.disconnect();
                        if (loc == null || loc.isEmpty()) throw new Exception("Ungültige Weiterleitung (" + code + ")");
                        cur = new URL(new URL(cur), loc).toString();
                        conn = null;
                        continue;
                    }
                    if (code < 200 || code >= 300) {
                        conn.disconnect();
                        throw new Exception("HTTP " + code);
                    }
                    break;
                }
                if (conn == null) throw new Exception("Zu viele Weiterleitungen");
                long total = conn.getContentLength();
                InputStream in = conn.getInputStream();
                FileOutputStream fos = new FileOutputStream(tmp);
                try {
                    byte[] buf = new byte[32768];
                    long got = 0;
                    int lastPct = -1;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        fos.write(buf, 0, n);
                        got += n;
                        final int pct = total > 0 ? (int) Math.min(99, Math.max(2, (got * 100L) / total)) : 50;
                        if (pct != lastPct && cb != null) {
                            lastPct = pct;
                            final String msg = String.format(Locale.GERMAN,
                                    Lang.of("Lade APK (%.1f MB)…", "Downloading APK (%.1f MB)…"),
                                    got / (1024.0 * 1024.0));
                            App.MAIN.post(new Runnable() { public void run() { cb.onProgress(pct, msg); }});
                        }
                    }
                } finally {
                    try { fos.close(); } catch (Throwable ignored) {}
                    try { in.close(); } catch (Throwable ignored) {}
                    conn.disconnect();
                }
                if (tmp.length() < 100000L) {
                    tmp.delete();
                    throw new Exception(Lang.of("APK unvollständig", "APK incomplete"));
                }
                if (out.exists()) out.delete();
                if (!tmp.renameTo(out)) throw new Exception("Konnte APK nicht speichern");
                if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onReady(out); }});
            } catch (Throwable t) {
                final String msg = t.getMessage() != null ? t.getMessage() : Lang.of("Download fehlgeschlagen", "Download failed");
                if (cb != null) App.MAIN.post(new Runnable() { public void run() { cb.onError(msg); }});
            } finally {
                downloading.set(false);
            }
        }}, "update-apk-dl");
        th.setDaemon(true);
        th.start();
    }

    static boolean canInstallPackages(Context c) {
        if (Build.VERSION.SDK_INT < 26) return true;
        try {
            Object res = PackageManager.class.getMethod("canRequestPackageInstalls").invoke(c.getPackageManager());
            return Boolean.TRUE.equals(res);
        } catch (Throwable ignored) {
            return true;
        }
    }

    static Intent installIntent(Context c, File apkFile) {
        Uri uri = Uri.parse("content://" + c.getPackageName() + ".apkprovider/updates/" + apkFile.getName());
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    private UpdateCheck() {}
}

