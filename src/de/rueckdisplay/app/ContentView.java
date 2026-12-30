package de.rueckdisplay.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.File;

/** Zeigt einen Hauptscreen: Video, Bild/GIF oder HTML-Animation in Schleife, gedreht, mit Uhr darüber. */
final class ContentView extends ViewGroup implements TextureView.SurfaceTextureListener {
    /** Mit allem, nur Animation und Uhr (vorn in der App), nur Vorschaubild und Uhr. */
    static final int FULL = 0, LIVE = 1, STILL = 2;
    /** Für LIVE: Es ist etwas zu sehen, oder es wird nichts daraus. */
    interface Host { void ready(); void failed(); }
    private final int mode;
    private final Host host;
    private final int rot = App.rotation(getContext());
    private final boolean fill = App.fill(getContext());
    private final Scene scene;
    private final FrameLayout stage;
    private WebView web;
    private TextureView tex;
    private MediaPlayer player;
    private boolean prepared, held, playing = true;
    private ImageView still;
    private ClockView clock, night;
    private Look look;
    private Backdrop backdrop;
    private Overlay cards;
    private TextView note;
    private TextView chargeBadge;
    private final Runnable hideChargeBadge = new Runnable() { public void run() {
        if (chargeBadge != null) chargeBadge.setVisibility(GONE);
    }};
    private int frames, crashes;
    private long crashedAt = -100000;
    private final Runnable autoReload = new Runnable() { public void run() {
        if (!playing || web == null || !scene.webUrl() || scene.reloadSec <= 0) return;
        web.reload();
        App.MAIN.postDelayed(this, scene.reloadSec * 1000L);
    }};
    private final Runnable again = new Runnable() { public void run() {
        if (web != null) return;
        openPage();
        if (!playing) web.onPause();
    }};

    ContentView(Context c, Scene s, int mode, Host host) {
        super(c);
        scene = s; this.mode = mode; this.host = host;
        setBackgroundColor(Color.BLACK);
        stage = new FrameLayout(c);
        addView(stage);
        if (mode == STILL) {
            stage.addView(still = new ImageView(c), new FrameLayout.LayoutParams(-1, -1));
            Thumbs.into(still, s);
        } else if (s.kind.equals("video") && App.prefs(c).getBoolean("player", false)) startPlayer();
        else openPage();
        if (mode == FULL && (App.music(c) || App.live(c) || App.messages(c)) && Inbox.allowed(c)) {
            cards = new Overlay(c, s.clockTop, rot, App.avoidCamera(c), new Overlay.Host() {
                @Override public void lines() {
                    if (night == null || !App.aod(getContext())) return;
                    night.lines(cards.lines());
                    RearActivity.fresh(ContentView.this);
                }
                @Override public void big(float k) { if (clock != null) clock.tight(k); }
            });
            stage.addView(cards, new FrameLayout.LayoutParams(-1, -1));
        }
        restyle();
    }

    /** Uhr nach den Einstellungen aufbauen. Die Animation läuft dabei weiter. */
    void restyle() {
        Context c = getContext();
        look = Look.of(c, scene);
        boolean top = look.top(scene.clockTop);
        if (backdrop != null) backdrop.run(false);
        backdrop = null;
        if (clock != null) stage.removeView(clock);
        clock = null;
        if (look.show && !scene.noClock) {
            clock = new ClockView(c, look, top, rot, App.avoidCamera(c), false, true);
            stage.addView(clock, web != null || tex != null || still != null ? 1 : 0, new FrameLayout.LayoutParams(-1, -1)); // über der Animation, unter den Karten
            if (look.auto()) {
                backdrop = new Backdrop(this, stage, clock, mode == FULL);
                backdrop.start(scene);
                backdrop.hold(held);
                backdrop.run(mode != STILL && playing && isAttachedToWindow());
            }
        }
        if (cards != null) cards.clockTop(top);
        if (night != null) { dim(false); dim(true); }
    }
    /** Eine Farbe ausprobieren, gespeichert ist noch nichts. */
    void ink(int color) { if (clock != null) clock.ink(color, true); }
    /** Die Auswahl liegt darüber: so lange nicht nach dem Hintergrund schauen. */
    void hold(boolean on) {
        held = on;
        if (backdrop != null) backdrop.hold(on);
    }

