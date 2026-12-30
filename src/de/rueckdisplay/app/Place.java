package de.rueckdisplay.app;

/** Wo die Karten liegen: neben den Kameras und gegenüber der Uhr. Ohne Android, damit testbar. */
final class Place {
    static final float SMALL = 124, BIG = 336, GAP = 14, EDGE = 26;
    static final float CAMERA = .303f;
    final float u, left, right;
    final boolean low;
    private final float top, bottom;

    Place(int w, int h, int rot, boolean cut, boolean clockTop) {
        this(w, h, rot, cut, clockTop, CAMERA);
    }

    Place(int w, int h, int rot, boolean cut, boolean clockTop, float camFraction) {
        u = Math.min(w, h) / 596f;
        boolean wide = w >= h;
        float cam = cut ? 0 : camFraction, e = EDGE * u;
        left = (wide && rot != 180 ? w * cam : 0) + e;
        right = w - (wide && rot == 180 ? w * cam : 0) - e;
        top = (!wide && rot != 90 ? h * cam : 0) + e;
        bottom = h - (!wide && rot == 90 ? h * cam : 0) - e;
        low = wide ? clockTop : rot == 90;
    }

    float top(float high, float away) { return low ? bottom - away - high : top + away; }
}
