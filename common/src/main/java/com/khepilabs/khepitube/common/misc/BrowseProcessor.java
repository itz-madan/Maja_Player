package com.khepilabs.khepitube.common.misc;

import com.khepilabs.khepitube.common.app.models.data.Video;
import com.khepilabs.khepitube.common.app.models.data.VideoGroup;

public interface BrowseProcessor {
    interface OnItemReady {
        void onItemReady(Video video);
    }
    void process(VideoGroup videoGroup);
    void dispose();
}