    /** Animationen, Bilder und Videos laufen als Webseite. */
    private void openPage() {
        String kind = scene.kind;
        File f = scene.media(getContext());
        web = new WebView(getContext());
        web.setBackgroundColor(Color.BLACK);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setUseWideViewPort(true);
        if (scene.webUrl()) web.getSettings().setLoadWithOverviewMode(true);
        web.getSettings().setDatabaseEnabled(true);
        web.getSettings().setAllowFileAccessFromFileURLs(true);
        web.getSettings().setAllowUniversalAccessFromFileURLs(true);
        web.getSettings().setBlockNetworkLoads(false);
        web.getSettings().setBlockNetworkImage(false);
        web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        // Wichtig: ohne MATCH_PARENT rechnet WebView mit Seitenhöhe 0 und bleibt schwarz.
        stage.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        web.setHapticFeedbackEnabled(false); // langes Drücken öffnet die Auswahl, kein Menü der Webseite
        web.setLongClickable(false);
        web.setOnLongClickListener(new OnLongClickListener() { public boolean onLongClick(View v) { return true; }});
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage m) {
                final String t = m.message();
                if (t.startsWith(Pages.GOOD)) log("Video läuft: " + t.substring(Pages.GOOD.length()));
                else if (t.startsWith(Pages.BAD)) post(new Runnable() { public void run() { second(t.substring(Pages.BAD.length())); }});
                else log("Animation: " + t + " (Zeile " + m.lineNumber() + ")");
                return true;
            }
            /** Sonst zeigt Android bis zum ersten Bild ein graues Symbol. */
            @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return false; }
            @Override public void onPageFinished(final WebView v, String url) {
                if (scene.webUrl()) applyWebOptimize(v);
                else applyLocalSceneEnv(v);
                v.postDelayed(new Runnable() { public void run() {
                    if (v != web) return; // inzwischen geschlossen oder neu geladen
                    if (scene.webUrl()) applyWebOptimize(v);
                    else applyLocalSceneEnv(v);
                    if (host != null) host.ready();
                    v.evaluateJavascript("innerWidth+'x'+innerHeight", new ValueCallback<String>() {
                        @Override public void onReceiveValue(String r) {
                            log("Animation geladen, Fläche " + r + ", Ansicht " + v.getWidth() + "x" + v.getHeight());
                        }
                    });
                }}, 550);
            }
            @Override public void onReceivedError(WebView v, int code, String d, String url) { log("Ladefehler: " + d); }
            /** Ab Android 8, daher ohne @Override. Ohne diese Antwort beendet Android die ganze App, wenn der Browser abstürzt. */
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                if (v == web) crashed(d.didCrash());
                return true;
            }
        });
        if (scene.webUrl()) {
            web.loadUrl(scene.url);
            if (playing && scene.reloadSec > 0 && mode != STILL) App.MAIN.postDelayed(autoReload, scene.reloadSec * 1000L);
        } else if (kind.equals("image") || kind.equals("video"))
            web.loadDataWithBaseURL("file://" + Pages.encode(f.getParent()) + "/", kind.equals("image") ? Pages.image(f.getName(), fill) : Pages.video(f.getName(), fill), "text/html", "utf-8", null);
        else web.loadUrl(kind.equals("builtin") ? "file:///android_asset/" + scene.file : "file://" + Pages.encode(f.getPath()));
    }

    /**
     * Optimiert Webseiten automatisch für das kleine Rückdisplay:
     * - Auto-Zoom berechnet CSS-Zoom so, dass responsive Seiten (~410px Zielbreite) komplett nebeneinander passen.
     * - "soft" blendet Scrollbalken aus und strafft äußere Ränder.
     * - "focus" blendet zusätzlich Kopf-/Fußzeilen (header, footer, nav, .app-header) aus, damit der Kerninhalt das Display füllt.
     */
    void refreshEnv() {
        if (web != null && !scene.webUrl()) applyLocalSceneEnv(web);
        if (clock != null) clock.refresh();
    }

    void showCharge(int pct, int watts) {
        if (clock != null) {
            clock.showCharge(pct, watts);
            return;
        }
        if (pct < 0) return;
        if (chargeBadge == null) {
            chargeBadge = new TextView(getContext());
            chargeBadge.setTextColor(Color.WHITE);
            chargeBadge.setTextSize(15f);
            chargeBadge.setPadding(24, 12, 24, 12);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xDD0B2418);
            bg.setStroke(3, Ui.GREEN);
            bg.setCornerRadius(999f);
            chargeBadge.setBackground(bg);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.CENTER);
            stage.addView(chargeBadge, lp);
        }
        String txt = "⚡ " + pct + "% · " + (watts >= 18 ? (watts + "W " + Lang.of("Schnellladen", "Fast charge"))
                : (watts > 0 ? (watts + "W " + Lang.of("Lädt", "Charging")) : Lang.of("Lädt", "Charging")));
        chargeBadge.setText(txt);
        chargeBadge.setVisibility(VISIBLE);
        chargeBadge.bringToFront();
        App.MAIN.removeCallbacks(hideChargeBadge);
        App.MAIN.postDelayed(hideChargeBadge, 5000L);
    }

    private void applyLocalSceneEnv(WebView v) {
        if (v == null || scene.webUrl()) return;
        Context c = getContext();
        String cutoutCss = App.avoidCamera(c) ? "0%" : RearDevice.cutoutCssPercent(c);
        String lang = Lang.german() ? "de" : "en";
        String model = RearDevice.modelName();
        String quotedEvents = org.json.JSONObject.quote(CountdownStore.toJson(c));
        String quotedWeather = org.json.JSONObject.quote(WeatherStore.toEnvJson(c).toString());
        String js = "(function(){"
                + "try{"
                + "var r=document.documentElement;"
                + "r.style.setProperty('--bd-cutout-pct','" + cutoutCss + "');"
                + "r.style.setProperty('--bd-lang','" + lang + "');"
                + "r.dataset.bdModel=" + org.json.JSONObject.quote(model) + ";"
                + "var env={cutoutPct:'" + cutoutCss + "',lang:'" + lang + "',model:" + org.json.JSONObject.quote(model) + "};"
                + "try{ var ev=JSON.parse(" + quotedEvents + "); if(Array.isArray(ev)) env.events=ev; }catch(_){}"
                + "try{ var w=JSON.parse(" + quotedWeather + "); if(w) env.weather=w; }catch(_){}"
                + "if(typeof window.__bdApplyEnv==='function'){ window.__bdApplyEnv(env); }"
                + "}catch(e){}"
                + "})();";
        v.evaluateJavascript(js, null);
    }

    private void applyWebOptimize(WebView v) {
        if (v == null || !scene.webUrl()) return;
        final String opt = scene.optMode;
        final int reqScale = scene.scale; // 0 = Auto
        final boolean isPreview = (mode != FULL);
        String js = "(function(){"
                + "try{"
                + "var opt='" + opt + "';"
                + "var req=" + reqScale + ";"
                + "var prev=" + (isPreview ? "true" : "false") + ";"
                + "var html=document.documentElement;"
                + "var rawW=window.innerWidth||html.clientWidth||360;"
                + "var targetW=415;"
                + "var z=1;"
                + "if(req<=0){"
                + "  if(rawW>0 && rawW<targetW){ z=Math.max(0.32, Math.min(1.0, rawW/targetW)); }"
                + "}else{"
                + "  z=req/100.0;"
                + "  if(prev && rawW>0 && rawW<260){ z=Math.max(0.30, z*Math.min(1.0, rawW/250.0)); }"
                + "}"
                + "if(opt!=='off' || req>0){ html.style.zoom=String(Math.round(z*1000)/1000); }"
                + "var st=document.getElementById('__rd_opt_css');"
                + "if(!st){ st=document.createElement('style'); st.id='__rd_opt_css'; (document.head||html).appendChild(st); }"
                + "var css='';"
                + "if(opt!=='off'){"
                + "  css+='html,body{max-width:100%!important;overflow-x:hidden!important;scrollbar-width:none!important;}';"
                + "  css+='::-webkit-scrollbar{display:none!important;width:0!important;height:0!important;}';"
                + "  css+='body{padding-left:6px!important;padding-right:6px!important;padding-top:6px!important;padding-bottom:6px!important;}';"
                + "}"
                + "if(opt==='focus'){"
                + "  css+='header,.header,.app-header,.topbar,.navbar,nav,footer,.footer,.app-footer{display:none!important;}';"
                + "}"
                + "st.textContent=css;"
                + "}catch(e){}"
                + "})();";
        v.evaluateJavascript(js, null);
    }

    /** Der Browser rechnet in einem eigenen Prozess, und der ist gerade zu Ende gegangen: neu laden, aber nicht endlos. */
    private void crashed(boolean crash) {
        log("Animation " + (crash ? "abgestürzt" : "vom System beendet, Speicher war knapp"));
        stage.removeView(web);
        web.destroy();
        web = null;
        if (host != null) { host.failed(); return; }
        long now = SystemClock.elapsedRealtime();
        crashes = now - crashedAt < 60000 ? crashes + 1 : 1;
        crashedAt = now;
        if (scene.kind.equals("video") && crash) startPlayer();
        else if (crashes <= 3) App.MAIN.postDelayed(again, playing ? 1000 : 20000); // im Dunkeln eilt es nicht, spätestens beim Einschalten
        else failed(Lang.of("stürzt immer wieder ab", "keeps crashing"));
    }

    /** Der Browser spielt das Video nicht: mit Androids eigenem Player versuchen. */
    private void second(String why) {
        if (web == null || tex != null) return;
        log("Video im Browser: " + why + ". Versuche den zweiten Weg");
        stage.removeView(web);
        web.destroy();
        web = null;
        startPlayer();
    }
    private void startPlayer() {
        tex = new TextureView(getContext());
        tex.setSurfaceTextureListener(this);
        stage.addView(tex, 0, new FrameLayout.LayoutParams(-1, -1));
        postDelayed(noPicture, 8000);
    }
    private final Runnable noPicture = new Runnable() { public void run() {
        if (tex == null) return;
        if (!playing) { postDelayed(this, 4000); return; }
        failed(Lang.of("keine Bilder", "no picture"));
    }};
    /** Beide Wege gingen nicht: sagen statt schwarz bleiben. */
    private void failed(String why) {
        removeCallbacks(noPicture);
        if (host != null) { host.failed(); return; }
        boolean film = scene.kind.equals("video");
        log((film ? "Video lässt sich nicht abspielen (" : "Szene lässt sich nicht zeigen (") + why + "): " + scene.file);
        if (note != null) return;
        note = new TextView(getContext());
        note.setText((film ? Lang.of("Dieses Video kann das Handy hier nicht abspielen.", "The phone can't play this video here.") : Lang.of("Diese Szene kann das Handy hier nicht zeigen.", "The phone can't show this scene here."))
                + Lang.of("\nGrund: ", "\nReason: ") + why);
        note.setTextColor(Ui.TEXT);
        note.setTextSize(15);
        note.setTypeface(Fonts.plain(getContext()));
        note.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1);
        p.leftMargin = getWidth() * 3 / 10;
        stage.addView(note, p);
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
        setMeasuredDimension(w, h);
        boolean swap = rot % 180 != 0;
        int sw = swap ? h : w, sh = swap ? w : h;
        if (web != null && scene.webUrl()) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
            int wantLeft = scene.safeArea ? Math.round(sw * RearDevice.cameraFraction(getContext())) : 0;
            if (lp.leftMargin != wantLeft) { lp.leftMargin = wantLeft; web.setLayoutParams(lp); }
        }
        stage.measure(MeasureSpec.makeMeasureSpec(sw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(sh, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View v = stage;
        int cw = v.getMeasuredWidth(), ch = v.getMeasuredHeight();
        int x = (r - l - cw) / 2, y = (b - t - ch) / 2;
        v.layout(x, y, x + cw, y + ch);
        v.setPivotX(cw / 2f);
        v.setPivotY(ch / 2f);
        v.setRotation(rot);
        fit();
    }

    private void fit() {
        if (tex == null || player == null || !prepared) return;
        float vw = player.getVideoWidth(), vh = player.getVideoHeight(), w = tex.getWidth(), h = tex.getHeight();
        if (vw == 0 || vh == 0 || w == 0 || h == 0) return;
        float s = fill ? Math.max(w / vw, h / vh) : Math.min(w / vw, h / vh);
        Matrix m = new Matrix();
        m.setScale(vw * s / w, vh * s / h, w / 2, h / 2);
        tex.setTransform(m);
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        try {
            player = new MediaPlayer();
            player.setDataSource(scene.media(getContext()).getPath());
            player.setSurface(new Surface(st));
            player.setLooping(true);
            player.setVolume(0, 0);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer p) {
                prepared = true;
                fit();
                log("Video bereit, " + p.getVideoWidth() + "x" + p.getVideoHeight());
                if (playing) p.start();
            }});
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer p, int a, int b) {
                failed("Player " + a + "/" + b);
                return true;
            }});
            player.prepareAsync();
        } catch (Exception e) { failed(e.toString()); }
    }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { fit(); }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s) {
        if (++frames != 3) return;
        removeCallbacks(noPicture);
        log("Video läuft mit Androids Player");
        if (host != null) host.ready();
    }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { releasePlayer(); return true; }

    private void log(String s) { if (mode == FULL) App.log(s); }

    private void releasePlayer() {
        if (player != null) player.release();
        player = null;
        prepared = false;
    }

    void play(boolean on) {
        playing = on;
        if (cards != null) cards.run(on);
        if (backdrop != null) backdrop.run(on);
        if (on && crashes > 0 && web == null && tex == null && note == null) { App.MAIN.removeCallbacks(again); again.run(); }
        App.MAIN.removeCallbacks(autoReload);
        if (web != null) {
            boolean film = scene.kind.equals("video");
            if (on) {
                web.onResume();
                if (film) web.evaluateJavascript("window.run&&run(1)", null);
                if (scene.webUrl() && scene.reloadSec > 0 && mode != STILL) App.MAIN.postDelayed(autoReload, scene.reloadSec * 1000L);
            } else {
                if (film) web.evaluateJavascript("window.run&&run(0)", null);
                web.onPause();
            }
        }
        if (player != null && prepared) { if (on) player.start(); else player.pause(); }
    }

    /** Das Display ist gedimmt: Schwarz mit grauer Uhr über alles legen. Beim Einschalten wieder weg. */
    void dim(boolean on) {
        if (on && night == null) {
            night = new ClockView(getContext(), look, look.top(scene.clockTop), rot, App.avoidCamera(getContext()), true, RearDevice.aodTextAllowed(getContext()));
            if (cards != null) night.lines(cards.lines());
            stage.addView(night, new FrameLayout.LayoutParams(-1, -1));
        } else if (!on && night != null) {
            stage.removeView(night);
            night = null;
        }
        refreshClock();
    }
    void check() { if (cards != null) cards.check(); }
    void refreshClock() {
        if (clock != null) clock.refresh();
        if (night != null) night.refresh();
    }

    void close() {
        removeCallbacks(noPicture);
        App.MAIN.removeCallbacks(again);
        App.MAIN.removeCallbacks(autoReload);
        if (backdrop != null) backdrop.run(false);
        releasePlayer();
        if (web != null) { stage.removeView(web); web.destroy(); web = null; }
        else { stage.removeAllViews(); tex = null; }
    }
}
