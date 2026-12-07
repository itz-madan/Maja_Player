package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Preferences for MAJA's NextPlayer-inspired local media player.
 */
public final class MajaLocalPlayerPrefs {
    private static final String PREFS = "maja_local_player";
    private static final String KEY_BRIGHTNESS_GESTURE = "brightness_gesture";
    private static final String KEY_VOLUME_GESTURE = "volume_gesture";
    private static final String KEY_SEEK_GESTURE = "seek_gesture";
    private static final String KEY_PINCH_ZOOM = "pinch_zoom";
    private static final String KEY_DOUBLE_TAP_SEC = "double_tap_sec";
    private static final String KEY_DEFAULT_SPEED = "default_speed";
    private static final String KEY_AUTOPLAY_NEXT = "autoplay_next";
    private static final String KEY_ORIENTATION = "orientation"; // 0=Auto, 1=Landscape, 2=Portrait
    private static final String KEY_SKIP_COUNTDOWN = "skip_autoplay_countdown";
    private static final String KEY_LAST_VIDEO_URI = "last_video_uri";
    private static final String KEY_LAST_VIDEO_TITLE = "last_video_title";
    private static final String KEY_LAST_VIDEO_POS = "last_video_pos";
    private static final String KEY_HIDE_VOICE_NOTES = "hide_voice_notes";
    private static final String KEY_HIDE_AUDIO_SEC = "hide_audio_shorter_sec";
    private static final String KEY_HIDE_VIDEO_SEC = "hide_video_shorter_sec";
    private static final String KEY_SHOW_EXTENSIONS = "show_file_extensions";
    private static final String KEY_SHOW_SIZES = "show_file_sizes";
    private static final String KEY_RESUME_PLAYBACK = "resume_playback";
    private static final String KEY_CONTINUE_WATCHING = "continue_watching_shelf";
    private static final String KEY_HIDDEN_FOLDERS = "hidden_folders";
    private static final String KEY_GRID_VIEW = "grid_view";

    private MajaLocalPlayerPrefs() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isBrightnessGesture(Context c) {
        return prefs(c).getBoolean(KEY_BRIGHTNESS_GESTURE, true);
    }

