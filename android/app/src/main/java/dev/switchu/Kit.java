package dev.switchu;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import dev.nxnative.android.R;

import java.util.function.IntConsumer;

/** SwitchU's controls: a page over Home, pills, chips, the pad's button glyphs, a switch, a slider, and the focus ring a controller moves */
final class Kit {
    private Kit() {}

    /** A full-window page over Home (the store page, Studio, the art picker): it springs in and out; Back or B closes it */
    static class Page extends FrameLayout {
        Page(Context c) { super(c); setClickable(true); setClipChildren(false); }
        /** A key before the page's focused view sees it; true: taken */
        boolean key(KeyEvent e) { return false; }
        void closed() {}
        void enter() {
            setAlpha(0f); setScaleX(0.96f); setScaleY(0.96f); setTranslationY(Su.dp(getContext(), 22));
            animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(560).setInterpolator(Su.SPRING).start();
        }
        void exit(Runnable done) {
            animate().alpha(0f).scaleX(0.97f).scaleY(0.97f).translationY(Su.dp(getContext(), 16)).setDuration(200).setInterpolator(new android.view.animation.AccelerateInterpolator()).withEndAction(done).start();
        }
        /** The first view a controller lands on */
        View first() { return null; }
    }

    // ---- Focus: a controller's place shows as the window's one highlight (Halo) ----

    /** A control a controller can land on: tagged as a target, so the highlight goes to it (Halo); it draws nothing of its own for the focus */
    static void focusable(View v) {
        v.setFocusable(true);
        v.setFocusableInTouchMode(false);
        v.setDefaultFocusHighlightEnabled(false);
        v.setTag(R.id.su_target, Boolean.TRUE);
    }

    // ---- Glyphs, pills, chips ----

    /** A pad button's round glyph: the letter in the page's colour on the text colour */
    static TextView glyph(Context c, String letter, int sizeDp) {
        TextView t = Su.text(c, letter, sizeDp * 0.45f, Su.Pal.light ? 0xFFFFFFFF : 0xFF15161C, Su.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Su.round(Su.Pal.TEXT, Su.dp(c, sizeDp / 2f)));
        t.setLayoutParams(new LinearLayout.LayoutParams(Su.dp(c, sizeDp), Su.dp(c, sizeDp)));
        return t;
    }

    /** Hints as plain words beside their buttons, no surface (Home, over its scrim) */
    static Glass bareHints(Context c, Object... pairs) {
        Glass g = hints(c, "none", pairs);
        g.setPadding(0, 0, 0, 0);
        for (int i = 0; i < g.getChildCount(); i++) {
            LinearLayout one = (LinearLayout) g.getChildAt(i);
            TextView w = (TextView) one.getChildAt(1);
            w.setTextColor(0xFFFFFFFF);
            w.setShadowLayer(Su.dp(c, 6), 0, Su.dp(c, 1), 0x99000000);
            w.setTextSize(15);
            w.setPadding(Su.dp(c, 8), 0, Su.dp(c, i + 1 < g.getChildCount() ? 22 : 0), 0);
        }
        return g;
    }

    /** A glass pill of "glyph + word" hints, a tap runs the first one */
    static Glass hints(Context c, Object... pairs) { return hints(c, null, pairs); }

    private static Glass hints(Context c, String glassMode, Object[] pairs) {
        Glass g = new Glass(c, glassMode).reading();
        g.radius(22);
        g.setOrientation(LinearLayout.HORIZONTAL);
        g.setGravity(Gravity.CENTER_VERTICAL);
        g.setPadding(Su.dp(c, 8), Su.dp(c, 6), Su.dp(c, 14), Su.dp(c, 6));
        for (int i = 0; i + 2 < pairs.length + 1; i += 3) {
            LinearLayout one = Su.row(c);
            one.addView(glyph(c, (String) pairs[i], 22));
            TextView w = Su.text(c, (String) pairs[i + 1], 13, Su.Pal.TEXT, Su.BOLD);
            w.setPadding(Su.dp(c, 6), 0, Su.dp(c, i + 3 < pairs.length ? 12 : 0), 0);
            one.addView(w);
            Runnable r = (Runnable) pairs[i + 2];
            if (r != null) { one.setOnClickListener(v -> { Su.press(v); r.run(); }); Su.pressable(one); }
            g.addView(one);
        }
        return g;
    }

