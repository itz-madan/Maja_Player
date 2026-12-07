package com.khepilabs.khepitube.mobile.ui.localplayer;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.khepilabs.khepitube.common.app.models.data.Video;
import com.khepilabs.khepitube.mobile.downloads.DownloadOptions;
import com.khepilabs.khepitube.mobile.ui.common.MajaLocalMedia;
import com.khepilabs.khepitube.mobile.ui.common.MobileSnackbar;
import com.khepilabs.khepitube.mobile.ui.settings.MobileSettingsActivity;
import com.khepilabs.khepitube.mobile.ui.settings.SettingsPages;
import com.khepilabs.khepitube.tv.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MAJA Local Media screen (NextPlayer-inspired + Liquid Glass):
 * Combined Audio/Video permissions, Videos/Music tabs, All/Folders filter,
 * Grid/List view, Rename, Hide folder, 30-day Trash Bin, Play FAB & Audio Mini-Player.
 */
public class MajaNextMediaActivity extends AppCompatActivity implements MajaAudioSession.Listener {
    private static final int SORT_DATE_DESC = 0;
    private static final int SORT_NAME_ASC = 1;
    private static final int SORT_SIZE_DESC = 2;
    private static final int SORT_DURATION_DESC = 3;

    private static final int LEN_ANY = 0;
    private static final int LEN_SHORT = 1;  // < 5 min
    private static final int LEN_MEDIUM = 2; // 5 - 20 min
    private static final int LEN_LONG = 3;   // > 20 min

    private boolean mIsMusicMode = false;
    private boolean mFoldersMode = false;
    private boolean mGridMode = false;
    private int mSort = SORT_DATE_DESC;
    private int mLengthFilter = LEN_ANY;
    private String mSelectedFolder = null;
    private String mQuery = "";

    private final List<Video> mAllVideos = new ArrayList<>();
    private final List<Video> mAllAudio = new ArrayList<>();
    private final List<Entry> mVisible = new ArrayList<>();

    private RecyclerView mRecycler;
    private EntryAdapter mAdapter;
    private TextView mTvTitle;
    private TextView mTabVideos;
    private TextView mTabAudio;
    private TextView mChipAll;
    private TextView mChipFolders;
    private TextView mChipSort;
    private TextView mChipLength;
    private TextView mBtnViewMode;
    private TextView mTvTrashBadge;
    private View mTrashBanner;
    private TextView mTvTrashBannerTitle;
    private TextView mTvCount;
    private EditText mEtSearch;
    private View mBtnSearchClear;
    private View mEmptyBox;
    private TextView mTvEmpty;
    private TextView mBtnGrant;
    private ImageButton mFabPlay;
    private View mMiniBar;
    private ImageView mMiniArt;
    private TextView mMiniTitle;
    private TextView mMiniArtist;
    private ImageButton mMiniPlayPause;

