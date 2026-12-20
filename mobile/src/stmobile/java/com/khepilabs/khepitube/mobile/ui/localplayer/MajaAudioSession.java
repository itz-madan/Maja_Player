package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Shared ExoPlayer session for MAJA's offline Audio Mode so music keeps playing seamlessly
 * when minimized into the bottom mini-player bar or backgrounded.
 */
public final class MajaAudioSession {
    public interface Listener {
        void onSessionUpdated();
    }

    private static final MajaAudioSession INSTANCE = new MajaAudioSession();
    @Nullable
    private static Runnable sExternalVideoPauser;

    private ExoPlayer mPlayer;
    private final List<String> mUris = new ArrayList<>();
    private final List<String> mTitles = new ArrayList<>();
    private final List<String> mArtists = new ArrayList<>();
    private final List<String> mArts = new ArrayList<>();
    private int mIndex = 0;
    private float mSpeed = 1.0f;
    private final CopyOnWriteArrayList<Listener> mListeners = new CopyOnWriteArrayList<>();

    private MajaAudioSession() {
    }

    public static MajaAudioSession instance() {
        return INSTANCE;
    }

    public static void setExternalVideoPauser(@Nullable Runnable pauser) {
        sExternalVideoPauser = pauser;
    }

    public static void pauseExternalVideo() {
        if (sExternalVideoPauser != null) {
            sExternalVideoPauser.run();
        }
    }

    @Nullable
    private static Runnable sLocalVideoPauser;

    public static void setLocalVideoPauser(@Nullable Runnable pauser) {
        sLocalVideoPauser = pauser;
    }

