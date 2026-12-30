package de.rueckdisplay.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Ein Hauptscreen zur Auswahl: Web/Server-URL, eigene Datei, eigener Ordner oder mitgelieferte Animation. */
final class Scene {
    final String id, kind, file, url, clockMode, optMode; // optMode: soft, focus, off
    private final String title, en; // en: englischer Name, nur bei den mitgelieferten
    final int scale, reloadSec; // scale: 0 = Auto, sonst 40..150 %
    final boolean clockTop, noClock, folder, safeArea; // folder: kommt aus dem eigenen Ordner

    private Scene(String id, String kind, String title, String file) {
        this(id, kind, title, null, file, false, false, false, "", 0, 0, false, "unten", "soft");
    }
    private Scene(String id, String kind, String title, String en, String file, boolean clockTop, boolean noClock, boolean folder) {
        this(id, kind, title, en, file, clockTop, noClock, folder, "", 0, 0, false, clockTop ? "oben" : (noClock ? "aus" : "unten"), "soft");
    }
    private Scene(String id, String kind, String title, String en, String file, boolean clockTop, boolean noClock, boolean folder,
                  String url, int scale, int reloadSec, boolean safeArea, String clockMode, String optMode) {
        this.id = id; this.kind = kind; this.title = title; this.en = en; this.file = file;
        this.clockTop = clockTop; this.noClock = noClock; this.folder = folder;
        this.url = url == null ? "" : url;
        this.scale = scale <= 0 ? 0 : Math.max(40, Math.min(150, scale));
        this.reloadSec = Math.max(0, reloadSec);
        this.safeArea = safeArea;
        this.clockMode = (clockMode == null || clockMode.isEmpty()) ? "aus" : clockMode;
        this.optMode = ("focus".equals(optMode) || "off".equals(optMode)) ? optMode : "soft";
    }

    static final String ID_COUNTDOWN = "countdown";
    static final String ID_WEATHER = "weather";
    private static Scene made(String id, String de, String en, boolean clockTop) {
        return new Scene(id, "builtin", de, en, "s_" + id + ".html", clockTop, false, false);
    }
    private static Scene madeNoClock(String id, String de, String en) {
        return new Scene(id, "builtin", de, en, "s_" + id + ".html", false, true, false);
    }

    static final String FOLDER = "dir:"; // so beginnen die Kennungen aus dem eigenen Ordner
    static Scene fromFolder(String path, String kind, String title, String file, boolean top, boolean noClock) {
        return new Scene(FOLDER + path, kind, title, null, file, top, noClock, true);
    }

    private static Scene fromWebJson(JSONObject o) {
        String id = o.optString("id", "");
        String title = o.optString("title", "Web");
        String url = o.optString("url", "");
        int scale = o.optInt("scale", 0);
        int reload = o.optInt("reload", 0);
        boolean safe = o.optBoolean("safe", true);
        String cm = o.optString("clock", "aus");
        String om = o.optString("opt", "soft");
        return new Scene(id, "url", title, null, "", cm.equals("oben"), cm.equals("aus"), false, url, scale, reload, safe, cm, om);
    }

    private static final Scene[] BUILT_IN = {
        made("fuchs", "Fuchs", "Fox", true),
        made("quallen", "Quallen", "Jellyfish", false),
        made("sterne", "Sternenflug", "Star flight", false),
        made("meteore", "Sternschnuppen", "Shooting stars", false),
        made("galaxie", "Galaxie", "Galaxy", false),
        made("seide", "Seidenband", "Silk ribbon", false),
        made("nordlicht", "Nordlicht", "Northern lights", false),
        made("schnee", "Winternacht", "Winter night", true),
        made("feuerwerk", "Feuerwerk", "Fireworks", false),
        made("wal", "Himmelswal", "Sky whale", false),
        made("neon", "Neonfahrt", "Neon drive", false),
        made("gluehwurm", "Zauberwald", "Enchanted forest", false),
        madeNoClock(ID_COUNTDOWN, "Countdown", "Countdown"),
        madeNoClock(ID_WEATHER, "Wetter", "Weather"),
        made("lavalampe", "Lavalampe", "Lava lamp", false),
    };

