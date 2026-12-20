package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.Player;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.khepilabs.khepitube.tv.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MAJA-Soft full-screen Music Player:
 * - Dark violet-glow Now Playing canvas with artwork, seekbar, transport controls, Queue & Random pills.
 * - Swipe UP (or tap Queue) smoothly slides up the full song queue with complete management
 *   (play, reorder up/down, remove, shuffle, clear).
 * - Swipe DOWN (or tap close/back) smoothly returns to Now Playing with all overlay controls intact.
 */
public class MajaAudioPlayerActivity extends AppCompatActivity implements MajaAudioSession.Listener {
    public static final String EXTRA_URIS = "extra_uris";
    public static final String EXTRA_TITLES = "extra_titles";
    public static final String EXTRA_ARTISTS = "extra_artists";
    public static final String EXTRA_ARTS = "extra_arts";
    public static final String EXTRA_INDEX = "extra_index";
    public static final String EXTRA_EXPAND_ONLY = "extra_expand_only";

    private static final float[] SPEEDS = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};

    private View mNowPlayingView;
    private View mQueuePanel;
    private boolean mQueueOpen = false;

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
    private TextView mBtnOpenQueue;
    private TextView mBtnRandomPill;

    private ImageView mQueueArt;
    private TextView mQueueNowTitle;
    private TextView mQueueNowArtist;
    private ImageButton mQueuePlayPause;
    private TextView mQueueCount;
    private TextView mQueueBtnShuffle;
    private RecyclerView mQueueRecycler;
    private QueueAdapter mQueueAdapter;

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

        mNowPlayingView = findViewById(R.id.audio_now_playing_view);
        mQueuePanel = findViewById(R.id.audio_queue_panel);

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
        mBtnOpenQueue = findViewById(R.id.btn_audio_open_queue);
        mBtnRandomPill = findViewById(R.id.btn_audio_random_pill);

        mQueueArt = findViewById(R.id.queue_iv_art);
        mQueueNowTitle = findViewById(R.id.queue_tv_now_title);
        mQueueNowArtist = findViewById(R.id.queue_tv_now_artist);
        mQueuePlayPause = findViewById(R.id.queue_btn_play_pause);
        mQueueCount = findViewById(R.id.queue_tv_count);
        mQueueBtnShuffle = findViewById(R.id.queue_btn_shuffle);
        mQueueRecycler = findViewById(R.id.rv_audio_queue);
        mQueueRecycler.setLayoutManager(new LinearLayoutManager(this));
        mQueueAdapter = new QueueAdapter();
        mQueueRecycler.setAdapter(mQueueAdapter);

        mHaloAnim = ObjectAnimator.ofPropertyValuesHolder(
                mHalo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.94f, 1.07f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.94f, 1.07f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.12f, 0.28f));
        mHaloAnim.setDuration(1400L);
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
        mQueuePlayPause.setOnClickListener(v -> MajaAudioSession.instance().togglePlayPause());
        findViewById(R.id.btn_audio_prev).setOnClickListener(v -> MajaAudioSession.instance().prev());
        findViewById(R.id.btn_audio_next).setOnClickListener(v -> MajaAudioSession.instance().next());
        mBtnShuffle.setOnClickListener(v -> MajaAudioSession.instance().toggleShuffle());
        mBtnRandomPill.setOnClickListener(v -> MajaAudioSession.instance().toggleShuffle());
        mQueueBtnShuffle.setOnClickListener(v -> MajaAudioSession.instance().toggleShuffle());
        mBtnRepeat.setOnClickListener(v -> MajaAudioSession.instance().cycleRepeat());
        mBtnOpenQueue.setOnClickListener(v -> setQueueOpen(true));
        findViewById(R.id.tv_swipe_up_hint).setOnClickListener(v -> setQueueOpen(true));
        findViewById(R.id.queue_btn_close).setOnClickListener(v -> setQueueOpen(false));
        findViewById(R.id.queue_btn_clear).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Clear queue?")
                    .setMessage("Stop playback and remove all songs from the queue?")
                    .setPositiveButton("Clear", (d, w) -> {
                        MajaAudioSession.instance().clearQueue();
                        setQueueOpen(false);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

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
            mBtnSpeed.setText(formatSpeed(sp));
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

        setupSwipeGestures();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mQueueOpen) {
                    setQueueOpen(false);
                } else {
                    finish();
                }
            }
        });

        onSessionUpdated();
    }

    private void setupSwipeGestures() {
        final float threshold = 64f * getResources().getDisplayMetrics().density;

        // Swipe UP anywhere on Now Playing view (except SeekBar) -> open Queue
        final float[] startY = new float[1];
        mNowPlayingView.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startY[0] = e.getRawY();
                    return true;
                case MotionEvent.ACTION_UP:
                    if (startY[0] - e.getRawY() > threshold) {
                        setQueueOpen(true);
                        return true;
                    }
                    break;
            }
            return false;
        });

        // Swipe DOWN on Queue header drag handle -> close Queue back to Now Playing
        View queueHeader = findViewById(R.id.queue_header_drag);
        final float[] qStartY = new float[1];
        queueHeader.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    qStartY[0] = e.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dy = e.getRawY() - qStartY[0];
                    if (dy > 0f) {
                        mQueuePanel.setTranslationY(dy);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float dyUp = e.getRawY() - qStartY[0];
                    if (dyUp > threshold) {
                        setQueueOpen(false);
                    } else {
                        mQueuePanel.animate().translationY(0f).setDuration(180L).start();
                    }
                    return true;
            }
            return false;
        });
    }

    private void setQueueOpen(boolean open) {
        if (mQueueOpen == open) return;
        mQueueOpen = open;
        float h = Math.max(getResources().getDisplayMetrics().heightPixels, mNowPlayingView.getHeight());
        if (open) {
            mQueueAdapter.refresh();
            mQueuePanel.setTranslationY(h);
            mQueuePanel.setVisibility(View.VISIBLE);
            mQueuePanel.animate()
                    .translationY(0f)
                    .setDuration(290L)
                    .setInterpolator(new DecelerateInterpolator(1.7f))
                    .start();
        } else {
            mQueuePanel.animate()
                    .translationY(h)
                    .setDuration(240L)
                    .setInterpolator(new DecelerateInterpolator(1.5f))
                    .withEndAction(() -> mQueuePanel.setVisibility(View.GONE))
                    .start();
        }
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
        String title = s.currentTitle();
        String artist = s.currentArtist();
        String artistText = artist != null && !artist.isEmpty() ? artist : "Local Audio";
        mTvTitle.setText(title);
        mTvArtist.setText(artistText);
        mQueueNowTitle.setText(title);
        mQueueNowTitle.setTextColor(0xFF79E7CE);
        mQueueNowArtist.setText(artistText);

        String art = s.currentArt();
        if (art != null && !art.isEmpty()) {
            Glide.with(this).load(art).placeholder(R.drawable.ic_maja_logo).error(R.drawable.ic_maja_logo).into(mIvArt);
            Glide.with(this).load(art).placeholder(R.drawable.ic_maja_logo).error(R.drawable.ic_maja_logo).into(mQueueArt);
        } else {
            mIvArt.setImageResource(R.drawable.ic_maja_logo);
            mQueueArt.setImageResource(R.drawable.ic_maja_logo);
        }

        boolean playing = s.isPlaying();
        int ppIcon = playing ? R.drawable.ic_lp_pause : R.drawable.ic_lp_play;
        mBtnPlayPause.setImageResource(ppIcon);
        mQueuePlayPause.setImageResource(ppIcon);
        if (mHaloAnim != null) {
            if (playing) mHaloAnim.resume();
            else mHaloAnim.pause();
        }

        boolean shuffle = s.isShuffle();
        mBtnShuffle.setImageTintList(ColorStateList.valueOf(shuffle ? 0xFF79E7CE : 0xFFBABDD4));
        mBtnShuffle.setAlpha(shuffle ? 1f : 0.65f);
        stylePill(mBtnRandomPill, shuffle);
        stylePill(mQueueBtnShuffle, shuffle);

        boolean repeatOn = s.getRepeatMode() != Player.REPEAT_MODE_OFF;
        mBtnRepeat.setImageTintList(ColorStateList.valueOf(repeatOn ? 0xFF79E7CE : 0xFFBABDD4));
        mBtnRepeat.setAlpha(repeatOn ? 1f : 0.65f);

        mBtnSpeed.setText(formatSpeed(s.getSpeed()));

        int qSize = s.getQueueSize();
        mBtnOpenQueue.setText(qSize > 0 ? "☰  Queue · " + qSize : "☰  Queue");
        mQueueCount.setText("UP NEXT · " + qSize + (qSize == 1 ? " SONG" : " SONGS"));

        mQueueAdapter.refresh();
        updateProgress();
    }

    private void stylePill(TextView tv, boolean active) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(14f * getResources().getDisplayMetrics().density);
        if (active) {
            bg.setColor(0xFFC5ACFF);
            tv.setTextColor(0xFF10111C);
        } else {
            bg.setColor(0xFF2A2A40);
            tv.setTextColor(0xFFF9F8FF);
        }
        tv.setBackground(bg);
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

    private static String formatSpeed(float sp) {
        return String.format(Locale.US, "%sx", sp == (int) sp ? String.valueOf((int) sp) : String.valueOf(sp));
    }

    private static String formatMs(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long sec = totalSec % 60L;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
                : String.format(Locale.US, "%02d:%02d", m, sec);
    }

    private final class QueueAdapter extends RecyclerView.Adapter<QueueHolder> {
        private List<String> mTitles = new ArrayList<>();
        private List<String> mArtists = new ArrayList<>();
        private List<String> mArts = new ArrayList<>();
        private int mCurrent = 0;

        void refresh() {
            MajaAudioSession s = MajaAudioSession.instance();
            mTitles = s.getQueueTitles();
            mArtists = s.getQueueArtists();
            mArts = s.getQueueArts();
            mCurrent = s.getCurrentIndex();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public QueueHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            float d = parent.getResources().getDisplayMetrics().density;
            LinearLayout row = new LinearLayout(parent.getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Math.round(8 * d);
            row.setLayoutParams(rlp);
            row.setPadding(Math.round(10 * d), Math.round(8 * d), Math.round(6 * d), Math.round(8 * d));

            ImageView art = new ImageView(parent.getContext());
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            GradientDrawable artBg = new GradientDrawable();
            artBg.setColor(0xFF2A2A40);
            artBg.setCornerRadius(10 * d);
            art.setBackground(artBg);
            art.setClipToOutline(true);
            row.addView(art, new LinearLayout.LayoutParams(Math.round(44 * d), Math.round(44 * d)));

            LinearLayout text = new LinearLayout(parent.getContext());
            text.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart(Math.round(12 * d));
            tlp.setMarginEnd(Math.round(6 * d));

            TextView title = new TextView(parent.getContext());
            title.setTextSize(14f);
            title.setMaxLines(1);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            text.addView(title);

            TextView artist = new TextView(parent.getContext());
            artist.setTextSize(12f);
            artist.setMaxLines(1);
            artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
            artist.setTextColor(0xFFBABDD4);
            text.addView(artist);
            row.addView(text, tlp);

            TextView up = makeActionBtn(parent.getContext(), "↑", 0xFFBABDD4, d);
            TextView down = makeActionBtn(parent.getContext(), "↓", 0xFFBABDD4, d);
            TextView del = makeActionBtn(parent.getContext(), "✕", 0xFFF87171, d);
            row.addView(up);
            row.addView(down);
            row.addView(del);

            return new QueueHolder(row, art, title, artist, up, down, del);
        }

        private TextView makeActionBtn(Context c, String label, int color, float d) {
            TextView tv = new TextView(c);
            tv.setText(label);
            tv.setTextColor(color);
            tv.setTextSize(14f);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(Math.round(8 * d), Math.round(8 * d), Math.round(8 * d), Math.round(8 * d));
            return tv;
        }

        @Override
        public void onBindViewHolder(@NonNull QueueHolder h, int pos) {
            float d = h.itemView.getResources().getDisplayMetrics().density;
            boolean active = (pos == mCurrent);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(16 * d);
            bg.setColor(active ? 0xFF1A2A2D : 0xFF202131);
            bg.setStroke(Math.max(1, Math.round(d)), active ? 0xFF79E7CE : 0x26E2E1FF);
            h.itemView.setBackground(bg);

            h.title.setText(mTitles.get(pos));
            h.title.setTextColor(active ? 0xFF79E7CE : 0xFFF9F8FF);
            String a = mArtists.get(pos);
            h.artist.setText(a != null && !a.isEmpty() ? a : "Local Audio");

            String art = mArts.get(pos);
            if (art != null && !art.isEmpty()) {
                Glide.with(h.itemView.getContext()).load(art)
                        .placeholder(R.drawable.ic_maja_logo).error(R.drawable.ic_maja_logo).into(h.art);
            } else {
                h.art.setImageResource(R.drawable.ic_maja_logo);
            }

            h.itemView.setOnClickListener(v -> {
                int p = h.getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) MajaAudioSession.instance().jumpToIndex(p);
            });
            h.up.setAlpha(pos > 0 ? 1f : 0.25f);
            h.up.setOnClickListener(v -> {
                int p = h.getBindingAdapterPosition();
                if (p > 0) MajaAudioSession.instance().moveInQueue(p, p - 1);
            });
            h.down.setAlpha(pos < mTitles.size() - 1 ? 1f : 0.25f);
            h.down.setOnClickListener(v -> {
                int p = h.getBindingAdapterPosition();
                if (p >= 0 && p < mTitles.size() - 1) MajaAudioSession.instance().moveInQueue(p, p + 1);
            });
            h.del.setOnClickListener(v -> {
                int p = h.getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) MajaAudioSession.instance().removeFromQueue(p);
            });
        }

        @Override
        public int getItemCount() {
            return mTitles.size();
        }
    }

    private static final class QueueHolder extends RecyclerView.ViewHolder {
        final ImageView art;
        final TextView title, artist, up, down, del;

        QueueHolder(@NonNull View v, ImageView art, TextView title, TextView artist,
                    TextView up, TextView down, TextView del) {
            super(v);
            this.art = art;
            this.title = title;
            this.artist = artist;
            this.up = up;
            this.down = down;
            this.del = del;
        }
    }
}
