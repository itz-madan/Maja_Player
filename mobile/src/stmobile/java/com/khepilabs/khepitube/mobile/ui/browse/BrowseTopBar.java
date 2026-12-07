package com.khepilabs.khepitube.mobile.ui.browse;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.khepilabs.khepitube.tv.R;

/**
 * NEWTUBE(you-subscreen): Browse's top bar. On a bottom-nav tab it is the brand; a section opened
 * from a You row (Sports, Playlists, ...) is a sub-screen of You, so it gets a back arrow and the
 * section's name - like YouTube's You sub-pages - instead of a brand that gave no hint where the
 * user was or that back returns to You. MEETUBE(glass): both live in the floating brand pill.
 */
final class BrowseTopBar {
    private final TextView mTitle;
    private final View mBack;
    private final View mMark;
    private boolean mSubScreen;
    private CharSequence mSubTitle;

    BrowseTopBar(Activity activity, Runnable onBack) {
        mTitle = activity.findViewById(R.id.mobile_title_bar);
        mBack = activity.findViewById(R.id.mobile_title_back);
        mMark = activity.findViewById(R.id.mobile_brand_mark);
        syncMark(activity);
        mBack.setOnClickListener(v -> onBack.run());
        activity.findViewById(R.id.mobile_brand_glass).setOnClickListener(v -> {
            if (mBack.getVisibility() == View.VISIBLE) {
                onBack.run();
            }
        });
    }

    void syncMark(Activity activity) {
        if (mMark instanceof ImageView) {
            ((ImageView) mMark).setImageResource(R.drawable.ic_maja_logo);
        }
        show(mSubScreen, mSubTitle);
    }

    /**
     * A tab shows the brand; a sub-screen shows the back arrow and {@code title} (the app name if
     * the section came without one - the arrow is what matters).
     */
    void show(boolean subScreen, CharSequence title) {
        mSubScreen = subScreen;
        mSubTitle = title;
        mBack.setVisibility(subScreen ? View.VISIBLE : View.GONE);
        mMark.setVisibility(subScreen ? View.GONE : View.VISIBLE);
        mTitle.setText(subScreen && title != null && title.length() > 0
                ? title : activityTitle());
        mTitle.setVisibility(View.VISIBLE);
    }

    private CharSequence activityTitle() {
        return mTitle.getContext().getString(R.string.app_name);
    }
}