    /** Stops local audio session and pauses any active local video player when online playback starts. */
    public static void stopLocalMediaIfPlaying() {
        try {
            if (INSTANCE.isPlaying() || INSTANCE.hasTrack()) {
                INSTANCE.stop();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (sLocalVideoPauser != null) {
                sLocalVideoPauser.run();
            }
        } catch (Throwable ignored) {
        }
    }

    public void addListener(@NonNull Listener l) {
        if (!mListeners.contains(l)) mListeners.add(l);
    }

    public void removeListener(@NonNull Listener l) {
        mListeners.remove(l);
    }

    private void notifyListeners() {
        for (Listener l : mListeners) l.onSessionUpdated();
    }

    private void ensurePlayer(Context context) {
        if (mPlayer != null) return;
        mPlayer = new ExoPlayer.Builder(context.getApplicationContext()).build();
        mPlayer.setAudioAttributes(
                new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                true
        );
        mPlayer.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                notifyListeners();
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                if (mPlayer != null) mIndex = mPlayer.getCurrentMediaItemIndex();
                notifyListeners();
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                notifyListeners();
            }

            @Override
            public void onShuffleModeEnabledChanged(boolean shuffleModeEnabled) {
                notifyListeners();
            }

            @Override
            public void onRepeatModeChanged(int repeatMode) {
                notifyListeners();
            }
        });
    }

    public void playPlaylist(Context context, List<String> uris, List<String> titles,
                             List<String> artists, List<String> arts, int startIndex) {
        playPlaylistFromPos(context, uris, titles, artists, arts, startIndex, 0L);
    }

    public void playPlaylistFromPos(Context context, List<String> uris, List<String> titles,
                                    List<String> artists, List<String> arts, int startIndex, long startPosMs) {
        ensurePlayer(context);
        mUris.clear();
        mTitles.clear();
        mArtists.clear();
        mArts.clear();
        if (uris != null) {
            for (int i = 0; i < uris.size(); i++) {
                String u = uris.get(i);
                if (u == null || u.isEmpty()) continue;
                mUris.add(u);
                mTitles.add(titles != null && i < titles.size() && titles.get(i) != null ? titles.get(i) : "Audio");
                mArtists.add(artists != null && i < artists.size() && artists.get(i) != null ? artists.get(i) : "Local Audio");
                mArts.add(arts != null && i < arts.size() && arts.get(i) != null ? arts.get(i) : "");
            }
        }
        mIndex = Math.max(0, Math.min(startIndex, Math.max(0, mUris.size() - 1)));

        List<MediaItem> items = new ArrayList<>();
        for (String u : mUris) {
            items.add(MediaItem.fromUri(Uri.parse(u)));
        }
        if (!items.isEmpty()) {
            pauseExternalVideo();
            mSpeed = MajaLocalPlayerPrefs.defaultSpeed(context);
            mPlayer.setPlaybackParameters(new PlaybackParameters(mSpeed));
            mPlayer.setMediaItems(items, mIndex, Math.max(0L, startPosMs));
            mPlayer.prepare();
            mPlayer.play();
        }
        notifyListeners();
    }

    public boolean hasTrack() {
        return mPlayer != null && !mUris.isEmpty();
    }

    public boolean isPlaying() {
        return mPlayer != null && mPlayer.isPlaying();
    }

    public long getCurrentPosition() {
        return mPlayer != null ? Math.max(0L, mPlayer.getCurrentPosition()) : 0L;
    }

    public long getDuration() {
        return mPlayer != null ? Math.max(0L, mPlayer.getDuration()) : 0L;
    }

    public void seekTo(long ms) {
        if (mPlayer != null) mPlayer.seekTo(ms);
    }

    public void pause() {
        if (mPlayer != null && mPlayer.isPlaying()) {
            mPlayer.pause();
        }
    }

    public void stop() {
        if (mPlayer != null) {
            mPlayer.stop();
            mPlayer.clearMediaItems();
        }
        mUris.clear();
        mTitles.clear();
        mArtists.clear();
        mArts.clear();
        mIndex = 0;
        notifyListeners();
    }

    public void togglePlayPause() {
        if (mPlayer == null) return;
        if (mPlayer.isPlaying()) {
            mPlayer.pause();
        } else {
            pauseExternalVideo();
            mPlayer.play();
        }
    }

    public boolean hasNext() {
        return mPlayer != null && mPlayer.hasNextMediaItem();
    }

    public boolean hasPrev() {
        return mPlayer != null && mPlayer.hasPreviousMediaItem();
    }

    public void next() {
        if (mPlayer != null && mPlayer.hasNextMediaItem()) mPlayer.seekToNextMediaItem();
    }

    public void prev() {
        if (mPlayer != null && mPlayer.hasPreviousMediaItem()) mPlayer.seekToPreviousMediaItem();
    }

    public boolean isShuffle() {
        return mPlayer != null && mPlayer.getShuffleModeEnabled();
    }

    public void toggleShuffle() {
        if (mPlayer != null) mPlayer.setShuffleModeEnabled(!mPlayer.getShuffleModeEnabled());
    }

    public int getRepeatMode() {
        return mPlayer != null ? mPlayer.getRepeatMode() : Player.REPEAT_MODE_OFF;
    }

    public void cycleRepeat() {
        if (mPlayer == null) return;
        int cur = mPlayer.getRepeatMode();
        int next = cur == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ALL
                : (cur == Player.REPEAT_MODE_ALL ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
        mPlayer.setRepeatMode(next);
    }

    public float getSpeed() {
        return mSpeed;
    }

    public void setSpeed(float speed) {
        mSpeed = speed;
        if (mPlayer != null) mPlayer.setPlaybackParameters(new PlaybackParameters(speed));
    }

    public String currentTitle() {
        return mIndex >= 0 && mIndex < mTitles.size() ? mTitles.get(mIndex) : "";
    }

    public String currentArtist() {
        return mIndex >= 0 && mIndex < mArtists.size() ? mArtists.get(mIndex) : "";
    }

    @Nullable
    public String currentArt() {
        return mIndex >= 0 && mIndex < mArts.size() ? mArts.get(mIndex) : null;
    }

    public int getCurrentIndex() {
        return mIndex;
    }

    public int getQueueSize() {
        return mUris.size();
    }

    public List<String> getQueueTitles() {
        return new ArrayList<>(mTitles);
    }

    public List<String> getQueueArtists() {
        return new ArrayList<>(mArtists);
    }

    public List<String> getQueueArts() {
        return new ArrayList<>(mArts);
    }

    public void jumpToIndex(int index) {
        if (mPlayer == null || index < 0 || index >= mUris.size()) return;
        mIndex = index;
        pauseExternalVideo();
        mPlayer.seekToDefaultPosition(index);
        mPlayer.play();
        notifyListeners();
    }

    public void removeFromQueue(int index) {
        if (mPlayer == null || index < 0 || index >= mUris.size()) return;
        if (mUris.size() == 1) {
            stop();
            return;
        }
        mUris.remove(index);
        mTitles.remove(index);
        mArtists.remove(index);
        mArts.remove(index);
        mPlayer.removeMediaItem(index);
        mIndex = Math.max(0, Math.min(mPlayer.getCurrentMediaItemIndex(), mUris.size() - 1));
        notifyListeners();
    }

    public void moveInQueue(int from, int to) {
        if (mPlayer == null || from == to || from < 0 || to < 0
                || from >= mUris.size() || to >= mUris.size()) return;
        String u = mUris.remove(from);
        String t = mTitles.remove(from);
        String a = mArtists.remove(from);
        String art = mArts.remove(from);
        mUris.add(to, u);
        mTitles.add(to, t);
        mArtists.add(to, a);
        mArts.add(to, art);
        mPlayer.moveMediaItem(from, to);
        mIndex = mPlayer.getCurrentMediaItemIndex();
        notifyListeners();
    }

    public void clearQueue() {
        stop();
    }
}
