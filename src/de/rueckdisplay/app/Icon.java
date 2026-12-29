package de.rueckdisplay.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Einfache Linienzeichen auf Kacheln und Knöpfen. */
final class Icon extends View {
    static final int PLUS = 0, FOLDER = 1, WEB = 2, GEAR = 3;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final int what;

    Icon(Context c, int what) {
        super(c);
        this.what = what;
        p.setColor(Ui.TEXT);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(c, 2));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas c) {
        float u = Ui.dp(getContext(), 1);
        path.reset();
        if (what == GEAR) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float ro = 9.2f * u, ri = 4.0f * u;
            p.setStrokeWidth(1.9f * u);
            c.drawCircle(cx, cy, ri, p);
            c.drawCircle(cx, cy, ro * .76f, p);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0;
                float x1 = cx + (float) (Math.cos(a) * (ro * .74f));
                float y1 = cy + (float) (Math.sin(a) * (ro * .74f));
                float x2 = cx + (float) (Math.cos(a) * ro);
                float y2 = cy + (float) (Math.sin(a) * ro);
                c.drawLine(x1, y1, x2, y2, p);
            }
            return;
        }
        float x = 15 * u, y = 15 * u;
        if (what == PLUS) {
            r.set(x, y, x + 24 * u, y + 24 * u);
            c.drawOval(r, p);
            path.moveTo(x + 12 * u, y + 7 * u);
            path.lineTo(x + 12 * u, y + 17 * u);
            path.moveTo(x + 7 * u, y + 12 * u);
            path.lineTo(x + 17 * u, y + 12 * u);
        } else if (what == WEB) {
            float cx = x + 12 * u, cy = y + 12 * u, rad = 11.5f * u;
            c.drawCircle(cx, cy, rad, p);
            r.set(cx - 5.5f * u, cy - rad, cx + 5.5f * u, cy + rad);
            c.drawOval(r, p);
            c.drawLine(cx - rad, cy, cx + rad, cy, p);
            c.drawLine(cx - rad * .86f, cy - 5.2f * u, cx + rad * .86f, cy - 5.2f * u, p);
            c.drawLine(cx - rad * .86f, cy + 5.2f * u, cx + rad * .86f, cy + 5.2f * u, p);
        } else {
            path.moveTo(x, y + 5 * u);
            path.lineTo(x, y + 2 * u);
            path.lineTo(x + 9 * u, y + 2 * u);
            path.lineTo(x + 12 * u, y + 5 * u);
            path.lineTo(x + 25 * u, y + 5 * u);
            path.lineTo(x + 25 * u, y + 21 * u);
            path.lineTo(x, y + 21 * u);
            path.close();
        }
        c.drawPath(path, p);
    }
}
