package de.rueckdisplay.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Uhrzeit, Datum, optional Sekunden, Akku-Status und Wetter über der Animation oder, gedimmt, grau auf Schwarz.
 * Richtet sich dynamisch am Kamera-Ausschnitt des erkannten Xiaomi-Modells aus (17/18 Pro & Pro Max)
 * und wandert jede Minute leicht gegen OLED-Einbrennen.
 */
final class ClockView extends View {
    private static final long FADE_MS = 1200;
    private static final long CHARGE_MS = 4800;
    private final boolean top, cut, dim, text;
    private final int rot;
    private final Look look;
    private final Face face;
    private final float camFrac;
    private final TextPaint note = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint metaPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint battStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint battFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF battRect = new RectF();
    private final RectF pillRect = new RectF();
    private List<String> lines = new ArrayList<String>();
    private int from, to;
    private long since = -FADE_MS;
    private long chargeAt = 0L;
    private int chargePct = -1, chargeWatts = 0;
    private float tight;
    final RectF timeBox = new RectF(), dateBox = new RectF();
    private final Runnable tick = new Runnable() { public void run() {
        invalidate();
        long now = System.currentTimeMillis();
        long step = (!dim && look.seconds) ? (1020L - now % 1000L) : (60040L - now % 60000L);
        postDelayed(this, Math.max(100L, step));
    }};

