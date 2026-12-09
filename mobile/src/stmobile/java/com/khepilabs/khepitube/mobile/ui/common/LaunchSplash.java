package com.khepilabs.khepitube.mobile.ui.common;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.khepilabs.khepitube.tv.R;

/**
 * MEETUBE(launch): the launch animation (one of the avd_splash_* drawables, picked in Settings >
 * Customize theme > Launch animation), played over Home's first frame once per process. Not the
 * system splash's animated icon: vivo's launcher shows its own starting window and never plays it
 * (YouTube animates in-app the same way).
 */
public final class LaunchSplash {
    public static final int OFF = 0;
    public static final int GLASS_TILE = 1;
    public static final int GLASS_SHADOW = 2;
    public static final int TRACE = 3;
    public static final int PILL = 4;
    public static final int RIPPLE = 5;
    private static final String PREFS = "launch_splash";
    private static final String STYLE = "style";
    private static final long PLAY_MS = 650;
    private static final long FADE_MS = 180;
    private static boolean sPlayed;

    private LaunchSplash() {
    }

    public static int style(Context context) {
        return prefs(context).getInt(STYLE, GLASS_TILE);
    }

    public static void setStyle(Context context, int style) {
        prefs(context).edit().putInt(STYLE, style).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int drawable(int style) {
        switch (style) {
            case GLASS_SHADOW: return R.drawable.avd_splash_shadow;
            case TRACE: return R.drawable.avd_splash_trace;
            case PILL: return R.drawable.avd_splash_pill;
            case RIPPLE: return R.drawable.avd_splash_ripple;
            default: return R.drawable.avd_splash_glass;
        }
    }

    public static void play(Activity activity) {
        if (sPlayed) {
            return;
        }
        sPlayed = true;
        int style = style(activity);
        if (style == OFF) {
            return;
        }
        FrameLayout container = new FrameLayout(activity);
        container.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_background));
        container.setClickable(true); // nothing under it takes a tap before it is gone

        int iconSize = Math.round(144 * activity.getResources().getDisplayMetrics().density);
        ImageView splash = new ImageView(activity);
        splash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        splash.setImageResource(R.drawable.ic_maja_splash);
        splash.setScaleX(0.90f);
        splash.setScaleY(0.90f);

        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER);
        container.addView(splash, logoParams);
        ((ViewGroup) activity.getWindow().getDecorView()).addView(container,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Gentle swing + scale settle animation on the splash logo
        ObjectAnimator swing = ObjectAnimator.ofFloat(splash, View.ROTATION, 0f, -7f, 7f, -4f, 2f, 0f);
        swing.setDuration(PLAY_MS);
        swing.setInterpolator(Motion.STANDARD);
        swing.start();

        splash.animate().scaleX(1f).scaleY(1f).setDuration(PLAY_MS).setInterpolator(Motion.STANDARD);
        container.animate().alpha(0f).setStartDelay(PLAY_MS).setDuration(FADE_MS).setInterpolator(Motion.STANDARD)
                .withEndAction(() -> ((ViewGroup) container.getParent()).removeView(container));
    }
}
