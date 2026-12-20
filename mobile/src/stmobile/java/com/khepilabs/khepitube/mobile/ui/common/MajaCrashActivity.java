package com.khepilabs.khepitube.mobile.ui.common;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

/**
 * Full-screen Flow/GitHub-style crash report screen running in an isolated ":crash" process,
 * so even a startup crash shows the stack trace with Copy Log, Report on GitHub, and Restart App.
 */
public class MajaCrashActivity extends Activity {
    public static final String EXTRA_CRASH_LOG = "maja_crash_log";
    private static final String GITHUB_ISSUES_URL = "https://github.com/itz-madan/Maja_Player/issues/new";

    private String mLog = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String extra = getIntent() != null ? getIntent().getStringExtra(EXTRA_CRASH_LOG) : null;
        if (extra == null || extra.trim().isEmpty()) {
            extra = MajaCrashReporter.readPendingLog(this);
        }
        mLog = extra != null && !extra.trim().isEmpty() ? extra : "No crash log captured.";
        MajaCrashReporter.clearPendingLog(this);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(0xFF08080D);
            getWindow().setNavigationBarColor(0xFF08080D);
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = Math.round(20 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF08080D);
        root.setPadding(pad, Math.round(36 * d), pad, Math.round(24 * d));

        // Badge
        TextView badge = new TextView(this);
        badge.setText("CRASH REPORT");
        badge.setTextSize(11f);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setLetterSpacing(0.14f);
        badge.setTextColor(0xFFFF6B6B);
        badge.setPadding(Math.round(12 * d), Math.round(5 * d), Math.round(12 * d), Math.round(5 * d));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(14 * d);
        badgeBg.setColor(0x26FF6B6B);
        badgeBg.setStroke(Math.round(1 * d), 0x4DFF6B6B);
        badge.setBackground(badgeBg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = Math.round(14 * d);
        root.addView(badge, blp);

        // Title
        TextView title = new TextView(this);
        title.setText("MAJA ran into a problem");
        title.setTextSize(24f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFFFAF9FF);
        root.addView(title);

        // Subtitle
        TextView subtitle = new TextView(this);
        subtitle.setText("Something unexpected happened. You can report this crash log on GitHub, copy it, or restart the app.");
        subtitle.setTextSize(13.5f);
        subtitle.setTextColor(0xFFA7A4B8);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Math.round(6 * d);
        slp.bottomMargin = Math.round(16 * d);
        root.addView(subtitle, slp);

        // Log card (#17171F panel, 22dp corners, scrollable both ways)
        LinearLayout logCard = new LinearLayout(this);
        logCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(20 * d);
        cardBg.setColor(0xFF17171F);
        cardBg.setStroke(Math.round(1 * d), 0x1AFFFFFF);
        logCard.setBackground(cardBg);
        int innerPad = Math.round(14 * d);
        logCard.setPadding(innerPad, innerPad, innerPad, innerPad);

        ScrollView vScroll = new ScrollView(this);
        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        TextView logView = new TextView(this);
        logView.setText(mLog);
        logView.setTextSize(11.5f);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextColor(0xFFE5E7EB);
        logView.setTextIsSelectable(true);
        hScroll.addView(logView);
        vScroll.addView(hScroll);
        logCard.addView(vScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        clp.bottomMargin = Math.round(16 * d);
        root.addView(logCard, clp);

        // Primary CTA: Report on GitHub (#C5ACFF pill)
        TextView btnGitHub = buildButton("Report on GitHub", 0xFFC5ACFF, 0xFF160F25, 0, d);
        btnGitHub.setOnClickListener(v -> reportOnGitHub());
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.bottomMargin = Math.round(10 * d);
        root.addView(btnGitHub, glp);

        // Secondary row: Copy Log + Restart App
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView btnCopy = buildButton("Copy Log", 0xFF1C1B27, 0xFFFAF9FF, 0x26FFFFFF, d);
        btnCopy.setOnClickListener(v -> copyLog());
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        copyLp.setMarginEnd(Math.round(6 * d));
        row.addView(btnCopy, copyLp);

        TextView btnRestart = buildButton("Restart App", 0xFF79E7CE, 0xFF11332B, 0, d);
        btnRestart.setOnClickListener(v -> restartApp());
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        resLp.setMarginStart(Math.round(6 * d));
        row.addView(btnRestart, resLp);

        root.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private TextView buildButton(String label, int bgColor, int textColor, int strokeColor, float d) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(15f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(textColor);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Math.round(16 * d), Math.round(13 * d), Math.round(16 * d), Math.round(13 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24 * d);
        bg.setColor(bgColor);
        if (strokeColor != 0) {
            bg.setStroke(Math.round(1 * d), strokeColor);
        }
        tv.setBackground(bg);
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    private void copyLog() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("MAJA Crash Log", mLog));
            }
            Toast.makeText(this, "Crash log copied", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void reportOnGitHub() {
        copyLog();
        String snippet = mLog.length() > 1600 ? mLog.substring(0, 1600) + "\n...(truncated)" : mLog;
        Uri uri = Uri.parse(GITHUB_ISSUES_URL).buildUpon()
                .appendQueryParameter("title", "App Crash Report")
                .appendQueryParameter("body", "```\n" + snippet + "\n```")
                .build();
        try {
            Intent open = new Intent(Intent.ACTION_VIEW, uri);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(open);
        } catch (Throwable t) {
            Toast.makeText(this, "Could not open browser. Log copied!", Toast.LENGTH_SHORT).show();
        }
    }

    private void restartApp() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(launch);
            }
        } catch (Throwable ignored) {
        }
        finish();
        android.os.Process.killProcess(android.os.Process.myPid());
    }
}
