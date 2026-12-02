package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayDeque;

/**
 * SwitchU's notifications (DrasticRA's popups, in the app's window): a glass toast that springs in at the top or the bottom, with a glow that travels round
 * the screen's edge in the accent or a rainbow. Studio › Notifications sets where, which glow, which glass and how long. They queue, one after another.
 */
public final class Notify {
    private Notify() {}

    private static final class Item { String title, sub, image; int icon; boolean rainbow; }
    private static final ArrayDeque<Item> queue = new ArrayDeque<>();
    private static boolean showing;

    public static void show(Activity a, String title, String sub, int iconRes) { Item i = new Item(); i.title = title; i.sub = sub; i.icon = iconRes; add(a, i); }

    /** With a picture (a URL or a file path): a game's icon */
    /** A finished install: always the rainbow round the screen's edge (unless notifications are off) */
    public static void celebrate(Activity a, String title, String sub, String image) { Item i = new Item(); i.title = title; i.sub = sub; i.image = image; i.rainbow = true; add(a, i); }

    public static void celebrate(Activity a, String title, String sub, int iconRes) { Item i = new Item(); i.title = title; i.sub = sub; i.icon = iconRes; i.rainbow = true; add(a, i); }

    public static void show(Activity a, String title, String sub, String image) { Item i = new Item(); i.title = title; i.sub = sub; i.image = image; add(a, i); }

    private static TextView hintView;

    /** A word that floats over the dock for a moment (the dock item a controller is on) */
    static void hint(Activity a, String word) {
        if (a == null) return;
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        if (hintView == null || hintView.getParent() != decor) {
            hintView = Su.text(a, "", 13, Su.Pal.light ? 0xFFFFFFFF : 0xFF15161C, Su.BOLD);
            hintView.setPadding(Su.dp(a, 14), Su.dp(a, 7), Su.dp(a, 14), Su.dp(a, 7));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Su.WRAP, Su.WRAP, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = Su.dp(a, 96);
            decor.addView(hintView, lp);
        }
        TextView h = hintView;
        h.setBackground(Su.round(Su.alpha(Su.Pal.TEXT, 0xE6), Su.dp(a, 16)));
        h.setText(word);
        h.animate().cancel();
        h.setAlpha(0f); h.setTranslationY(Su.dp(a, 6));
        h.animate().alpha(1f).translationY(0).setDuration(220).withEndAction(() -> h.animate().alpha(0f).setStartDelay(900).setDuration(300).start()).start();
    }

    static void clearHint() { if (hintView != null) { hintView.animate().cancel(); hintView.setAlpha(0f); } }

    private static void add(Activity a, Item i) {
        if (a == null || a.isFinishing()) return;
        if (!Su.prefs(a).getBoolean("notify_on", true)) return;
        queue.add(i);
        if (!showing) next(a);
    }

