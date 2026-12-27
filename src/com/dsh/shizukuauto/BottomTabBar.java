package com.dsh.shizukuauto;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

/** 底栏：整幅底色 + 顶边发丝线 + 滑动指示线 + 图标文字，全在 onDraw 绘制。 */
final class BottomTabBar extends FrameLayout {
    interface OnTabSelected { void onTabSelected(int index); }
    private final int[] icons;
    private final String[] labels;
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final OnTabSelected cb;
    private final Bitmap[] bmp;
    private int accent, ink, muted, bg, line, navInset, selected = -1;
    private float ix, tx;
    private ValueAnimator slide;

    BottomTabBar(Context c, int[] res, String[] names, int accent, int a2, int ai,
                 int bg, int ink, int muted, OnTabSelected cb) {
        super(c);
        this.icons = res; this.labels = names; this.cb = cb;
        this.accent = accent; this.ink = ink; this.muted = muted;
        this.bg = bg; this.line = bg; this.mark.setColor(accent);
        d = c.getResources().getDisplayMetrics().density;
        bmp = new Bitmap[res.length];
        for (int i = 0; i < res.length; i++) bmp[i] = bitmap(c, res[i], muted);
        setWillNotDraw(false);
        setFocusable(true);
        setClickable(true);
    }

    private Bitmap bitmap(Context c, int res, int color) {
        Drawable dr = c.getResources().getDrawable(res);
        dr.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        int s = Math.round(23 * d);
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        dr.setBounds(0, 0, s, s);
        dr.draw(new Canvas(b));
        return b;
    }

    int getSelectedIndex() { return selected; }
    void setLineColor(int c) { line = c; invalidate(); }
    void setNavInset(int px) { navInset = px; requestLayout(); }
    void recolor(int accent, int muted, int bg, int[] res) {
        this.accent = accent; this.muted = muted; this.bg = bg;
        this.mark.setColor(accent);
        for (int i = 0; i < res.length; i++) bmp[i] = bitmap(getContext(), res[i], muted);
        invalidate();
    }

    @Override protected void onMeasure(int ws, int hs) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(ws), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.round(62 * d) + navInset, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        super.onLayout(ch, l, t, r, b);
        if (ix == 0f && tx == 0f) { ix = tx = center(Math.max(0, selected)); }
    }

    private float center(int i) {
        return getWidth() * (i + 0.5f) / icons.length;
    }

    boolean handleArrow(int key) {
        int step = key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1
                : key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        if (step == 0) return false;
        select((Math.max(0, selected) + step + icons.length) % icons.length, true);
        return true;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        return e.getAction() == KeyEvent.ACTION_DOWN && handleArrow(e.getKeyCode())
                || super.dispatchKeyEvent(e);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) {
            int idx = Math.min(icons.length - 1, Math.max(0, (int) (e.getX() / getWidth() * icons.length)));
            if (e.getY() >= getHeight() - navInset - 62 * d) select(idx, true);
        }
        return true;
    }

    void select(int index, boolean fromUser) {
        if (index < 0 || index >= icons.length) return;
        if (index == selected && fromUser) { if (cb != null) cb.onTabSelected(index); return; }
        selected = index;
        boolean reduce = android.provider.Settings.Global.getFloat(
                getContext().getContentResolver(),
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        tx = center(index);
        if (reduce || getWidth() == 0) { ix = tx; invalidate(); }
        else {
            if (slide != null) slide.cancel();
            slide = ValueAnimator.ofFloat(ix, tx);
            slide.setDuration(260L);
            slide.setInterpolator(new DecelerateInterpolator(1.8f));
            slide.addUpdateListener(a -> { ix = (Float) a.getAnimatedValue(); invalidate(); });
            slide.start();
        }
        if (fromUser && cb != null) cb.onTabSelected(index);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), bar = h - navInset;
        p.setColor(bg); c.drawRect(0, 0, w, h, p);
        p.setColor(line); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d));
        c.drawLine(0, .5f, w, .5f, p);
        p.setStyle(Paint.Style.FILL);
        float iw = 26 * d, ih = 2 * d;
        c.drawRoundRect(ix - iw / 2, 0, ix + iw / 2, ih, ih / 2, ih / 2, mark);
        for (int i = 0; i < icons.length; i++) {
            boolean sel = i == selected;
            float cx = center(i);
            Bitmap b = bmp[i];
            c.drawBitmap(b, cx - b.getWidth() / 2f, bar - 62 * d + 11 * d - (sel ? 1.5f * d : 0), p);
            p.setColor(sel ? accent : ink);
            p.setTextSize(11 * d);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif", sel ? Typeface.BOLD : Typeface.NORMAL));
            c.drawText(labels[i], cx, bar - 9 * d, p);
        }
    }
}
