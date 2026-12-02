package dev.switchu;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import dev.nxnative.android.R;

import java.lang.ref.WeakReference;

/**
 * The one selection highlight of SwitchU's pages: a ring in the accent that glides to whichever control a controller is on. Only controls tagged as
 * targets (Kit.focusable sets R.id.su_target) get it, and there is one ring for the whole window, so a highlight is never left behind on a control that
 * lost the focus, was rebuilt or scrolled away. Touch hides it. It follows its target every frame (scrolling, a page that springs in).
 */
final class Halo extends View {
    private final RectF cur = new RectF(), to = new RectF(), from = new RectF();
    private float radius, radiusTo, alphaK;
    private WeakReference<View> target = new WeakReference<>(null);
    private ValueAnimator move, fade;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private GlassRing glassRing;
    private SweepGradient sweep;
    private final long born = SystemClock.uptimeMillis();
    private final int[] a = new int[2], b = new int[2];

    Halo(Context c) {
        super(c);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Look.load(c);
        ring.setStyle(Paint.Style.STROKE);
        glow.setStyle(Paint.Style.STROKE);
    }

    /**
     * The highlight's look (Studio › Colours › Selection highlight): hl_mode accent | gradient | rainbow | custom (hl_color), hl_width in dp, hl_glow 0 to 2.
     * Read once per restyle; Home's tile ring draws with the same one
     */
    static final class Look {
        String mode = "gradient"; int color; float width = 3f, glowK = 1f; boolean glass = true;
        static Look now = new Look();
        static void load(Context c) {
            Look l = new Look();
            android.content.SharedPreferences p = Su.prefs(c);
            l.mode = p.getString("hl_mode", "gradient");
            l.glass = p.getBoolean("hl_glass", true);
            l.color = p.getInt("hl_color", Su.Pal.ACC1);
            l.width = p.getInt("hl_width", 3);
            l.glowK = p.getInt("hl_glow", 1);
            now = l;
        }
        boolean turns() { return "gradient".equals(mode) || "rainbow".equals(mode); }
        int solid() { return "custom".equals(mode) ? color : Su.Pal.light ? Su.Pal.ACC1 : Su.mix(Su.Pal.ACC1, 0xFFFFFFFF, 0.2f); }
        /** The ring and its glow, set for a box centred at cx, cy; alpha 0 to 1 */
        void paint(Paint ring, Paint glow, float cx, float cy, float d, float alpha) {
            android.graphics.Shader sh = null;
            if (turns()) {
                int[] cols = "rainbow".equals(mode) ? Su.RAINBOW : new int[] { Su.Pal.ACC1, Su.Pal.ACC2, Su.Pal.ACC1 };
                SweepGradient g = new SweepGradient(cx, cy, cols, null);
                Matrix m = new Matrix();
                m.setRotate((SystemClock.uptimeMillis() / ("rainbow".equals(mode) ? 10f : 16f)) % 360f, cx, cy);
                g.setLocalMatrix(m);
                sh = g;
            }
            int col = solid();
            glow.setShader(sh);
            glow.setColor(col);
            glow.setStrokeWidth((width + 5) * d);
            glow.setMaskFilter(glowK > 0 ? new BlurMaskFilter((6 + 4 * glowK) * d, BlurMaskFilter.Blur.NORMAL) : null);
            glow.setAlpha((int) (alpha * (glowK <= 0 ? 0 : glowK >= 2 ? 160 : 90)));
            ring.setShader(sh);
            ring.setColor(col);
            ring.setStrokeWidth(width * d);
            ring.setAlpha((int) (255 * alpha));
        }
    }

    static boolean isTarget(View v) { return v != null && Boolean.TRUE.equals(v.getTag(R.id.su_target)); }

    /** Watch the window's focus (Shell, once per window) */
    void watch(View root) {
        ViewTreeObserver o = root.getViewTreeObserver();
        o.addOnGlobalFocusChangeListener((old, now) -> follow(now));
        o.addOnTouchModeChangeListener(touch -> follow(touch ? null : root.findFocus()));
        o.addOnPreDrawListener(() -> { track(); return true; });
    }

