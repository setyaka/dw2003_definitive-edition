package com.al4xdev.dw2003;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class Dw3Activity extends SDLActivity {
    private static final int REQ_PICK_DISC = 9001;
    private static final int REQ_BACKUP_MEMORY_CARD = 9002;
    private static final int REQ_REPLACE_MEMORY_CARD = 9003;
    private static final int MEMORY_CARD_SIZE = 128 * 1024;

    private static native void nativeSetFilesDir(String dir);
    private static native void nativeOnDiscPicked(boolean ok);
    private static native void nativeOnBackupMemoryCard(boolean ok);
    private static native void nativeOnReplaceMemoryCard(boolean ok);

    @Override
    protected String[] getLibraries() {
        return new String[] { "SDL3", "main" };
    }

    private File resolveAppDataDir() {
        File ext = getExternalFilesDir(null);
        if (ext != null) return ext;
        return getFilesDir();
    }

    private boolean isValidMemoryCard(File file) throws IOException {
        if (!file.isFile() || file.length() != MEMORY_CARD_SIZE) return false;
        try (InputStream in = new FileInputStream(file)) {
            return in.read() == 'M' && in.read() == 'C';
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        File dir = resolveAppDataDir();
        if (dir != null) {
            dir.mkdirs();
            new File(dir, "game").mkdirs();
            new File(dir, "logs").mkdirs();
            try {
                nativeSetFilesDir(dir.getAbsolutePath());
            } catch (Throwable ignored) {}
        }
        enableImmersiveMode();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enableImmersiveMode();
    }

    private void enableImmersiveMode() {
        try {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } catch (Throwable ignored) {}
    }

    public boolean setGameOrientation(boolean portrait) {
        final int orientation = portrait ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                          : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            setRequestedOrientation(orientation);
            return true;
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean applied = new AtomicBoolean(false);
        runOnUiThread(() -> {
            try {
                setRequestedOrientation(orientation);
                applied.set(true);
            } catch (RuntimeException e) {
                Log.e("Dw3Activity", "Could not apply game orientation", e);
            } finally {
                done.countDown();
            }
        });
        try {
            if (!done.await(2, TimeUnit.SECONDS)) {
                Log.e("Dw3Activity", "Timed out applying game orientation");
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.e("Dw3Activity", "Interrupted applying game orientation", e);
            return false;
        }
        return applied.get();
    }

    /* One HTTP request for launcher/cloud.c (android_http_request in android/android_entry.c): Android has no curl
     * to exec, and this uses the system's CA store. headers holds "Name: value" lines. Returns the response body for
     * any status (the status in statusOut[0], the headers as "Name: value\n" lines in headersOut[0]), or null when
     * no response arrived. Called on the SDL thread, never the UI thread, so blocking here is fine. */
    public static byte[] httpRequest(String method, String url, String headers, byte[] body, int[] statusOut,
                                     String[] headersOut) {
        java.net.HttpURLConnection conn = null;
        try {
            conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(12000);
            conn.setUseCaches(false);
            conn.setRequestMethod(method);
            for (String line : headers.split("\n")) {
                int colon = line.indexOf(':');
                if (colon > 0) conn.setRequestProperty(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
            }
            if (body != null) {
                conn.setDoOutput(true);
                conn.setFixedLengthStreamingMode(body.length);
                try (java.io.OutputStream os = conn.getOutputStream()) {
                    os.write(body);
                }
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            if (in != null) {
                try (InputStream is = in) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
            StringBuilder hb = new StringBuilder();
            for (java.util.Map.Entry<String, List<String>> e : conn.getHeaderFields().entrySet()) {
                if (e.getKey() == null) continue; // the status line
                for (String v : e.getValue()) hb.append(e.getKey()).append(": ").append(v).append('\n');
            }
            statusOut[0] = status;
            headersOut[0] = hb.toString();
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public void pickDiscFiles() {
        runOnUiThread(() -> {
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                startActivityForResult(Intent.createChooser(i, "Select Digimon World 3 (.cue / .bin)"), REQ_PICK_DISC);
            } catch (Throwable t) {
                nativeOnDiscPicked(false);
            }
        });
    }

    public void backupMemoryCard() {
        runOnUiThread(() -> {
            try {
                if (!isValidMemoryCard(new File(resolveAppDataDir(), "card1.mcd"))) {
                    nativeOnBackupMemoryCard(false);
                    return;
                }
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/octet-stream");
                i.putExtra(Intent.EXTRA_TITLE, "card1_backup.mcd");
                startActivityForResult(Intent.createChooser(i, "Save memory card backup as"), REQ_BACKUP_MEMORY_CARD);
            } catch (Exception e) {
                Log.e("Dw3Activity", "Could not start memory card export", e);
                nativeOnBackupMemoryCard(false);
            }
        });
    }

    public void replaceMemoryCard() {
        runOnUiThread(() -> {
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/octet-stream");
                startActivityForResult(Intent.createChooser(i, "Select memory card backup (.mcd)"), REQ_REPLACE_MEMORY_CARD);
            } catch (Exception e) {
                Log.e("Dw3Activity", "Could not start memory card import", e);
                nativeOnReplaceMemoryCard(false);
            }
        });
    }

    private long querySize(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.SIZE);
                if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx);
            }
        } catch (Throwable ignored) {}
        return -1;
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Throwable ignored) {}
        String last = uri.getLastPathSegment();
        if (last == null) return "disc.bin";
        int slash = last.lastIndexOf('/');
        return slash >= 0 ? last.substring(slash + 1) : last;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_BACKUP_MEMORY_CARD) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                nativeOnBackupMemoryCard(false);
                return;
            }
            final Uri uri = data.getData();
            new Thread(() -> {
                final boolean[] ok = { false };
                File src = new File(resolveAppDataDir(), "card1.mcd");
                try {
                    if (!isValidMemoryCard(src)) throw new IOException("invalid local card1.mcd");
                    long copied = 0;
                    try (InputStream in = new FileInputStream(src);
                         OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                        if (out == null) throw new IOException("could not open backup destination");
                        byte[] buf = new byte[8192];
                        int r;
                        while ((r = in.read(buf)) != -1) {
                            copied += r;
                            if (copied > MEMORY_CARD_SIZE) throw new IOException("memory card is too large");
                            out.write(buf, 0, r);
                        }
                        out.flush();
                    }
                    if (copied != MEMORY_CARD_SIZE) throw new IOException("incomplete memory card export");
                    ok[0] = true;
                } catch (Exception e) {
                    Log.e("Dw3Activity", "Memory card export failed", e);
                }
                runOnUiThread(() -> nativeOnBackupMemoryCard(ok[0]));
            }).start();
            return;
        }

        if (requestCode == REQ_REPLACE_MEMORY_CARD) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                nativeOnReplaceMemoryCard(false);
                return;
            }
            final Uri uri = data.getData();
            new Thread(() -> {
                final boolean[] ok = { false };
                File staged = new File(resolveAppDataDir(), "card1.import.tmp");
                try {
                    File dir = staged.getParentFile();
                    if (dir == null || (!dir.isDirectory() && !dir.mkdirs())) {
                        throw new IOException("could not prepare local save directory");
                    }
                    if (staged.exists() && !staged.delete()) {
                        throw new IOException("could not clear previous import");
                    }
                    long copied = 0;
                    try (InputStream in = getContentResolver().openInputStream(uri);
                         FileOutputStream fos = new FileOutputStream(staged)) {
                        if (in == null) throw new IOException("could not open selected memory card");
                        byte[] buf = new byte[8192];
                        int r;
                        while ((r = in.read(buf)) != -1) {
                            copied += r;
                            if (copied > MEMORY_CARD_SIZE) throw new IOException("memory card is too large");
                            fos.write(buf, 0, r);
                        }
                        fos.getFD().sync();
                    }
                    if (copied != MEMORY_CARD_SIZE || !isValidMemoryCard(staged)) {
                        throw new IOException("selected file is not a raw 128 KB memory card");
                    }
                    ok[0] = true;
                } catch (Exception e) {
                    Log.e("Dw3Activity", "Memory card import staging failed", e);
                    if (staged.exists() && !staged.delete()) {
                        Log.e("Dw3Activity", "Could not remove incomplete memory card import");
                    }
                }
                runOnUiThread(() -> nativeOnReplaceMemoryCard(ok[0]));
            }).start();
            return;
        }

        if (requestCode != REQ_PICK_DISC) return;

        if (resultCode != Activity.RESULT_OK || data == null) {
            nativeOnDiscPicked(false);
            return;
        }

        final List<Uri> uris = new ArrayList<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) uris.add(u);
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }

        if (uris.isEmpty()) {
            nativeOnDiscPicked(false);
            return;
        }

        // The copy of a ~660 MB image takes from seconds to a minute; the launcher cannot draw while it waits, so the
        // progress is a dialog of the activity's own.
        long total = 0;
        for (Uri u : uris) {
            long n = querySize(u);
            if (n > 0) total += n;
        }
        final long totalBytes = total;
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(totalBytes <= 0);
        bar.setMax(1000);
        bar.setPadding(48, 32, 48, 32);
        final AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Copying the disc image")
            .setView(bar)
            .setCancelable(false)
            .create();
        dialog.show();

        new Thread(() -> {
            boolean anyCopied = false;
            File gameDir = new File(resolveAppDataDir(), "game");
            gameDir.mkdirs();
            byte[] buf = new byte[1 << 20];
            long done = 0;
            int shown = -1;
            for (Uri u : uris) {
                String name = queryDisplayName(u).replaceAll("[/\\\\]", "_");
                File out = new File(gameDir, name);
                // Into a .part first: a copy cut short (no space, the file vanished) must not leave a truncated image
                // where the launcher looks for the disc.
                File part = new File(gameDir, name + ".part");
                boolean ok = false;
                try (InputStream in = getContentResolver().openInputStream(u);
                     FileOutputStream fos = new FileOutputStream(part)) {
                    if (in == null) continue;
                    int r;
                    while ((r = in.read(buf)) > 0) {
                        fos.write(buf, 0, r);
                        done += r;
                        int p = totalBytes > 0 ? (int)(done * 1000 / totalBytes) : 0;
                        if (p != shown) {
                            shown = p;
                            final int pp = p;
                            runOnUiThread(() -> bar.setProgress(pp));
                        }
                    }
                    ok = true;
                } catch (Throwable ignored) {}
                // A re-import replaces the image: rename does not overwrite on every storage, so the old one goes
                // first.
                if (ok && (!out.exists() || out.delete()) && part.renameTo(out)) {
                    anyCopied = true;
                } else {
                    part.delete();
                }
            }
            final boolean copied = anyCopied;
            runOnUiThread(() -> {
                try { dialog.dismiss(); } catch (Throwable ignored) {}
                // Without a word the launcher's own file browser opens next, which reads as the picker not working.
                if (!copied) {
                    android.widget.Toast.makeText(this, "Could not copy the disc image into the app",
                        android.widget.Toast.LENGTH_LONG).show();
                }
            });
            nativeOnDiscPicked(anyCopied);
        }).start();
    }
}
