package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.transition.TransitionManager;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.nxnative.android.R;
import dev.peanuts.ui.Library;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * A game's store page: its hero and logo, icon, name, who made it and when, Play (or Build, or what it needs), its description, screenshots (the store's and
 * the player's own), the facts, and its art with Change. For a game the app supports but the player has not added, the same page says how to add it.
 */
final class StorePage extends Kit.Page implements Shell.Restylable {
    private final Activity a;
    private final String tid, name;
    private ScrollView scroll;
    private View firstButton;
    private final Runnable changed = this::rebuild;
    private boolean more;

    static void open(Activity a, String titleId, String name) { Shell.push(new StorePage(a, titleId.toUpperCase(Locale.ROOT), name)); }

    private StorePage(Activity a, String tid, String name) {
        super(a);
        this.a = a; this.tid = tid; this.name = name;
        Art.listen(changed);
        rebuild();
    }

    @Override void closed() { Art.unlisten(changed); }
    @Override public void restyle() { rebuild(); }
    @Override View first() { return firstButton; }

    private Library.SuGame game() { for (Library.SuGame g : Library.suGames(a)) if (g.titleId.equals(tid)) return g; return null; }

    private void rebuild() {
        int y = scroll != null ? scroll.getScrollY() : 0;
        removeAllViews();
        Context c = a;
        Art.Meta m = Art.meta(c, tid, name);
        Library.SuGame g = game();
        Home h = Shell.home();
        String icon = g != null && h != null ? h.iconSrc(g) : Art.icon(c, m, false);
        int screenH = getResources().getDisplayMetrics().heightPixels;

        setBackgroundColor(Su.Pal.BG);
        // the hero behind, which moves at half the scroll's speed
        FrameLayout header = new FrameLayout(c);
        ImageView hero = new ImageView(c);
        hero.setScaleType(ImageView.ScaleType.CENTER_CROP);
        String hs = Art.hero(c, m);
        if (hs == null && icon != null) { hs = icon; hero.setRenderEffect(RenderEffect.createBlurEffect(Su.dp(c, 40), Su.dp(c, 40), Shader.TileMode.CLAMP)); }
        if (hs != null) Su.image(hero, hs, 1600); else hero.setImageDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR, Su.Pal.grad()));
        header.addView(hero, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        View fade = new View(c);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0x33000000, 0x00000000, Su.alpha(Su.Pal.BG, 0x80), Su.Pal.BG }));
        header.addView(fade, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        String ls = Art.logo(c, m);
        if (ls != null) {
            ImageView logo = new ImageView(c);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Su.image(logo, ls, 900);
            FrameLayout.LayoutParams lp = Su.fl(Su.MATCH, (int) (screenH * 0.2f), Gravity.CENTER);
            lp.setMargins(Su.dp(c, 120), 0, Su.dp(c, 120), (int) (screenH * 0.12f));
            header.addView(logo, lp);
        }
        addView(header, Su.fl(Su.MATCH, (int) (screenH * 0.62f), Gravity.TOP));

        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        LinearLayout body = Su.col(c);
        body.setClipChildren(false);
        body.setPadding(Su.dp(c, 32), (int) (screenH * 0.36f), Su.dp(c, 32), Su.dp(c, 40));
        scroll.addView(body);
        scroll.setOnScrollChangeListener((v, x, sy, ox, oy) -> { header.setTranslationY(-sy * 0.5f); header.setAlpha(Math.max(0f, 1f - sy / (screenH * 0.7f))); });
        addView(scroll, Su.fl(Su.MATCH, Su.MATCH, Gravity.TOP));

        // icon, name, maker, the buttons
        LinearLayout top = Su.row(c);
        top.setClipChildren(false);
        top.setGravity(Gravity.BOTTOM);
        FrameLayout tile = new FrameLayout(c);
        int fr = Su.dp(c, 6);
        tile.setPadding(fr, fr, fr, fr);
        tile.setBackground(Su.round(Su.Pal.TILE, Su.dp(c, 30)));
        tile.setElevation(Su.dp(c, 10));
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Su.accent(Su.dp(c, 24)));
        if (icon != null) Su.image(iv, icon, 512);
        tile.addView(iv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        iv.post(() -> Su.clipRound(iv, Su.dp(c, 24)));
        top.addView(tile, Su.ll(Su.dp(c, 140), Su.dp(c, 140)));
        LinearLayout who = Su.col(c);
        who.setPadding(Su.dp(c, 22), 0, 0, Su.dp(c, 6));
        TextView title = Su.title(c, m.name != null && !m.name.isEmpty() ? m.name : name, 30);
        Kit.ellipsize(title, 2);
        who.addView(title);
        StringBuilder by = new StringBuilder();
        if (!m.publisher.isEmpty()) by.append(m.publisher);
        if (!m.developer.isEmpty() && !m.developer.equals(m.publisher)) by.append(by.length() > 0 ? " · " : "").append(m.developer);
        if (m.release.length() >= 4) by.append(by.length() > 0 ? " · " : "").append(m.release.substring(0, 4));
        if (by.length() > 0) { TextView b = Su.body(c, by, 14); b.setPadding(0, Su.dp(c, 6), 0, 0); who.addView(b); }
        LinearLayout chips = Su.row(c);
        chips.setPadding(0, Su.dp(c, 10), 0, 0);
        if (g != null) chips.addView(Kit.tag(c, g.state, g.ready ? Su.Pal.GOOD : g.building ? Su.Pal.ACC1 : g.buildNeeded ? Su.Pal.WARN : Su.Pal.SUB));
        else chips.addView(Kit.tag(c, "Not in your library", Su.Pal.SUB));
        for (String cat : m.categories) { LinearLayout.LayoutParams lp = Su.ll(Su.WRAP, Su.WRAP); lp.leftMargin = Su.dp(c, 8); chips.addView(Kit.tag(c, cat, Su.Pal.ACC2), lp); if (chips.getChildCount() > 3) break; }
        HorizontalScrollView chipScroll = new HorizontalScrollView(c);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(chips);
        who.addView(chipScroll);
        top.addView(who, Su.ll(0, Su.WRAP, 1));
        body.addView(top);

        LinearLayout buttons = Su.row(c);
        buttons.setPadding(0, Su.dp(c, 22), 0, 0);
        if (g != null) {
            String main = g.ready ? "Play" : g.building ? "Build progress" : g.buildNeeded ? "Build" : "Why not yet";
            int mi = g.ready ? R.drawable.pi_play : g.supported ? R.drawable.pi_build : R.drawable.pi_info;
            firstButton = Kit.pill(c, main, mi, true, () -> { if (g.ready || g.building) g.tap.run(); else if (g.buildNeeded) g.build.run(); else g.page.run(); });
            buttons.addView(firstButton);
            if (g.listed) { buttons.addView(Su.space(c, 10, 1)); buttons.addView(Kit.pill(c, "Game settings", R.drawable.pi_settings, false, g.page)); }
            buttons.addView(Su.space(c, 10, 1));
            buttons.addView(Kit.pill(c, "Files", R.drawable.pi_folder_build, false, g.build));
        } else {
            firstButton = Kit.pill(c, "Add your games", R.drawable.pi_folder_games, true, Shell::openSettings);
            buttons.addView(firstButton);
        }
        buttons.addView(Su.space(c, 10, 1));
        buttons.addView(Kit.pill(c, "Art", R.drawable.pi_picture, false, () -> ArtPicker.open(a, tid, name, "icon")));
        HorizontalScrollView bs = new HorizontalScrollView(c);
        bs.setHorizontalScrollBarEnabled(false);
        bs.setClipChildren(false);
        bs.setClipToPadding(false);
        bs.setPadding(Su.dp(c, 10), Su.dp(c, 4), Su.dp(c, 10), Su.dp(c, 8));
        bs.setTranslationX(-Su.dp(c, 10));   // room for the focused button to grow, the row still lined up
        bs.addView(buttons);
        body.addView(bs);
        if (g == null) {
            TextView how = Su.body(c, "SwitchUNative supports this game. Put your own copy of it in your game folder (Settings › Library), and it shows up on Home with a Build button.", 13.5f);
            how.setPadding(Su.dp(c, 4), Su.dp(c, 6), 0, 0);
            body.addView(how);
        }

        // About
        if (!m.description.isEmpty()) {
            body.addView(Kit.section(c, "About this game"));
            Glass about = Kit.card(c);
            TextView d = Su.text(c, m.description, 14.5f, Su.Pal.TEXT, Su.BODY);
            d.setLineSpacing(0, 1.3f);
            d.setMaxLines(more ? Integer.MAX_VALUE : 6);
            about.addView(d);
            if (m.description.length() > 320) {
                TextView mo = Su.text(c, more ? "Show less" : "Read more", 14, Su.Pal.ACC1, Su.BOLD);
                mo.setPadding(0, Su.dp(c, 10), 0, 0);
                about.addView(mo);
                about.setOnClickListener(v -> { more = !more; TransitionManager.beginDelayedTransition(about); d.setMaxLines(more ? Integer.MAX_VALUE : 6); mo.setText(more ? "Show less" : "Read more"); });
                Kit.focusable(about);
            }
            body.addView(about);
        } else if (m.fetched == 0 && m.failedAt == 0) {
            body.addView(Kit.section(c, "About this game"));
            body.addView(Su.body(c, "Asking the store for this game's details…", 14));
        }

        // Screenshots
        List<String> shots = Art.shots(c, m);
        body.addView(Kit.section(c, "Screenshots"));
        HorizontalScrollView hs2 = new HorizontalScrollView(c);
        hs2.setHorizontalScrollBarEnabled(false);
        hs2.setClipChildren(false);
        hs2.setClipToPadding(false);
        LinearLayout strip = Su.row(c);
        strip.setPadding(0, Su.dp(c, 6), 0, Su.dp(c, 6));
        strip.setClipChildren(false);
        int sw = Su.dp(c, 300), sh = sw * 9 / 16;
        for (int i = 0; i < shots.size(); i++) {
            ImageView s = new ImageView(c);
            s.setScaleType(ImageView.ScaleType.CENTER_CROP);
            s.setBackground(Su.round(Su.Pal.FIELD, Su.dp(c, 18)));
            Su.image(s, shots.get(i), 900);
            int at = i;
            s.setOnClickListener(v -> Shell.push(new Lightbox(a, shots, at)));
            Su.pressable(s);
            Kit.focusable(s);
            s.setElevation(Su.dp(c, 4));
            LinearLayout.LayoutParams lp = Su.ll(sw, sh);
            lp.rightMargin = Su.dp(c, 14);
            strip.addView(s, lp);
            s.post(() -> Su.clipRound(s, Su.dp(c, 18)));
        }
        TextView add = Su.text(c, "+\nAdd yours", 15, Su.Pal.SUB, Su.BOLD);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Su.round(Su.alpha(Su.Pal.ACC1, 0x18), Su.dp(c, 18), Su.alpha(Su.Pal.ACC1, 0x66), Su.dp(c, 2)));
        add.setOnClickListener(v -> Shell.pick("image/*", true, uris -> Su.IO.execute(() -> {
            int n = 0;
            for (android.net.Uri u : uris) if (Art.importFile(a, u, tid, "shot") != null) n++;
            int got = n;
            Su.UI.post(() -> Notify.show(a, got == 1 ? "Screenshot added" : got + " screenshots added", m.name != null ? m.name : name, R.drawable.pi_picture));
        })));
        Su.pressable(add);
        Kit.focusable(add);
        strip.addView(add, Su.ll(shots.isEmpty() ? sw : Su.dp(c, 150), sh));
        hs2.addView(strip);
        body.addView(hs2);

        // Facts
        body.addView(Kit.section(c, "Details"));
        Glass facts = Kit.card(c);
        fact(facts, "Title ID", tid);
        if (!m.release.isEmpty()) fact(facts, "Released", m.release);
        if (!m.publisher.isEmpty()) fact(facts, "Publisher", m.publisher);
        if (!m.developer.isEmpty()) fact(facts, "Developer", m.developer);
        if (m.players > 0) fact(facts, "Players", m.players == 1 ? "1" : "Up to " + m.players);
        if (!m.categories.isEmpty()) fact(facts, "Genre", String.join(", ", m.categories));
        java.util.List<String> src = new java.util.ArrayList<>();
        if (m.nlibFound) src.add("Nlib (TitleDB)");
        if (m.tgdbId > 0) src.add("TheGamesDB");
        if (m.sgdbId > 0) src.add("SteamGridDB");
        fact(facts, "Sources", src.isEmpty() ? (Art.key(c).isEmpty() ? "Add your SteamGridDB and TheGamesDB keys in Studio › Art sources" : "None of the sources knows this game yet") : String.join(" · ", src));
        body.addView(facts);

        if (y > 0) scroll.post(() -> scroll.scrollTo(0, y));

        // the back button, over everything
        FrameLayout bb = new FrameLayout(c);
        Glass back = new Glass(c);
        back.radius(24);
        back.setGravity(Gravity.CENTER);
        back.addView(Su.icon(c, R.drawable.su_back, Su.Pal.TEXT, 22));
        back.setOnClickListener(v -> Shell.pop());
        Su.pressable(back);
        bb.addView(back, Su.fl(Su.dp(c, 48), Su.dp(c, 48), Gravity.TOP | Gravity.START));
        FrameLayout.LayoutParams blp = Su.fl(Su.WRAP, Su.WRAP, Gravity.TOP | Gravity.START);
        blp.setMargins(Su.dp(c, 18), Su.dp(c, 14), 0, 0);
        addView(bb, blp);
        addView(Kit.hints(c, "B", "Back", (Runnable) Shell::pop), hintsAt(c));
    }

    private static FrameLayout.LayoutParams hintsAt(Context c) {
        FrameLayout.LayoutParams lp = Su.fl(Su.WRAP, Su.WRAP, Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, Su.dp(c, 18), Su.dp(c, 14));
        return lp;
    }

    private static void fact(Glass card, String k, String v) {
        Context c = card.getContext();
        LinearLayout r = Su.row(c);
        r.setGravity(Gravity.TOP);
        r.setPadding(0, Su.dp(c, 6), 0, Su.dp(c, 6));
        r.addView(Su.text(c, k, 13.5f, Su.Pal.SUB, Su.BOLD), Su.ll(Su.dp(c, 130), Su.WRAP));
        TextView t = Su.text(c, v, 14, Su.Pal.TEXT, Su.BODY);
        t.setTextIsSelectable(false);
        r.addView(t, Su.ll(0, Su.WRAP, 1));
        card.addView(r);
    }

    /** A screenshot full screen: swipe or the pad's left and right for the next */
    static final class Lightbox extends Kit.Page {
        private final List<String> shots;
        private int at;
        private final ImageView img;
        private final TextView where;

        Lightbox(Activity a, List<String> shots, int at) {
            super(a);
            this.shots = shots; this.at = at;
            setBackgroundColor(0xF0000000);
            img = new ImageView(a);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            addView(img, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
            where = Su.text(a, "", 13, 0xCCFFFFFF, Su.BOLD);
            FrameLayout.LayoutParams lp = Su.fl(Su.WRAP, Su.WRAP, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = Su.dp(a, 18);
            addView(where, lp);
            GestureDetector gd = new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) { return true; }
                @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) { if (Math.abs(vx) > Math.abs(vy)) go(vx < 0 ? 1 : -1); else Shell.pop(); return true; }
                @Override public boolean onSingleTapUp(MotionEvent e) { Shell.pop(); return true; }
            });
            setOnTouchListener((v, e) -> gd.onTouchEvent(e));
            show(0);
        }

        private void show(int dir) {
            Su.image(img, shots.get(at), 1920);
            where.setText((at + 1) + " / " + shots.size());
            if (dir != 0) { img.setTranslationX(Su.dp(getContext(), 60) * dir); img.setAlpha(0.3f); img.animate().translationX(0).alpha(1f).setDuration(420).setInterpolator(Su.SPRING).start(); }
        }

        private void go(int d) { int n = at + d; if (n < 0 || n >= shots.size()) return; at = n; Su.tick(this); show(d); }

        @Override boolean key(KeyEvent e) {
            int k = e.getKeyCode();
            if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT || k == KeyEvent.KEYCODE_BUTTON_L1 || k == KeyEvent.KEYCODE_BUTTON_R1) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) go(k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_BUTTON_L1 ? -1 : 1);
                return true;
            }
            if (k == KeyEvent.KEYCODE_BUTTON_A) { if (e.getAction() == KeyEvent.ACTION_UP) Shell.pop(); return true; }
            return false;
        }
    }

    static boolean has(File f) { return f != null && f.isFile(); }
}
