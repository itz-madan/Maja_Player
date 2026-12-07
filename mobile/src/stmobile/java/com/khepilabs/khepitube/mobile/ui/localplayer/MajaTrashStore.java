package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.khepilabs.khepitube.common.app.models.data.Video;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * App-managed 30-day Trash Bin for MAJA Local Media (Videos & Music).
 * Trashed items are hidden immediately and permanently deleted after 30 days or on Empty Trash.
 */
public final class MajaTrashStore {
    private static final String PREFS = "maja_local_trash";
    private static final String KEY_ITEMS = "items";
    private static final long THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L;

    public static final class TrashItem {
        public final String uri;
        public final String title;
        public final String folder;
        public final long sizeBytes;
        public final long durationMs;
        public final boolean isAudio;
        public final long trashedAtMs;

        TrashItem(String uri, String title, String folder, long sizeBytes, long durationMs, boolean isAudio, long trashedAtMs) {
            this.uri = uri;
            this.title = title;
            this.folder = folder;
            this.sizeBytes = sizeBytes;
            this.durationMs = durationMs;
            this.isAudio = isAudio;
            this.trashedAtMs = trashedAtMs;
        }
    }

    private MajaTrashStore() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized void moveToTrash(Context c, Video v, boolean isAudio) {
        if (v == null || v.localUri == null || v.localUri.isEmpty()) return;
        List<TrashItem> items = list(c);
        for (TrashItem item : items) {
            if (v.localUri.equals(item.uri)) return;
        }
        items.add(0, new TrashItem(
                v.localUri,
                v.title != null ? v.title : "Media",
                v.category != null ? v.category : "",
                v.sizeBytes,
                v.localDurationMs,
                isAudio,
                System.currentTimeMillis()));
        save(c, items);
    }

    public static synchronized List<TrashItem> list(Context c) {
        List<TrashItem> out = new ArrayList<>();
        String raw = prefs(c).getString(KEY_ITEMS, "[]");
        long now = System.currentTimeMillis();
        boolean changed = false;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                long trashedAt = o.optLong("trashedAt", now);
                String uri = o.optString("uri", "");
                if (uri.isEmpty()) continue;
                if (now - trashedAt >= THIRTY_DAYS_MS) {
                    tryDeleteUri(c, uri);
                    changed = true;
                    continue;
                }
                out.add(new TrashItem(
                        uri,
                        o.optString("title", "Media"),
                        o.optString("folder", ""),
                        o.optLong("size", 0L),
                        o.optLong("dur", 0L),
                        o.optBoolean("audio", false),
                        trashedAt));
            }
        } catch (Exception ignored) {
        }
        if (changed) save(c, out);
        return out;
    }

    public static synchronized Set<String> trashedUris(Context c) {
        Set<String> set = new HashSet<>();
        for (TrashItem item : list(c)) {
            set.add(item.uri);
        }
        return set;
    }

    public static boolean isTrashed(Context c, String uri) {
        return uri != null && trashedUris(c).contains(uri);
    }

    public static int count(Context c) {
        return list(c).size();
    }

    public static long totalBytes(Context c) {
        long sum = 0L;
        for (TrashItem item : list(c)) sum += Math.max(0L, item.sizeBytes);
        return sum;
    }

    public static synchronized void restore(Context c, String uri) {
        List<TrashItem> items = list(c);
        items.removeIf(item -> item.uri.equals(uri));
        save(c, items);
    }

    public static synchronized void restoreAll(Context c) {
        save(c, new ArrayList<>());
    }

    public static synchronized void deletePermanently(Context c, String uri) {
        tryDeleteUri(c, uri);
        restore(c, uri);
    }

    public static synchronized void emptyTrash(Context c) {
        for (TrashItem item : list(c)) {
            tryDeleteUri(c, item.uri);
        }
        save(c, new ArrayList<>());
    }

    private static void tryDeleteUri(Context c, String uriStr) {
        try {
            ContentResolver cr = c.getApplicationContext().getContentResolver();
            cr.delete(Uri.parse(uriStr), null, null);
        } catch (Throwable ignored) {
        }
    }

    private static void save(Context c, List<TrashItem> items) {
        JSONArray arr = new JSONArray();
        try {
            for (TrashItem t : items) {
                JSONObject o = new JSONObject();
                o.put("uri", t.uri);
                o.put("title", t.title);
                o.put("folder", t.folder);
                o.put("size", t.sizeBytes);
                o.put("dur", t.durationMs);
                o.put("audio", t.isAudio);
                o.put("trashedAt", t.trashedAtMs);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(c).edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}

