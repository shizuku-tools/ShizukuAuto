package com.dsh.shizukuauto;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

/** 42 段信号格进度条：静止时按进度填充，运行时亮块扫过。 */
public final class SmoothProgressView extends View {
    private static final int COUNT = 42;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress, phase;
    private boolean moving;
    private ValueAnimator fillAnim, moveAnim;

    public SmoothProgressView(Context c) {
        super(c);
        track.setColor(0xFF252D29);
        fill.setColor(0xFFFF6B2C);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setColors(int t, int f) {
        track.setColor(t);
        fill.setColor(f);
        invalidate();
    }

    private void cancelFill() {
        if (fillAnim != null) fillAnim.cancel();
        fillAnim = null;
    }

    public void setProgressImmediate(float v) {
        cancelFill();
        progress = Math.max(0f, Math.min(1f, v));
        invalidate();
    }

    public void setProgressSmooth(float v) {
        cancelFill();
        float target = Math.max(0f, Math.min(1f, v));
        fillAnim = ValueAnimator.ofFloat(progress, target);
        fillAnim.setDuration(420L);
        fillAnim.setInterpolator(new DecelerateInterpolator());
        fillAnim.addUpdateListener(a -> {
            progress = (Float) a.getAnimatedValue();
            invalidate();
        });
        fillAnim.start();
    }

    public void setMoving(boolean on) {
        if (on == moving) return;
        moving = on;
        if (on) {
            if (moveAnim == null) {
                moveAnim = ValueAnimator.ofFloat(0f, 1f);
                moveAnim.setDuration(1500L);
                moveAnim.setRepeatCount(ValueAnimator.INFINITE);
                moveAnim.setInterpolator(new AccelerateDecelerateInterpolator());
                moveAnim.addUpdateListener(a -> {
                    phase = (Float) a.getAnimatedValue();
                    invalidate();
                });
            }
            if (!moveAnim.isStarted()) moveAnim.start();
        } else if (moveAnim != null) {
            moveAnim.cancel();
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float gap = Math.max(1.5f, 2f * getResources().getDisplayMetrics().density);
        float seg = (w - gap * (COUNT - 1)) / COUNT;
        float r = h / 2f;
        int lit = 0, lead = -1;
        if (moving) {
            float start = -16f + phase * (COUNT + 16f);
            lead = Math.round(start);
            lit = lead;
        } else if (progress > 0f) {
            lit = Math.round(COUNT * progress);
        }
        for (int i = 0; i < COUNT; i++) {
            float x = i * (seg + gap);
            rect.set(x, 0f, x + seg, h);
            if (i < lit || (moving && i == lead)) {
                fill.setAlpha(moving && i == lead ? 120 : 255);
                c.drawRoundRect(rect, r, r, fill);
            } else {
                c.drawRoundRect(rect, r, r, track);
            }
        }
        fill.setAlpha(255);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelFill();
        if (moveAnim != null) moveAnim.cancel();
    }
}
