package de.rueckdisplay.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * Schlanker SDK-ContentProvider (ohne AndroidX-Abhängigkeit) zum sicheren Öffnen
 * heruntergeladener Update-APKs aus cacheDir/updates/ durch den Android PackageInstaller.
 */
public final class ApkUpdateProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (getContext() == null || uri == null) throw new FileNotFoundException("Ungültige URI");
        String seg = uri.getLastPathSegment();
        if (seg == null || seg.contains("..") || seg.contains("/") || !seg.endsWith(".apk")) {
            throw new FileNotFoundException("Unzulässiger Dateiname");
        }
        File dir = new File(getContext().getCacheDir(), "updates");
        File file = new File(dir, seg);
        if (!file.isFile()) throw new FileNotFoundException("Update-APK nicht gefunden: " + seg);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] sa, String so) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] sa) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] sa) { return 0; }
}