    ClockView(Context c, Look look, boolean top, int rot, boolean cut, boolean dim, boolean text) {
        super(c);
        this.look = look; this.top = top; this.rot = rot; this.cut = cut; this.dim = dim; this.text = text;
        this.camFrac = RearDevice.cameraFraction(c);
        face = new Face(c, look.style, dim);
        from = to = look.auto() ? Ink.WHITE : look.ink;
        note.setTypeface(Fonts.plain(c));
        note.setColor(0xFF7E7E7E);
        metaPaint.setTypeface(Fonts.bold(c));
        battStroke.setStyle(Paint.Style.STROKE);
        battFill.setStyle(Paint.Style.FILL);
        if (dim) setBackgroundColor(0xFF000000);
        else if (look.style.effect == Look.GLOW) setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    void lines(List<String> l) { lines = l; invalidate(); }
    void refresh() { removeCallbacks(tick); tick.run(); }

    void showCharge(int pct, int watts) {
        if (dim || pct < 0) return;
        chargePct = pct;
        chargeWatts = watts;
        chargeAt = SystemClock.uptimeMillis();
        invalidate();
    }

    int ink() { return to; }
    void ink(int color, boolean atOnce) {
        if (dim || (color == to && !atOnce)) return;
        from = atOnce ? color : now();
        to = color;
        since = SystemClock.uptimeMillis();
        invalidate();
    }
    private int now() { return Ink.mix(from, to, Math.min(1, (SystemClock.uptimeMillis() - since) / (float) FADE_MS)); }
    void tight(float k) { if (k != tight) { tight = k; invalidate(); } }

    float side() {
        if (look.anchor >= 1 && look.anchor <= 9) {
            int col = (look.anchor - 1) % 3;
            return col == 0 ? 0f : col == 1 ? .5f : 1f;
        }
        return rot % 180 != 0 ? .5f : rot == 180 && !cut ? 0f : 1f;
    }
    boolean up() {
        if (look.anchor >= 1 && look.anchor <= 9) return look.anchor <= 3;
        return rot % 180 != 0 ? rot == 90 : top;
    }
    private boolean middleY() { return look.anchor >= 4 && look.anchor <= 6; }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); removeCallbacks(tick); tick.run(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); removeCallbacks(tick); }

    private String formatTime(Date now) {
        if (!dim && look.seconds) {
            boolean is24 = DateFormat.is24HourFormat(getContext());
            return new SimpleDateFormat(is24 ? "HH:mm:ss" : "h:mm:ss", Lang.locale()).format(now);
        }
        return DateFormat.getTimeFormat(getContext()).format(now);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w == 0 || h == 0 || !text) return;
        boolean wide = w >= h, up = up(), midY = middleY();
        Date now = new Date();
        Locale lang = Lang.locale();
        String t = formatTime(now);
        String d = look.date == Look.NONE ? "" : new SimpleDateFormat(DateFormat.getBestDateTimePattern(lang, look.pattern()), lang).format(now);

        float padX = w * .045f;
        float safeLeft = (wide && !cut && rot != 180 ? w * camFrac : 0f) + padX;
        float safeRight = w - (wide && !cut && rot == 180 ? w * camFrac : 0f) - padX;
        float room = Math.max(80f, safeRight - safeLeft);
        float edge = h * (.075f - .025f * tight);

        float baseScale = wide ? (look.seconds && !dim ? .128f : .15f) : .27f;
        float size = w * baseScale * look.scale();
        size *= Math.min(1f, room / Math.max(1f, face.timeWidth(t, size)));

        if (tight > 0) {
            Place p = new Place((int) w, (int) h, rot, cut, top, camFrac);
            float big = Place.BIG * p.u, at = p.top(big, 0), free = (up ? at : h - at - big) - edge - 10 * p.u;
            float need = face.rise(t, size) + (d.isEmpty() ? 0 : size * .42f + face.fall(d, size * .29f));
            size *= 1 - tight * Math.max(0, 1 - free / Math.max(1f, need));
        }

        float small = size * .29f;
        if (!d.isEmpty()) small *= Math.min(1f, room / Math.max(1f, face.dateWidth(d, small)));
        int curInk = dim ? 0xFF9C9C9C : now();
        if (!dim) face.ink(curInk);

        String weatherLine = look.weather ? WeatherStore.summary(getContext()) : "";
        int battPct = look.battery ? RearDevice.batteryPercent(getContext()) : -1;
        boolean battChg = look.battery && RearDevice.isCharging(getContext());
        int battW = battChg ? RearDevice.chargingWatts(getContext()) : 0;

        float rise = face.rise(t, size);
        float dateDrop = d.isEmpty() ? size * .06f : (size * .42f + face.fall(d, small));
        float weatherH = weatherLine.length() > 0 ? size * .32f : 0f;
        float battH = battPct >= 0 ? size * .30f : 0f;

        long m = now.getTime() / 60000;
        float k = dim ? 3f : 1f;
        float dx = (m % 5 - 2) * w * .0035f * k;
        float dy = (m / 5 % 5 - 2) * w * .0025f * k;

        float side = side();
        float x = safeLeft + side * (safeRight - safeLeft) + dx;
        float y;
        if (midY) {
            float totalH = rise + dateDrop + weatherH;
            y = h * .5f - totalH * .5f + rise + dy;
        } else if (up) {
            y = edge + battH + rise + dy;
        } else {
            y = h - edge - dateDrop - weatherH + dy;
        }
        float minY = edge + rise + (up ? battH : 0f);
        float maxY = h - edge - dateDrop - weatherH;
        if (maxY >= minY) y = Math.max(minY, Math.min(maxY, y));

        face.time(c, t, x, y, size, side, timeBox);
        if (d.isEmpty()) dateBox.set(timeBox);
        else face.date(c, d, x, y + size * .42f, size, small, side, dateBox);

        float metaSize = Math.max(11f, size * .24f);
        metaPaint.setTextSize(metaSize);
        metaPaint.setColor(dim ? 0xFF8C8C8C : Ink.fade(curInk, .92f));
        if (!dim) metaPaint.setShadowLayer(size * .06f, 0, size * .01f, Ink.dark(curInk) ? 0x80FFFFFF : 0x99000000);
        else metaPaint.clearShadowLayer();
        Paint.Align align = side == .5f ? Paint.Align.CENTER : side == 0f ? Paint.Align.LEFT : Paint.Align.RIGHT;
        metaPaint.setTextAlign(align);

        if (weatherLine.length() > 0) {
            float wy = y + (d.isEmpty() ? size * .36f : size * .76f);
            String fitW = TextUtils.ellipsize(weatherLine, metaPaint, room, TextUtils.TruncateAt.END).toString();
            c.drawText(fitW, x, wy, metaPaint);
        }

        if (battPct >= 0) {
            drawBattery(c, x, y - rise - metaSize * .48f, metaSize, side, battPct, battChg, battW, curInk);
        }

        note.setTextSize(size * .24f);
        note.setTextAlign(align);
        for (int i = 0; i < lines.size(); i++) {
            float at = up ? size * ((d.isEmpty() ? .45f : .92f) + (weatherLine.length() > 0 ? .32f : 0f) + .36f * i)
                    : -size * (1.02f + (battPct >= 0 ? .32f : 0f) + .36f * (lines.size() - 1 - i));
            c.drawText(TextUtils.ellipsize(lines.get(i), note, room, TextUtils.TruncateAt.END).toString(), x, y + at, note);
        }

        if (!dim && chargeAt > 0L) {
            long el = SystemClock.uptimeMillis() - chargeAt;
            if (el < CHARGE_MS) {
                drawChargePill(c, safeLeft, safeRight, h, el);
                postInvalidateOnAnimation();
            } else {
                chargeAt = 0L;
            }
        }

        if (!dim && SystemClock.uptimeMillis() - since < FADE_MS) postInvalidateOnAnimation();
    }

    private void drawBattery(Canvas c, float x, float cy, float textSz, float side, int pct, boolean charging, int watts, int curInk) {
        int col = dim ? 0xFF8C8C8C : (charging ? Ui.GREEN : (pct <= 15 ? Ui.RED : Ink.fade(curInk, .92f)));
        String label = (charging ? "⚡ " : "") + pct + "%" + (charging && watts > 0 ? (" · " + watts + "W") : "");
        metaPaint.setTextSize(textSz);
        metaPaint.setColor(col);
        metaPaint.setTextAlign(Paint.Align.LEFT);

        float bw = textSz * 1.38f;
        float bh = textSz * .72f;
        float nub = textSz * .14f;
        float gap = textSz * .34f;
        float tw = metaPaint.measureText(label);
        float totalW = bw + nub + gap + tw;
        float startX = x - side * totalW;

        battStroke.setColor(col);
        battStroke.setStrokeWidth(Math.max(1.5f, textSz * .085f));
        battRect.set(startX, cy - bh * .5f, startX + bw, cy + bh * .5f);
        float rad = bh * .22f;
        c.drawRoundRect(battRect, rad, rad, battStroke);

        battFill.setColor(col);
        c.drawRoundRect(battRect.right + 1f, cy - bh * .22f, battRect.right + 1f + nub, cy + bh * .22f, rad * .4f, rad * .4f, battFill);

        float pad = Math.max(2f, bh * .16f);
        float fillW = Math.max(2f, (bw - pad * 2f) * (Math.max(5, Math.min(100, pct)) / 100f));
        c.drawRoundRect(battRect.left + pad, battRect.top + pad, battRect.left + pad + fillW, battRect.bottom - pad, rad * .5f, rad * .5f, battFill);

        Paint.FontMetrics fm = metaPaint.getFontMetrics();
        float base = cy - (fm.ascent + fm.descent) * .5f;
        c.drawText(label, startX + bw + nub + gap, base, metaPaint);
    }

    private void drawChargePill(Canvas c, float safeLeft, float safeRight, float h, long el) {
        float a = el < 260 ? (el / 260f) : (el > CHARGE_MS - 360 ? Math.max(0f, (CHARGE_MS - el) / 360f) : 1f);
        int alpha = Math.max(0, Math.min(255, Math.round(a * 255f)));
        String txt = "⚡ " + chargePct + "% · "
                + (chargeWatts >= 18 ? (chargeWatts + "W " + Lang.of("Schnellladen", "Fast charge"))
                : (chargeWatts > 0 ? (chargeWatts + "W " + Lang.of("Lädt", "Charging"))
                : Lang.of("Lädt", "Charging")));
        float sz = Math.max(14f, h * .044f);
        metaPaint.setTextSize(sz);
        metaPaint.setTextAlign(Paint.Align.CENTER);
        metaPaint.clearShadowLayer();
        float tw = metaPaint.measureText(txt);
        float pw = Math.min((safeRight - safeLeft) * .92f, tw + sz * 1.9f);
        float ph = sz * 2.15f;
        float cx = (safeLeft + safeRight) * .5f;
        float cy = h * .5f;
        pillRect.set(cx - pw * .5f, cy - ph * .5f, cx + pw * .5f, cy + ph * .5f);

        battFill.setColor(((int) (alpha * 0.86f) << 24) | 0x0B2418);
        c.drawRoundRect(pillRect, ph * .5f, ph * .5f, battFill);
        battStroke.setColor((alpha << 24) | (Ui.GREEN & 0x00FFFFFF));
        battStroke.setStrokeWidth(Math.max(2f, sz * .10f));
        c.drawRoundRect(pillRect, ph * .5f, ph * .5f, battStroke);

        metaPaint.setColor((alpha << 24) | 0xFFFFFF);
        Paint.FontMetrics fm = metaPaint.getFontMetrics();
        c.drawText(TextUtils.ellipsize(txt, metaPaint, pw - sz * .9f, TextUtils.TruncateAt.END).toString(),
                cx, cy - (fm.ascent + fm.descent) * .5f, metaPaint);
    }
}
