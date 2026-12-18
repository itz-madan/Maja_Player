package com.khepilabs.khepitube.mobile.ui.common;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.khepilabs.khepitube.common.app.models.data.Video;
import com.khepilabs.khepitube.mobile.downloads.DownloadOptions;
import com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs;
import com.khepilabs.khepitube.mobile.ui.localplayer.MajaTrashStore;
import com.khepilabs.khepitube.mobile.ui.majamusic.MusicApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MAJA: Version-aware local video and local audio scanner using MediaStore.
 * Local videos are shown inside Video Mode; local audio is shown inside Music Mode.
 */
public final class MajaLocalMedia {
    private static final String PREFIX_VIDEO = "maja_local_v_";
    private static final String PREFIX_AUDIO = "maja_local_a_";
    private static final Map<String, String> LOCAL_URIS = new ConcurrentHashMap<>();

    private MajaLocalMedia() {
    }

    public static String videoPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_VIDEO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    public static String audioPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    public static String[] requiredPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO};
        }
        return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    public static boolean hasAllPermissions(Context context) {
        return hasVideoPermission(context) && hasAudioPermission(context);
    }

    public static boolean renameMedia(Context context, String uriStr, String newTitle) {
        if (uriStr == null || newTitle == null || newTitle.trim().isEmpty()) return false;
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, newTitle.trim());
            cv.put(MediaStore.MediaColumns.TITLE, newTitle.trim());
            return context.getContentResolver().update(Uri.parse(uriStr), cv, null, null) > 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasVideoPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, videoPermission()) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasAudioPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED;
    }

    @Nullable
    public static String localUriFor(@Nullable String videoId) {
        return videoId != null ? LOCAL_URIS.get(videoId) : null;
    }

    public static boolean isLocalId(@Nullable String videoId) {
        return videoId != null && (videoId.startsWith(PREFIX_VIDEO) || videoId.startsWith(PREFIX_AUDIO));
    }

    public static List<Video> queryVideos(Context context) {
        List<Video> result = new ArrayList<>();
        if (!hasVideoPermission(context)) return result;

        ContentResolver resolver = context.getContentResolver();
        String[] projection = {
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.TITLE,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media.DATE_MODIFIED
        };
        try (Cursor cursor = resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Video.Media.DATE_MODIFIED + " DESC")) {
            if (cursor == null) return result;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
            int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
            int durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);
            int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);
            int bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME);
            int dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED);

            java.util.Set<String> trashed = MajaTrashStore.trashedUris(context);
            java.util.Set<String> hiddenFolders = MajaLocalPlayerPrefs.hiddenFolders(context);
            int minVideoMs = MajaLocalPlayerPrefs.hideVideoShorterSec(context) * 1000;
            boolean showExt = MajaLocalPlayerPrefs.showFileExtensions(context);
            boolean showSize = MajaLocalPlayerPrefs.showFileSizes(context);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                Uri uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id);
                String uriStr = uri.toString();
                if (trashed.contains(uriStr)) continue;
                String bucket = bucketCol >= 0 ? cursor.getString(bucketCol) : null;
                String folder = bucket != null && !bucket.trim().isEmpty() ? bucket : "Internal";
                if (hiddenFolders.contains(folder)) continue;
                long durationMs = cursor.getLong(durCol);
                if (minVideoMs > 0 && durationMs > 0 && durationMs < minVideoMs) continue;

                String title = showExt ? cursor.getString(nameCol) : cursor.getString(titleCol);
                if (title == null || title.trim().isEmpty()) {
                    title = cursor.getString(nameCol);
                }
                long sizeBytes = cursor.getLong(sizeCol);
                long dateMod = dateCol >= 0 ? cursor.getLong(dateCol) : 0L;

                Video v = new Video();
                v.videoId = PREFIX_VIDEO + id;
                v.localUri = uriStr;
                v.title = title != null ? title : "";
                v.cardImageUrl = uriStr;
                v.category = folder;
                v.secondTitle = showSize ? DownloadOptions.formatBytes(sizeBytes) : folder;
                v.localDurationMs = durationMs;
                v.sizeBytes = sizeBytes;
                v.dateModifiedSec = dateMod;
                if (durationMs > 0) {
                    v.badge = DownloadOptions.formatDuration(durationMs);
                }
                LOCAL_URIS.put(v.videoId, uriStr);
                result.add(v);
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static List<MusicApi.Item> queryAudio(Context context) {
        List<MusicApi.Item> result = new ArrayList<>();
        if (!hasAudioPermission(context)) return result;

        ContentResolver resolver = context.getContentResolver();
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Audio.Media.DATE_MODIFIED
        };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0 OR " + MediaStore.Audio.Media.DURATION + " >= 5000";
        try (Cursor cursor = resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                MediaStore.Audio.Media.DATE_MODIFIED + " DESC")) {
            if (cursor == null) return result;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
            int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
            int nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME);
            int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
            int albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
            int durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
            int sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE);
            int bucketCol = cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME);
            int dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED);

            java.util.Set<String> trashed = MajaTrashStore.trashedUris(context);
            java.util.Set<String> hiddenFolders = MajaLocalPlayerPrefs.hiddenFolders(context);
            boolean hideVoice = MajaLocalPlayerPrefs.hideVoiceNotes(context);
            int minAudioMs = MajaLocalPlayerPrefs.hideAudioShorterSec(context) * 1000;
            boolean showExt = MajaLocalPlayerPrefs.showFileExtensions(context);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                Uri uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                String uriStr = uri.toString();
                if (trashed.contains(uriStr)) continue;

                String bucket = bucketCol >= 0 ? cursor.getString(bucketCol) : null;
                String folder = bucket != null && !bucket.trim().isEmpty() ? bucket : "Music";
                if (hiddenFolders.contains(folder)) continue;
                if (hideVoice) {
                    String fl = folder.toLowerCase(java.util.Locale.ROOT);
                    if (fl.contains("whatsapp") || fl.contains("record") || fl.contains("ringtone")
                            || fl.contains("notification") || fl.contains("alarm") || fl.contains("voice")) {
                        continue;
                    }
                }
                long durationMs = cursor.getLong(durCol);
                if (minAudioMs > 0 && durationMs > 0 && durationMs < minAudioMs) continue;

                String title = showExt && nameCol >= 0 ? cursor.getString(nameCol) : cursor.getString(titleCol);
                if ((title == null || title.trim().isEmpty()) && nameCol >= 0) {
                    title = cursor.getString(nameCol);
                }
                String artist = cursor.getString(artistCol);
                long albumId = cursor.getLong(albumCol);
                long sizeBytes = sizeCol >= 0 ? cursor.getLong(sizeCol) : 0L;
                long dateMod = dateCol >= 0 ? cursor.getLong(dateCol) : 0L;

                MusicApi.Item item = new MusicApi.Item();
                item.kind = MusicApi.SONG;
                item.videoId = PREFIX_AUDIO + id;
                item.title = title != null ? title : "";
                item.artist = artist != null && !"<unknown>".equals(artist) ? artist : "";
                item.duration = durationMs > 0 ? DownloadOptions.formatDuration(durationMs) : null;
                item.subtitle = item.artist + (item.duration != null
                        ? (item.artist.isEmpty() ? "" : MetaSeparator.DOT) + item.duration : "");
                if (albumId > 0) {
                    item.art = ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"), albumId).toString();
                }
                LOCAL_URIS.put(item.videoId, uriStr);
                result.add(item);
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static List<Video> queryAudioAsVideos(Context context) {
        List<Video> result = new ArrayList<>();
        if (!hasAudioPermission(context)) return result;

        ContentResolver resolver = context.getContentResolver();
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Audio.Media.DATE_MODIFIED
        };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0 OR " + MediaStore.Audio.Media.DURATION + " >= 5000";
        try (Cursor cursor = resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                MediaStore.Audio.Media.DATE_MODIFIED + " DESC")) {
            if (cursor == null) return result;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
            int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
            int nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME);
            int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
            int albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
            int durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
            int sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE);
            int bucketCol = cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME);
            int dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED);

            java.util.Set<String> trashed = MajaTrashStore.trashedUris(context);
            java.util.Set<String> hiddenFolders = MajaLocalPlayerPrefs.hiddenFolders(context);
            boolean hideVoice = MajaLocalPlayerPrefs.hideVoiceNotes(context);
            int minAudioMs = MajaLocalPlayerPrefs.hideAudioShorterSec(context) * 1000;
            boolean showExt = MajaLocalPlayerPrefs.showFileExtensions(context);
            boolean showSize = MajaLocalPlayerPrefs.showFileSizes(context);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                Uri uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                String uriStr = uri.toString();
                if (trashed.contains(uriStr)) continue;

                String bucket = bucketCol >= 0 ? cursor.getString(bucketCol) : null;
                String folder = bucket != null && !bucket.trim().isEmpty() ? bucket : "Music";
                if (hiddenFolders.contains(folder)) continue;
                if (hideVoice) {
                    String fl = folder.toLowerCase(java.util.Locale.ROOT);
                    if (fl.contains("whatsapp") || fl.contains("record") || fl.contains("ringtone")
                            || fl.contains("notification") || fl.contains("alarm") || fl.contains("voice")) {
                        continue;
                    }
                }
                long durationMs = cursor.getLong(durCol);
                if (minAudioMs > 0 && durationMs > 0 && durationMs < minAudioMs) continue;

                String title = showExt && nameCol >= 0 ? cursor.getString(nameCol) : cursor.getString(titleCol);
                if ((title == null || title.trim().isEmpty()) && nameCol >= 0) {
                    title = cursor.getString(nameCol);
                }
                String artist = cursor.getString(artistCol);
                if ("<unknown>".equals(artist)) artist = "";
                long albumId = cursor.getLong(albumCol);
                long sizeBytes = sizeCol >= 0 ? cursor.getLong(sizeCol) : 0L;
                long dateMod = dateCol >= 0 ? cursor.getLong(dateCol) : 0L;

                Video v = new Video();
                v.videoId = PREFIX_AUDIO + id;
                v.localUri = uriStr;
                v.title = title != null ? title : "";
                v.author = artist != null ? artist : "";
                v.category = folder;
                v.sizeBytes = sizeBytes;
                v.dateModifiedSec = dateMod;
                v.localDurationMs = durationMs;
                if (albumId > 0) {
                    v.cardImageUrl = ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"), albumId).toString();
                }
                String sizePart = showSize && sizeBytes > 0 ? " · " + DownloadOptions.formatBytes(sizeBytes) : "";
                v.secondTitle = (v.author != null && !v.author.isEmpty() ? v.author : folder) + sizePart;
                v.badge = durationMs > 0 ? DownloadOptions.formatDuration(durationMs) : "AUDIO";
                LOCAL_URIS.put(v.videoId, uriStr);
                result.add(v);
            }
        } catch (Exception ignored) {
        }
        return result;
    }
}