    private final ActivityResultLauncher<String[]> mPermsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> loadData());

    public static Intent intent(Context context) {
        return new Intent(context, MajaNextMediaActivity.class);
    }

    private static final class Entry {
        boolean isFolder;
        String folderName;
        String title;
        String sub;
        String badge;
        String thumbUri;
        Video media;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maja_next_media);

        mGridMode = MajaLocalPlayerPrefs.isGridView(this);

        mTvTitle = findViewById(R.id.tv_media_title);
        mTabVideos = findViewById(R.id.tab_videos);
        mTabAudio = findViewById(R.id.tab_audio);
        mChipAll = findViewById(R.id.chip_all);
        mChipFolders = findViewById(R.id.chip_folders);
        mChipSort = findViewById(R.id.chip_sort);
        mChipLength = findViewById(R.id.chip_length);
        mBtnViewMode = findViewById(R.id.btn_media_view_mode);
        mTvTrashBadge = findViewById(R.id.tv_trash_badge);
        mTrashBanner = findViewById(R.id.trash_banner);
        mTvTrashBannerTitle = findViewById(R.id.tv_trash_banner_title);
        mTvCount = findViewById(R.id.tv_media_count);
        mEtSearch = findViewById(R.id.et_media_search);
        mBtnSearchClear = findViewById(R.id.btn_media_search_clear);
        mEmptyBox = findViewById(R.id.media_empty_box);
        mTvEmpty = findViewById(R.id.tv_media_empty);
        mBtnGrant = findViewById(R.id.btn_media_grant);
        mFabPlay = findViewById(R.id.fab_play_media);
        mMiniBar = findViewById(R.id.maja_audio_mini_bar);
        mMiniArt = findViewById(R.id.mini_iv_art);
        mMiniTitle = findViewById(R.id.mini_tv_title);
        mMiniArtist = findViewById(R.id.mini_tv_artist);
        mMiniPlayPause = findViewById(R.id.mini_btn_play_pause);

        mRecycler = findViewById(R.id.rv_media);
        mAdapter = new EntryAdapter();
        applyLayoutManager();
        mRecycler.setAdapter(mAdapter);

        findViewById(R.id.btn_media_back).setOnClickListener(v -> handleBack());
        findViewById(R.id.btn_media_settings).setOnClickListener(v ->
                startActivity(MobileSettingsActivity.intent(this, SettingsPages.LOCAL_MEDIA)));
        findViewById(R.id.btn_media_sort).setOnClickListener(v -> showSortDialog());
        mChipSort.setOnClickListener(v -> showSortDialog());
        mChipLength.setOnClickListener(v -> showLengthDialog());
        mBtnViewMode.setOnClickListener(v -> {
            mGridMode = !mGridMode;
            MajaLocalPlayerPrefs.setGridView(this, mGridMode);
            applyLayoutManager();
            mAdapter.notifyDataSetChanged();
        });
        findViewById(R.id.btn_media_trash).setOnClickListener(v -> showTrashSheet());
        findViewById(R.id.btn_trash_manage).setOnClickListener(v -> showTrashSheet());
        findViewById(R.id.btn_media_shuffle).setOnClickListener(v -> playAll(true));
        findViewById(R.id.btn_media_play_all).setOnClickListener(v -> playAll(false));

        mBtnSearchClear.setOnClickListener(v -> mEtSearch.setText(""));
        mEtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                mQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                mBtnSearchClear.setVisibility(mQuery.isEmpty() ? View.GONE : View.VISIBLE);
                rebuildList();
            }
        });

        mTabVideos.setOnClickListener(v -> {
            mIsMusicMode = false;
            mSelectedFolder = null;
            updateTabs();
            rebuildList();
        });
        mTabAudio.setOnClickListener(v -> {
            mIsMusicMode = true;
            mSelectedFolder = null;
            updateTabs();
            rebuildList();
        });
        mChipAll.setOnClickListener(v -> {
            mFoldersMode = false;
            mSelectedFolder = null;
            updateTabs();
            rebuildList();
        });
        mChipFolders.setOnClickListener(v -> {
            mFoldersMode = true;
            mSelectedFolder = null;
            updateTabs();
            rebuildList();
        });

        mFabPlay.setOnClickListener(v -> onFabPlayClicked());
        mMiniBar.setOnClickListener(v -> startActivity(MajaAudioPlayerActivity.expandIntent(this)));
        setupMiniBarSwipeToStop();
        findViewById(R.id.mini_btn_prev).setOnClickListener(v -> MajaAudioSession.instance().prev());
        mMiniPlayPause.setOnClickListener(v -> MajaAudioSession.instance().togglePlayPause());
        findViewById(R.id.mini_btn_next).setOnClickListener(v -> MajaAudioSession.instance().next());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBack();
            }
        });

        updateTabs();
        if (!MajaLocalMedia.hasAllPermissions(this)) {
            mPermsLauncher.launch(MajaLocalMedia.requiredPermissions());
        } else {
            loadData();
        }
        updateMiniPlayer();
        updateTrashUi();
    }

    private void applyLayoutManager() {
        mRecycler.setLayoutManager(mGridMode ? new GridLayoutManager(this, 2) : new LinearLayoutManager(this));
        mBtnViewMode.setText(mGridMode ? "☰" : "⊞");
    }

    private void setupMiniBarSwipeToStop() {
        final float touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        final float dismissThreshold = 44f * getResources().getDisplayMetrics().density;
        final float[] dragStart = new float[2];
        final boolean[] draggingDown = {false};
        mMiniBar.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragStart[0] = event.getRawX();
                    dragStart[1] = event.getRawY();
                    draggingDown[0] = false;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    float dy = event.getRawY() - dragStart[1];
                    if (dy > touchSlop) {
                        draggingDown[0] = true;
                        v.setTranslationY(dy);
                        v.setAlpha(Math.max(0.25f, 1f - dy / Math.max(1f, v.getHeight() * 1.2f)));
                        return true;
                    }
                    return false;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (draggingDown[0]) {
                        float dyUp = event.getRawY() - dragStart[1];
                        if (dyUp > dismissThreshold) {
                            v.animate().translationY(v.getHeight() + 40f).alpha(0f).setDuration(160L)
                                    .withEndAction(() -> {
                                        v.setTranslationY(0f);
                                        v.setAlpha(1f);
                                        MajaAudioSession.instance().stop();
                                    }).start();
                        } else {
                            v.animate().translationY(0f).alpha(1f).setDuration(150L).start();
                        }
                        return true;
                    }
                    return false;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (MajaLocalMedia.hasVideoPermission(this) || MajaLocalMedia.hasAudioPermission(this)) {
            loadData();
        }
        updateTrashUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        MajaAudioSession.instance().addListener(this);
        updateMiniPlayer();
    }

    @Override
    protected void onStop() {
        MajaAudioSession.instance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onSessionUpdated() {
        updateMiniPlayer();
    }

    private void updateMiniPlayer() {
        MajaAudioSession session = MajaAudioSession.instance();
        if (!session.hasTrack()) {
            mMiniBar.setVisibility(View.GONE);
            return;
        }
        mMiniBar.setVisibility(View.VISIBLE);
        mMiniTitle.setText(session.currentTitle());
        mMiniArtist.setText(session.currentArtist());
        mMiniPlayPause.setImageResource(session.isPlaying() ? R.drawable.ic_lp_pause : R.drawable.ic_lp_play);
        String art = session.currentArt();
        if (art != null && !art.isEmpty()) {
            Glide.with(this).load(art).placeholder(R.drawable.ic_maja_logo).error(R.drawable.ic_maja_logo).into(mMiniArt);
        } else {
            mMiniArt.setImageResource(R.drawable.ic_maja_logo);
        }
    }

    private void updateTrashUi() {
        int count = MajaTrashStore.count(this);
        if (count > 0) {
            mTvTrashBadge.setVisibility(View.VISIBLE);
            mTvTrashBadge.setText(String.valueOf(count));
            mTrashBanner.setVisibility(View.VISIBLE);
            mTvTrashBannerTitle.setText("Trash bin (" + count + ")");
        } else {
            mTvTrashBadge.setVisibility(View.GONE);
            mTrashBanner.setVisibility(View.GONE);
        }
    }

    private void handleBack() {
        if (mFoldersMode && mSelectedFolder != null) {
            mSelectedFolder = null;
            updateTabs();
            rebuildList();
            return;
        }
        finish();
    }

    private void showSortDialog() {
        String[] opts = {"Date added", "Name (A–Z)", "Size (Largest)", "Duration (Longest)"};
        new AlertDialog.Builder(this)
                .setTitle("Sort by")
                .setSingleChoiceItems(opts, mSort, (d, which) -> {
                    mSort = which;
                    mChipSort.setText(opts[which].split(" ")[0] + " ▾");
                    d.dismiss();
                    rebuildList();
                })
                .show();
    }

    private void showLengthDialog() {
        String[] opts = {"Any length", "Under 5 min", "5 – 20 min", "Over 20 min"};
        new AlertDialog.Builder(this)
                .setTitle("Duration filter")
                .setSingleChoiceItems(opts, mLengthFilter, (d, which) -> {
                    mLengthFilter = which;
                    mChipLength.setText(opts[which]);
                    d.dismiss();
                    rebuildList();
                })
                .show();
    }

    private void updateTabs() {
        mTabVideos.setAlpha(!mIsMusicMode ? 1f : 0.55f);
        mTabAudio.setAlpha(mIsMusicMode ? 1f : 0.55f);
        mChipAll.setText(mFoldersMode ? "All" : "✓ All");
        mChipAll.setAlpha(!mFoldersMode ? 1f : 0.6f);
        mChipFolders.setText(mFoldersMode ? "✓ Folders" : "Folders");
        mChipFolders.setAlpha(mFoldersMode ? 1f : 0.6f);
        mTvTitle.setText(mFoldersMode && mSelectedFolder != null ? mSelectedFolder : "Local media");
    }

    private void loadData() {
        boolean hasAny = MajaLocalMedia.hasVideoPermission(this) || MajaLocalMedia.hasAudioPermission(this);
        if (!hasAny) {
            mVisible.clear();
            mAdapter.notifyDataSetChanged();
            mEmptyBox.setVisibility(View.VISIBLE);
            mTvEmpty.setText("Allow storage permission to browse local videos and music");
            mBtnGrant.setVisibility(View.VISIBLE);
            mBtnGrant.setOnClickListener(v -> mPermsLauncher.launch(MajaLocalMedia.requiredPermissions()));
            return;
        }
        mEmptyBox.setVisibility(View.GONE);
        new Thread(() -> {
            List<Video> vids = MajaLocalMedia.hasVideoPermission(this) ? MajaLocalMedia.queryVideos(this) : Collections.emptyList();
            List<Video> auds = MajaLocalMedia.hasAudioPermission(this) ? MajaLocalMedia.queryAudioAsVideos(this) : Collections.emptyList();
            runOnUiThread(() -> {
                mAllVideos.clear();
                mAllVideos.addAll(vids);
                mAllAudio.clear();
                mAllAudio.addAll(auds);
                rebuildList();
                updateTrashUi();
            });
        }).start();
    }

    private void rebuildList() {
        mVisible.clear();
        List<Video> source = mIsMusicMode ? mAllAudio : mAllVideos;
        List<Video> filtered = new ArrayList<>();
        for (Video v : source) {
            if (!matchesQuery(v) || !matchesLength(v)) continue;
            filtered.add(v);
        }
        sortVideos(filtered);

        if (mFoldersMode && mSelectedFolder == null) {
            Map<String, List<Video>> byFolder = new LinkedHashMap<>();
            for (Video v : filtered) {
                String folder = v.category != null && !v.category.isEmpty() ? v.category : (mIsMusicMode ? "Music" : "Internal");
                byFolder.computeIfAbsent(folder, k -> new ArrayList<>()).add(v);
            }
            for (Map.Entry<String, List<Video>> e : byFolder.entrySet()) {
                Entry row = new Entry();
                row.isFolder = true;
                row.folderName = e.getKey();
                row.title = e.getKey();
                int count = e.getValue().size();
                row.sub = count + (mIsMusicMode ? (count == 1 ? " song" : " songs") : (count == 1 ? " video" : " videos"));
                row.thumbUri = e.getValue().get(0).cardImageUrl;
                mVisible.add(row);
            }
            mTvCount.setText(mVisible.size() + (mVisible.size() == 1 ? " folder" : " folders"));
        } else {
            for (Video v : filtered) {
                if (mFoldersMode && mSelectedFolder != null) {
                    String folder = v.category != null && !v.category.isEmpty() ? v.category : (mIsMusicMode ? "Music" : "Internal");
                    if (!mSelectedFolder.equals(folder)) continue;
                }
                mVisible.add(toMediaEntry(v));
            }
            mTvCount.setText(mVisible.size() + (mIsMusicMode ? (mVisible.size() == 1 ? " song" : " songs")
                    : (mVisible.size() == 1 ? " video" : " videos")));
        }

        mAdapter.notifyDataSetChanged();
        if (mVisible.isEmpty()) {
            mEmptyBox.setVisibility(View.VISIBLE);
            mTvEmpty.setText(R.string.maja_local_empty);
            mBtnGrant.setVisibility(View.GONE);
        } else {
            mEmptyBox.setVisibility(View.GONE);
        }
    }

    private Entry toMediaEntry(Video v) {
        Entry e = new Entry();
        e.isFolder = false;
        e.title = v.title != null ? v.title : "Media";
        e.sub = v.secondTitle != null ? v.secondTitle.toString() : v.category;
        e.badge = v.badge;
        e.thumbUri = v.cardImageUrl;
        e.media = v;
        return e;
    }

    private boolean matchesQuery(Video v) {
        if (mQuery.isEmpty()) return true;
        String t = v.title != null ? v.title.toLowerCase(Locale.ROOT) : "";
        String c = v.category != null ? v.category.toLowerCase(Locale.ROOT) : "";
        String a = v.author != null ? v.author.toLowerCase(Locale.ROOT) : "";
        return t.contains(mQuery) || c.contains(mQuery) || a.contains(mQuery);
    }

    private boolean matchesLength(Video v) {
        if (mLengthFilter == LEN_ANY || v.localDurationMs <= 0) return true;
        long min5 = 5 * 60_000L;
        long min20 = 20 * 60_000L;
        if (mLengthFilter == LEN_SHORT) return v.localDurationMs < min5;
        if (mLengthFilter == LEN_MEDIUM) return v.localDurationMs >= min5 && v.localDurationMs <= min20;
        return v.localDurationMs > min20;
    }

    private void sortVideos(List<Video> list) {
        Comparator<Video> cmp;
        switch (mSort) {
            case SORT_NAME_ASC:
                cmp = (a, b) -> String.valueOf(a.title).compareToIgnoreCase(String.valueOf(b.title));
                break;
            case SORT_SIZE_DESC:
                cmp = (a, b) -> Long.compare(b.sizeBytes, a.sizeBytes);
                break;
            case SORT_DURATION_DESC:
                cmp = (a, b) -> Long.compare(b.localDurationMs, a.localDurationMs);
                break;
            case SORT_DATE_DESC:
            default:
                cmp = (a, b) -> Long.compare(b.dateModifiedSec, a.dateModifiedSec);
                break;
        }
        Collections.sort(list, cmp);
    }

    private void playAll(boolean shuffle) {
        List<Entry> playable = new ArrayList<>();
        for (Entry e : mVisible) {
            if (!e.isFolder && e.media != null && e.media.localUri != null) playable.add(e);
        }
        if (playable.isEmpty()) return;
        if (shuffle) Collections.shuffle(playable);
        openMediaList(playable, 0);
    }

    private void onFabPlayClicked() {
        if (mIsMusicMode && MajaAudioSession.instance().hasTrack()) {
            startActivity(MajaAudioPlayerActivity.expandIntent(this));
            return;
        }
        if (!mIsMusicMode && MajaLocalPlayerPrefs.resumePlayback(this)) {
            String lastUri = MajaLocalPlayerPrefs.lastVideoUri(this);
            if (lastUri != null && !lastUri.isEmpty()) {
                ArrayList<String> uris = new ArrayList<>();
                ArrayList<String> titles = new ArrayList<>();
                uris.add(lastUri);
                titles.add(MajaLocalPlayerPrefs.lastVideoTitle(this));
                Intent i = MajaLocalPlayerActivity.intent(this, uris, titles, 0);
                i.putExtra(MajaLocalPlayerActivity.EXTRA_START_POS, MajaLocalPlayerPrefs.lastVideoPos(this));
                startActivity(i);
                return;
            }
        }
        for (Entry e : mVisible) {
            if (!e.isFolder && e.media != null && e.media.localUri != null) {
                openMedia(e.media);
                return;
            }
        }
        if (!mAllVideos.isEmpty()) openMedia(mAllVideos.get(0));
        else if (!mAllAudio.isEmpty()) {
            mIsMusicMode = true;
            updateTabs();
            rebuildList();
            openMedia(mAllAudio.get(0));
        }
    }

    private void openMedia(Video target) {
        List<Entry> playable = new ArrayList<>();
        int index = 0;
        for (Entry e : mVisible) {
            if (!e.isFolder && e.media != null && e.media.localUri != null) {
                if (target.videoId != null && target.videoId.equals(e.media.videoId)) index = playable.size();
                playable.add(e);
            }
        }
        if (playable.isEmpty() && target.localUri != null) {
            playable.add(toMediaEntry(target));
        }
        openMediaList(playable, index);
    }

    private void openMediaList(List<Entry> playable, int index) {
        ArrayList<String> uris = new ArrayList<>();
        ArrayList<String> titles = new ArrayList<>();
        ArrayList<String> artists = new ArrayList<>();
        ArrayList<String> arts = new ArrayList<>();
        for (Entry e : playable) {
            uris.add(e.media.localUri);
            titles.add(e.media.title != null ? e.media.title : "Media");
            artists.add(e.media.author != null ? e.media.author : "Unknown Artist");
            arts.add(e.media.cardImageUrl != null ? e.media.cardImageUrl : "");
        }
        if (uris.isEmpty()) return;
        if (mIsMusicMode) {
            startActivity(MajaAudioPlayerActivity.intent(this, uris, titles, artists, arts, index));
            return;
        }
        Intent i = MajaLocalPlayerActivity.intent(this, uris, titles, index);
        i.putExtra(MajaLocalPlayerActivity.EXTRA_IS_AUDIO, false);
        startActivity(i);
    }

    // ---------------------------------------------------------------------------------
    // Item Context Bottom Sheet (Play next, Queue, Share, Details, Rename, Hide, Delete)
    // ---------------------------------------------------------------------------------

    private void showItemMenu(Video item) {
        if (item == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        float d = getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * d);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, Math.round(12 * d), pad, Math.round(20 * d));
        root.setBackgroundColor(0xFF0E1320);

        // Header: Thumb + Title + Subtitle
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(0xFF1F2937);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(Math.round(76 * d), Math.round(52 * d));
        if (item.cardImageUrl != null) {
            Glide.with(this).load(item.cardImageUrl).placeholder(R.drawable.ic_maja_logo).into(iv);
        } else {
            iv.setImageResource(R.drawable.ic_maja_logo);
        }
        head.addView(iv, ivLp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        infoLp.setMarginStart(Math.round(12 * d));
        TextView tvT = new TextView(this);
        tvT.setText(item.title);
        tvT.setTextColor(0xFFFFFFFF);
        tvT.setTextSize(15f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setMaxLines(2);
        info.addView(tvT);

        TextView tvS = new TextView(this);
        tvS.setText((item.category != null ? item.category : "Media")
                + (item.sizeBytes > 0 ? " · " + DownloadOptions.formatBytes(item.sizeBytes) : ""));
        tvS.setTextColor(0xFF9CA3AF);
        tvS.setTextSize(12f);
        info.addView(tvS);
        head.addView(info, infoLp);
        root.addView(head);

        // Quick action row: Play next | Add to queue | Share
        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qlp.topMargin = Math.round(14 * d);
        quick.addView(quickPill(d, "Play next", v -> {
            sheet.dismiss();
            openMedia(item);
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams m2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        m2.setMarginStart(Math.round(8 * d));
        quick.addView(quickPill(d, "Add to queue", v -> {
            sheet.dismiss();
            MobileSnackbar.show(this, "Queued: " + item.title);
        }), m2);
        LinearLayout.LayoutParams m3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        m3.setMarginStart(Math.round(8 * d));
        quick.addView(quickPill(d, "Share", v -> {
            sheet.dismiss();
            shareLocalMedia(item);
        }), m3);
        root.addView(quick, qlp);

        // Action rows
        root.addView(menuRow(d, "Details", null, false, v -> {
            sheet.dismiss();
            showDetailsDialog(item);
        }));
        root.addView(menuRow(d, "Rename", "Edit display name", false, v -> {
            sheet.dismiss();
            showRenameDialog(item);
        }));
        if (item.category != null && !item.category.isEmpty()) {
            root.addView(menuRow(d, "Hide this folder", item.category, false, v -> {
                sheet.dismiss();
                MajaLocalPlayerPrefs.hideFolder(this, item.category);
                MobileSnackbar.show(this, "Hidden folder: " + item.category);
                loadData();
            }));
        }
        root.addView(menuRow(d, "Delete", "Moves it to the trash for 30 days", true, v -> {
            sheet.dismiss();
            MajaTrashStore.moveToTrash(this, item, mIsMusicMode);
            MobileSnackbar.show(this, "Moved to trash");
            loadData();
            updateTrashUi();
        }));

        sheet.setContentView(root);
        sheet.show();
    }

    private View quickPill(float d, String label, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundResource(R.drawable.bg_maja_settings_card);
        tv.setPadding(Math.round(8 * d), Math.round(12 * d), Math.round(8 * d), Math.round(12 * d));
        tv.setOnClickListener(click);
        return tv;
    }

    private View menuRow(float d, String title, @Nullable String sub, boolean danger, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundResource(R.drawable.bg_maja_settings_card);
        row.setPadding(Math.round(14 * d), Math.round(12 * d), Math.round(14 * d), Math.round(12 * d));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(8 * d);
        row.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(danger ? 0xFFF87171 : 0xFFFFFFFF);
        t.setTextSize(15f);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextColor(0xFF9CA3AF);
            s.setTextSize(12f);
            row.addView(s);
        }
        row.setOnClickListener(click);
        return row;
    }

    private void shareLocalMedia(Video item) {
        if (item.localUri == null) return;
        try {
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType(mIsMusicMode ? "audio/*" : "video/*")
                    .putExtra(Intent.EXTRA_STREAM, Uri.parse(item.localUri))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Share " + item.title));
        } catch (Throwable t) {
            MobileSnackbar.show(this, "Unable to share this file");
        }
    }

    private void showDetailsDialog(Video item) {
        String date = item.dateModifiedSec > 0
                ? new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(item.dateModifiedSec * 1000L))
                : "Unknown";
        String msg = "Title: " + item.title
                + "\nFolder: " + (item.category != null ? item.category : "Unknown")
                + "\nDuration: " + (item.localDurationMs > 0 ? DownloadOptions.formatDuration(item.localDurationMs) : "Unknown")
                + "\nSize: " + (item.sizeBytes > 0 ? DownloadOptions.formatBytes(item.sizeBytes) : "Unknown")
                + "\nModified: " + date
                + "\nURI: " + item.localUri;
        new AlertDialog.Builder(this)
                .setTitle("File Details")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showRenameDialog(Video item) {
        EditText input = new EditText(this);
        input.setText(item.title);
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String next = input.getText().toString().trim();
                    if (next.isEmpty()) return;
                    if (MajaLocalMedia.renameMedia(this, item.localUri, next)) {
                        MobileSnackbar.show(this, "Renamed to " + next);
                        loadData();
                    } else {
                        MobileSnackbar.show(this, "Rename not permitted by Android storage");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------------------------------
    // Trash Bin Bottom Sheet (All / Videos / Music, Restore All, Empty Trash)
    // ---------------------------------------------------------------------------------

    private void showTrashSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        float d = getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * d);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, Math.round(20 * d));
        root.setBackgroundColor(0xFF0E1320);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Trash bin");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(19f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextColor(0xFF9CA3AF);
        close.setTextSize(18f);
        close.setPadding(Math.round(8 * d), Math.round(4 * d), Math.round(8 * d), Math.round(4 * d));
        close.setOnClickListener(v -> sheet.dismiss());
        header.addView(close);
        root.addView(header);

        TextView note = new TextView(this);
        note.setText("Items stay in trash for up to 30 days before permanent deletion");
        note.setTextColor(0xFF9CA3AF);
        note.setTextSize(12f);
        note.setPadding(0, Math.round(6 * d), 0, Math.round(10 * d));
        root.addView(note);

        List<MajaTrashStore.TrashItem> all = MajaTrashStore.list(this);
        int vidCount = 0;
        int audCount = 0;
        for (MajaTrashStore.TrashItem t : all) {
            if (t.isAudio) audCount++;
            else vidCount++;
        }

        TextView summary = new TextView(this);
        summary.setText("All (" + all.size() + ")  •  Videos (" + vidCount + ")  •  Music (" + audCount + ")  •  "
                + DownloadOptions.formatBytes(MajaTrashStore.totalBytes(this)));
        summary.setTextColor(0xFF60A5FA);
        summary.setTextSize(12f);
        summary.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(summary);

        if (!all.isEmpty()) {
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Math.round(10 * d);
            alp.bottomMargin = Math.round(10 * d);
            actions.addView(quickPill(d, "Restore all", v -> {
                MajaTrashStore.restoreAll(this);
                sheet.dismiss();
                loadData();
                updateTrashUi();
                MobileSnackbar.show(this, "All items restored");
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams empLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            empLp.setMarginStart(Math.round(8 * d));
            TextView emptyBtn = (TextView) quickPill(d, "Empty trash", v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Empty trash?")
                        .setMessage("Permanently delete all " + all.size() + " items?")
                        .setPositiveButton("Delete", (dd, w) -> {
                            MajaTrashStore.emptyTrash(this);
                            sheet.dismiss();
                            loadData();
                            updateTrashUi();
                            MobileSnackbar.show(this, "Trash emptied");
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            emptyBtn.setTextColor(0xFFF87171);
            actions.addView(emptyBtn, empLp);
            root.addView(actions, alp);

            ScrollView scroll = new ScrollView(this);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            for (MajaTrashStore.TrashItem t : all) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(R.drawable.bg_maja_settings_card);
                row.setPadding(Math.round(12 * d), Math.round(10 * d), Math.round(10 * d), Math.round(10 * d));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = Math.round(6 * d);

                LinearLayout txt = new LinearLayout(this);
                txt.setOrientation(LinearLayout.VERTICAL);
                TextView tvT = new TextView(this);
                tvT.setText((t.isAudio ? "🎵 " : "🎬 ") + t.title);
                tvT.setTextColor(0xFFFFFFFF);
                tvT.setTextSize(13.5f);
                tvT.setTypeface(null, android.graphics.Typeface.BOLD);
                tvT.setMaxLines(1);
                txt.addView(tvT);

                TextView tvS = new TextView(this);
                tvS.setText(DownloadOptions.formatDuration(t.durationMs) + " · " + DownloadOptions.formatBytes(t.sizeBytes));
                tvS.setTextColor(0xFF9CA3AF);
                tvS.setTextSize(11.5f);
                txt.addView(tvS);
                row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView restoreBtn = new TextView(this);
                restoreBtn.setText("↺");
                restoreBtn.setTextColor(0xFF60A5FA);
                restoreBtn.setTextSize(18f);
                restoreBtn.setPadding(Math.round(10 * d), Math.round(4 * d), Math.round(10 * d), Math.round(4 * d));
                restoreBtn.setOnClickListener(v -> {
                    MajaTrashStore.restore(this, t.uri);
                    sheet.dismiss();
                    loadData();
                    updateTrashUi();
                    MobileSnackbar.show(this, "Restored: " + t.title);
                });
                row.addView(restoreBtn);

                TextView delBtn = new TextView(this);
                delBtn.setText("🗑");
                delBtn.setTextColor(0xFFF87171);
                delBtn.setTextSize(16f);
                delBtn.setPadding(Math.round(8 * d), Math.round(4 * d), Math.round(8 * d), Math.round(4 * d));
                delBtn.setOnClickListener(v -> {
                    MajaTrashStore.deletePermanently(this, t.uri);
                    sheet.dismiss();
                    loadData();
                    updateTrashUi();
                    MobileSnackbar.show(this, "Deleted permanently");
                });
                row.addView(delBtn);

                list.addView(row, rlp);
            }
            scroll.addView(list);
            root.addView(scroll);
        }

        sheet.setContentView(root);
        sheet.show();
    }

    private final class EntryAdapter extends RecyclerView.Adapter<EntryHolder> {
        @NonNull
        @Override
        public EntryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_maja_media_entry, parent, false);
            return new EntryHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull EntryHolder h, int pos) {
            Entry e = mVisible.get(pos);
            h.title.setText(e.title);
            h.sub.setText(e.sub);
            if (e.badge != null && !e.badge.isEmpty()) {
                h.badge.setVisibility(View.VISIBLE);
                h.badge.setText(e.badge);
            } else {
                h.badge.setVisibility(View.GONE);
            }
            if (e.isFolder) {
                h.thumb.setImageResource(R.drawable.ic_menu_folder);
                h.more.setVisibility(View.GONE);
            } else {
                h.more.setVisibility(View.VISIBLE);
                if (e.thumbUri != null && !e.thumbUri.isEmpty()) {
                    Glide.with(h.thumb).load(e.thumbUri)
                            .placeholder(mIsMusicMode ? R.drawable.ic_maja_logo : R.drawable.ic_menu_folder)
                            .error(mIsMusicMode ? R.drawable.ic_maja_logo : R.drawable.ic_menu_folder)
                            .centerCrop()
                            .into(h.thumb);
                } else {
                    h.thumb.setImageResource(R.drawable.ic_maja_logo);
                }
            }
            h.itemView.setOnClickListener(v -> {
                if (e.isFolder) {
                    mSelectedFolder = e.folderName;
                    updateTabs();
                    rebuildList();
                } else if (e.media != null) {
                    openMedia(e.media);
                }
            });
            h.itemView.setOnLongClickListener(v -> {
                if (!e.isFolder && e.media != null) {
                    showItemMenu(e.media);
                    return true;
                }
                return false;
            });
            h.more.setOnClickListener(v -> {
                if (!e.isFolder && e.media != null) showItemMenu(e.media);
            });
        }

        @Override
        public int getItemCount() {
            return mVisible.size();
        }
    }

    private static final class EntryHolder extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView badge;
        final TextView title;
        final TextView sub;
        final TextView more;

        EntryHolder(@NonNull View v) {
            super(v);
            thumb = v.findViewById(R.id.iv_thumb);
            badge = v.findViewById(R.id.tv_badge);
            title = v.findViewById(R.id.tv_title);
            sub = v.findViewById(R.id.tv_sub);
            more = v.findViewById(R.id.btn_entry_more);
        }
    }
}