    /** A rounded button: primary (the accent gradient) or quiet (glassy) */
    static TextView pill(Context c, String text, int iconRes, boolean primary, Runnable onClick) {
        TextView t = Su.text(c, text, 15, primary ? Su.Pal.onAccent() : Su.Pal.TEXT, Su.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(Su.dp(c, iconRes != 0 ? 16 : 22), Su.dp(c, 12), Su.dp(c, 22), Su.dp(c, 12));
        t.setBackground(primary ? Su.accent(Su.dp(c, 24)) : Su.round(Su.Pal.light ? 0xCCFFFFFF : 0x40FFFFFF, Su.dp(c, 24), Su.Pal.DIV, Su.dp(c, 1)));
        if (iconRes != 0) {
            android.graphics.drawable.Drawable d = Su.drawable(c, iconRes);
            int s = Su.dp(c, 20);
            d.setBounds(0, 0, s, s);
            d.setTint(primary ? Su.Pal.onAccent() : Su.Pal.TEXT);
            t.setCompoundDrawables(d, null, null, null);
            t.setCompoundDrawablePadding(Su.dp(c, 8));
        }
        if (primary) t.setElevation(Su.dp(c, 6));
        t.setOnClickListener(v -> { Su.press(v); onClick.run(); });
        Su.pressable(t);
        focusable(t);
        return t;
    }

    static TextView chip(Context c, String text, boolean on, Runnable onClick) {
        TextView t = Su.text(c, text, 13, on ? Su.Pal.accentInk() : Su.Pal.TEXT, Su.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Su.dp(c, 16), Su.dp(c, 8), Su.dp(c, 16), Su.dp(c, 8));
        t.setBackground(on ? Su.round(Su.alpha(Su.Pal.ACC1, Su.Pal.light ? 0x2E : 0x3A), Su.dp(c, 18), Su.alpha(Su.Pal.ACC1, 0x99), Su.dp(c, 1)) : Su.round(Su.Pal.light ? 0x99FFFFFF : 0x26FFFFFF, Su.dp(c, 18), Su.Pal.DIV, Su.dp(c, 1)));
        if (onClick != null) { t.setOnClickListener(v -> { Su.tick(v); onClick.run(); }); Su.pressable(t); focusable(t); }
        return t;
    }

    /** A small status tag: a dot in its colour and a word */
    static TextView tag(Context c, String text, int color) {
        TextView t = Su.text(c, "●  " + text, 12, Su.Pal.TEXT, Su.BOLD);
        android.text.SpannableString s = new android.text.SpannableString(t.getText());
        s.setSpan(new android.text.style.ForegroundColorSpan(color), 0, 1, 0);
        t.setText(s);
        t.setPadding(Su.dp(c, 10), Su.dp(c, 6), Su.dp(c, 12), Su.dp(c, 6));
        t.setBackground(Su.round(Su.Pal.light ? 0xD9FFFFFF : 0x40000000, Su.dp(c, 14)));
        return t;
    }

    static TextView section(Context c, String text) {
        TextView t = Su.text(c, text.toUpperCase(), 12, Su.Pal.SUB, Su.BOLD);
        t.setLetterSpacing(0.12f);
        t.setPadding(Su.dp(c, 4), Su.dp(c, 18), 0, Su.dp(c, 10));
        return t;
    }

    /** A glass card with padding */
    static Glass card(Context c) {
        Glass g = new Glass(c).reading();
        g.radius(24);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setPadding(Su.dp(c, 18), Su.dp(c, 16), Su.dp(c, 18), Su.dp(c, 16));
        return g;
    }

    /** A settings row: an icon, a title and a line under it, and whatever goes on its right */
    static LinearLayout line(Context c, int iconRes, String title, String sub, View right, Runnable onClick) {
        LinearLayout r = Su.row(c);
        r.setPadding(Su.dp(c, 12), Su.dp(c, 12), Su.dp(c, 12), Su.dp(c, 12));
        r.setBackground(Su.round(0, Su.dp(c, 16)));
        if (iconRes != 0) {
            ImageView i = Su.icon(c, iconRes, Su.Pal.TEXT, 22);
            FrameLayout box = new FrameLayout(c);
            box.setBackground(Su.round(Su.alpha(Su.Pal.ACC1, 0x2A), Su.dp(c, 12)));
            box.addView(i, Su.fl(Su.dp(c, 22), Su.dp(c, 22), Gravity.CENTER));
            r.addView(box, Su.ll(Su.dp(c, 40), Su.dp(c, 40)));
        }
        LinearLayout t = Su.col(c);
        t.setPadding(Su.dp(c, iconRes != 0 ? 14 : 2), 0, Su.dp(c, 10), 0);
        TextView a = Su.text(c, title, 15, Su.Pal.TEXT, Su.BOLD);
        t.addView(a);
        if (sub != null && !sub.isEmpty()) { TextView b = Su.body(c, sub, 12.5f); b.setPadding(0, Su.dp(c, 4), 0, 0); t.addView(b); }
        r.addView(t, Su.ll(0, Su.WRAP, 1));
        if (right != null) r.addView(right);
        if (onClick != null) { r.setOnClickListener(v -> { Su.tick(v); onClick.run(); }); focusable(r); }
        return r;
    }

    /** An on/off switch drawn in the accent */
    static final class Toggle extends View {
        boolean on;
        private float k;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        Toggle(Context c, boolean on) { super(c); this.on = on; k = on ? 1 : 0; setLayoutParams(new LinearLayout.LayoutParams(Su.dp(c, 50), Su.dp(c, 30))); }
        void set(boolean v) {
            on = v;
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(k, v ? 1 : 0);
            a.setDuration(420); a.setInterpolator(Su.SPRING);
            a.addUpdateListener(x -> { k = (float) x.getAnimatedValue(); invalidate(); });
            a.start();
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = Su.dp(getContext(), 3);
            r.set(0, 0, w, h);
            p.setShader(null);
            p.setColor(Su.mix(Su.Pal.light ? 0xFFD5D7E2 : 0xFF3A3E4C, Su.Pal.ACC1, Math.max(0, Math.min(1, k))));
            c.drawRoundRect(r, h / 2, h / 2, p);
            float d = h - pad * 2, x = pad + (w - pad * 2 - d) * k;
            p.setColor(Color.WHITE);
            p.setShadowLayer(Su.dp(getContext(), 2), 0, Su.dp(getContext(), 1), 0x40000000);
            c.drawOval(x, pad, x + d, pad + d, p);
            p.clearShadowLayer();
        }
    }

    /** A settings row with a switch: the whole row flips it */
    static LinearLayout toggleLine(Context c, int iconRes, String title, String sub, boolean on, java.util.function.Consumer<Boolean> changed) {
        Toggle t = new Toggle(c, on);
        LinearLayout[] row = new LinearLayout[1];
        row[0] = line(c, iconRes, title, sub, t, () -> { t.set(!t.on); changed.accept(t.on); });
        return row[0];
    }

    /** A slider row: its value in words beside the title */
    static LinearLayout slider(Context c, String title, int min, int max, int value, java.util.function.IntFunction<String> words, IntConsumer changed) {
        LinearLayout col = Su.col(c);
        col.setPadding(Su.dp(c, 12), Su.dp(c, 10), Su.dp(c, 12), Su.dp(c, 6));
        LinearLayout top = Su.row(c);
        top.addView(Su.text(c, title, 15, Su.Pal.TEXT, Su.BOLD), Su.ll(0, Su.WRAP, 1));
        TextView v = Su.text(c, words.apply(value), 13, Su.Pal.SUB, Su.BOLD);
        top.addView(v);
        col.addView(top);
        SeekBar s = new SeekBar(c);
        s.setMax(max - min);
        s.setProgress(value - min);
        s.setProgressTintList(ColorStateList.valueOf(Su.Pal.ACC1));
        s.setThumbTintList(ColorStateList.valueOf(Su.Pal.ACC1));
        s.setProgressBackgroundTintList(ColorStateList.valueOf(Su.Pal.light ? 0xFFC9CBD8 : 0xFF3A3E4C));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean user) { v.setText(words.apply(p + min)); if (user) changed.accept(p + min); }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });
        s.setFocusable(true);
        focusable(s);   // the controller's highlight; left and right move it
        col.addView(s, Su.ll(Su.MATCH, Su.WRAP));
        return col;
    }

    static TextView ellipsize(TextView t, int lines) { t.setMaxLines(lines); t.setEllipsize(TextUtils.TruncateAt.END); return t; }

    static Typeface title() { return Su.TITLE; }

    static void remove(View v) { if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); }
}
