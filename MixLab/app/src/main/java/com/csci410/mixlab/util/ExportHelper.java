package com.csci410.mixlab.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Save / share plumbing used by the save sheet and the Share button.
 * No storage permission is needed: Android 10+ uses MediaStore, older versions
 * write to the app's own external folder.
 */
public final class ExportHelper {

    private ExportHelper() { }

    /** Copies the rendered WAV into Music/MixLab or Download/MixLab. Returns where it ended up. */
    public static Uri saveToDevice(Context ctx, File source, String baseName, boolean downloads)
            throws IOException {
        String fileName = sanitize(baseName) + ".wav";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = ctx.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "audio/x-wav");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    (downloads ? Environment.DIRECTORY_DOWNLOADS : Environment.DIRECTORY_MUSIC)
                            + "/MixLab");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);

            Uri collection = downloads
                    ? MediaStore.Downloads.EXTERNAL_CONTENT_URI
                    : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            Uri item = resolver.insert(collection, values);
            if (item == null) throw new IOException("MediaStore insert failed");

            try (InputStream in = new FileInputStream(source);
                 OutputStream out = resolver.openOutputStream(item)) {
                if (out == null) throw new IOException("Cannot open output stream");
                copy(in, out);
            }
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(item, values, null, null);
            return item;
        }

        File dir = ctx.getExternalFilesDir(
                downloads ? Environment.DIRECTORY_DOWNLOADS : Environment.DIRECTORY_MUSIC);
        if (dir == null || (!dir.exists() && !dir.mkdirs())) {
            throw new IOException("No writable folder");
        }
        File target = new File(dir, fileName);
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            copy(in, out);
        }
        return Uri.fromFile(target);
    }

    /** Opens the system share sheet with the rendered remix attached. */
    public static void share(Context ctx, File source, String chooserTitle) {
        Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", source);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("audio/wav");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, chooserTitle));
    }

    public static String sanitize(String name) {
        String clean = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return clean.isEmpty() ? "MixLab remix" : clean;
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[16 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush();
    }
}
