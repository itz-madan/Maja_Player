package com.khepilabs.khepitube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Captures uncaught crashes synchronously, saves the report, and immediately opens the isolated
 * {@link MajaCrashActivity} (Flow/GitHub-style crash report screen) even for startup crashes.
 */
public final class MajaCrashReporter {
    private static final String PREFS = "maja_crash_report";
    private static final String KEY_CRASH_LOG = "pending_crash_log";
    private static final String KEY_LAST_CRASH_TIME = "last_crash_time";

    private MajaCrashReporter() {
    }

    public static void install(@NonNull Context appContext) {
        final Context ctx = appContext.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                String report = buildReport(ctx, thread, throwable);
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                long now = System.currentTimeMillis();
                long last = prefs.getLong(KEY_LAST_CRASH_TIME, 0L);
                prefs.edit()
                        .putString(KEY_CRASH_LOG, report)
                        .putLong(KEY_LAST_CRASH_TIME, now)
                        .commit();

                // Guard against tight crash loops launching the crash screen repeatedly within 1.5s.
                if (now - last > 1500L) {
                    Intent crashIntent = new Intent(ctx, MajaCrashActivity.class);
                    crashIntent.putExtra(MajaCrashActivity.EXTRA_CRASH_LOG, report);
                    crashIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    ctx.startActivity(crashIntent);
                    Process.killProcess(Process.myPid());
                    System.exit(1);
                    return;
                }
            } catch (Throwable ignored) {
            }
            if (prev != null) {
                prev.uncaughtException(thread, throwable);
            }
        });
    }

    public static String readPendingLog(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CRASH_LOG, null);
    }

    public static void clearPendingLog(@NonNull Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CRASH_LOG).apply();
    }

    public static void showPendingCrashDialogIfAny(@NonNull Activity activity) {
        String log = readPendingLog(activity);
        if (log == null || log.trim().isEmpty()) {
            return;
        }
        Intent intent = new Intent(activity, MajaCrashActivity.class);
        intent.putExtra(MajaCrashActivity.EXTRA_CRASH_LOG, log);
        activity.startActivity(intent);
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
