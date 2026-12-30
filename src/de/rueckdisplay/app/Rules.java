package de.rueckdisplay.app;

/** Reine Regeln ohne Android: Wischgesten erkennen. */
final class Rules {
    static final int NONE = 0, SIDE = 1, OTHER = 2;
    static final int DIR_NONE = 0, DIR_LEFT = 1, DIR_RIGHT = 2, DIR_UP = 3, DIR_DOWN = 4;

    static int swipe(float x0, float y0, float x1, float y1, long ms, int w, int h) {
        int dir = direction(x0, y0, x1, y1, ms, w, h);
        if (dir == DIR_LEFT || dir == DIR_RIGHT) return SIDE;
        if (dir == DIR_UP || dir == DIR_DOWN) return OTHER;
        return NONE;
    }

    static int direction(float x0, float y0, float x1, float y1, long ms, int w, int h) {
        if (w <= 0 || h <= 0 || ms > 1000) return DIR_NONE;
        float dx = x1 - x0, dy = y1 - y0, ax = Math.abs(dx), ay = Math.abs(dy);
        if (ax >= w * .24f && ax >= 1.6f * ay) return dx > 0 ? DIR_RIGHT : DIR_LEFT;
        if (ay >= h * .20f && ay >= 1.45f * ax) return dy > 0 ? DIR_DOWN : DIR_UP;
        return DIR_NONE;
    }

    private Rules() {}
}
