package com.khepilabs.khepitube.mobile.ui.common;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Captures uncaught crashes synchronously and shows a crash report dialog on the next app launch
 * with Copy Log, Send on GitHub, and Continue (recover cleanly to Home).
 */
public final class MajaCrashReporter {
    private static final String PREFS = "maja_crash_report";
    private static final String KEY_CRASH_LOG = "pending_crash_log";
    private static final String GITHUB_ISSUES_URL = "https://github.com/itz-madan/Maja_Player/issues/new";

    private MajaCrashReporter() {
    }

    public static void install(@NonNull Context appContext) {
        final Context ctx = appContext.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                String report = buildReport(ctx, thread, throwable);
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_CRASH_LOG, report)
                        .commit();
            } catch (Throwable ignored) {
            }
            if (prev != null) {
                prev.uncaughtException(thread, throwable);
            }
        });
    }

    public static void showPendingCrashDialogIfAny(@NonNull Activity activity) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String log = prefs.getString(KEY_CRASH_LOG, null);
        if (log == null || log.trim().isEmpty()) {
            return;
        }

        float density = activity.getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * density);

        TextView tv = new TextView(activity);
        tv.setText(log);
        tv.setTextSize(11.5f);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextColor(0xFFE5E7EB);
        tv.setPadding(pad, pad, pad, pad);
        tv.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(tv);
        scroll.setBackgroundColor(0xFF111827);

        new AlertDialog.Builder(activity)
                .setTitle("MAJA Crash Report")
                .setMessage("Last session crashed unexpectedly. You can send this log on GitHub or continue normally.")
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton("Continue", (d, w) -> prefs.edit().remove(KEY_CRASH_LOG).apply())
                .setNeutralButton("Copy Log", (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("MAJA Crash Log", log));
                    }
                    MobileSnackbar.show(activity, "Crash log copied");
                    prefs.edit().remove(KEY_CRASH_LOG).apply();
                })
                .setNegativeButton("Send on GitHub", (d, w) -> {
                    prefs.edit().remove(KEY_CRASH_LOG).apply();
                    String snippet = log.length() > 1600 ? log.substring(0, 1600) + "\n...(truncated)" : log;
                    Uri uri = Uri.parse(GITHUB_ISSUES_URL).buildUpon()
                            .appendQueryParameter("title", "App Crash Report")
                            .appendQueryParameter("body", "```\n" + snippet + "\n```")
                            .build();
                    try {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Throwable ignored) {
                    }
                })
                .show();
    }

    private static String buildReport(Context ctx, Thread thread, Throwable throwable) {
        String ver = "unknown";
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            ver = pi.versionName + " (" + pi.versionCode + ")";
        } catch (Throwable ignored) {
        }
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        return "Time: " + time
                + "\nApp: MAJA " + ver
                + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL
                + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                + "\nThread: " + (thread != null ? thread.getName() : "unknown")
                + "\n\n" + Log.getStackTraceString(throwable);
    }
}