    void follow(View v) {
        View was = target.get();
        if (v == null || !isTarget(v) || v.isInTouchMode() || !v.isShown()) { target = new WeakReference<>(null); show(false); return; }
        target = new WeakReference<>(v);
        if (!rectOf(v, to)) { show(false); return; }
        radiusTo = cornerOf(v);
        boolean first = alphaK < 0.05f || was == null;
        if (first || Su.calm(getContext())) { cur.set(to); radius = radiusTo; invalidate(); }
        else glide();
        show(true);
        if (was != v) Su.tick(v);
    }

    private void glide() {
        if (move != null) move.cancel();
        from.set(cur);
        float r0 = radius;
        move = ValueAnimator.ofFloat(0f, 1f);
        move.setDuration(380);
        move.setInterpolator(Su.SPRING);
        move.addUpdateListener(x -> {
            float k = (float) x.getAnimatedValue();
            cur.set(from.left + (to.left - from.left) * k, from.top + (to.top - from.top) * k, from.right + (to.right - from.right) * k, from.bottom + (to.bottom - from.bottom) * k);
            radius = r0 + (radiusTo - r0) * k;
            invalidate();
        });
        move.start();
    }

    private void show(boolean on) {
        float goal = on ? 1f : 0f;
        if (fade != null) fade.cancel();
        if (Math.abs(alphaK - goal) < 0.01f) { alphaK = goal; invalidate(); return; }
        fade = ValueAnimator.ofFloat(alphaK, goal);
        fade.setDuration(on ? 160 : 140);
        fade.addUpdateListener(x -> { alphaK = (float) x.getAnimatedValue(); invalidate(); });
        fade.start();
    }

    /** Each frame: the target may have scrolled, moved or gone */
    private void track() {
        View v = target.get();
        if (v == null) return;
        if (!v.isAttachedToWindow() || !v.isShown()) { target = new WeakReference<>(null); show(false); return; }
        RectF r = new RectF();
        if (!rectOf(v, r)) return;
        if (r.equals(to)) return;
        float dx = r.left - to.left, dy = r.top - to.top;
        to.set(r);
        if (move != null && move.isRunning()) { from.offset(dx, dy); }
        else cur.set(to);
        invalidate();
    }

    private boolean rectOf(View v, RectF out) {
        if (v.getWidth() == 0 || getWidth() == 0) return false;
        v.getLocationInWindow(a);
        getLocationInWindow(b);
        float pad = Su.dp(getContext(), 5);
        float sx = v.getScaleX(), sy = v.getScaleY();
        out.set(a[0] - b[0] - pad, a[1] - b[1] - pad, a[0] - b[0] + v.getWidth() * sx + pad, a[1] - b[1] + v.getHeight() * sy + pad);
        return true;
    }

    private float cornerOf(View v) {
        Drawable d = v.getBackground();
        float pad = Su.dp(getContext(), 5);
        if (d instanceof GradientDrawable) {
            try { float r = ((GradientDrawable) d).getCornerRadius(); if (r > 0) return Math.min(r + pad, Math.min(v.getHeight(), v.getWidth()) / 2f + pad); } catch (Throwable ignored) {}
        }
        if (v instanceof Glass) return Su.dp(getContext(), 26) + pad;
        return Su.dp(getContext(), 18) + pad;
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); sweep = null; }

    @Override protected void onDraw(Canvas c) {
        if (alphaK <= 0.01f || cur.isEmpty()) return;
        float d = getResources().getDisplayMetrics().density;
        Look l = Look.now;
        if (l.glass) { if (glassRing == null) glassRing = new GlassRing(this); glassRing.draw(c, cur, radius, alphaK); }   // a ring of glass in the highlight's colours
        else {
            l.paint(ring, glow, cur.centerX(), cur.centerY(), d, alphaK);
            if (glow.getAlpha() > 0) c.drawRoundRect(cur, radius, radius, glow);
            c.drawRoundRect(cur, radius, radius, ring);
        }
        if (l.turns() || l.glass) postInvalidateOnAnimation();   // the gradient and the rainbow turn; glass follows what moves behind it
    }

    void restyle() { sweep = null; Look.load(getContext()); invalidate(); }

    static void detach(View v) { if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); }
}
