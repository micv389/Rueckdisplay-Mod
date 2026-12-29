package de.rueckdisplay.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Kleine Vorschaubilder für eigene Videos, Bilder und HTML-Dateien. */
final class Pictures {
    static final int W = 488, H = 298;

    static void make(String kind, File in, File out) {
        Bitmap b = null;
        try {
            if (kind.equals("video")) {
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try { r.setDataSource(in.getPath()); b = r.getFrameAtTime(1000000); if (b == null) b = r.getFrameAtTime(0); }
                finally { r.release(); }
            } else if (kind.equals("image")) b = photo(in, W, H);
        } catch (Throwable t) { App.log("Vorschaubild: " + t); }
        try {
            FileOutputStream o = new FileOutputStream(out);
            try { draw(b).compress(Bitmap.CompressFormat.JPEG, 86, o); } finally { o.close(); }
        } catch (IOException e) { App.log("Vorschaubild speichern: " + e); }
    }

    /** HEIC zeigt der Browser nicht an, also als JPEG ablegen. */
    static void toJpeg(File in, File out) throws IOException {
        Bitmap b = photo(in, 976, 596);
        if (b == null) throw new IOException(Lang.of("Dieses Bildformat kann ich nicht lesen", "I can't read this image format"));
        FileOutputStream o = new FileOutputStream(out);
        try { b.compress(Bitmap.CompressFormat.JPEG, 92, o); } finally { o.close(); }
    }

    private static Bitmap photo(File f, int W, int H) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int s = 1;
        while (o.outWidth / (s * 2) >= W && o.outHeight / (s * 2) >= H) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b == null) return null;
        int turn = 0;
        try {
            int e = new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            turn = e == 3 ? 180 : e == 6 ? 90 : e == 8 ? 270 : 0;
        } catch (IOException ignored) {}
        if (turn == 0) return b;
        Matrix m = new Matrix();
        m.postRotate(turn);
        return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    /** Mittig zugeschnitten. Ohne Bild: grauer Verlauf, der Name steht auf der Kachel. */
    private static Bitmap draw(Bitmap b) {
        Bitmap p = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(p);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (b != null) {
            float s = Math.max(W / (float) b.getWidth(), H / (float) b.getHeight());
            Matrix m = new Matrix();
            m.setScale(s, s);
            m.postTranslate((W - b.getWidth() * s) / 2, (H - b.getHeight() * s) / 2);
            c.drawBitmap(b, m, paint);
        } else {
            paint.setShader(new LinearGradient(0, 0, 0, H, Ui.RAISED, Ui.TILE, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, paint);
        }
        return p;
    }

    /** Erzeugt ein schickes dunkles Vorschaubild fuer Web-/Server-Szenen (mit Host/IP & Globus-Symbol). */
    static Bitmap webBitmap(String title, String url) {
        Bitmap p = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(p);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int hHash = Math.abs((title + "|" + url).hashCode());
        int[][] pals = {
            {0xFF0A162E, 0xFF153B6B, 0xFF38BDF8},
            {0xFF0A1D24, 0xFF0F4C5C, 0xFF2DD4BF},
            {0xFF16132E, 0xFF312E81, 0xFFA78BFA},
            {0xFF0B1F1C, 0xFF065F46, 0xFF34D399},
        };
        int[] pal = pals[hHash % pals.length];
        paint.setShader(new LinearGradient(0, 0, W, H, pal[0], pal[1], Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, paint);
        paint.setShader(null);

        // Dezenter Kamera-Bereich links angedeutet
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000000);
        c.drawRect(0, 0, W * .29f, H, paint);

        // Dezenter Globus mittig im oberen Sichtbereich (kollidiert weder mit × noch mit Kartentitel)
        float cx = W * .60f, cy = H * .38f, rad = 42f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4.5f);
        paint.setColor((pal[2] & 0x00FFFFFF) | 0xCC000000);
        c.drawCircle(cx, cy, rad, paint);
        c.drawOval(new android.graphics.RectF(cx - rad * .48f, cy - rad, cx + rad * .48f, cy + rad), paint);
        c.drawLine(cx - rad, cy, cx + rad, cy, paint);
        c.drawLine(cx - rad * .86f, cy - rad * .46f, cx + rad * .86f, cy - rad * .46f, paint);
        c.drawLine(cx - rad * .86f, cy + rad * .46f, cx + rad * .86f, cy + rad * .46f, paint);
        return p;
    }

    static void makeWeb(String title, String url, File out) {
        try {
            FileOutputStream o = new FileOutputStream(out);
            try { webBitmap(title, url).compress(Bitmap.CompressFormat.JPEG, 88, o); } finally { o.close(); }
        } catch (IOException e) { App.log("Web-Vorschau: " + e); }
    }

    private Pictures() {}
}
