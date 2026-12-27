package com.dsh.shizukuauto;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** 纯原生视图工厂与按压动效，无外部依赖。 */
final class Ui {
    static final int MP = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    interface OnPick { void onPick(int i); }
    interface Label { String get(String key, String fallback); }

    final Context c;
    final Label copy;
    final boolean reduce;
    int bg, card, ink, muted, soft, seg, text2, line, accent, onAccent;
    int ok, err, accentPress, softPress, linkPress, segSelBg;

    Ui(Context c, Label copy, boolean reduce) {
        this.c = c;
        this.copy = copy;
        this.reduce = reduce;
    }

    /** 以常见间距把视图加入纵向容器，省去重复的 LayoutParams 样板。 */
    void add(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
        lp.topMargin = dp(topDp);
        parent.addView(child, lp);
    }

    void add(LinearLayout parent, View child, int topDp, int heightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, dp(heightDp));
        lp.topMargin = dp(topDp);
        parent.addView(child, lp);
    }

    LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    int dp(float v) {
        DisplayMetrics m = c.getResources().getDisplayMetrics();
        return Math.round(v * m.density);
    }

    String str(String s) { return copy == null ? s : copy.get(s, s); }

    GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        return g;
    }

    Drawable outlined(GradientDrawable base, int stroke, int widthDp) {
        base.setStroke(Math.max(1, dp(widthDp)), stroke);
        return base;
    }

    GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setShape(GradientDrawable.OVAL);
        return g;
    }

    TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(str(s));
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    TextView label(String s) {
        TextView t = text(s, 11, muted, true);
        t.setLetterSpacing(0.12f);
        return t;
    }

    TextView fieldLabel(String s) {
        TextView t = text(s, 12, muted, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WC, WC);
        lp.topMargin = dp(16);
        t.setLayoutParams(lp);
        return t;
    }

    android.widget.ScrollView wrapScroll(LinearLayout col) {
        android.widget.ScrollView sv = new android.widget.ScrollView(c);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setPadding(0, dp(4), 0, dp(96));
        sv.addView(col, new android.widget.FrameLayout.LayoutParams(MP, WC));
        return sv;
    }

    LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(orientation);
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = box(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    View divider(int marginTop) {
        View v = new View(c);
        v.setBackgroundColor(line);
        return v;
    }
    LinearLayout vbox() { return box(LinearLayout.VERTICAL); }

    LinearLayout newCard() {
        LinearLayout c = new LinearLayout(this.c);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(outlined(round(card, 16), line, 1));
        c.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
        lp.leftMargin = dp(16);
        lp.rightMargin = dp(16);
        lp.bottomMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    LinearLayout panelHead(String num, String title) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = text(num, 11, accent, true);
        n.setTypeface(Typeface.MONOSPACE);
        n.setLetterSpacing(0.06f);
        row.addView(n, new LinearLayout.LayoutParams(WC, WC));
        TextView t = text(title, 16, ink, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WC, 1f);
        lp.leftMargin = dp(10);
        row.addView(t, lp);
        return row;
    }

    TextView primaryButton(String s) {
        TextView b = text(s, 15, onAccent, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = round(accent, 14);
        b.setBackground(g);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setClickable(true);
        b.setFocusable(true);
        press(b, g, accent, accentPress);
        return b;
    }

    TextView outlineButton(String s) {
        TextView b = text(s, 15, ink, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = round(soft, 14);
        outlined(g, line, 1);
        b.setBackground(g);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setClickable(true);
        b.setFocusable(true);
        press(b, g, soft, softPress);
        return b;
    }

    LinearLayout linkRow(String s, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable g = round(0x00000000, 12);
        row.setBackground(g);
        TextView t = text(s, 15, ink, false);
        row.addView(t, new LinearLayout.LayoutParams(0, WC, 1f));
        row.addView(text("›", 18, muted, false), new LinearLayout.LayoutParams(WC, WC));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(click);
        press(row, g, 0x00000000, linkPress);
        return row;
    }

    void addStep(LinearLayout p, int n, String s) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
        lp.topMargin = dp(10);
        TextView num = text(String.format(Locale.US, "%02d", n), 11, accent, true);
        num.setTypeface(Typeface.MONOSPACE);
        num.setLetterSpacing(0.06f);
        row.addView(num, new LinearLayout.LayoutParams(dp(28), WC));
        TextView t = text(s, 14, text2, false);
        t.setLineSpacing(0, 1.35f);
        row.addView(t, new LinearLayout.LayoutParams(0, WC, 1f));
        p.addView(row, lp);
    }

    void addNote(LinearLayout p, String s) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
        lp.topMargin = dp(8);
        row.addView(text("·", 14, accent, true), new LinearLayout.LayoutParams(dp(18), WC));
        TextView t = text(s, 13, text2, false);
        t.setLineSpacing(0, 1.3f);
        row.addView(t, new LinearLayout.LayoutParams(0, WC, 1f));
        p.addView(row, lp);
    }

    LinearLayout fieldBlock(String label, EditText et) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.VERTICAL);
        b.addView(text(label, 12, muted, false), new LinearLayout.LayoutParams(MP, WC));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, dp(50));
        lp.topMargin = dp(8);
        b.addView(et, lp);
        return b;
    }

    EditText input(String hint, int maxLen, boolean numeric) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setHintTextColor(Color.parseColor("#5E656D"));
        et.setTextColor(ink);
        et.setTextSize(16);
        et.setSingleLine(true);
        et.setGravity(Gravity.CENTER_VERTICAL);
        et.setBackground(outlined(round(soft, 12), line, 1));
        et.setPadding(dp(14), 0, dp(14), 0);
        if (numeric) et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(maxLen)});
        return et;
    }

    LinearLayout.LayoutParams segLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, dp(48));
        lp.topMargin = dp(10);
        return lp;
    }

    void press(View v) { press(v, null, 0, 0); }

    void press(View v, GradientDrawable bg, int base, int pressed) {
        if (v == null) return;
        ArgbEvaluator ev = new ArgbEvaluator();
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90L)
                            .setInterpolator(new DecelerateInterpolator()).start();
                    if (bg != null) animateColor(view, bg, ev, base, pressed, 90L);
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();
                    view.animate().scaleX(1f).scaleY(1f).setDuration(190L)
                            .setInterpolator(new OvershootInterpolator(1.6f)).start();
                    if (bg != null) animateColor(view, bg, ev, pressed, base, 200L);
                    break;
            }
            return false;
        });
    }

    private void animateColor(View owner, GradientDrawable bg, ArgbEvaluator ev,
                              int from, int to, long ms) {
        Object old = owner.getTag();
        if (old instanceof ValueAnimator) ((ValueAnimator) old).cancel();
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(ms);
        va.setInterpolator(new DecelerateInterpolator());
        va.addUpdateListener(a -> bg.setColor((Integer) ev.evaluate(
                (Float) a.getAnimatedValue(), from, to)));
        owner.setTag(va);
        va.start();
    }

    void animateTabContent(View page) {
        if (!(page instanceof android.widget.ScrollView)) return;
        View content = ((android.widget.ScrollView) page).getChildAt(0);
        if (!(content instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) content;
        for (int i = 0; i < g.getChildCount(); i++) {
            View child = g.getChildAt(i);
            child.animate().cancel();
            if (reduce) {
                child.setAlpha(1f);
                child.setTranslationY(0f);
            } else {
                child.setAlpha(0f);
                child.setTranslationY(dp(10));
                child.animate().alpha(1f).translationY(0f)
                        .setStartDelay(i == 0 ? 0L : 40L).setDuration(240L)
                        .setInterpolator(new DecelerateInterpolator(1.8f)).start();
            }
        }
    }

    /** 折叠面板：展开/收起都按帧改变内容高度，下方卡片同步移动。 */
    static final class Section {
        LinearLayout card, body;
        TextView toggleView;
        String key;
        boolean expanded;
        final Ui ui;

        Section(Ui ui, String num, String title, String summary, String key,
                boolean defaultOpen, View.OnClickListener onToggle) {
            this.ui = ui;
            this.key = key;
            this.expanded = defaultOpen;
            card = ui.newCard();
            LinearLayout head = new LinearLayout(ui.c);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setClickable(true);
            head.setFocusable(true);
            head.setPadding(0, ui.dp(2), 0, ui.dp(2));
            head.setContentDescription(title);
            TextView n = ui.text(num, 11, ui.accent, true);
            n.setTypeface(Typeface.MONOSPACE);
            n.setLetterSpacing(0.06f);
            head.addView(n, new LinearLayout.LayoutParams(WC, WC));
            LinearLayout titles = new LinearLayout(ui.c);
            titles.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WC, 1f);
            tlp.leftMargin = ui.dp(10);
            titles.addView(ui.text(title, 16, ui.ink, true), new LinearLayout.LayoutParams(MP, WC));
            TextView sub = ui.text(summary, 11, ui.muted, false);
            sub.setLineSpacing(0, 1.2f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(MP, WC);
            slp.topMargin = ui.dp(3);
            titles.addView(sub, slp);
            head.addView(titles, tlp);
            toggleView = ui.text(expanded ? "收起" : "展开", 11, ui.text2, false);
            toggleView.setGravity(Gravity.CENTER);
            toggleView.setPadding(ui.dp(11), ui.dp(5), ui.dp(11), ui.dp(5));
            toggleView.setBackground(ui.outlined(ui.round(ui.soft, 14), ui.line, 1));
            toggleView.setContentDescription(expanded ? "收起" : "展开");
            head.addView(toggleView, new LinearLayout.LayoutParams(WC, WC));
            card.addView(head, new LinearLayout.LayoutParams(MP, WC));
            body = new LinearLayout(ui.c);
            body.setOrientation(LinearLayout.VERTICAL);
            card.addView(body, new LinearLayout.LayoutParams(MP, WC));
            body.setVisibility(expanded ? View.VISIBLE : View.GONE);
            head.setOnClickListener(onToggle);
            ui.press(head);
        }

        void toggle() {
            boolean open = !expanded;
            expanded = open;
            toggleView.setText(open ? "收起" : "展开");
            toggleView.setContentDescription(open ? "收起" : "展开");
            if (ui.reduce) {
                body.setVisibility(open ? View.VISIBLE : View.GONE);
                return;
            }
            int from = open ? 0 : Math.max(body.getHeight(), measure());
            int to = open ? measure() : 0;
            if (toggleView != null) {
                toggleView.animate().cancel();
                toggleView.setScaleX(0.9f);
                toggleView.setScaleY(0.9f);
                toggleView.animate().scaleX(1f).scaleY(1f).setDuration(200L)
                        .setInterpolator(new OvershootInterpolator(1.8f)).start();
            }
            body.animate().cancel();
            body.setVisibility(View.VISIBLE);
            ViewGroup.LayoutParams lp = body.getLayoutParams();
            lp.height = from;
            body.setLayoutParams(lp);
            body.setAlpha(open ? 0f : 1f);
            body.setTranslationY(open ? -ui.dp(6) : 0f);
            ValueAnimator va = ValueAnimator.ofInt(from, to);
            va.setDuration(open ? 300L : 240L);
            va.setInterpolator(new DecelerateInterpolator(1.4f));
            va.addUpdateListener(a -> {
                lp.height = (Integer) a.getAnimatedValue();
                body.setLayoutParams(lp);
                body.requestLayout();
                card.requestLayout();
            });
            va.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator a) {
                    lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    body.setLayoutParams(lp);
                    if (!open) body.setVisibility(View.GONE);
                    body.setAlpha(1f);
                    body.setTranslationY(0f);
                }
            });
            va.start();
            body.animate().alpha(1f).translationY(0f).setDuration(open ? 260L : 200L)
                    .setInterpolator(new DecelerateInterpolator(1.4f)).start();
        }

        private int measure() {
            int width = card.getWidth() - card.getPaddingLeft() - card.getPaddingRight();
            if (width <= 0) width = ui.c.getResources().getDisplayMetrics().widthPixels - ui.dp(68);
            body.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, width),
                            View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            return body.getMeasuredHeight();
        }
    }

    final class Segmented extends LinearLayout {
        private final TextView[] items;
        private final OnPick onPick;

        Segmented(String[] labels, OnPick onPick) {
            super(c);
            setOrientation(LinearLayout.HORIZONTAL);
            setBackground(outlined(round(seg, 14), line, 1));
            setPadding(dp(3), dp(3), dp(3), dp(3));
            this.onPick = onPick;
            items = new TextView[labels.length];
            for (int i = 0; i < labels.length; i++) {
                final int idx = i;
                TextView t = text(labels[i], 13, muted, false);
                t.setGravity(Gravity.CENTER);
                t.setClickable(true);
                t.setFocusable(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                if (i > 0) lp.leftMargin = dp(3);
                addView(t, lp);
                items[i] = t;
                press(t);
                t.setOnClickListener(v -> select(idx, true));
            }
        }

        void select(int idx, boolean notify) {
            for (int i = 0; i < items.length; i++) {
                TextView t = items[i];
                if (i == idx) {
                    GradientDrawable sel = round(segSelBg, 10);
                    sel.setStroke(Math.max(1, dp(1)), accent);
                    t.setBackground(sel);
                    t.setTextColor(accent);
                    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                    if (notify && !reduce) {
                        t.animate().cancel();
                        t.setScaleX(0.92f);
                        t.setScaleY(0.92f);
                        t.animate().scaleX(1f).scaleY(1f).setDuration(220L)
                                .setInterpolator(new OvershootInterpolator(1.8f)).start();
                    }
                } else {
                    t.setBackground(null);
                    t.setTextColor(muted);
                    t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                }
            }
            if (notify && onPick != null) onPick.onPick(idx);
        }
    }
}
