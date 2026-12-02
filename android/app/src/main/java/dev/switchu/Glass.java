package dev.switchu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;

/**
 * Liquid glass (ported from DrasticRA's Glass.kt): one recording of the background per tick, which every glass panel draws a piece of, blurs, and bends near its
 * edges (refraction, AGSL on Android 13+), under a frost, a tint, a glare and a rim. "lite" draws the frost only; "off" a plain card.
 */
public class Glass extends LinearLayout {
    private static final String AGSL =
            "uniform shader content; uniform float2 size; uniform float radius; uniform float bevel; uniform float refr; uniform float disp;\n" +
            "half4 samp(float2 p) { return content.eval(clamp(p, float2(0.5), size - float2(0.5))); }\n" +
            "half4 main(float2 fc) {\n" +
            "  float2 c = size * 0.5; float2 q = abs(fc - c) - (c - float2(radius));\n" +
            "  float d = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;\n" +
            "  float t = clamp(1.0 + d / bevel, 0.0, 1.0); float k = t * t * (3.0 - 2.0 * t);\n" +
            "  float2 sg = float2(fc.x < c.x ? -1.0 : 1.0, fc.y < c.y ? -1.0 : 1.0); float2 n;\n" +
            "  if (q.x > 0.0 && q.y > 0.0) { n = normalize(q) * sg; } else if (q.x > q.y) { n = float2(sg.x, 0.0); } else { n = float2(0.0, sg.y); }\n" +
            "  float2 off = -n * k * refr;\n" +
            "  half r = samp(fc + off * (1.0 + disp)).r; half4 mid = samp(fc + off); half b = samp(fc + off * (1.0 - disp)).b;\n" +
            "  return half4(r, mid.g, b, 1.0);\n" +
            "}\n";

    /** The background every panel samples (Backdrop records it each tick) */
    static final class Back {
        static View source;
        private static RenderNode node;
        private static final ArrayList<WeakReference<Glass>> views = new ArrayList<>();

        static boolean ready() { return node != null && source != null; }

        static void record() {
            View s = source;
            if (s == null || s.getWidth() <= 0 || s.getHeight() <= 0) return;
            if (node == null) node = new RenderNode("switchu-backdrop");
            node.setPosition(0, 0, s.getWidth(), s.getHeight());
            Canvas c = node.beginRecording(s.getWidth(), s.getHeight());
            try { s.draw(c); } catch (Throwable ignored) {} finally { node.endRecording(); }
        }

        static void tick() {
            if (views.isEmpty()) return;
            record();
            for (Iterator<WeakReference<Glass>> it = views.iterator(); it.hasNext(); ) {
                Glass g = it.next().get();
                if (g == null) it.remove(); else if (g.isShown()) g.invalidate();
            }
        }

        static void draw(Canvas c, View v) {
            RenderNode n = node; View s = source;
            if (n == null || s == null) return;
            int[] a = new int[2], b = new int[2];
            v.getLocationInWindow(a);
            s.getLocationInWindow(b);
            c.translate(b[0] - a[0], b[1] - a[1]);
            c.drawRenderNode(n);
        }
    }

    public static String mode(Context c) { return Su.prefs(c).getString("glass", "full"); }

