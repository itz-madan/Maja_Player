package com.khepilabs.khepitube.mobile.ui.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewOutlineProvider;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.khepilabs.khepitube.mobile.ui.common.AccentCard;

/**
 * MEETUBE(settings cards): each run of rows between headers sits on the You page's glass card
 * ({@link AccentCard}: a faint fill, an accent glow, a hairline warming to the accent). Headers,
 * notes, dividers and custom views break a run (unless carded); the rows are inset into the card and the first and
 * last clip their press ripple to its rounded corners.
 */
final class SettingsCards extends RecyclerView.ItemDecoration {
    private final android.content.Context mContext;
    private AccentCard mCard;
    private int mStyle;
    private final int mMargin;
    private final int mPad;
    private final float mRowCorner;
    private final Rect mBox = new Rect();

    SettingsCards(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        mContext = context;
        mCard = new AccentCard(context);
        mStyle = AccentCard.style(context);
        mMargin = Math.round(14 * density);
        mPad = Math.round(6 * density);
        mRowCorner = 20 * density;
    }

    private static boolean carded(RecyclerView.Adapter<?> adapter, int position) {
        if (position < 0 || position >= adapter.getItemCount()) {
            return false;
        }
        int kind = adapter.getItemViewType(position);
        return kind == SettingsRow.KIND_LINK || kind == SettingsRow.KIND_SWITCH || kind == SettingsRow.KIND_CHOICE
                || kind == SettingsRow.KIND_CUSTOM_CARDED;
    }

    @Override
    public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent,
            @NonNull RecyclerView.State state) {
        out.set(0, 0, 0, 0);
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        RecyclerView.Adapter<?> adapter = parent.getAdapter();
        if (adapter == null) {
            return;
        }
        float d = mContext.getResources().getDisplayMetrics().density;
        float radius = 22f * d;
        android.graphics.Paint fillPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(androidx.core.content.ContextCompat.getColor(mContext, com.khepilabs.khepitube.tv.R.color.maja_panel));
        android.graphics.Paint strokePaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(android.graphics.Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1f * d);
        strokePaint.setColor(androidx.core.content.ContextCompat.getColor(mContext, com.khepilabs.khepitube.tv.R.color.maja_hairline));
        android.graphics.Paint dividerPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(androidx.core.content.ContextCompat.getColor(mContext, com.khepilabs.khepitube.tv.R.color.maja_hairline));
        dividerPaint.setStrokeWidth(1f * d);

        int count = parent.getChildCount();
        int i = 0;
        while (i < count) {
            View first = parent.getChildAt(i);
            int pos = parent.getChildAdapterPosition(first);
            if (!carded(adapter, pos)) {
                i++;
                continue;
            }
            int j = i;
            View last = first;
            while (j + 1 < count) {
                View next = parent.getChildAt(j + 1);
                int nextPos = parent.getChildAdapterPosition(next);
                if (!carded(adapter, nextPos)) {
                    break;
                }
                last = next;
                j++;
            }
            android.graphics.RectF box = new android.graphics.RectF(
                    mMargin,
                    first.getTop(),
                    parent.getWidth() - mMargin,
                    last.getBottom());
            canvas.drawRoundRect(box, radius, radius, fillPaint);
            canvas.drawRoundRect(box, radius, radius, strokePaint);
            for (int k = i; k < j; k++) {
                View row = parent.getChildAt(k);
                float y = row.getBottom();
                canvas.drawLine(mMargin + 16f * d, y, parent.getWidth() - mMargin - 16f * d, y, dividerPaint);
            }
            i = j + 1;
        }
    }
}
