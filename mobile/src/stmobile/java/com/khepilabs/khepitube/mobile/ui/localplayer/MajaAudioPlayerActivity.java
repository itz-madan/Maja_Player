package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.Player;

import com.bumptech.glide.Glide;
import com.khepilabs.khepitube.tv.R;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Full-screen Audio Player matching MAJA's Now Playing reference:
 * minimize chevron into mini-player bar, pulsing album art, SeekBar, Shuffle/Repeat/Prev/Play/Next.
 */
public class MajaAudioPlayerActivity extends AppCompatActivity implements MajaAudioSession.Listener {
    public static final String EXTRA_URIS = "extra_uris";
    public static final String EXTRA_TITLES = "extra_titles";
    public static final String EXTRA_ARTISTS = "extra_artists";
    public static final String EXTRA_ARTS = "extra_arts";
    public static final String EXTRA_INDEX = "extra_index";
    public static final String EXTRA_EXPAND_ONLY = "extra_expand_only";

    private static final float[] SPEEDS = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};

    private ImageView mIvArt;
    private View mHalo;
    private TextView mTvTitle;
    private TextView mTvArtist;
    private TextView mTvPos;
    private TextView mTvDur;
    private TextView mBtnSpeed;
    private SeekBar mSeekBar;
    private ImageButton mBtnPlayPause;
    private ImageButton mBtnShuffle;
    private ImageButton mBtnRepeat;
    private ObjectAnimator mHaloAnim;
    private boolean mDragging = false;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTick = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            mHandler.postDelayed(this, 400L);
        }
    };

    public static Intent intent(Context c, ArrayList<String> uris, ArrayList<String> titles,
                                ArrayList<String> artists, ArrayList<String> arts, int index) {
        Intent i = new Intent(c, MajaAudioPlayerActivity.class);
        i.putStringArrayListExtra(EXTRA_URIS, uris);
        i.putStringArrayListExtra(EXTRA_TITLES, titles);
        i.putStringArrayListExtra(EXTRA_ARTISTS, artists);
        i.putStringArrayListExtra(EXTRA_ARTS, arts);
        i.putExtra(EXTRA_INDEX, index);
        return i;
    }

    public static Intent expandIntent(Context c) {
        Intent i = new Intent(c, MajaAudioPlayerActivity.class);
        i.putExtra(EXTRA_EXPAND_ONLY, true);
        return i;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maja_audio_player);

        mIvArt = findViewById(R.id.iv_audio_art);
        mHalo = findViewById(R.id.audio_art_halo);
        mTvTitle = findViewById(R.id.tv_audio_title);
        mTvArtist = findViewById(R.id.tv_audio_artist);
        mTvPos = findViewById(R.id.tv_audio_pos);
        mTvDur = findViewById(R.id.tv_audio_dur);
        mBtnSpeed = findViewById(R.id.btn_audio_speed);
        mSeekBar = findViewById(R.id.audio_seek_bar);
        mBtnPlayPause = findViewById(R.id.btn_audio_play_pause);
        mBtnShuffle = findViewById(R.id.btn_audio_shuffle);
        mBtnRepeat = findViewById(R.id.btn_audio_repeat);

        mHaloAnim = ObjectAnimator.ofPropertyValuesHolder(
                mHalo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.94f, 1.08f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.94f, 1.08f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.35f, 0.85f));
        mHaloAnim.setDuration(1200L);
        mHaloAnim.setRepeatMode(ValueAnimator.REVERSE);
        mHaloAnim.setRepeatCount(ValueAnimator.INFINITE);
        mHaloAnim.start();

        Intent in = getIntent();
        if (in != null && !in.getBooleanExtra(EXTRA_EXPAND_ONLY, false)) {
            ArrayList<String> uris = in.getStringArrayListExtra(EXTRA_URIS);
            ArrayList<String> titles = in.getStringArrayListExtra(EXTRA_TITLES);
            ArrayList<String> artists = in.getStringArrayListExtra(EXTRA_ARTISTS);
            ArrayList<String> arts = in.getStringArrayListExtra(EXTRA_ARTS);
            int idx = in.getIntExtra(EXTRA_INDEX, 0);
            if (uris != null && !uris.isEmpty()) {
                MajaAudioSession.instance().playPlaylist(this, uris, titles, artists, arts, idx);
            }
        }

        findViewById(R.id.btn_audio_minimize).setOnClickListener(v -> finish());
        mBtnPlayPause.setOnClickListener(v -> MajaAudioSession.instance().togglePlayPause());
        findViewById(R.id.btn_audio_prev).setOnClickListener(v -> MajaAudioSession.instance().prev());
        findViewById(R.id.btn_audio_next).setOnClickListener(v -> MajaAudioSession.instance().next());
        mBtnShuffle.setOnClickListener(v -> MajaAudioSession.instance().toggleShuffle());
        mBtnRepeat.setOnClickListener(v -> MajaAudioSession.instance().cycleRepeat());
        mBtnSpeed.setOnClickListener(v -> {
            float cur = MajaAudioSession.instance().getSpeed();
            int nextIdx = 1;
            for (int i = 0; i < SPEEDS.length; i++) {
                if (Math.abs(SPEEDS[i] - cur) < 0.05f) {
                    nextIdx = (i + 1) % SPEEDS.length;
                    break;
                }
            }
            float sp = SPEEDS[nextIdx];
            MajaAudioSession.instance().setSpeed(sp);
            mBtnSpeed.setText(String.format(Locale.US, "%sx", sp == (int) sp ? String.valueOf((int) sp) : String.valueOf(sp)));
        });

        mSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    long dur = MajaAudioSession.instance().getDuration();
                    if (dur > 0) mTvPos.setText(formatMs((dur * progress) / 1000L));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                mDragging = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                mDragging = false;
                long dur = MajaAudioSession.instance().getDuration();
                if (dur > 0) MajaAudioSession.instance().seekTo((dur * seekBar.getProgress()) / 1000L);
            }
        });

        onSessionUpdated();
    }

    @Override
    protected void onStart() {
        super.onStart();
        MajaAudioSession.instance().addListener(this);
        mHandler.post(mTick);
        onSessionUpdated();
    }

    @Override
    protected void onStop() {
        super.onStop();
        MajaAudioSession.instance().removeListener(this);
        mHandler.removeCallbacks(mTick);
    }

    @Override
    public void onSessionUpdated() {
        MajaAudioSession s = MajaAudioSession.instance();
        mTvTitle.setText(s.currentTitle());
        String artist = s.currentArtist();
        mTvArtist.setText(artist != null && !artist.isEmpty() ? artist : "Local Audio");
        String art = s.currentArt();
        if (art != null && !art.isEmpty()) {
            Glide.with(this).load(art).placeholder(R.drawable.ic_maja_logo).error(R.drawable.ic_maja_logo).into(mIvArt);
        } else {
            mIvArt.setImageResource(R.drawable.ic_maja_logo);
        }
        boolean playing = s.isPlaying();
        mBtnPlayPause.setImageResource(playing ? R.drawable.ic_lp_pause : R.drawable.ic_lp_play);
        if (mHaloAnim != null) {
            if (playing) mHaloAnim.resume();
            else mHaloAnim.pause();
        }
        mBtnShuffle.setAlpha(s.isShuffle() ? 1f : 0.45f);
        mBtnRepeat.setAlpha(s.getRepeatMode() != Player.REPEAT_MODE_OFF ? 1f : 0.45f);
        float sp = s.getSpeed();
        mBtnSpeed.setText(String.format(Locale.US, "%sx", sp == (int) sp ? String.valueOf((int) sp) : String.valueOf(sp)));
        updateProgress();
    }

    private void updateProgress() {
        if (mDragging) return;
        MajaAudioSession s = MajaAudioSession.instance();
        long pos = s.getCurrentPosition();
        long dur = s.getDuration();
        mTvPos.setText(formatMs(pos));
        mTvDur.setText(formatMs(dur));
        mSeekBar.setProgress(dur > 0 ? (int) ((pos * 1000L) / dur) : 0);
    }

    private static String formatMs(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long sec = totalSec % 60L;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
                : String.format(Locale.US, "%02d:%02d", m, sec);
    }
}
