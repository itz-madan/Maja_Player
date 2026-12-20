package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.TrackGroup;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;

import com.khepilabs.khepitube.tv.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MAJA local video player with gesture controls (brightness, volume, horizontal seek,
 * double-tap skip, pinch-to-zoom, screen lock, speed, resize mode, and track selection).
 */
public class MajaLocalPlayerActivity extends AppCompatActivity {
    public static final String EXTRA_URIS = "extra_uris";
    public static final String EXTRA_TITLES = "extra_titles";
    public static final String EXTRA_INDEX = "extra_index";
    public static final String EXTRA_IS_AUDIO = "extra_is_audio";
    public static final String EXTRA_START_POS = "extra_start_pos";

    private static final long CONTROLS_HIDE_DELAY_MS = 3500L;
    private static final long HUD_HIDE_DELAY_MS = 900L;
    private static final float[] SPEEDS = {0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
    private static final int[] RESIZE_MODES = {
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FILL
    };
    private static final String[] RESIZE_LABELS = {"Fit", "Zoom", "Fill"};

    private ExoPlayer mPlayer;
    private PlayerView mPlayerView;
    private View mControlsOverlay;
    private ImageButton mBtnPlayPause;
    private ImageButton mBtnPrev;
    private ImageButton mBtnNext;
    private ImageButton mBtnLock;
    private ImageButton mBtnUnlock;
    private TextView mTvTitle;
    private TextView mTvPosition;
    private TextView mTvDuration;
    private TextView mBtnSpeed;
    private TextView mBtnResize;
    private TextView mBtnTracks;
    private TextView mBtnRotate;
    private SeekBar mSeekBar;
    private LinearLayout mGestureHud;
    private TextView mGestureHudTitle;
    private TextView mGestureHudSub;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<String> mUris = new ArrayList<>();
    private final List<String> mTitles = new ArrayList<>();
    private int mCurrentIndex;
    private long mStartPosMs = 0L;
    private int mSpeedIndex = 2; // 1.0x
    private int mResizeIndex = 0; // Fit
    private boolean mControlsVisible = true;
    private boolean mLocked = false;
    private boolean mDraggingSeekBar = false;
    private boolean mIsAudio = false;
    private View mAudioStage;
    private View mAudioPulseRing;
    private TextView mAudioStageTitle;
    private TextView mBtnMinimize;
    private android.animation.ObjectAnimator mAudioPulseAnim;

    private AudioManager mAudioManager;
    private int mMaxVolume;
    private float mBrightness = -1f;
    private float mCurrentVolumeFloat = -1f;

    private enum GestureMode { NONE, BRIGHTNESS, VOLUME, SEEK }
    private GestureMode mGestureMode = GestureMode.NONE;
    private float mTouchStartX;
    private float mTouchStartY;
    private long mSeekStartPosMs;
    private long mSeekTargetMs = -1L;

    private GestureDetector mGestureDetector;
    private ScaleGestureDetector mScaleDetector;

    private final Runnable mHideControlsTask = () -> setControlsVisible(false);
    private final Runnable mHideUnlockTask = () -> {
        if (mBtnUnlock != null) mBtnUnlock.setVisibility(View.GONE);
    };
    private final Runnable mHideHudTask = () -> {
        if (mGestureHud != null) mGestureHud.setVisibility(View.GONE);
    };
    private final Runnable mProgressTask = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            mHandler.postDelayed(this, 500L);
        }
    };

    public static Intent intent(Context context, ArrayList<String> uris, ArrayList<String> titles, int index) {
        Intent i = new Intent(context, MajaLocalPlayerActivity.class);
        i.putStringArrayListExtra(EXTRA_URIS, uris);
        i.putStringArrayListExtra(EXTRA_TITLES, titles);
        i.putExtra(EXTRA_INDEX, index);
        return i;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maja_local_player);
        mIsAudio = getIntent() != null && getIntent().getBooleanExtra(EXTRA_IS_AUDIO, false);
        if (!mIsAudio && getIntent() != null) {
            ArrayList<String> u = getIntent().getStringArrayListExtra(EXTRA_URIS);
            if (u != null && !u.isEmpty() && u.get(0) != null && u.get(0).contains("/audio/")) {
                mIsAudio = true;
            }
        }
        int ori = MajaLocalPlayerPrefs.orientation(this);
        if (mIsAudio) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else if (ori == 1) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        else if (ori == 2) setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        hideSystemBars();

        mAudioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        mMaxVolume = mAudioManager != null ? mAudioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) : 15;
        initBrightness();

        bindViews();
        loadPlaylistExtras(getIntent());
        setupPlayer();
        setupGestures();
        setupControls();
    }

    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        }
    }

    private void initBrightness() {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        if (lp.screenBrightness >= 0f) {
            mBrightness = lp.screenBrightness;
        } else {
            try {
                int sys = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
                mBrightness = Math.max(0.05f, Math.min(1f, sys / 255f));
            } catch (Exception e) {
                mBrightness = 0.5f;
            }
        }
    }

    private void bindViews() {
        mPlayerView = findViewById(R.id.local_player_view);
        mControlsOverlay = findViewById(R.id.controls_overlay);
        mBtnPlayPause = findViewById(R.id.btn_play_pause);
        mBtnPrev = findViewById(R.id.btn_prev);
        mBtnNext = findViewById(R.id.btn_next);
        mBtnLock = findViewById(R.id.btn_lock);
        mBtnUnlock = findViewById(R.id.btn_unlock);
        mTvTitle = findViewById(R.id.tv_video_title);
        mTvPosition = findViewById(R.id.tv_position);
        mTvDuration = findViewById(R.id.tv_duration);
        mBtnSpeed = findViewById(R.id.btn_speed);
        mBtnResize = findViewById(R.id.btn_resize);
        mBtnTracks = findViewById(R.id.btn_tracks);
        mBtnRotate = findViewById(R.id.btn_rotate);
        mSeekBar = findViewById(R.id.seek_bar);
        mGestureHud = findViewById(R.id.gesture_hud);
        mGestureHudTitle = findViewById(R.id.gesture_hud_title);
        mGestureHudSub = findViewById(R.id.gesture_hud_sub);
        mAudioStage = findViewById(R.id.audio_mode_stage);
        mAudioPulseRing = findViewById(R.id.audio_pulse_ring);
        mAudioStageTitle = findViewById(R.id.audio_stage_title);
        mBtnMinimize = findViewById(R.id.btn_minimize);
        View btnBgAudio = findViewById(R.id.btn_bg_audio);
        if (btnBgAudio != null) {
            btnBgAudio.setVisibility(mIsAudio ? View.GONE : View.VISIBLE);
            btnBgAudio.setOnClickListener(v -> switchToBackgroundAudio());
        }
        if (mIsAudio) {
            mAudioStage.setVisibility(View.VISIBLE);
            mBtnResize.setVisibility(View.GONE);
            mBtnRotate.setVisibility(View.GONE);
            mBtnMinimize.setVisibility(View.VISIBLE);
            mBtnMinimize.setOnClickListener(v -> moveTaskToBack(true));
            mAudioPulseAnim = android.animation.ObjectAnimator.ofPropertyValuesHolder(
                    mAudioPulseRing,
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 0.92f, 1.12f),
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.92f, 1.12f),
                    android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, 0.45f, 0.95f));
            mAudioPulseAnim.setDuration(1100L);
            mAudioPulseAnim.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            mAudioPulseAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            mAudioPulseAnim.start();
        }
    }

    private void loadPlaylistExtras(@Nullable Intent intent) {
        if (intent == null) return;
        ArrayList<String> uris = intent.getStringArrayListExtra(EXTRA_URIS);
        ArrayList<String> titles = intent.getStringArrayListExtra(EXTRA_TITLES);
        if (uris != null) mUris.addAll(uris);
        if (titles != null) mTitles.addAll(titles);
        if (mUris.isEmpty() && intent.getData() != null) {
            mUris.add(intent.getData().toString());
            mTitles.add(intent.getData().getLastPathSegment());
        }
        mCurrentIndex = Math.max(0, Math.min(intent.getIntExtra(EXTRA_INDEX, 0), Math.max(0, mUris.size() - 1)));
        mStartPosMs = Math.max(0L, intent.getLongExtra(EXTRA_START_POS, 0L));
    }

    private void setupPlayer() {
        mPlayer = new ExoPlayer.Builder(this).build();
        mPlayerView.setPlayer(mPlayer);
        mPlayerView.setResizeMode(RESIZE_MODES[mResizeIndex]);

        List<MediaItem> items = new ArrayList<>();
        for (int i = 0; i < mUris.size(); i++) {
            String title = i < mTitles.size() && mTitles.get(i) != null ? mTitles.get(i) : "Video";
            MediaMetadata meta = new MediaMetadata.Builder().setTitle(title).build();
            items.add(new MediaItem.Builder()
                    .setUri(Uri.parse(mUris.get(i)))
                    .setMediaMetadata(meta)
                    .build());
        }
        if (!items.isEmpty()) {
            MajaAudioSession.instance().pause();
            mPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(C.USAGE_MEDIA)
                            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                            .build(),
                    true
            );
            mPlayer.setMediaItems(items, mCurrentIndex, mStartPosMs);
            float defSpeed = MajaLocalPlayerPrefs.defaultSpeed(this);
            mPlayer.setPlaybackParameters(new PlaybackParameters(defSpeed));
            mBtnSpeed.setText(String.format(Locale.US, "%sx", defSpeed == (int) defSpeed ? String.valueOf((int) defSpeed) : String.valueOf(defSpeed)));
            mPlayer.setPauseAtEndOfMediaItems(!MajaLocalPlayerPrefs.isAutoplayNext(this));
            MajaAudioSession.pauseExternalVideo();
            MajaAudioSession.instance().pause();
            MajaAudioSession.setLocalVideoPauser(() -> {
                if (mPlayer != null && mPlayer.isPlaying()) {
                    mPlayer.pause();
                }
            });
            mPlayer.prepare();
            mPlayer.play();
        }
        updateTitleAndNav();

        mPlayer.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                mBtnPlayPause.setImageResource(isPlaying ? R.drawable.ic_lp_pause : R.drawable.ic_lp_play);
                if (mAudioPulseAnim != null) {
                    if (isPlaying) mAudioPulseAnim.resume();
                    else mAudioPulseAnim.pause();
                }
                if (isPlaying) {
                    MajaAudioSession.pauseExternalVideo();
                    MajaAudioSession.instance().pause();
                    if (!mIsAudio) scheduleHideControls();
                } else {
                    mHandler.removeCallbacks(mHideControlsTask);
                }
            }

            @Override
            public void onVideoSizeChanged(@NonNull androidx.media3.common.VideoSize videoSize) {
                if (!mIsAudio && MajaLocalPlayerPrefs.orientation(MajaLocalPlayerActivity.this) == 0
                        && videoSize.width > 0 && videoSize.height > 0) {
                    setRequestedOrientation(videoSize.width > videoSize.height
                            ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                }
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                mCurrentIndex = mPlayer.getCurrentMediaItemIndex();
                updateTitleAndNav();
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                updateProgress();
            }
        });
    }

    private void updateTitleAndNav() {
        String title = mCurrentIndex >= 0 && mCurrentIndex < mTitles.size() ? mTitles.get(mCurrentIndex) : "";
        mTvTitle.setText(title);
        if (mAudioStageTitle != null) mAudioStageTitle.setText(title);
        mBtnPrev.setAlpha(mPlayer != null && mPlayer.hasPreviousMediaItem() ? 1f : 0.35f);
        mBtnNext.setAlpha(mPlayer != null && mPlayer.hasNextMediaItem() ? 1f : 0.35f);
    }

    private void setupControls() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        mBtnPlayPause.setOnClickListener(v -> {
            if (mPlayer == null) return;
            if (mPlayer.isPlaying()) mPlayer.pause();
            else mPlayer.play();
            scheduleHideControls();
        });

        mBtnPrev.setOnClickListener(v -> {
            if (mPlayer != null && mPlayer.hasPreviousMediaItem()) {
                mPlayer.seekToPreviousMediaItem();
                scheduleHideControls();
            }
        });

        mBtnNext.setOnClickListener(v -> {
            if (mPlayer != null && mPlayer.hasNextMediaItem()) {
                mPlayer.seekToNextMediaItem();
                scheduleHideControls();
            }
        });

        mBtnLock.setOnClickListener(v -> {
            mLocked = true;
            setControlsVisible(false);
            showUnlockButtonTemporarily();
        });

        mBtnUnlock.setOnClickListener(v -> {
            mLocked = false;
            mBtnUnlock.setVisibility(View.GONE);
            setControlsVisible(true);
        });

        mBtnSpeed.setOnClickListener(v -> {
            mSpeedIndex = (mSpeedIndex + 1) % SPEEDS.length;
            float speed = SPEEDS[mSpeedIndex];
            if (mPlayer != null) {
                mPlayer.setPlaybackParameters(new PlaybackParameters(speed));
            }
            mBtnSpeed.setText(String.format(Locale.US, "%sx", speed == (int) speed ? String.valueOf((int) speed) : String.valueOf(speed)));
            scheduleHideControls();
        });

        mBtnResize.setOnClickListener(v -> {
            mResizeIndex = (mResizeIndex + 1) % RESIZE_MODES.length;
            mPlayerView.setResizeMode(RESIZE_MODES[mResizeIndex]);
            mBtnResize.setText(RESIZE_LABELS[mResizeIndex]);
            showHud(RESIZE_LABELS[mResizeIndex], null);
            scheduleHideControls();
        });

        mBtnRotate.setOnClickListener(v -> {
            int cur = getRequestedOrientation();
            if (cur == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            scheduleHideControls();
        });

        mBtnTracks.setOnClickListener(v -> showTrackSelectionDialog());

        mSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mPlayer != null && mPlayer.getDuration() > 0) {
                    long target = (mPlayer.getDuration() * progress) / 1000L;
                    mTvPosition.setText(formatMs(target));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                mDraggingSeekBar = true;
                mHandler.removeCallbacks(mHideControlsTask);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                mDraggingSeekBar = false;
                if (mPlayer != null && mPlayer.getDuration() > 0) {
                    long target = (mPlayer.getDuration() * seekBar.getProgress()) / 1000L;
                    mPlayer.seekTo(target);
                }
                scheduleHideControls();
            }
        });
    }

    private void showTrackSelectionDialog() {
        if (mPlayer == null) return;
        Tracks tracks = mPlayer.getCurrentTracks();
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();

        for (Tracks.Group group : tracks.getGroups()) {
            int type = group.getType();
            if (type != C.TRACK_TYPE_AUDIO && type != C.TRACK_TYPE_TEXT) continue;
            String prefix = type == C.TRACK_TYPE_AUDIO ? "Audio: " : "Subtitle: ";
            TrackGroup tg = group.getMediaTrackGroup();
            for (int i = 0; i < group.length; i++) {
                if (!group.isTrackSupported(i)) continue;
                String lang = tg.getFormat(i).language;
                String label = tg.getFormat(i).label;
                String desc = (label != null ? label : (lang != null ? lang : "Track " + (i + 1)));
                if (group.isTrackSelected(i)) desc += " (Active)";
                final int trackIndex = i;
                labels.add(prefix + desc);
                actions.add(() -> mPlayer.setTrackSelectionParameters(
                        mPlayer.getTrackSelectionParameters()
                                .buildUpon()
                                .setOverrideForType(new TrackSelectionOverride(tg, trackIndex))
                                .build()));
            }
        }
        if (labels.isEmpty()) {
            showHud("No extra tracks", null);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Audio & Subtitles")
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    private void setupGestures() {
        mGestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
                if (mLocked) {
                    showUnlockButtonTemporarily();
                } else {
                    setControlsVisible(!mControlsVisible);
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (mLocked || mPlayer == null) return true;
                int width = mPlayerView.getWidth();
                if (width <= 0) return true;
                int skipSec = MajaLocalPlayerPrefs.doubleTapSeconds(MajaLocalPlayerActivity.this);
                long delta = e.getX() < width * 0.5f ? -(skipSec * 1000L) : (skipSec * 1000L);
                long dur = Math.max(0L, mPlayer.getDuration());
                long target = Math.max(0L, Math.min(dur > 0 ? dur : Long.MAX_VALUE, mPlayer.getCurrentPosition() + delta));
                mPlayer.seekTo(target);
                showHud((delta < 0 ? "-" : "+") + skipSec + "s", formatMs(target));
                return true;
            }
        });

        mScaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (mLocked || !MajaLocalPlayerPrefs.isPinchZoom(MajaLocalPlayerActivity.this)) return false;
                if (detector.getScaleFactor() > 1.08f) {
                    mResizeIndex = 1; // Zoom
                    mPlayerView.setResizeMode(RESIZE_MODES[mResizeIndex]);
                    mBtnResize.setText(RESIZE_LABELS[mResizeIndex]);
                    showHud("Zoom", null);
                    return true;
                } else if (detector.getScaleFactor() < 0.92f) {
                    mResizeIndex = 0; // Fit
                    mPlayerView.setResizeMode(RESIZE_MODES[mResizeIndex]);
                    mBtnResize.setText(RESIZE_LABELS[mResizeIndex]);
                    showHud("Fit", null);
                    return true;
                }
                return false;
            }
        });

        mPlayerView.setOnTouchListener((v, event) -> {
            mScaleDetector.onTouchEvent(event);
            mGestureDetector.onTouchEvent(event);
            if (mLocked || event.getPointerCount() > 1) return true;

            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    mTouchStartX = event.getX();
                    mTouchStartY = event.getY();
                    mGestureMode = GestureMode.NONE;
                    mSeekTargetMs = -1L;
                    if (mAudioManager != null) {
                        mCurrentVolumeFloat = mAudioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    handleSwipeMove(event);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (mGestureMode == GestureMode.SEEK && mSeekTargetMs >= 0 && mPlayer != null) {
                        mPlayer.seekTo(mSeekTargetMs);
                    }
                    mGestureMode = GestureMode.NONE;
                    mSeekTargetMs = -1L;
                    break;
            }
            return true;
        });
    }

    private void handleSwipeMove(MotionEvent event) {
        int w = mPlayerView.getWidth();
        int h = mPlayerView.getHeight();
        if (w <= 0 || h <= 0) return;

        float dx = event.getX() - mTouchStartX;
        float dy = event.getY() - mTouchStartY;
        float slop = 28f;

        if (mGestureMode == GestureMode.NONE) {
            if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                if (!MajaLocalPlayerPrefs.isSeekGesture(this)) return;
                mGestureMode = GestureMode.SEEK;
                mSeekStartPosMs = mPlayer != null ? mPlayer.getCurrentPosition() : 0L;
            } else if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx)) {
                boolean left = mTouchStartX < w * 0.5f;
                if (left && !MajaLocalPlayerPrefs.isBrightnessGesture(this)) return;
                if (!left && !MajaLocalPlayerPrefs.isVolumeGesture(this)) return;
                mGestureMode = left ? GestureMode.BRIGHTNESS : GestureMode.VOLUME;
            } else {
                return;
            }
        }

        if (mGestureMode == GestureMode.BRIGHTNESS) {
            float delta = (-dy / (h * 0.7f));
            float next = Math.max(0.01f, Math.min(1f, mBrightness + delta));
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.screenBrightness = next;
            getWindow().setAttributes(lp);
            int pct = Math.round(next * 100f);
            showHud("Brightness " + pct + "%", null);
            mTouchStartY = event.getY();
            mBrightness = next;
        } else if (mGestureMode == GestureMode.VOLUME && mAudioManager != null) {
            float delta = (-dy / (h * 0.7f)) * mMaxVolume;
            mCurrentVolumeFloat = Math.max(0f, Math.min(mMaxVolume, mCurrentVolumeFloat + delta));
            int vol = Math.round(mCurrentVolumeFloat);
            mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0);
            int pct = mMaxVolume > 0 ? Math.round((vol * 100f) / mMaxVolume) : 0;
            showHud("Volume " + pct + "%", null);
            mTouchStartY = event.getY();
        } else if (mGestureMode == GestureMode.SEEK && mPlayer != null) {
            long dur = mPlayer.getDuration();
            if (dur <= 0) return;
            long deltaMs = (long) ((dx / w) * Math.min(dur, 180_000L));
            mSeekTargetMs = Math.max(0L, Math.min(dur, mSeekStartPosMs + deltaMs));
            long diffSec = (mSeekTargetMs - mSeekStartPosMs) / 1000L;
            String sign = diffSec >= 0 ? "+" : "";
            showHud(formatMs(mSeekTargetMs), sign + diffSec + "s");
        }
    }

    private void showHud(String title, @Nullable String sub) {
        mGestureHudTitle.setText(title);
        if (sub != null && !sub.isEmpty()) {
            mGestureHudSub.setText(sub);
            mGestureHudSub.setVisibility(View.VISIBLE);
        } else {
            mGestureHudSub.setVisibility(View.GONE);
        }
        mGestureHud.setVisibility(View.VISIBLE);
        mHandler.removeCallbacks(mHideHudTask);
        mHandler.postDelayed(mHideHudTask, HUD_HIDE_DELAY_MS);
    }

    private void setControlsVisible(boolean visible) {
        mControlsVisible = visible;
        mControlsOverlay.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            scheduleHideControls();
        } else {
            mHandler.removeCallbacks(mHideControlsTask);
        }
    }

    private void scheduleHideControls() {
        mHandler.removeCallbacks(mHideControlsTask);
        if (mPlayer != null && mPlayer.isPlaying()) {
            mHandler.postDelayed(mHideControlsTask, CONTROLS_HIDE_DELAY_MS);
        }
    }

    private void showUnlockButtonTemporarily() {
        mBtnUnlock.setVisibility(View.VISIBLE);
        mHandler.removeCallbacks(mHideUnlockTask);
        mHandler.postDelayed(mHideUnlockTask, 2200L);
    }

    private void updateProgress() {
        if (mPlayer == null || mDraggingSeekBar) return;
        long pos = Math.max(0L, mPlayer.getCurrentPosition());
        long dur = Math.max(0L, mPlayer.getDuration());
        mTvPosition.setText(formatMs(pos));
        mTvDuration.setText(formatMs(dur));
        if (dur > 0) {
            mSeekBar.setProgress((int) ((pos * 1000L) / dur));
        } else {
            mSeekBar.setProgress(0);
        }
    }

    private static String formatMs(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long s = totalSec % 60L;
        if (h > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    @Override
    protected void onStart() {
        super.onStart();
        mHandler.post(mProgressTask);
    }

    private void switchToBackgroundAudio() {
        if (mUris.isEmpty()) return;
        long pos = mPlayer != null ? Math.max(0L, mPlayer.getCurrentPosition()) : 0L;
        if (mPlayer != null) {
            mPlayer.pause();
            mPlayer.release();
            mPlayer = null;
        }
        ArrayList<String> artists = new ArrayList<>();
        ArrayList<String> arts = new ArrayList<>();
        for (int i = 0; i < mUris.size(); i++) {
            artists.add("Background Video Audio");
            arts.add("");
        }
        MajaAudioSession.instance().playPlaylistFromPos(this, mUris, mTitles, artists, arts, mCurrentIndex, pos);
        startActivity(MajaAudioPlayerActivity.expandIntent(this));
        finish();
    }

    @Override
    protected void onStop() {
        super.onStop();
        mHandler.removeCallbacks(mProgressTask);
        if (mPlayer != null && !mIsAudio) {
            if (mCurrentIndex >= 0 && mCurrentIndex < mUris.size()) {
                String title = mCurrentIndex < mTitles.size() ? mTitles.get(mCurrentIndex) : "Video";
                MajaLocalPlayerPrefs.saveLastVideo(this, mUris.get(mCurrentIndex), title, mPlayer.getCurrentPosition());
            }
            mPlayer.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        MajaAudioSession.setLocalVideoPauser(null);
        mHandler.removeCallbacksAndMessages(null);
        if (mPlayer != null) {
            mPlayer.release();
            mPlayer = null;
        }
    }
}
