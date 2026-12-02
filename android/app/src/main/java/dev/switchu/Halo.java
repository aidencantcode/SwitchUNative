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
    private SweepGradient sweep;
    private final long born = SystemClock.uptimeMillis();
    private final int[] a = new int[2], b = new int[2];

    Halo(Context c) {
        super(c);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        ring.setStyle(Paint.Style.STROKE);
        glow.setStyle(Paint.Style.STROKE);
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
        if (sweep == null) sweep = new SweepGradient(0, 0, Su.Pal.loop(), null);
        m.setRotate(Su.calm(getContext()) ? 0 : (SystemClock.uptimeMillis() - born) / 3600f * 360f);
        m.postTranslate(cur.centerX(), cur.centerY());
        sweep.setLocalMatrix(m);
        glow.setShader(sweep);
        glow.setStrokeWidth(9 * d);
        glow.setMaskFilter(new BlurMaskFilter(10 * d, BlurMaskFilter.Blur.NORMAL));
        glow.setAlpha((int) (120 * alphaK));
        c.drawRoundRect(cur, radius, radius, glow);
        ring.setShader(sweep);
        ring.setStrokeWidth(3.2f * d);
        ring.setAlpha((int) (255 * alphaK));
        c.drawRoundRect(cur, radius, radius, ring);
        if (!Su.calm(getContext())) postInvalidateOnAnimation();
    }

    void restyle() { sweep = null; invalidate(); }

    static void detach(View v) { if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); }
}