    private static void next(Activity a) {
        Item it = queue.poll();
        if (it == null || a.isFinishing()) { showing = false; return; }
        showing = true;
        Context c = a;
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        boolean top = !"bottom".equals(Su.prefs(c).getString("notify_pos", "top"));
        String glow = Su.prefs(c).getString("notify_glow", "accent");
        String glassMode = Su.prefs(c).getString("notify_glass", "same");
        long ms = Su.prefs(c).getInt("notify_secs", 4) * 1000L;

        EdgeGlow edge = null;
        if (it.rainbow) { ms = Math.max(ms, 5000); Su.chime(c); }   // the rainbow comes with a chime
        if (!"off".equals(glow) || it.rainbow) {
            int[] cols = "rainbow".equals(glow) || it.rainbow ? Su.RAINBOW : Su.Pal.loop();
            edge = new EdgeGlow(c, cols);
            decor.addView(edge, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        Glass g = new Glass(c, "same".equals(glassMode) ? null : glassMode);
        g.radius(26);
        g.setOrientation(LinearLayout.HORIZONTAL);
        g.setGravity(Gravity.CENTER_VERTICAL);
        g.setPadding(Su.dp(c, 10), Su.dp(c, 10), Su.dp(c, 22), Su.dp(c, 10));
        g.setElevation(Su.dp(c, 10));
        FrameLayout pic = new FrameLayout(c);
        pic.setBackground(Su.accent(Su.dp(c, 16)));
        if (it.image != null) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Su.image(iv, it.image, 256);
            pic.addView(iv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
            pic.post(() -> Su.clipRound(pic, Su.dp(c, 16)));
        } else if (it.icon != 0) {
            pic.addView(Su.icon(c, it.icon, Su.Pal.onAccent(), 24), Su.fl(Su.dp(c, 24), Su.dp(c, 24), Gravity.CENTER));
        }
        g.addView(pic, Su.ll(Su.dp(c, 48), Su.dp(c, 48)));
        LinearLayout t = Su.col(c);
        t.setPadding(Su.dp(c, 14), 0, 0, 0);
        TextView a1 = Su.text(c, it.title, 15.5f, Su.Pal.TEXT, Su.TITLE);
        t.addView(Kit.ellipsize(a1, 1));
        if (it.sub != null && !it.sub.isEmpty()) { TextView b = Su.body(c, it.sub, 13); b.setPadding(0, Su.dp(c, 3), 0, 0); t.addView(Kit.ellipsize(b, 2)); }
        g.addView(t, Su.ll(Su.WRAP, Su.WRAP));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Su.WRAP, Su.WRAP, (top ? Gravity.TOP : Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = lp.bottomMargin = Su.dp(c, 18);
        g.setMinimumWidth(Su.dp(c, 280));
        decor.addView(g, lp);
        float off = Su.dp(c, top ? -90 : 90);
        g.setAlpha(0f); g.setScaleX(0.7f); g.setScaleY(0.7f); g.setTranslationY(off);
        g.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(560).setInterpolator(Su.BOUNCE).start();
        g.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
        EdgeGlow e = edge;
        Runnable gone = () -> {
            if (g.getTag() != null) return;
            g.setTag("gone");
            if (e != null) e.fade(() -> Kit.remove(e));
            g.animate().alpha(0f).translationY(off * 0.3f).setDuration(380).withLayer().withEndAction(() -> { Kit.remove(g); Su.UI.postDelayed(() -> next(a), 120); }).start();
        };
        g.setOnClickListener(v -> gone.run());
        Su.UI.postDelayed(gone, ms);
    }

    /** The glow round the window's edge: a sweep of colours that turns, under a blurred round-rect mask (DrasticRA's EdgeGlowView) */
    static final class EdgeGlow extends View {
        private final int[] colors;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), maskPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Matrix m = new Matrix();
        private final RectF dst = new RectF();
        private SweepGradient sweep;
        private Bitmap mask;
        private final long born = SystemClock.uptimeMillis();
        private long fadeAt;
        private Runnable fadeDone;

        EdgeGlow(Context c, int[] colors) {
            super(c);
            this.colors = colors;
            maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void fade(Runnable done) { fadeAt = SystemClock.uptimeMillis(); fadeDone = done; invalidate(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float sc = 0.3f, d = getResources().getDisplayMetrics().density;
            int bw = Math.max(8, (int) (w * sc)), bh = Math.max(8, (int) (h * sc));
            mask = Bitmap.createBitmap(bw, bh, Bitmap.Config.ALPHA_8);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.BLACK);
            p.setStrokeWidth(24 * d * sc);
            p.setMaskFilter(new BlurMaskFilter(20 * d * sc, BlurMaskFilter.Blur.NORMAL));
            float r = 34 * d * sc;
            new Canvas(mask).drawRoundRect(new RectF(0, 0, bw, bh), r, r, p);
            sweep = new SweepGradient(0, 0, colors, null);
        }

        @Override protected void onDraw(Canvas c) {
            if (mask == null || sweep == null) return;
            long now = SystemClock.uptimeMillis();
            float in = Math.min(1f, (now - born) / 420f), k = in * in * (3 - 2 * in);
            if (fadeAt != 0) {
                float t = Math.min(1f, (now - fadeAt) / 650f);
                k *= 1 - t * t * (3 - 2 * t);
                if (t >= 1f) { Runnable d = fadeDone; fadeDone = null; if (d != null) post(d); return; }
            } else {
                float calm = Math.min(1f, Math.max(0, (now - born - 1800) / 900f));
                k *= 1 - 0.55f * calm;
            }
            k *= 0.85f + 0.15f * (float) Math.sin(now / 420.0);
            float w = getWidth(), h = getHeight();
            dst.set(0, 0, w, h);
            m.setRotate((now - born) / 6000f * 360f);
            m.postTranslate(w / 2, h / 2);
            sweep.setLocalMatrix(m);
            fill.setShader(sweep);
            int sc = c.saveLayerAlpha(0, 0, w, h, (int) (255 * Math.max(0, Math.min(1, k))));
            c.drawRect(dst, fill);
            c.drawBitmap(mask, null, dst, maskPaint);
            c.restoreToCount(sc);
            postInvalidateOnAnimation();
        }
    }
}