    public static void setBrightnessGesture(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_BRIGHTNESS_GESTURE, on).apply();
    }

    public static boolean isVolumeGesture(Context c) {
        return prefs(c).getBoolean(KEY_VOLUME_GESTURE, true);
    }

    public static void setVolumeGesture(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_VOLUME_GESTURE, on).apply();
    }

    public static boolean isSeekGesture(Context c) {
        return prefs(c).getBoolean(KEY_SEEK_GESTURE, true);
    }

    public static void setSeekGesture(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SEEK_GESTURE, on).apply();
    }

    public static boolean isPinchZoom(Context c) {
        return prefs(c).getBoolean(KEY_PINCH_ZOOM, true);
    }

    public static void setPinchZoom(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_PINCH_ZOOM, on).apply();
    }

    public static int doubleTapSeconds(Context c) {
        return prefs(c).getInt(KEY_DOUBLE_TAP_SEC, 10);
    }

    public static void setDoubleTapSeconds(Context c, int sec) {
        prefs(c).edit().putInt(KEY_DOUBLE_TAP_SEC, sec).apply();
    }

    public static float defaultSpeed(Context c) {
        return prefs(c).getFloat(KEY_DEFAULT_SPEED, 1.0f);
    }

    public static void setDefaultSpeed(Context c, float speed) {
        prefs(c).edit().putFloat(KEY_DEFAULT_SPEED, speed).apply();
    }

    public static boolean isAutoplayNext(Context c) {
        return prefs(c).getBoolean(KEY_AUTOPLAY_NEXT, true);
    }

    public static void setAutoplayNext(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_AUTOPLAY_NEXT, on).apply();
    }

    public static int orientation(Context c) {
        return prefs(c).getInt(KEY_ORIENTATION, 0); // Auto by video aspect ratio
    }

    public static void setOrientation(Context c, int mode) {
        prefs(c).edit().putInt(KEY_ORIENTATION, mode).apply();
    }

    public static boolean isSkipAutoplayCountdown(Context c) {
        return prefs(c).getBoolean(KEY_SKIP_COUNTDOWN, false);
    }

    public static void setSkipAutoplayCountdown(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SKIP_COUNTDOWN, on).apply();
    }

    public static void saveLastVideo(Context c, String uri, String title, long posMs) {
        if (uri == null || uri.isEmpty()) return;
        prefs(c).edit()
                .putString(KEY_LAST_VIDEO_URI, uri)
                .putString(KEY_LAST_VIDEO_TITLE, title != null ? title : "Video")
                .putLong(KEY_LAST_VIDEO_POS, Math.max(0L, posMs))
                .apply();
    }

    public static String lastVideoUri(Context c) {
        return prefs(c).getString(KEY_LAST_VIDEO_URI, "");
    }

    public static String lastVideoTitle(Context c) {
        return prefs(c).getString(KEY_LAST_VIDEO_TITLE, "Video");
    }

    public static long lastVideoPos(Context c) {
        return prefs(c).getLong(KEY_LAST_VIDEO_POS, 0L);
    }

    public static boolean hideVoiceNotes(Context c) {
        return prefs(c).getBoolean(KEY_HIDE_VOICE_NOTES, true);
    }

    public static void setHideVoiceNotes(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_HIDE_VOICE_NOTES, on).apply();
    }

    public static int hideAudioShorterSec(Context c) {
        return prefs(c).getInt(KEY_HIDE_AUDIO_SEC, 60);
    }

    public static void setHideAudioShorterSec(Context c, int sec) {
        prefs(c).edit().putInt(KEY_HIDE_AUDIO_SEC, sec).apply();
    }

    public static int hideVideoShorterSec(Context c) {
        return prefs(c).getInt(KEY_HIDE_VIDEO_SEC, 0);
    }

    public static void setHideVideoShorterSec(Context c, int sec) {
        prefs(c).edit().putInt(KEY_HIDE_VIDEO_SEC, sec).apply();
    }

    public static boolean showFileExtensions(Context c) {
        return prefs(c).getBoolean(KEY_SHOW_EXTENSIONS, false);
    }

    public static void setShowFileExtensions(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SHOW_EXTENSIONS, on).apply();
    }

    public static boolean showFileSizes(Context c) {
        return prefs(c).getBoolean(KEY_SHOW_SIZES, true);
    }

    public static void setShowFileSizes(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SHOW_SIZES, on).apply();
    }

    public static boolean resumePlayback(Context c) {
        return prefs(c).getBoolean(KEY_RESUME_PLAYBACK, true);
    }

    public static void setResumePlayback(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_RESUME_PLAYBACK, on).apply();
    }

    public static boolean continueWatchingShelf(Context c) {
        return prefs(c).getBoolean(KEY_CONTINUE_WATCHING, true);
    }

    public static void setContinueWatchingShelf(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_CONTINUE_WATCHING, on).apply();
    }

    public static boolean isGridView(Context c) {
        return prefs(c).getBoolean(KEY_GRID_VIEW, false);
    }

    public static void setGridView(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_GRID_VIEW, on).apply();
    }

    public static java.util.Set<String> hiddenFolders(Context c) {
        return new java.util.HashSet<>(prefs(c).getStringSet(KEY_HIDDEN_FOLDERS, java.util.Collections.emptySet()));
    }

    public static void hideFolder(Context c, String folder) {
        if (folder == null || folder.trim().isEmpty()) return;
        java.util.Set<String> set = hiddenFolders(c);
        set.add(folder);
        prefs(c).edit().putStringSet(KEY_HIDDEN_FOLDERS, set).apply();
    }

    public static void unhideFolder(Context c, String folder) {
        java.util.Set<String> set = hiddenFolders(c);
        set.remove(folder);
        prefs(c).edit().putStringSet(KEY_HIDDEN_FOLDERS, set).apply();
    }
}
