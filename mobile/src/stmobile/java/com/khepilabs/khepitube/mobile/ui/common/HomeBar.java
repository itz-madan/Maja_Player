package com.khepilabs.khepitube.mobile.ui.common;

import android.content.Context;

/**
 * MEETUBE(home bar): Settings > Customization can hide Home's Cast button (top bar) and its topic
 * chips. Both on by default.
 */
public final class HomeBar {
    private static final String PREFS = "meetube_app";
    private static final String KEY_CAST = "home_cast_button";
    private static final String KEY_CHIPS = "home_chips";
    private static final String KEY_BELL = "home_bell_button";

    private HomeBar() {
    }

    public static boolean castShown(Context context) {
        return false;
    }

    public static void setCastShown(Context context, boolean shown) {
    }

    /** MAJA: Notification bell is shown in the top bar. */
    public static boolean bellShown(Context context) {
        return false;
    }

    public static void setBellShown(Context context, boolean shown) {
    }

    public static boolean chipsShown(Context context) {
        return true;
    }

    public static void setChipsShown(Context context, boolean shown) {
    }
}
