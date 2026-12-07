package com.khepilabs.khepitube.mobile.notify;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local inbox storing new subscription upload notifications for the top-bar bell button.
 */
public final class MajaNotificationInbox {
    private static final String PREFS = "maja_notif_inbox";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_UNREAD = "unread";
    private static final int MAX_ITEMS = 40;

    public static final class Entry {
        public final String videoId;
        public final String title;
        public final String channel;
        public final long timeMs;

        Entry(String videoId, String title, String channel, long timeMs) {
            this.videoId = videoId;
            this.title = title;
            this.channel = channel;
            this.timeMs = timeMs;
        }
    }

    private MajaNotificationInbox() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized void add(Context c, String videoId, String title, String channel) {
        if (videoId == null || videoId.isEmpty()) return;
        List<Entry> current = list(c);
        List<Entry> updated = new ArrayList<>();
        updated.add(new Entry(videoId, title != null ? title : "New video", channel != null ? channel : "", System.currentTimeMillis()));
        for (Entry e : current) {
            if (!videoId.equals(e.videoId) && updated.size() < MAX_ITEMS) {
                updated.add(e);
            }
        }
        save(c, updated);
        int unread = prefs(c).getInt(KEY_UNREAD, 0) + 1;
        prefs(c).edit().putInt(KEY_UNREAD, unread).apply();
    }

    public static synchronized List<Entry> list(Context c) {
        List<Entry> out = new ArrayList<>();
        String raw = prefs(c).getString(KEY_ITEMS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Entry(
                        o.optString("id", ""),
                        o.optString("title", "New video"),
                        o.optString("channel", ""),
                        o.optLong("time", 0L)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static int unreadCount(Context c) {
        return prefs(c).getInt(KEY_UNREAD, 0);
    }

    public static void markAllRead(Context c) {
        prefs(c).edit().putInt(KEY_UNREAD, 0).apply();
    }

    public static synchronized void clear(Context c) {
        prefs(c).edit().putString(KEY_ITEMS, "[]").putInt(KEY_UNREAD, 0).apply();
    }

    private static void save(Context c, List<Entry> entries) {
        JSONArray arr = new JSONArray();
        try {
            for (Entry e : entries) {
                JSONObject o = new JSONObject();
                o.put("id", e.videoId);
                o.put("title", e.title);
                o.put("channel", e.channel);
                o.put("time", e.timeMs);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(c).edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}
