package com.khepilabs.khepitube.mobile.ui.common;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Floating curved Liquid Glass navigation bar modeled on MAJA-Player.html dock(x):
 * - Frosted glass bar with dynamic cubic-bezier notched dip carved under the selected tab.
 * - Elevated 48dp glass orb lifting -32dp out of the notch with a glowing #FFF483 active icon.
 * - 490ms damped spring animation with subtle squash-and-stretch on tab switch.
 */
public class MajaCurvedNavView extends View {
    public static final float BAR_HEIGHT_DP = 64f;
    public static final float ORB_HEADROOM_DP = 36f;
    public static final float ORB_SIZE_DP = 48f;
    public static final float ORB_LIFT_DP = 32f;
    public static final float NOTCH_DEPTH_DP = 29f;
    public static final float CORNER_DP = 20f;
    private static final long SPRING_DURATION_MS = 490L;

    public static final class TabItem {
        public final int id;
        public final String label;
        @Nullable public final Drawable icon;

        public TabItem(int id, String label, @Nullable Drawable icon) {
            this.id = id;
            this.label = label != null ? label : "";
            this.icon = icon != null ? DrawableCompat.wrap(icon.mutate()) : null;
        }
    }

    public interface OnTabClickListener {
        void onTabClick(int itemId, int index, boolean isReselect);
    }

    public interface OnTabLongClickListener {
        boolean onTabLongClick(int itemId, int index, View anchor);
    }

    private final float mDp;
    private final List<TabItem> mTabs = new ArrayList<>();
    private int mSelectedIndex = 0;
    private int mPrevIndex = -1;
    private float mAnimProgress = 1f;
    @Nullable private ValueAnimator mAnimator;
    @Nullable private OnTabClickListener mListener;
    @Nullable private OnTabLongClickListener mLongListener;

    private final Path mNotchPath = new Path();
    private final Paint mBarFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBarShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRimStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOrbShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOrbBase = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOrbSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOrbRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOrbGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mTempRect = new RectF();

    private boolean mIsLightMode = false;
    private int mCachedW = -1;
    private int mCachedH = -1;

    private int mTouchDownIndex = -1;
    private long mTouchDownTime = 0L;
    private boolean mLongClickFired = false;
    private final Runnable mLongClickRunnable = () -> {
        if (mTouchDownIndex >= 0 && mTouchDownIndex < mTabs.size() && mLongListener != null) {
            mLongClickFired = true;
            TabItem tab = mTabs.get(mTouchDownIndex);
            mLongListener.onTabLongClick(tab.id, mTouchDownIndex, this);
        }
    };

    public MajaCurvedNavView(Context context) {
        this(context, null);
    }

