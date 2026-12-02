package dev.switchu;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SwitchUNative's look and its small tools: the palette (light or dark, the accent colours), the fonts, dp, rounded shapes, text, the spring the whole UI moves
 * with, the image loader (memory, then the cache folder, then the network) and plain HTTP for the art sources. Ported from DrasticRA's Ui.kt and Kit.kt.
 */
public final class Su {
    private Su() {}

    public static final Handler UI = new Handler(Looper.getMainLooper());
    static final ExecutorService IO = Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r, "switchu-io"); t.setPriority(Thread.NORM_PRIORITY - 1); return t; });

    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences("switchu", Context.MODE_PRIVATE); }

    /** A short bright chime, four rising notes with a soft tail, made on the spot (no sound file); the media volume, quiet with notifications off */
    public static void chime(Context c) {
        if (c != null && !prefs(c).getBoolean("notify_on", true)) return;
        IO.execute(() -> {
            try {
                int rate = 44100, each = rate * 7 / 100;
                float[] notes = { 1046.5f, 1318.5f, 1568f, 2093f };
                int len = each * notes.length + rate * 7 / 10;
                float[] mix = new float[len];
                for (int n = 0; n < notes.length; n++) {
                    int start = n * each;
                    for (int i = 0; start + i < len; i++) {
                        double t = i / (double) rate, env = Math.exp(-t * 6.0) * Math.min(1.0, t * 300.0);
                        mix[start + i] += (float) ((Math.sin(2 * Math.PI * notes[n] * t) * 0.7 + Math.sin(2 * Math.PI * notes[n] * 2.01 * t) * 0.18) * env);
                    }
                }
                short[] pcm = new short[len];
                for (int i = 0; i < len; i++) pcm[i] = (short) Math.max(-32767, Math.min(32767, mix[i] * 6500));
                android.media.AudioTrack tr = new android.media.AudioTrack.Builder()
                        .setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(new android.media.AudioFormat.Builder().setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(pcm.length * 2).setTransferMode(android.media.AudioTrack.MODE_STATIC).build();
                tr.write(pcm, 0, pcm.length);
                tr.play();
                Thread.sleep(len * 1000L / rate + 150);
                tr.release();
            } catch (Throwable ignored) {}
        });
    }

    /** The rainbow: install progress rings and the finished install's edge glow (closed: the last colour is the first) */
    public static final int[] RAINBOW = { 0xFFFF5C6C, 0xFFFFB443, 0xFFFFF35C, 0xFF34C77B, 0xFF35B6FF, 0xFF8B7CFF, 0xFFFF5CD6, 0xFFFF5C6C };

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24); }

    public static int mix(int a, int b, float t) {
        return Color.argb(Math.round(Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t), Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t), Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    // ---- The palette ----

    /** The colours every SwitchU screen reads (Pal.load after a theme change) */
    public static final class Pal {
        public static boolean light = true;
        public static int BG, CARD_T, CARD_B, FIELD, TEXT, SUB, DIV, TILE, SHADOW;
        public static int ACC1 = 0xFF7C7CFF, ACC2 = 0xFFFF7CC8;
        public static final int GOOD = 0xFF34C77B, WARN = 0xFFFFB443, BAD = 0xFFFF5C6C;

        public static void load(Context c) {
            SharedPreferences p = prefs(c);
            light = !"dark".equals(p.getString("theme", "light"));
            ACC1 = p.getInt("acc1", 0xFF7C7CFF);
            ACC2 = p.getInt("acc2", 0xFFFF7CC8);
            if (light) {
                BG = 0xFFF1F2F7; CARD_T = 0xF2FFFFFF; CARD_B = 0xEEF2F1FA; FIELD = 0xFFE4E5EF; TEXT = 0xFF22232B; SUB = 0xFF757A8F; DIV = 0x1F000000;
                TILE = 0xFFFFFFFF; SHADOW = 0x40303060;
            } else {
                BG = 0xFF0C0D12; CARD_T = 0xE6262935; CARD_B = 0xE6181A22; FIELD = 0xFF2A2E3B; TEXT = 0xFFF1F2F7; SUB = 0xFF8F96AB; DIV = 0x26FFFFFF;
                TILE = 0xFF20232D; SHADOW = 0x80000000;
            }
        }

        public static int[] grad() { return new int[] { ACC1, ACC2 }; }
        public static int[] loop() { return new int[] { ACC1, ACC2, mix(ACC2, 0xFFFFFFFF, 0.5f), ACC2, ACC1 }; }
        /** Words in the accent on a tonal fill or the page: a little darker in light mode, lighter in dark, so they read */
        public static int accentInk() { return light ? mix(ACC1, 0xFF000000, 0.28f) : mix(ACC1, 0xFFFFFFFF, 0.3f); }

        /** Text on the accent: black on a light accent, white on a dark one */
        public static int onAccent() { return luma(ACC1) > 0.62f ? 0xFF15161C : 0xFFFFFFFF; }
    }

    public static float luma(int c) { return (0.2126f * Color.red(c) + 0.7152f * Color.green(c) + 0.0722f * Color.blue(c)) / 255f; }

    // ---- Fonts ----

    public static Typeface TITLE = Typeface.create("sans-serif", Typeface.BOLD);
    public static Typeface BODY = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    /** A font the player picked (Studio › Colors › Font): files/switchu/font.ttf */
    public static void loadFonts(Context c) {
        File f = new File(dir(c), "font.ttf");
        if (f.isFile()) {
            try { Typeface t = Typeface.createFromFile(f); TITLE = Typeface.create(t, Typeface.BOLD); BOLD = TITLE; BODY = t; return; } catch (Throwable ignored) {}
        }
        TITLE = Typeface.create("sans-serif", Typeface.BOLD);   // two weights in all: bold for titles and labels, medium for the rest
        BODY = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    }

    public static File dir(Context c) { File d = new File(c.getFilesDir(), "switchu"); d.mkdirs(); return d; }

    /** SwitchUNative/Data/<sub> on the device's storage (the store's game info, the player's art picks): kept across reinstalls, out of Android's
     *  cache cleaning. Without all-files access, the app's own folder */
    public static File data(Context c, String sub) { return shared(c, "Data", sub, new File(dir(c), sub)); }

    /** SwitchUNative/Cache/<sub> (downloaded pictures, their thumbnails): safe to delete, rebuilt as needed */
    public static File cache(Context c, String sub) { return shared(c, "Cache", sub, new File(c.getCacheDir(), "switchu-" + sub)); }

    private static File shared(Context c, String top, String sub, File fallback) {
        File d = android.os.Environment.isExternalStorageManager() ? new File(new File(Folders.root(), top), sub) : fallback;
        if (!d.isDirectory()) {
            d.mkdirs();
            File nm = new File(d.getParentFile(), ".nomedia");   // pictures in it stay out of the gallery
            if (android.os.Environment.isExternalStorageManager() && !nm.exists()) try { nm.createNewFile(); } catch (Exception ignored) {}
        }
        return d;
    }

    /** Once: what earlier versions kept in the app's folders moves to SwitchUNative/Data and Cache (copied, then the old copy deleted) */
    static void moveToShared(Context c) {
        if (!android.os.Environment.isExternalStorageManager() || prefs(c).getBoolean("moved_shared", false)) return;
        Context app = c.getApplicationContext();
        IO.execute(() -> {
            try {
                move(new File(dir(app), "meta"), data(app, "meta"));
                move(new File(dir(app), "art"), data(app, "art"));
                move(new File(app.getCacheDir(), "switchu-img"), cache(app, "images"));
                prefs(app).edit().putBoolean("moved_shared", true).apply();
            } catch (Throwable ignored) {}
        });
    }

    private static void move(File from, File to) throws java.io.IOException {
        if (!from.isDirectory() || from.equals(to)) return;
        File[] l = from.listFiles();
        if (l != null) for (File f : l) {
            File t = new File(to, f.getName());
            if (f.isDirectory()) { t.mkdirs(); move(f, t); continue; }
            if (!t.exists()) Folders.copy(f, t);
            f.delete();
        }
        from.delete();
    }

    /** The bytes the cache folders hold (Studio shows it) */
    static long cacheBytes(Context c) { return Folders.size(cache(c, "images")) + Folders.size(cache(c, "thumbs")); }

    static void clearCache(Context c) {
        MEM.evictAll();
        Folders.deleteTree(cache(c, "images"));
        Folders.deleteTree(cache(c, "thumbs"));
    }

    // ---- Shapes ----

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static GradientDrawable round(int color, float radiusPx, int stroke, int strokePx) {
        GradientDrawable g = round(color, radiusPx);
        if (strokePx > 0) g.setStroke(strokePx, stroke);
        return g;
    }

    /** The accent as a solid fill: the one primary action of a screen, a selected dock item, a letter tile */
    public static GradientDrawable accent(float radiusPx) { return round(Pal.ACC1, radiusPx); }

    /** A selected chip or sidebar entry: the accent, faint, under accent-coloured words (Pal.accentInk) */
    public static GradientDrawable tonal(float radiusPx) { return round(alpha(Pal.ACC1, Pal.light ? 0x2E : 0x3A), radiusPx); }

    public static void clipRound(View v, float radiusPx) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) { o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx); }
        });
        v.setClipToOutline(true);
    }

    public static void clipCircle(View v) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) { o.setOval(0, 0, view.getWidth(), view.getHeight()); }
        });
        v.setClipToOutline(true);
    }

    // ---- Text and small views ----

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(scale(sp));
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** The type scale, four sizes: 12 captions and tags, 15 body and rows, 18 headings, 26 page titles; any size asked for takes the nearest */
    public static float scale(float sp) { return sp <= 13f ? 12f : sp <= 16.5f ? 15f : sp <= 21f ? 18f : 26f; }

    public static TextView title(Context c, CharSequence s, float sp) { TextView t = text(c, s, sp, Pal.TEXT, TITLE); t.setLetterSpacing(-0.01f); return t; }
    public static TextView body(Context c, CharSequence s, float sp) { TextView t = text(c, s, sp, Pal.SUB, BODY); t.setLineSpacing(0, 1.2f); return t; }

    private static android.content.res.Resources.Theme iconTheme;

    /**
     * A drawable for tinting. Peanuts' icons (pi_*) take their inks from theme attributes (?attr/pnIconInk, values/peanuts_icons.xml) that the activity's
     * theme does not set, so they are inflated under one of Peanuts' icon styles: opaque inks the tint then recolours
     */
    public static Drawable drawable(Context c, int res) {
        if (iconTheme == null) {
            iconTheme = c.getResources().newTheme();
            iconTheme.setTo(c.getTheme());
            int s = c.getResources().getIdentifier("PeanutsIconOnBanana", "style", c.getPackageName());
            if (s != 0) iconTheme.applyStyle(s, true);
        }
        return c.getResources().getDrawable(res, iconTheme).mutate();
    }

    public static ImageView icon(Context c, int res, int tint, int sizeDp) {
        ImageView i = new ImageView(c);
        i.setImageDrawable(drawable(c, res));
        i.setImageTintList(ColorStateList.valueOf(tint));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return i;
    }

    public static LinearLayout.LayoutParams ll(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    public static LinearLayout.LayoutParams ll(int w, int h, float weight) { return new LinearLayout.LayoutParams(w, h, weight); }
    public static FrameLayout.LayoutParams fl(int w, int h, int gravity) { return new FrameLayout.LayoutParams(w, h, gravity); }
    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    public static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    public static View space(Context c, int wDp, int hDp) { View v = new View(c); v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), dp(c, hDp))); return v; }

    public static void tick(View v) { v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); }
    public static void press(View v) { v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); }

    // ---- Motion ----

    /** A damped spring as an interpolator: ratio < 1 overshoots once and settles (DrasticRA's popups, animate-ui's spring defaults) */
    public static final class Spring implements Interpolator {
        private final float zeta, omega;
        public Spring(float dampingRatio, float stiffness) { zeta = dampingRatio; omega = stiffness; }
        public Spring(float dampingRatio) { this(dampingRatio, 12f); }
        @Override public float getInterpolation(float t) {
            if (t >= 1f) return 1f;
            if (zeta >= 1f) return (float) (1 - (1 + omega * t) * Math.exp(-omega * t));
            double wd = omega * Math.sqrt(1 - zeta * zeta);
            double e = Math.exp(-zeta * omega * t);
            return (float) (1 - e * (Math.cos(wd * t) + zeta * omega / wd * Math.sin(wd * t)));
        }
    }

    public static final Interpolator SPRING = new Spring(0.72f, 11f);
    public static final Interpolator SOFT = new Spring(0.9f, 10f);
    public static final Interpolator BOUNCE = new Spring(0.5f, 12f);

    /** Whether the player asked for less motion (Studio › Home › Motion) */
    public static boolean calm(Context c) { return prefs(c).getBoolean("calm", false); }

    public static void popIn(View v, long delay) {
        v.setAlpha(0f); v.setScaleX(0.86f); v.setScaleY(0.86f); v.setTranslationY(dp(v.getContext(), 14));
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setStartDelay(delay).setDuration(620).setInterpolator(SPRING).start();
    }

    /** Pressed feel: the view dips while a finger is on it and springs back */
    public static void pressable(View v) {
        v.setOnTouchListener((x, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN: x.animate().scaleX(0.94f).scaleY(0.94f).setDuration(120).setInterpolator(SOFT).start(); break;
                case android.view.MotionEvent.ACTION_UP: case android.view.MotionEvent.ACTION_CANCEL:
                    x.animate().scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(BOUNCE).start(); break;
                default:
            }
            return false;
        });
    }

    // ---- Images: memory, disk, network ----

    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>((int) Math.min(64L << 20, Runtime.getRuntime().maxMemory() / 6)) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    private static final Map<String, List<Img>> WAIT = new HashMap<>();

    public interface Img { void got(Bitmap b); }

    static String md5(String s) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    public static Bitmap cached(String src, int maxPx) { return src == null ? null : MEM.get(src + "@" + maxPx); }

    /**
     * An image from a URL (https; http is upgraded), a file path or "file:" path, at most maxPx on its longer side, on the main thread when it is ready
     * (null when it cannot be had). One download per source however many views wait for it.
     */
    public static void image(Context c, String src, int maxPx, Img done) {
        if (src == null || src.isEmpty()) { done.got(null); return; }
        String key = src + "@" + maxPx;
        Bitmap hit = MEM.get(key);
        if (hit != null) { done.got(hit); return; }
        synchronized (WAIT) {
            List<Img> w = WAIT.get(key);
            if (w != null) { w.add(done); return; }
            w = new ArrayList<>(); w.add(done); WAIT.put(key, w);
        }
        Context app = c.getApplicationContext();
        IO.execute(() -> {
            Bitmap b = null;
            try {
                File f;
                boolean web = src.startsWith("http");
                f = web ? new File(cache(app, "images"), md5(src)) : new File(src.startsWith("file:") ? src.substring(5) : src);
                // a thumbnail made before at this size: a small file, decoded at once (a picture of the player's own is checked against its date)
                File th = new File(cache(app, "thumbs"), md5(key) + ".webp");
                if (th.isFile() && th.length() > 0 && (web || th.lastModified() >= f.lastModified())) b = BitmapFactory.decodeFile(th.getPath());
                if (b == null) {
                    if (web && !f.isFile()) { byte[] d = get(src, null); if (d != null) { f.getParentFile().mkdirs(); File tmp = new File(f.getPath() + ".part"); try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(d); } tmp.renameTo(f); } }
                    if (f.isFile()) b = decode(f, maxPx);
                    if (b != null && maxPx <= 1024 && Math.max(b.getWidth(), b.getHeight()) < 4096) {   // keep the decoded size for next time
                        Bitmap keep = b;
                        try (FileOutputStream o = new FileOutputStream(th)) { keep.compress(Bitmap.CompressFormat.WEBP_LOSSY, 88, o); } catch (Throwable x) { th.delete(); }
                    }
                }
            } catch (Throwable ignored) {}
            Bitmap res = b;
            if (res != null) MEM.put(key, res);
            UI.post(() -> {
                List<Img> w;
                synchronized (WAIT) { w = WAIT.remove(key); }
                if (w != null) for (Img i : w) i.got(res);
            });
        });
    }

    static Bitmap decode(File f, int maxPx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxPx) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        return BitmapFactory.decodeFile(f.getPath(), o);
    }

    /** Into an ImageView with a short fade; the view's tag guards against a late answer for a view reused for another image */
    public static void image(ImageView v, String src, int maxPx) {
        v.setTag(src);
        Bitmap hit = cached(src, maxPx);
        if (hit != null) { v.setImageBitmap(hit); return; }
        image(v.getContext(), src, maxPx, b -> {
            if (b == null || src == null || !src.equals(v.getTag())) return;
            v.setImageBitmap(b);
            v.setAlpha(0f);
            v.animate().alpha(1f).setDuration(260).start();
        });
    }

    // ---- HTTP ----

    private static final ThreadLocal<Integer> LAST = ThreadLocal.withInitial(() -> 0);

    /** The HTTP status of this thread's last request (0: none reached the server) */
    static int lastCode() { return LAST.get(); }

    /** A GET's body, null on any failure; auth: a bearer token or null */
    static byte[] get(String url, String auth) {
        if (url.startsWith("http://")) url = "https://" + url.substring(7);
        HttpURLConnection h = null;
        LAST.set(0);
        try {
            for (int hop = 0; hop < 4; hop++) {
                h = (HttpURLConnection) new URL(url).openConnection();
                h.setConnectTimeout(12000);
                h.setReadTimeout(20000);
                h.setRequestProperty("User-Agent", "SwitchUNative");
                if (auth != null) h.setRequestProperty("Authorization", "Bearer " + auth);
                h.setInstanceFollowRedirects(false);
                int code = h.getResponseCode();
                if (code >= 300 && code < 400 && h.getHeaderField("Location") != null) {
                    url = new URL(new URL(url), h.getHeaderField("Location")).toString();
                    if (url.startsWith("http://")) url = "https://" + url.substring(7);
                    h.disconnect();
                    continue;
                }
                LAST.set(code);
                if (code != 200) return null;
                try (InputStream in = h.getInputStream()) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buf = new byte[1 << 16];
                    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                    return out.toByteArray();
                }
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            if (h != null) h.disconnect();
        }
    }

    static JSONObject json(String url, String auth) {
        byte[] d = get(url, auth);
        if (d == null) return null;
        try { return new JSONObject(new String(d, "UTF-8")); } catch (Exception e) { return null; }
    }
}
