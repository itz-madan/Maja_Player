package com.khepilabs.khepitube.common.app.views;

import com.khepilabs.khepitube.common.app.models.data.VideoGroup;
import com.khepilabs.khepitube.common.utils.LoadFailure;

public interface ChannelView {
    void update(VideoGroup videoGroup);
    void setPosition(int index);
    void showProgressBar(boolean show);
    void clear();

    /**
     * NEWTUBE(page-load-errors): the channel's first load put nothing on screen. {@code state} is a
     * {@link LoadFailure} constant; the retry is
     * {@link com.khepilabs.khepitube.common.app.presenters.ChannelPresenter#reload}. If the
     * view still holds rows (a pull-to-refresh that failed), it keeps them. Dismissed by
     * {@link #clear()} and by rows arriving.
     */
    default void showLoadFailure(int state) {
    }

    /**
     * NEWTUBE(page-load-errors): the NEXT page of a section failed. The rows on screen stay; the
     * retry is another {@code onScrollEnd} for the same section, which re-asks for the same page.
     */
    default void showLoadMoreFailure() {
    }
}