    private final String mode;
    private float radiusDp = 26;
    public int tintTop, tintBottom;
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), q = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RenderNode node;
    private RuntimeShader agsl;
    private boolean failed, effectSet;
    private int effW, effH;
    private float effR, rpx;
    private final float strength, blurPx, strokeW;
    private LinearGradient tint, glare, rim, frost;

    public Glass(Context c) { this(c, null); }

    public Glass(Context c, String modeOverride) {
        super(c);
        mode = modeOverride != null ? modeOverride : mode(c);
        String s = Su.prefs(c).getString("glass_strength", "normal");
        strength = "soft".equals(s) ? 0.6f : "strong".equals(s) ? 1.5f : 1f;
        blurPx = Su.dp(c, "soft".equals(s) ? 6 : "strong".equals(s) ? 14 : 10);
        strokeW = Su.dp(c, 1) * 1.4f;
        setWillNotDraw(false);
    }

    public Glass radius(float dp) { radiusDp = dp; rebuild(); invalidate(); return this; }

    /** A panel with text to read: a stronger frost, so a busy background (a GIF, a video, hero art) stays behind the words */
    public Glass reading() {
        tintTop = Su.Pal.light ? 0xC8FFFFFF : 0xB0141620;
        tintBottom = Su.Pal.light ? 0xB0FFFFFF : 0x98141620;
        rebuild();
        invalidate();
        return this;
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); rebuild(); }

    private void rebuild() {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        rect.set(0, 0, w, h);
        rpx = Math.min(Su.dp(getContext(), radiusDp), Math.min(w, h) / 2f);
        path.reset();
        path.addRoundRect(rect, rpx, rpx, Path.Direction.CW);
        int tt = tintTop != 0 || tintBottom != 0 ? tintTop : Su.Pal.light ? 0x70FFFFFF : 0x2CFFFFFF;
        int tb = tintTop != 0 || tintBottom != 0 ? tintBottom : Su.Pal.light ? 0x40FFFFFF : 0x12FFFFFF;
        tint = new LinearGradient(0, 0, 0, h, tt, tb, Shader.TileMode.CLAMP);
        glare = new LinearGradient(0, 0, 0, h * 0.55f, Su.Pal.light ? 0x66FFFFFF : 0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
        rim = new LinearGradient(0, 0, w, h, new int[] { 0xDDFFFFFF, 0x33FFFFFF, 0x10FFFFFF, 0x66FFFFFF }, new float[] { 0, 0.35f, 0.7f, 1 }, Shader.TileMode.CLAMP);
        frost = new LinearGradient(0, 0, 0, h, Su.Pal.CARD_T, Su.Pal.CARD_B, Shader.TileMode.CLAMP);
    }

    public void refreshColors() { rebuild(); invalidate(); }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if ("full".equals(mode)) Back.views.add(new WeakReference<>(this)); }

    @Override protected void onDetachedFromWindow() {
        for (Iterator<WeakReference<Glass>> it = Back.views.iterator(); it.hasNext(); ) { Glass g = it.next().get(); if (g == null || g == this) it.remove(); }
        super.onDetachedFromWindow();
    }

    @Override protected void dispatchDraw(Canvas c) {
        if (getWidth() > 0 && getHeight() > 0 && !path.isEmpty()) drawGlass(c);
        super.dispatchDraw(c);
    }

    private void drawGlass(Canvas c) {
        if ("off".equals(mode)) {
            p.setShader(null);
            p.setColor(Su.Pal.light ? 0xFFFFFFFF : 0xFF1C1E27);
            c.drawPath(path, p);
            q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(strokeW); q.setShader(null); q.setColor(Su.Pal.DIV);
            c.drawPath(path, q);
            return;
        }
        boolean refract = "full".equals(mode) && Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated() && Back.ready();
        c.save();
        c.clipPath(path);
        boolean drew = refract && drawRefracted(c);
        if (!drew) { p.setShader(frost); c.drawRect(rect, p); }
        p.setShader(tint); c.drawRect(rect, p);
        p.setShader(glare); c.drawRect(rect, p);
        p.setShader(null);
        c.restore();
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeWidth(strokeW);
        q.setShader(rim);
        c.drawPath(path, q);
        q.setShader(null);
    }

    private boolean drawRefracted(Canvas c) {
        try {
            int w = getWidth(), h = getHeight();
            if (node == null) node = new RenderNode("switchu-glass");
            node.setPosition(0, 0, w, h);
            Canvas rc = node.beginRecording(w, h);
            try { Back.draw(rc, this); } finally { node.endRecording(); }
            if (!effectSet || effW != w || effH != h || effR != rpx) {
                RenderEffect blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP);
                RenderEffect effect = blur;
                if (!failed) {
                    try {
                        if (agsl == null) agsl = new RuntimeShader(AGSL);
                        float md = Math.min(w, h);
                        agsl.setFloatUniform("size", w, h);
                        agsl.setFloatUniform("radius", rpx);
                        agsl.setFloatUniform("bevel", Math.max(1f, Math.min(Su.dp(getContext(), 26), md * 0.45f)));
                        agsl.setFloatUniform("refr", Math.min(Su.dp(getContext(), 16) * strength, md * 0.35f));
                        agsl.setFloatUniform("disp", 0.09f);
                        effect = RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(agsl, "content"), blur);
                    } catch (Throwable t) { failed = true; }
                }
                node.setRenderEffect(effect);
                effectSet = true; effW = w; effH = h; effR = rpx;
            }
            c.drawRenderNode(node);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