    public MajaCurvedNavView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public MajaCurvedNavView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mDp = getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        initPaints();
    }

    private void initPaints() {
        mBarFill.setStyle(Paint.Style.FILL);

        mBarShadow.setStyle(Paint.Style.FILL);
        mBarShadow.setColor(0x5504051C);
        mBarShadow.setShadowLayer(14f * mDp, 0f, 6f * mDp, 0x6604051C);

        mRimStroke.setStyle(Paint.Style.STROKE);
        mRimStroke.setStrokeWidth(1.1f * mDp);
        mRimStroke.setColor(0x68FFFFFF);

        mOrbShadow.setStyle(Paint.Style.FILL);
        mOrbShadow.setColor(0xC9202128);
        mOrbShadow.setShadowLayer(12f * mDp, 0f, 4f * mDp, 0x8004051C);

        mOrbBase.setStyle(Paint.Style.FILL);
        mOrbBase.setColor(0xC9202128);

        mOrbSheen.setStyle(Paint.Style.FILL);

        mOrbRim.setStyle(Paint.Style.STROKE);
        mOrbRim.setStrokeWidth(1.0f * mDp);
        mOrbRim.setColor(0x70FFFFFF);

        mOrbGlow.setStyle(Paint.Style.FILL);
        mOrbGlow.setColor(0x33FFEA65);
        mOrbGlow.setShadowLayer(10f * mDp, 0f, 0f, 0x66FFEA65);

        mLabelPaint.setTextAlign(Paint.Align.CENTER);
        mLabelPaint.setTextSize(10f * getResources().getDisplayMetrics().scaledDensity);
        mLabelPaint.setColor(0xFFEEEEF2);
    }

    public void setLightMode(boolean light) {
        if (mIsLightMode == light) {
            return;
        }
        mIsLightMode = light;
        mCachedW = -1;
        invalidate();
    }

    public void setOnTabClickListener(@Nullable OnTabClickListener listener) {
        mListener = listener;
    }

    public void setOnTabLongClickListener(@Nullable OnTabLongClickListener listener) {
        mLongListener = listener;
    }

    public void setTabs(@NonNull List<TabItem> tabs, int selectedItemId) {
        mTabs.clear();
        mTabs.addAll(tabs);
        int newIndex = indexOfId(selectedItemId);
        if (newIndex < 0) {
            newIndex = 0;
        }
        mSelectedIndex = newIndex;
        mPrevIndex = -1;
        mAnimProgress = 1f;
        invalidate();
    }

    public void setSelectedItemId(int itemId, boolean animate) {
        int newIndex = indexOfId(itemId);
        if (newIndex < 0 || newIndex == mSelectedIndex) {
            return;
        }
        mPrevIndex = mSelectedIndex;
        mSelectedIndex = newIndex;
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        if (animate && mPrevIndex >= 0 && isLaidOut()) {
            mAnimator = ValueAnimator.ofFloat(0f, 1f);
            mAnimator.setDuration(SPRING_DURATION_MS);
            mAnimator.setInterpolator(new LinearInterpolator());
            mAnimator.addUpdateListener(a -> {
                mAnimProgress = (float) a.getAnimatedValue();
                invalidate();
            });
            mAnimator.start();
        } else {
            mAnimProgress = 1f;
            invalidate();
        }
    }

    public int getSelectedIndex() {
        return mSelectedIndex;
    }

    public int getTabCount() {
        return mTabs.size();
    }

    private int indexOfId(int id) {
        for (int i = 0; i < mTabs.size(); i++) {
            if (mTabs.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    private static float springCurve(float t) {
        return (float) (1.0 - Math.exp(-7.0 * t) * (Math.cos(9.0 * t) + 0.78 * Math.sin(9.0 * t)));
    }

    private void ensureShaders(int w, int h) {
        if (mCachedW == w && mCachedH == h) {
            return;
        }
        mCachedW = w;
        mCachedH = h;
        float topY = ORB_HEADROOM_DP * mDp;
        float barH = BAR_HEIGHT_DP * mDp;
        if (mIsLightMode) {
            mBarFill.setShader(new LinearGradient(
                    0f, topY, w * 0.85f, topY + barH,
                    new int[]{0xE8FFFFFF, 0xDCEEF1FA, 0xE5F4F6FD},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP));
            mRimStroke.setColor(0x90FFFFFF);
            mOrbBase.setColor(0xE8FFFFFF);
            mOrbShadow.setColor(0xE8FFFFFF);
            mOrbShadow.setShadowLayer(10f * mDp, 0f, 4f * mDp, 0x30344476);
            mOrbRim.setColor(0xCCFFFFFF);
            mLabelPaint.setColor(0xFF424760);
        } else {
            mBarFill.setShader(new LinearGradient(
                    0f, topY, w * 0.85f, topY + barH,
                    new int[]{0xCA52535C, 0xD916161E, 0xCD333440},
                    new float[]{0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP));
            mRimStroke.setColor(0x68FFFFFF);
            mOrbBase.setColor(0xC9202128);
            mOrbShadow.setColor(0xC9202128);
            mOrbShadow.setShadowLayer(12f * mDp, 0f, 4f * mDp, 0x8004051C);
            mOrbRim.setColor(0x70FFFFFF);
            mLabelPaint.setColor(0xFFEEEEF2);
        }
        float orbR = (ORB_SIZE_DP * mDp) / 2f;
        mOrbSheen.setShader(new LinearGradient(
                -orbR, -orbR, orbR, orbR,
                new int[]{0x36FFFFFF, 0x04FFFFFF, 0x20FFFFFF},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
    }

    private void buildNotchPath(float w, float topY, float barH, float a, float b) {
        mNotchPath.reset();
        int n = Math.max(1, mTabs.size());
        float pad = 1f * mDp;
        float corner = CORNER_DP * mDp;
        float left = pad;
        float right = w - pad;
        float top = topY + pad;
        float bottom = topY + barH - pad;

        mNotchPath.moveTo(left, top + corner);
        mNotchPath.quadTo(left, top, left + corner, top);

        float r = Math.min(36f * mDp, (w / (n * 2f)) - 3f * mDp);
        for (int i = 0; i < n; i++) {
            float c = w * (i + 0.5f) / n;
            float depth = NOTCH_DEPTH_DP * mDp * (
                    (i == mPrevIndex ? a : 0f) +
                    (i == mSelectedIndex ? b : 0f));
            mNotchPath.lineTo(c - r, top);
            mNotchPath.cubicTo(
                    c - r * 0.55f, top,
                    c - r * 0.73f, top + depth,
                    c, top + depth);
            mNotchPath.cubicTo(
                    c + r * 0.73f, top + depth,
                    c + r * 0.55f, top,
                    c + r, top);
        }

        mNotchPath.lineTo(right - corner, top);
        mNotchPath.quadTo(right, top, right, top + corner);
        mNotchPath.lineTo(right, bottom - corner);
        mNotchPath.quadTo(right, bottom, right - corner, bottom);
        mNotchPath.lineTo(left + corner, bottom);
        mNotchPath.quadTo(left, bottom, left, bottom - corner);
        mNotchPath.close();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round((BAR_HEIGHT_DP + ORB_HEADROOM_DP) * mDp);
        int w = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(w, resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        int count = mTabs.size();
        if (count == 0) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        ensureShaders(w, h);

        float topY = ORB_HEADROOM_DP * mDp;
        float barH = BAR_HEIGHT_DP * mDp;
        float t = mAnimProgress;
        boolean moving = mPrevIndex >= 0 && mPrevIndex != mSelectedIndex && t < 1f;
        float a = moving ? Math.max(0f, 1f - springCurve(t * 1.28f)) : 0f;
        float b = moving ? springCurve(t) : 1f;
        float stretch = moving ? (float) Math.sin(Math.PI * Math.min(1f, t * 2.4f)) : 0f;

        buildNotchPath(w, topY, barH, a, b);
        canvas.drawPath(mNotchPath, mBarShadow);
        canvas.drawPath(mNotchPath, mBarFill);
        canvas.drawPath(mNotchPath, mRimStroke);

        float orbR = (ORB_SIZE_DP * mDp) / 2f;
        float baseCenterY = topY + (barH / 2f);
        float iconSize = 24f * mDp;
        int activeIconColor = mIsLightMode ? 0xFF6740BA : 0xFFFFF483;
        int inactiveIconColor = mIsLightMode ? 0xFF424760 : 0xFFEEEEF2;

        for (int i = 0; i < count; i++) {
            TabItem tab = mTabs.get(i);
            float cx = w * (i + 0.5f) / count;
            float liftFactor;
            if (i == mSelectedIndex) {
                liftFactor = b;
            } else if (moving && i == mPrevIndex) {
                liftFactor = a;
            } else {
                liftFactor = 0f;
            }

            if (liftFactor > 0.02f) {
                float orbCy = baseCenterY - (ORB_LIFT_DP * mDp * liftFactor);
                float sx = 1f - 0.10f * stretch;
                float sy = 1f + 0.13f * stretch;
                canvas.save();
                canvas.translate(cx, orbCy);
                canvas.scale(sx, sy);

                if (i == mSelectedIndex && !mIsLightMode) {
                    canvas.drawCircle(0f, 0f, orbR * 0.72f, mOrbGlow);
                }
                canvas.drawCircle(0f, 0f, orbR, mOrbShadow);
                canvas.drawCircle(0f, 0f, orbR, mOrbBase);
                canvas.drawCircle(0f, 0f, orbR, mOrbSheen);
                canvas.drawCircle(0f, 0f, orbR - (0.5f * mDp), mOrbRim);

                if (tab.icon != null) {
                    int half = Math.round(iconSize / 2f);
                    tab.icon.setBounds(-half, -half, half, half);
                    tab.icon.setColorFilter(new PorterDuffColorFilter(
                            i == mSelectedIndex ? activeIconColor : inactiveIconColor,
                            PorterDuff.Mode.SRC_IN));
                    tab.icon.draw(canvas);
                }
                canvas.restore();
            } else {
                float iconCy = baseCenterY;
                if (tab.icon != null) {
                    int half = Math.round(iconSize / 2f);
                    tab.icon.setBounds(
                            Math.round(cx - half),
                            Math.round(iconCy - half),
                            Math.round(cx + half),
                            Math.round(iconCy + half));
                    tab.icon.setColorFilter(new PorterDuffColorFilter(
                            inactiveIconColor, PorterDuff.Mode.SRC_IN));
                    tab.icon.draw(canvas);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int count = mTabs.size();
        if (count == 0) {
            return false;
        }
        float topY = ORB_HEADROOM_DP * mDp;
        int idx = Math.max(0, Math.min(count - 1, (int) (event.getX() / Math.max(1f, getWidth() / (float) count))));

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Let touches in the empty headroom above non-selected tabs pass through!
                if (event.getY() < topY - 4f * mDp && idx != mSelectedIndex) {
                    return false;
                }
                mTouchDownIndex = idx;
                mTouchDownTime = event.getEventTime();
                mLongClickFired = false;
                removeCallbacks(mLongClickRunnable);
                postDelayed(mLongClickRunnable, 500L);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (idx != mTouchDownIndex) {
                    removeCallbacks(mLongClickRunnable);
                }
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(mLongClickRunnable);
                if (!mLongClickFired && mTouchDownIndex >= 0 && mTouchDownIndex < count) {
                    TabItem tab = mTabs.get(mTouchDownIndex);
                    boolean reselect = (mTouchDownIndex == mSelectedIndex);
                    if (!reselect) {
                        setSelectedItemId(tab.id, true);
                    }
                    if (mListener != null) {
                        mListener.onTabClick(tab.id, mTouchDownIndex, reselect);
                    }
                }
                mTouchDownIndex = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(mLongClickRunnable);
                mTouchDownIndex = -1;
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(mLongClickRunnable);
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        super.onDetachedFromWindow();
    }
}