    String title() { return en == null ? title : Lang.of(title, en); }
    boolean own() { return !kind.equals("builtin"); }
    boolean builtin() { return kind.equals("builtin"); }
    boolean webUrl() { return kind.equals("url"); }
    File media(Context c) { return new File(c.getFilesDir(), file); }
    private File picture(Context c) { return folder ? Folder.picture(c, id.substring(FOLDER.length())) : new File(c.getFilesDir(), id + ".jpg"); }

    static String normalizeUrl(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) return "";
        String low = s.toLowerCase(Locale.ROOT);
        if (low.startsWith("http://") || low.startsWith("https://")) return s;
        boolean localLike = low.startsWith("localhost") || low.startsWith("127.") || low.startsWith("192.168.")
                || low.startsWith("10.") || low.startsWith("172.") || low.contains(":");
        return (localLike ? "http://" : "https://") + s;
    }

    static String shortUrl(String url) {
        if (url == null) return "";
        String s = url.trim();
        String low = s.toLowerCase(Locale.ROOT);
        if (low.startsWith("https://")) s = s.substring(8);
        else if (low.startsWith("http://")) s = s.substring(7);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    static List<Scene> all(Context c) {
        List<Scene> l = new ArrayList<Scene>();
        l.addAll(webScenes(c));
        l.addAll(owned(c));
        l.addAll(Folder.scenes(c));
        Set<String> hid = hiddenIds(c);
        for (Scene s : BUILT_IN) if (!hid.contains(s.id)) l.add(s);
        if (l.isEmpty()) l.add(BUILT_IN[0]);
        return l;
    }

    static Scene current(Context c) {
        String id = App.prefs(c).getString("scene", "fuchs");
        List<Scene> list = all(c);
        for (Scene s : list) if (s.id.equals(id) && (!s.own() || s.webUrl() || s.media(c).isFile())) return s;
        for (Scene s : list) if (!s.own() || s.webUrl() || s.media(c).isFile()) return s;
        return BUILT_IN[0];
    }

    /** Der Hauptscreen mit dieser Kennung, sonst der gewählte. */
    static Scene find(Context c, String id) {
        if (id != null) {
            for (Scene s : all(c)) if (s.id.equals(id)) return s;
            for (Scene s : BUILT_IN) if (s.id.equals(id)) return s;
        }
        return current(c);
    }

    static void select(Context c, Scene s) {
        App.prefs(c).edit().putString("scene", s.id).apply();
        App.log("Hauptscreen: " + s.title());
    }

    static Scene step(Context c, int delta) {
        List<Scene> list = all(c);
        if (list.size() <= 1) return current(c);
        String curId = current(c).id;
        int idx = 0;
        for (int i = 0; i < list.size(); i++) { if (list.get(i).id.equals(curId)) { idx = i; break; } }
        int nextIdx = ((idx + delta) % list.size() + list.size()) % list.size();
        Scene next = list.get(nextIdx);
        select(c, next);
        return next;
    }

    static synchronized Scene add(Context c, String id, String kind, String title, String file) {
        Scene s = new Scene(id, kind, title, file);
        List<Scene> l = owned(c);
        l.add(s);
        save(c, l);
        return s;
    }

    /** Legt eine Web-/Server-Szene an oder aktualisiert eine bestehende. */
    static synchronized Scene saveWeb(Context c, String editId, String title, String rawUrl, int scale, int reloadSec, boolean safeArea, String clockMode, String optMode) {
        String url = normalizeUrl(rawUrl);
        String name = title == null ? "" : title.trim();
        if (name.isEmpty()) name = shortUrl(url);
        if (name.isEmpty()) name = "Web";
        String id = (editId != null && !editId.isEmpty()) ? editId : ("web" + System.currentTimeMillis());
        String cm = ("oben".equals(clockMode) || "unten".equals(clockMode)) ? clockMode : "aus";
        String om = ("focus".equals(optMode) || "off".equals(optMode)) ? optMode : "soft";
        Scene created = new Scene(id, "url", name, null, "", cm.equals("oben"), cm.equals("aus"), false, url, scale, reloadSec, safeArea, cm, om);
        List<Scene> list = webScenes(c);
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) { list.set(i, created); replaced = true; break; }
        }
        if (!replaced) list.add(0, created);
        saveWebList(c, list);
        Pictures.makeWeb(created.title(), created.url, created.picture(c));
        Thumbs.stale();
        App.log((replaced ? "Web-Szene aktualisiert: " : "Web-Szene hinzugefügt: ") + created.title() + " (" + created.url + ")");
        return created;
    }

    static List<Scene> webScenes(Context c) {
        List<Scene> l = new ArrayList<Scene>();
        try {
            JSONArray a = new JSONArray(App.prefs(c).getString("webs", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null && !o.optString("id").isEmpty() && !o.optString("url").isEmpty()) l.add(fromWebJson(o));
            }
        } catch (Exception e) { App.log("Web-Szenen: " + e); }
        return l;
    }

    private static void saveWebList(Context c, List<Scene> l) {
        JSONArray a = new JSONArray();
        try {
            for (Scene s : l) {
                a.put(new JSONObject()
                        .put("id", s.id)
                        .put("title", s.title)
                        .put("url", s.url)
                        .put("scale", s.scale)
                        .put("reload", s.reloadSec)
                        .put("safe", s.safeArea)
                        .put("clock", s.clockMode)
                        .put("opt", s.optMode));
            }
            App.prefs(c).edit().putString("webs", a.toString()).commit();
        } catch (Exception e) { App.log("Web-Szenen speichern: " + e); }
    }

    // Ausgeblendete Standard-Szenen
    static Set<String> hiddenIds(Context c) {
        Set<String> set = new HashSet<String>();
        try {
            JSONArray a = new JSONArray(App.prefs(c).getString("hidden_scenes", "[]"));
            for (int i = 0; i < a.length(); i++) {
                String id = a.optString(i, "");
                if (!id.isEmpty()) set.add(id);
            }
        } catch (Exception ignored) {}
        return set;
    }

    static List<Scene> hiddenBuiltins(Context c) {
        Set<String> hid = hiddenIds(c);
        List<Scene> out = new ArrayList<Scene>();
        for (Scene s : BUILT_IN) if (hid.contains(s.id)) out.add(s);
        return out;
    }

    private static void saveHiddenIds(Context c, Set<String> set) {
        JSONArray a = new JSONArray();
        for (String id : set) a.put(id);
        App.prefs(c).edit().putString("hidden_scenes", a.toString()).commit();
    }

    static synchronized boolean hideBuiltin(Context c, String id) {
        List<Scene> vis = all(c);
        if (vis.size() <= 1) return false;
        Set<String> set = hiddenIds(c);
        set.add(id);
        saveHiddenIds(c, set);
        App.log("Standard-Szene ausgeblendet: " + id);
        return true;
    }

    static synchronized void unhideBuiltin(Context c, String id) {
        Set<String> set = hiddenIds(c);
        if (set.remove(id)) {
            saveHiddenIds(c, set);
            App.log("Standard-Szene wiederhergestellt: " + id);
        }
    }

    static synchronized void unhideAllBuiltins(Context c) {
        App.prefs(c).edit().remove("hidden_scenes").commit();
        App.log("Alle Standard-Szenen wiederhergestellt");
    }

    static synchronized boolean remove(Context c, Scene gone) {
        if (gone.builtin()) return hideBuiltin(c, gone.id);
        if (gone.webUrl()) {
            List<Scene> l = new ArrayList<Scene>();
            for (Scene s : webScenes(c)) if (!s.id.equals(gone.id)) l.add(s);
            saveWebList(c, l);
            gone.picture(c).delete();
            Look.forget(c, gone.id);
            Thumbs.stale();
            App.log("Web-Szene entfernt: " + gone.title());
            return true;
        }
        List<Scene> l = new ArrayList<Scene>();
        for (Scene s : owned(c)) if (!s.id.equals(gone.id)) l.add(s);
        save(c, l);
        gone.media(c).delete();
        gone.picture(c).delete();
        Look.forget(c, gone.id);
        return true;
    }

    private static List<Scene> owned(Context c) {
        List<Scene> l = new ArrayList<Scene>();
        try {
            JSONArray a = new JSONArray(App.prefs(c).getString("own", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                l.add(new Scene(o.getString("id"), o.getString("kind"), o.getString("title"), o.getString("file")));
            }
        } catch (Exception e) { App.log("Eigene Dateien: " + e); }
        return l;
    }

    private static void save(Context c, List<Scene> l) {
        JSONArray a = new JSONArray();
        try {
            for (Scene s : l) a.put(new JSONObject().put("id", s.id).put("kind", s.kind).put("title", s.title).put("file", s.file));
            App.prefs(c).edit().putString("own", a.toString()).commit();
        } catch (Exception e) { App.log("Eigene Dateien speichern: " + e); }
    }

    /** Übernimmt die Auswahl aus Version 1.0 bis 1.3. */
    static synchronized void migrate(Context c) {
        SharedPreferences p = App.prefs(c);
        if (p.getInt("web_pic_v", 0) < 2) {
            for (Scene w : webScenes(c)) w.picture(c).delete();
            Thumbs.stale();
            p.edit().putInt("web_pic_v", 2).apply();
        }
        List<Scene> l = owned(c), fixed = new ArrayList<Scene>();
        boolean any = false;
        for (Scene s : l) {
            File to = new File(c.getFilesDir(), s.id + ".mp4");
            if (s.kind.equals("video") && Media.kind(s.file, null) == null && s.media(c).renameTo(to)) { fixed.add(new Scene(s.id, s.kind, s.title, to.getName())); any = true; }
            else fixed.add(s);
        }
        if (any) save(c, fixed);
        if (p.contains("launcher") || p.contains("setup")) {
            new File(c.getExternalFilesDir(null), "thema.zip").delete();
            p.edit().remove("launcher").remove("setup").apply();
        }
        if (p.contains("scene") || !p.contains("kind")) return;
        String kind = p.getString("kind", "demo"), file = p.getString("file", "");
        String id = "quallen";
        if (!kind.equals("demo") && !file.isEmpty() && new File(c.getFilesDir(), file).isFile()) {
            id = "own" + System.currentTimeMillis();
            Scene s = add(c, id, kind, plain(p.getString("name", Lang.of("Eigene Datei", "Own file"))), file);
            s.makePicture(c);
        }
        p.edit().putString("scene", id).remove("kind").remove("file").remove("name").apply();
    }

    static String plain(String name) { int d = name.lastIndexOf('.'); return d > 0 ? name.substring(0, d) : name; }

    void makePicture(Context c) {
        if (webUrl()) Pictures.makeWeb(title(), url, picture(c));
        else Pictures.make(kind, media(c), picture(c));
    }

    Bitmap preview(Context c) {
        try {
            if (webUrl()) {
                File pic = picture(c);
                Bitmap b = pic.isFile() ? BitmapFactory.decodeFile(pic.getPath()) : null;
                if (b != null) return b;
                b = Pictures.webBitmap(title(), url);
                Pictures.makeWeb(title(), url, pic);
                return b;
            }
            if (own()) return BitmapFactory.decodeFile(picture(c).getPath());
            InputStream in = c.getAssets().open("p_" + id + ".jpg");
            try { return BitmapFactory.decodeStream(in); } finally { in.close(); }
        } catch (Exception e) { return null; }
    }
}
