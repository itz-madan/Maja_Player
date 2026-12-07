package com.khepilabs.khepitube.mobile.ui.about;

import android.app.Activity;
import android.content.Context;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.util.Log;

import com.khepilabs.khepitube.common.app.models.playback.ui.OptionItem;
import com.khepilabs.khepitube.common.app.models.playback.ui.UiOptionItem;
import com.khepilabs.khepitube.common.utils.Utils;
import com.khepilabs.khepitube.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The two rows at the end of Settings > About that help others find the app: "Star NewTube on
 * GitHub" (opens the repository) and "Share NewTube" (the system share sheet with one line and
 * the site link). They only act when tapped: no prompt, badge or counter anywhere else.
 */
public final class AboutShareRows {
    private static final String TAG = AboutShareRows.class.getSimpleName();

    private AboutShareRows() {
    }

    public static List<OptionItem> create(Context context) {
        List<OptionItem> rows = new ArrayList<>();

        rows.add(UiOptionItem.from(
                context.getString(R.string.mobile_about_star),
                context.getString(R.string.mobile_about_star_desc),
                option -> star(context)));

        rows.add(UiOptionItem.from(
                context.getString(R.string.mobile_about_share),
                context.getString(R.string.mobile_about_share_desc),
                option -> share(context)));

        return rows;
    }

    /** The repository on GitHub, where the star button is. */
    public static void star(Context context) {
        Utils.openLinkExt(context, context.getString(R.string.mobile_about_repo_url));
    }

    public static void share(Context context) {
        String shareText = "Check out MAJA — Ad-free Video, Music & Local Media Player!\n"
                + "Download latest release: " + context.getString(R.string.mobile_about_site_url) + "/releases";
        Intent send = new Intent(Intent.ACTION_SEND);
        try {
            java.io.File apkSrc = new java.io.File(context.getApplicationInfo().sourceDir);
            java.io.File shareDir = new java.io.File(context.getCacheDir(), "shared_apk");
            if (!shareDir.exists()) shareDir.mkdirs();
            String ver = com.liskovsoft.sharedutils.helpers.AppInfoHelpers.getAppVersionName(context);
            java.io.File apkCopy = new java.io.File(shareDir, "MAJA_" + (ver != null ? ver : "app") + ".apk");
            if (!apkCopy.exists() || apkCopy.length() != apkSrc.length()) {
                try (java.io.InputStream in = new java.io.FileInputStream(apkSrc);
                     java.io.OutputStream out = new java.io.FileOutputStream(apkCopy)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    context, context.getPackageName() + ".update_provider", apkCopy);
            send.setType("application/vnd.android.package-archive")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, shareText)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Throwable t) {
            send.setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, shareText);
        }

        Intent chooser = Intent.createChooser(send, context.getString(R.string.mobile_about_share));
        chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, ownTextTargets(context, send));
        if (!(context instanceof Activity)) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }

        try {
            context.startActivity(chooser);
        } catch (Exception e) {
            Log.e(TAG, "Share sheet failed: " + e.getMessage());
        }
    }

    /** NewTube itself accepts shared text (search); sharing the app into itself makes no sense. */
    private static ComponentName[] ownTextTargets(Context context, Intent send) {
        List<ComponentName> own = new ArrayList<>();
        try {
            for (ResolveInfo info : context.getPackageManager().queryIntentActivities(send, 0)) {
                if (info.activityInfo != null && context.getPackageName().equals(info.activityInfo.packageName)) {
                    own.add(new ComponentName(info.activityInfo.packageName, info.activityInfo.name));
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Couldn't list own share targets: " + e.getMessage());
        }
        return own.toArray(new ComponentName[0]);
    }
}
