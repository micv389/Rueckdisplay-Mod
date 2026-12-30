package de.rueckdisplay.app;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Das Fenster auf dem Rückdisplay. Wird nur von KeeperService geöffnet. */
public class RearActivity extends Activity {
    static RearActivity current;
    boolean started, resumed;
    private FrameLayout root;
    private ContentView view;
    private Picker picker;
    private View hint;
    private int rear = -1;
    private final Dimmer dimmer = new Dimmer(new Dimmer.Screen() {
        @Override public void dim(boolean on) {
            if (view == null) return;
            if (on) { closePicker(); dropHint(); }
            view.dim(on);
            view.play(started && !on);
            if (!on && pendingChargeAt > 0L) {
                long age = SystemClock.uptimeMillis() - pendingChargeAt;
                pendingChargeAt = 0L;
                if (age < 8000L && App.chargeOverlay(RearActivity.this)) {
                    view.showCharge(RearDevice.batteryPercent(RearActivity.this), RearDevice.chargingWatts(RearActivity.this));
                }
            }
        }
        @Override public void push() { RearActivity.this.push(); }
        @Override public void redraw() { if (view != null) view.refreshClock(); }
        @Override public void alarm(boolean on) { ClockReceiver.set(RearActivity.this, on && App.aod(RearActivity.this)); }
        @Override public void log(String s) { App.log(s); }
    });
    private final DisplayManager.DisplayListener displays = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) {}
        @Override public void onDisplayRemoved(int id) {}
        @Override public void onDisplayChanged(int id) { if (id == rear && onRear()) dimmer.changed(rearState()); }
    };
    private final Runnable redraw = new Runnable() { public void run() { if (view != null) view.refreshClock(); }};
    private long lastChargeShownAt = 0L;
    private long pendingChargeAt = 0L;
    private boolean lastPluggedState = false;
    private boolean pluggedStateInit = false;
    private void triggerChargeOverlay() {
        if (view == null || !App.chargeOverlay(RearActivity.this)) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastChargeShownAt < 1200L) return;
        lastChargeShownAt = now;
        if (dimmer.dim()) {
            pendingChargeAt = now;
            return;
        }
        pendingChargeAt = 0L;
        view.showCharge(RearDevice.batteryPercent(RearActivity.this), RearDevice.chargingWatts(RearActivity.this));
    }
    private final BroadcastReceiver powerReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (i == null) return;
            String act = i.getAction();
            if (Intent.ACTION_POWER_CONNECTED.equals(act)) {
                lastPluggedState = true;
                pluggedStateInit = true;
                triggerChargeOverlay();
            } else if (Intent.ACTION_BATTERY_CHANGED.equals(act)) {
                int pl = i.getIntExtra("plugged", 0);
                int st = i.getIntExtra("status", -1);
                boolean nowPlugged = pl != 0 || st == 2 || st == 5;
                if (pluggedStateInit && !lastPluggedState && nowPlugged) {
                    triggerChargeOverlay();
                }
                lastPluggedState = nowPlugged;
                pluggedStateInit = true;
            }
        }
    };
    private boolean powerRegistered;
    private float x0, y0;
    private long t0, startedAt;
    private boolean oneFinger, eaten;

    /** Läuft es hinten? */
    boolean onRear() { return view != null && !isFinishing(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String token = getIntent().getStringExtra("token");
        if (token == null || !token.equals(KeeperService.token)) { finish(); return; }
        int id = getWindowManager().getDefaultDisplay().getDisplayId();
        if (id == Display.DEFAULT_DISPLAY) { finish(); KeeperService.onOpenedOnMain(); return; } // unsichtbar würde es vorn alles blockieren
        current = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        try { Activity.class.getMethod("setShowWhenLocked", boolean.class).invoke(this, true); } catch (Throwable ignored) {}
        if (getIntent().getBooleanExtra("wake", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
            try { Activity.class.getMethod("setTurnScreenOn", boolean.class).invoke(this, true); } catch (Throwable ignored) {}
        }
        try { Activity.class.getMethod("setTranslucent", boolean.class).invoke(this, false); } catch (Throwable ignored) {}
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        window();
        view = new ContentView(this, Scene.current(this), ContentView.FULL, null);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        rear = id;
        ((DisplayManager) getSystemService(DISPLAY_SERVICE)).registerDisplayListener(displays, App.MAIN);
        try {
            IntentFilter pf = new IntentFilter(Intent.ACTION_POWER_CONNECTED);
            pf.addAction(Intent.ACTION_BATTERY_CHANGED);
            App.registerSystemReceiver(this, powerReceiver, pf);
            powerRegistered = true;
        } catch (Throwable ignored) {}
        hint();
        dimmer.changed(rearState());
        KeeperService.onCreatedOnRear(id);
    }

    private int rearState() { return getWindowManager().getDefaultDisplay().getState(); }

    /** Volle Minute, während die Uhr auf dem gedimmten Display steht. */
    static void minute() {
        if (current == null || !current.onRear()) return;
        current.view.check();
        current.dimmer.minute();
    }
    /** Eine Schriftfarbe ausprobieren, solange der Finger auf dem Farbfeld liegt. */
    static void ink(int color) { if (current != null && current.onRear()) current.view.ink(color); }
    /** Aussehen der Uhr geändert: nur sie neu aufbauen, die Animation läuft weiter. */
    static void refreshEnv() {
        if (current != null && current.onRear() && current.view != null) current.view.refreshEnv();
    }
    static void restyle() {
        if (current == null || !current.onRear()) return;
        current.view.restyle();
        current.dimmer.fresh();
    }
    /** Auf dem gedimmten Display hat sich eine Zeile geändert. */
    static void fresh(ContentView v) { if (current != null && current.onRear() && current.view == v) current.dimmer.fresh(); }

    /**
     * Bringt ein neues Bild auf das gedimmte Display. Im Tiefschlaf nimmt es keine an. Solange diese Sperre
     * gehalten wird, schaltet das System kurz um, so aktualisieren sich auch die Always-on-Uhren des Systems.
     */
    private void push() {
        try { ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(0x80, "Rueckdisplay:uhr").acquire(400); } // DRAW_WAKE_LOCK
        catch (Throwable t) { App.log("Gedimmte Uhr: " + t); }
        App.MAIN.removeCallbacks(redraw);
        App.MAIN.postDelayed(redraw, 60);
    }

    private void window() {
        try { // 3 = ganze Fläche samt Kamerabereich, 2 = Kamerabereich aussparen
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(lp, App.avoidCamera(this) ? 2 : 3);
            getWindow().setAttributes(lp);
        } catch (Throwable t) { App.log("Kamerabereich: " + t); }
        if (App.lit(this)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** Neuer Hauptscreen oder geänderte Einstellung: weich überblenden, ohne das Fenster neu zu öffnen. */
    void reload() {
        if (!onRear()) return;
        window();
        final ContentView old = view;
        view = new ContentView(this, Scene.current(this), ContentView.FULL, null);
        root.addView(view, 0, new FrameLayout.LayoutParams(-1, -1));
        view.dim(dimmer.dim());
        view.play(started && !dimmer.dim());
        old.animate().alpha(0).setStartDelay(500).setDuration(350).withEndAction(new Runnable() { public void run() { root.removeView(old); old.close(); }});
    }

    /** Beim ersten Mal zeigen, wie man hier umschaltet. */
    private void hint() {
        int n = App.prefs(this).getInt("hint", 0);
        if (n >= 3) return;
        App.prefs(this).edit().putInt("hint", n + 1).apply();
        final TextView t = Ui.label(this, Lang.of("Lange drücken: Hauptscreen wählen", "Long press: choose a scene"), 0, Ui.TEXT, Fonts.bold(this));
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, 30);
        t.setPadding(36, 18, 36, 20);
        t.setBackground(Ui.plate(0xCC1A1A1D, 40));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        p.rightMargin = 40;
        root.addView(t, p);
        hint = t;
        t.animate().alpha(0).setStartDelay(6000).setDuration(500).withEndAction(new Runnable() { public void run() { dropHint(); }});
    }
    private void dropHint() { if (hint != null) root.removeView(hint); hint = null; }

    private final Runnable longPress = new Runnable() { public void run() {
        if (picker != null || !onRear() || !started) return;
        eaten = true; // der Rest dieser Berührung gehört niemandem mehr
        long now = SystemClock.uptimeMillis();
        MotionEvent c = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, x0, y0, 0);
        RearActivity.super.dispatchTouchEvent(c);
        c.recycle();
        root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        openPicker();
    }};

    private void openPicker() {
        int w = root.getWidth(), h = root.getHeight(), cam = App.avoidCamera(this) ? 0 : Math.round(w * RearDevice.cameraFraction(this));
        boolean turned = App.rotation(this) == 180;
        picker = new Picker(this, w, h, turned ? 0 : cam, turned ? w - cam : w, new Picker.Listener() {
            @Override public void picked(Scene s) {
                boolean other = !s.id.equals(Scene.current(RearActivity.this).id);
                if (other) { Scene.select(RearActivity.this, s); reload(); }
                close();
                if (MainActivity.onScene != null) MainActivity.onScene.run();
            }
            @Override public void close() { closePicker(); }
        });
        if (turned) picker.setRotation(180);
        root.addView(picker, new FrameLayout.LayoutParams(-1, -1));
        view.hold(true);
        picker.setAlpha(0);
        picker.animate().alpha(1).setDuration(160);
        Folder.sync(this, true, new Folder.Done() { public void done(boolean changed, String problem) {
            if (!changed || !onRear()) return;
            if (Scene.current(RearActivity.this).folder) reload();
            if (picker != null) { picker.stop(); root.removeView(picker); picker = null; openPicker(); }
        }});
    }
    private void closePicker() {
        final Picker p = picker;
        if (p == null) return;
        picker = null;
        view.hold(false);
        p.stop();
        p.animate().alpha(0).setDuration(200).withEndAction(new Runnable() { public void run() { root.removeView(p); }});
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        startedAt = SystemClock.elapsedRealtime();
        if (view != null) {
            view.play(!dimmer.dim());
            view.refreshClock();
            dimmer.started(true);
            KeeperService.onShownOnRear();
        }
    }
    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (view != null) KeeperService.onShownOnRear();
    }
    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        if (view != null && App.pin(this) && !isFinishing()) KeeperService.onHidden();
    }
    @Override protected void onStop() {
        super.onStop();
        started = false;
        resumed = false;
        App.MAIN.removeCallbacks(longPress);
        if (view != null) { closePicker(); view.play(false); dimmer.started(false); KeeperService.onHidden(); }
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (current == this) current = null;
        if (powerRegistered) {
            powerRegistered = false;
            try { unregisterReceiver(powerReceiver); } catch (Throwable ignored) {}
        }
        if (view != null) { // auch die gerade ausgeblendeten schließen
            ((DisplayManager) getSystemService(DISPLAY_SERVICE)).unregisterDisplayListener(displays);
            App.MAIN.removeCallbacks(redraw);
            dimmer.started(false);
            for (int i = root.getChildCount() - 1; i >= 0; i--) if (root.getChildAt(i) instanceof ContentView) ((ContentView) root.getChildAt(i)).close();
            KeeperService.onHidden();
        }
    }

    /** Tippen geht an die Animation, lange drücken öffnet die Auswahl, Wischen die Kamera oder Xiaomis Anzeige. */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            x0 = e.getX(); y0 = e.getY(); t0 = e.getEventTime(); oneFinger = true; eaten = false;
            if (view != null) { dimmer.touched(rearState()); KeeperService.onTouched(); }
            if (picker == null && view != null) App.MAIN.postDelayed(longPress, 420);
        } else if (a == MotionEvent.ACTION_POINTER_DOWN) oneFinger = false;
        if (a != MotionEvent.ACTION_DOWN && (a != MotionEvent.ACTION_MOVE || Math.abs(e.getX() - x0) > 48 || Math.abs(e.getY() - y0) > 48))
            App.MAIN.removeCallbacks(longPress);
        if (eaten) return true;
        if (picker != null) picker.touched();
        if (a == MotionEvent.ACTION_UP && oneFinger && view != null) {
            View w = getWindow().getDecorView();
            int dir = Rules.direction(x0, y0, e.getX(), e.getY(), e.getEventTime() - t0, w.getWidth(), w.getHeight());
            if (picker != null && (dir == Rules.DIR_UP || dir == Rules.DIR_DOWN)) {
                cancelDispatch(e);
                closePicker();
                return true;
            }
            if (picker == null && dir != Rules.DIR_NONE) {
                String act = gestureActionFor(dir);
                if (!App.G_NONE.equals(act)) {
                    cancelDispatch(e);
                    runGestureAction(act);
                    return true;
                }
            }
        }
        return super.dispatchTouchEvent(e);
    }

    /**
     * Wer ganz am rechten Rand zu wischen beginnt, löst HyperOS' Zurück-Geste aus. Auf der Animation
     * heißt das auch "Kamera". Kurz nach dem Erscheinen nicht: Damit wurde dann die Kamera geschlossen.
     */
    private void cancelDispatch(MotionEvent e) {
        MotionEvent c = MotionEvent.obtain(e);
        c.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(c);
        c.recycle();
    }

    private String gestureActionFor(int dir) {
        if (dir == Rules.DIR_RIGHT) return App.gestureRight(this);
        if (dir == Rules.DIR_LEFT) return App.gestureLeft(this);
        if (dir == Rules.DIR_UP) return App.gestureUp(this);
        if (dir == Rules.DIR_DOWN) return App.gestureDown(this);
        return App.G_NONE;
    }

    private void runGestureAction(String act) {
        if (App.G_CAMERA.equals(act)) {
            KeeperService.swiped(Rules.SIDE);
        } else if (App.G_XIAOMI.equals(act)) {
            KeeperService.swiped(Rules.OTHER);
        } else if (App.G_PICKER.equals(act)) {
            openPicker();
        } else if (App.G_NEXT.equals(act) || App.G_PREV.equals(act)) {
            Scene.step(this, App.G_NEXT.equals(act) ? 1 : -1);
            reload();
            if (MainActivity.onScene != null) MainActivity.onScene.run();
        } else if (App.G_SLEEP.equals(act)) {
            if (view != null) { dimmer.changed(Dimmer.DOZE); }
        }
    }

    @Override public void onBackPressed() {
        if (picker != null) { closePicker(); return; }
        if (view != null && started && SystemClock.elapsedRealtime() - startedAt > 2000) {
            String leftAct = App.gestureLeft(this);
            if (!App.G_NONE.equals(leftAct)) runGestureAction(leftAct);
        }
    }
}
