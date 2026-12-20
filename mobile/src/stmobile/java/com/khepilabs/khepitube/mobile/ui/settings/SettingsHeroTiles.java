package com.khepilabs.khepitube.mobile.ui.settings;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;

import com.khepilabs.khepitube.tv.R;

import java.util.List;

/**
 * Promotes the top two SettingsRows of a Settings page into a 2-column glowing
 * purple & teal Liquid Glass hero card pair (matching the MAJA Settings/General/Downloads design).
 */
public final class SettingsHeroTiles {
    private SettingsHeroTiles() {
    }

    public static View buildGlowingCard(Context ctx, CharSequence title, CharSequence subtitle,
                                        @DrawableRes int iconRes, boolean purple, View.OnClickListener onClick) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        int p = Math.round(14 * d);
        card.setPadding(p, Math.round(16 * d), p, Math.round(14 * d));
        card.setMinimumHeight(Math.round(120 * d));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                purple ? new int[]{0xFF392859, 0xFF201A30} : new int[]{0xFF164340, 0xFF102326});
        bg.setCornerRadius(21 * d);
        bg.setStroke(Math.round(1f * d), androidx.core.content.ContextCompat.getColor(ctx, R.color.maja_hairline));
        card.setBackground(bg);

        android.widget.FrameLayout iconStage = new android.widget.FrameLayout(ctx);
        int stageSize = Math.round(52 * d);

        // Clean tinted disc + icon (matching MAJA Settings & Library cards)
        ImageView iv = new ImageView(ctx);
        int iconBox = Math.round(48 * d);
        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(purple ? 0x26C5ACFF : 0x2679E7CE);
        iv.setBackground(badge);
        int iconPad = Math.round(12 * d);
        iv.setPadding(iconPad, iconPad, iconPad, iconPad);
        iv.setImageResource(iconRes);
        iv.setImageTintList(ColorStateList.valueOf(purple ? 0xFFC5ACFF : 0xFF79E7CE));
        android.widget.FrameLayout.LayoutParams ivLp = new android.widget.FrameLayout.LayoutParams(iconBox, iconBox);
        ivLp.gravity = Gravity.CENTER;
        iconStage.addView(iv, ivLp);

        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(stageSize, stageSize);
        stageLp.bottomMargin = Math.round(8 * d);
        card.addView(iconStage, stageLp);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setMaxLines(1);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvTitle.setGravity(Gravity.CENTER);
        card.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setTextColor(0xFFB4B9C6);
        tvSub.setTextSize(11.5f);
        tvSub.setMaxLines(1);
        tvSub.setEllipsize(TextUtils.TruncateAt.END);
        tvSub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = Math.round(2 * d);
        if (subtitle != null && subtitle.length() > 0) {
            tvSub.setText(subtitle);
            tvSub.setVisibility(View.VISIBLE);
        } else {
            tvSub.setVisibility(View.GONE);
        }
        card.addView(tvSub, subLp);

        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(onClick);
        return card;
    }

    static void promoteTopTwo(@NonNull List<SettingsRow> rows, @DrawableRes int leftIcon, @DrawableRes int rightIcon) {
        int index = 0;
        while (index < rows.size() && rows.get(index).kind == SettingsRow.KIND_NOTE) {
            index++;
        }
        if (index + 1 >= rows.size()) {
            return;
        }
        SettingsRow first = rows.get(index);
        SettingsRow second = rows.get(index + 1);
        if (!isPromotable(first) || !isPromotable(second)) {
            return;
        }
        rows.remove(index);
        rows.remove(index);
        String titleKey = String.valueOf(first.title) + "|" + String.valueOf(second.title);
        rows.add(index, SettingsRow.custom(titleKey, (parent, page) ->
                buildPairView(parent, page, first, leftIcon, second, rightIcon)));
    }

    private static boolean isPromotable(SettingsRow row) {
        return row.kind == SettingsRow.KIND_LINK
                || row.kind == SettingsRow.KIND_SWITCH
                || row.kind == SettingsRow.KIND_CHOICE;
    }

    private static View buildPairView(ViewGroup parent, SettingsAdapter.Listener page,
                                      SettingsRow left, @DrawableRes int leftIcon,
                                      SettingsRow right, @DrawableRes int rightIcon) {
        Context ctx = parent.getContext();
        float d = ctx.getResources().getDisplayMetrics().density;

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.HORIZONTAL);
        int hPad = Math.round(14 * d);
        int vPad = Math.round(8 * d);
        container.setPadding(hPad, vPad, hPad, vPad);

        View leftCard = buildHeroCard(ctx, page, left, leftIcon, true, d);
        View rightCard = buildHeroCard(ctx, page, right, rightIcon, false, d);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp1.setMarginEnd(Math.round(6 * d));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp2.setMarginStart(Math.round(6 * d));

        container.addView(leftCard, lp1);
        container.addView(rightCard, lp2);
        return container;
    }

    private static View buildHeroCard(Context ctx, SettingsAdapter.Listener page, SettingsRow row,
                                      @DrawableRes int iconRes, boolean purple, float d) {
        int resolvedIcon = iconRes != 0 ? iconRes : (row.icon != 0 ? row.icon : R.drawable.ic_settings_general);
        View card = buildGlowingCard(ctx, row.title, null, resolvedIcon, purple, null);
        TextView tvSub = (TextView) ((LinearLayout) card).getChildAt(2);
        bindHeroSummary(row, tvSub);
        card.setOnClickListener(v -> {
            if (row.kind == SettingsRow.KIND_SWITCH && row.checked != null && row.toggle != null) {
                boolean next = !row.checked.getAsBoolean();
                row.toggle.set(next);
                bindHeroSummary(row, tvSub);
            }
            page.onRowClicked(row);
        });
        return card;
    }

    private static void bindHeroSummary(SettingsRow row, TextView tvSub) {
        if (row.kind == SettingsRow.KIND_SWITCH && row.checked != null) {
            tvSub.setText(row.checked.getAsBoolean() ? "On" : "Off");
            tvSub.setVisibility(View.VISIBLE);
            return;
        }
        CharSequence sub = row.summaryText();
        if (sub != null && sub.length() > 0) {
            tvSub.setText(sub);
            tvSub.setVisibility(View.VISIBLE);
        } else {
            tvSub.setVisibility(View.GONE);
        }
    }
}
