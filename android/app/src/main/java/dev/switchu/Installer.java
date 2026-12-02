package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import dev.nxnative.android.R;
import dev.peanuts.build.BuildRequest;
import dev.peanuts.ui.Library;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Add a game: pick its files (the game, its update, its DLC: NSP, NSZ, XCI, XCZ or .nup, from anywhere, all at once if you like), and SwitchUNative builds
 * it into the games folder, in a folder named after the game. Each file is read by the importer to know what it is (base, update or DLC, which game, which
 * version), so the order and the slot do not matter. The game's store page shows on the right as soon as its file is known.
 */
final class Installer extends Kit.Page implements Shell.Restylable {
    private final Activity a;
    private Pick base, update;
    private final List<Pick> dlcs = new ArrayList<>();
    private String note;
    private boolean reading;
    private LinearLayout left;
    private FrameLayout right;
    private View firstView, installButton;
    private final Runnable artChanged = this::preview;

    /** One title in a picked file, as the importer's probe reads it */
    static final class Pick {
        File file; String tid, app, kind, name, publisher; long version, size;
        String what() { return file.getName(); }
    }

    static void open(Activity a) {
        if (!Folders.gamesChosen(a)) Shell.push(new WhereGames(a, () -> Shell.push(new Installer(a))));
        else Shell.push(new Installer(a));
    }

    private Installer(Activity a) {
        super(a);
        this.a = a;
        Art.listen(artChanged);
        build();
    }

    @Override void closed() { Art.unlisten(artChanged); }
    @Override public void restyle() { build(); }
    @Override View first() { return firstView; }

    private void build() {
        removeAllViews();
        Context c = a;
        setBackgroundColor(Su.alpha(Su.Pal.BG, 0xB8));
        LinearLayout row = Su.row(c);
        row.setGravity(Gravity.TOP);
        row.setPadding(Su.dp(c, 16), Su.dp(c, 14), Su.dp(c, 16), Su.dp(c, 14));
        row.setClipChildren(false);

        Glass lg = new Glass(c).reading();
        lg.radius(32);
        lg.setOrientation(LinearLayout.VERTICAL);
        lg.setPadding(Su.dp(c, 20), Su.dp(c, 18), Su.dp(c, 20), Su.dp(c, 16));
        lg.setClipChildren(false);
        ScrollView ls = new ScrollView(c);
        ls.setVerticalScrollBarEnabled(false);
        ls.setClipChildren(false);
        ls.setClipToPadding(false);
        left = Su.col(c);
        left.setClipChildren(false);
        ls.addView(left);
        lg.addView(ls, Su.ll(Su.MATCH, Su.MATCH));
        row.addView(lg, Su.ll(0, Su.MATCH, 0.46f));
        row.addView(Su.space(c, 14, 1));

        right = new FrameLayout(c);
        right.setClipChildren(false);
        row.addView(right, Su.ll(0, Su.MATCH, 0.54f));
        addView(row, Su.fl(Su.MATCH, Su.MATCH, Gravity.TOP));
        fill();
        preview();
    }

    // ---- The left: the files and Install ----

    private void fill() {
        Context c = a;
        left.removeAllViews();
        firstView = null;
        LinearLayout head = Su.row(c);
        TextView plus = Su.text(c, "+", 28, Su.Pal.onAccent(), Su.TITLE);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(Su.accent(Su.dp(c, 26)));
        plus.setElevation(Su.dp(c, 6));
        head.addView(plus, Su.ll(Su.dp(c, 52), Su.dp(c, 52)));
        LinearLayout ht = Su.col(c);
        ht.setPadding(Su.dp(c, 14), 0, 0, 0);
        ht.addView(Su.title(c, "Add a game", 24));
        TextView hs = Su.body(c, "Pick the game's files. SwitchUNative builds it into your games folder.", 13);
        hs.setPadding(0, Su.dp(c, 3), 0, 0);
        ht.addView(hs);
        head.addView(ht, Su.ll(0, Su.WRAP, 1));
        left.addView(head);
        left.addView(Su.space(c, 1, 14));

        View choose = Kit.pill(c, reading ? "Reading the files…" : base == null ? "Choose files" : "Add more files", R.drawable.su_add, base == null, this::choose);
        left.addView(choose, Su.ll(Su.MATCH, Su.WRAP));
        firstView = choose;
        left.addView(Su.space(c, 1, 10));

        left.addView(slot(R.drawable.pi_game, "Game", base == null ? "The game itself: an NSP, NSZ, XCI, XCZ or .nup" : base.name + "  ·  " + base.what(), base != null, () -> base = null));
        left.addView(slot(R.drawable.pi_update, "Update", update == null ? "Optional. The newest one you have" : "v" + display(update.version) + "  ·  " + update.what(), update != null, () -> update = null));
        String dl = dlcs.isEmpty() ? "Optional. As many as you have" : dlcs.size() == 1 ? "1 add-on  ·  " + dlcs.get(0).what() : dlcs.size() + " add-ons";
        left.addView(slot(R.drawable.pi_dlc, "DLC", dl, !dlcs.isEmpty(), dlcs::clear));
        View where = slot(R.drawable.pi_folder_games, "Install to", new File(Folders.games(a), base == null ? "<Game Name>" : Folders.safeName(nameOf(base), base.tid)).getPath(), false, null);
        where.setOnClickListener(v -> Shell.pickFolder(p -> {
            if (p == null) { Notify.show(a, "Pick a folder on this device's storage", null, R.drawable.pi_warning); return; }
            Folders.useGames(a, new File(p)); fill();
        }));
        left.addView(where);

        String st = status();
        if (st != null) {
            boolean ok = ready();
            TextView t = Kit.tag(c, st, ok ? Su.Pal.GOOD : reading ? Su.Pal.ACC1 : Su.Pal.WARN);
            LinearLayout.LayoutParams lp = Su.ll(Su.WRAP, Su.WRAP);
            lp.topMargin = Su.dp(c, 12);
            left.addView(t, lp);
        }
        TextView go = Kit.pill(c, "Install", R.drawable.pi_download, true, this::install);
        go.setTextSize(17);
        go.setAlpha(ready() ? 1f : 0.45f);
        LinearLayout.LayoutParams gl = Su.ll(Su.MATCH, Su.dp(c, 56));
        gl.topMargin = Su.dp(c, 14);
        left.addView(go, gl);
        installButton = go;
        if (ready()) firstView = go;
        left.addView(Kit.hints(c, "A", "Choose", null, "Y", "Clear", null, "B", "Back", (Runnable) Shell::pop), hintsLp(c));
    }

    private static LinearLayout.LayoutParams hintsLp(Context c) { LinearLayout.LayoutParams lp = Su.ll(Su.WRAP, Su.WRAP); lp.topMargin = Su.dp(c, 14); lp.gravity = Gravity.CENTER_HORIZONTAL; return lp; }

    /** A file's row: a round icon, what it is, the file chosen; A chooses files, Y clears this one */
    private View slot(int icon, String title, String value, boolean set, Runnable clear) {
        Context c = a;
        LinearLayout r = Su.row(c);
        r.setPadding(Su.dp(c, 10), Su.dp(c, 10), Su.dp(c, 12), Su.dp(c, 10));
        r.setBackground(Su.round(Su.Pal.light ? 0x66FFFFFF : 0x1AFFFFFF, Su.dp(c, 22)));
        FrameLayout ic = new FrameLayout(c);
        ic.setBackground(set ? Su.accent(Su.dp(c, 21)) : Su.round(Su.alpha(Su.Pal.ACC1, 0x26), Su.dp(c, 21)));
        ic.addView(Su.icon(c, icon, set ? Su.Pal.onAccent() : Su.Pal.TEXT, 20), Su.fl(Su.dp(c, 20), Su.dp(c, 20), Gravity.CENTER));
        r.addView(ic, Su.ll(Su.dp(c, 42), Su.dp(c, 42)));
        LinearLayout t = Su.col(c);
        t.setPadding(Su.dp(c, 12), 0, Su.dp(c, 6), 0);
        t.addView(Su.text(c, title, 15, Su.Pal.TEXT, Su.BOLD));
        TextView v = Kit.ellipsize(Su.body(c, value, 12.5f), 2);
        v.setPadding(0, Su.dp(c, 3), 0, 0);
        t.addView(v);
        r.addView(t, Su.ll(0, Su.WRAP, 1));
        if (set && clear != null) {
            TextView x = Su.text(c, "✕", 14, Su.Pal.SUB, Su.BOLD);
            x.setGravity(Gravity.CENTER);
            x.setBackground(Su.round(Su.Pal.light ? 0x14000000 : 0x1FFFFFFF, Su.dp(c, 15)));
            x.setOnClickListener(w -> { Su.tick(w); clear.run(); fill(); preview(); });
            r.addView(x, Su.ll(Su.dp(c, 30), Su.dp(c, 30)));
        }
        r.setOnClickListener(w -> choose());
        r.setTag(clear);
        Su.pressable(r);
        Kit.focusable(r);
        LinearLayout.LayoutParams lp = Su.ll(Su.MATCH, Su.WRAP);
        lp.topMargin = Su.dp(c, 8);
        r.setLayoutParams(lp);
        return r;
    }

    @Override boolean key(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_BUTTON_Y) {   // clears the file of the row the controller is on
            if (e.getAction() == KeyEvent.ACTION_UP) {
                View f = a.getCurrentFocus();
                if (f != null && f.getTag() instanceof Runnable) { ((Runnable) f.getTag()).run(); Su.tick(f); fill(); preview(); }
            }
            return true;
        }
        if (k == KeyEvent.KEYCODE_BUTTON_START) { if (e.getAction() == KeyEvent.ACTION_UP) install(); return true; }
        return false;
    }

    private static String display(long v) { return String.valueOf(v); }   // as Peanuts says an update: v65536

    private String nameOf(Pick p) { String n = Folders.profileName(p.tid); return n != null ? n : p.name != null && !p.name.isEmpty() ? p.name : p.tid; }

    private boolean supported() { return base != null && Folders.profileName(base.tid) != null; }

    private boolean ready() { return base != null && !reading && supported() && keys() != null; }

    private String status() {
        if (reading) return "Reading the files…";
        if (note != null) return note;
        if (keys() == null) return "Add your prod.keys first: Settings › Library › Keys";
        if (base == null) return null;
        if (!supported()) return "SwitchUNative cannot play " + nameOf(base) + " yet";
        return "Ready to install" + (update != null ? " with update v" + display(update.version) : "") + (dlcs.isEmpty() ? "" : " and " + dlcs.size() + " DLC");
    }

    private File keys() {
        File k = new File(a.getFilesDir(), "keys/prod.keys");
        return k.isFile() && k.length() > 0 ? k : null;
    }

    // ---- Choosing and reading the files ----

    private void choose() {
        if (reading) return;
        Shell.pick("*/*", true, uris -> {
            reading = true; note = null; fill();
            Su.IO.execute(() -> {
                List<Pick> got = new ArrayList<>();
                List<String> bad = new ArrayList<>();
                for (Uri u : uris) {
                    String p = Library.suPath(u);
                    if (p == null || !new File(p).isFile()) { bad.add(u.getLastPathSegment()); continue; }
                    List<Pick> l = probe(new File(p));
                    if (l.isEmpty()) bad.add(new File(p).getName()); else got.addAll(l);
                }
                Su.UI.post(() -> { reading = false; take(got, bad); });
            });
        });
    }

    private static boolean keysLoaded;

    /** The probe's kind (a word on the PC's importer, a number on the phone's: 0 the base, 1 an update, 2 DLC), else from the title IDs */
    static String kindOf(String k, String tid, String app) {
        switch (k == null ? "" : k.toLowerCase(Locale.ROOT)) {
            case "0": case "base": case "application": return "base";
            case "1": case "update": case "patch": return "update";
            case "2": case "dlc": case "addon": case "addoncontent": return "dlc";
            default:
                if (tid.equals(app)) return "base";
                if (tid.endsWith("800") && tid.substring(0, 13).equals(app.substring(0, 13))) return "update";
                return "dlc";
        }
    }

    private List<Pick> probe(File f) {
        List<Pick> out = new ArrayList<>();
        try {
            File k = keys();
            if (k == null) return out;
            if (!keysLoaded) keysLoaded = dev.peanuts.importer.Native.keys(k.getPath()) == 0;
            String s = dev.peanuts.importer.Native.probe(f.getPath());
            JSONArray arr = s == null ? null : new JSONArray(s);
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Pick p = new Pick();
                p.file = f;
                p.tid = o.optString("title_id").toUpperCase(Locale.ROOT);
                p.app = o.optString("app_id", p.tid).toUpperCase(Locale.ROOT);
                p.kind = kindOf(o.optString("kind"), p.tid, p.app);
                p.version = o.optLong("version");
                p.name = o.optString("name");
                p.publisher = o.optString("publisher");
                p.size = o.optLong("size");
                out.add(p);
            }
        } catch (Throwable ignored) {}
        if (out.isEmpty() && f.getName().toLowerCase(Locale.ROOT).endsWith(".nup")) {   // a .nup the probe does not read: its title ID from its name
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9A-Fa-f]{16})").matcher(f.getName());
            if (m.find()) { Pick p = new Pick(); p.file = f; p.tid = p.app = m.group(1).toUpperCase(Locale.ROOT); p.kind = "base"; p.name = f.getName(); out.add(p); }
        }
        return out;
    }

    /** The picked titles into their slots: the base first (it says which game), then its update (the newest) and its DLC; another game's files are left out */
    private void take(List<Pick> got, List<String> bad) {
        for (Pick p : got) if ("base".equals(p.kind) && (base == null || !base.tid.equals(p.tid))) {
            if (base != null && !base.tid.equals(p.tid)) { update = null; dlcs.clear(); }
            base = p;
        }
        List<String> other = new ArrayList<>();
        for (Pick p : got) {
            if ("base".equals(p.kind)) continue;
            if (base != null && !p.app.equals(base.tid)) { other.add(p.file.getName()); continue; }
            if ("update".equals(p.kind)) { if (update == null || p.version > update.version) update = p; }
            else if ("dlc".equals(p.kind)) { boolean dup = false; for (Pick d : dlcs) dup |= d.tid.equals(p.tid); if (!dup) dlcs.add(p); }
        }
        if (base == null && !got.isEmpty()) note = "Those are an update or DLC: choose the game's own file too";
        else if (!other.isEmpty()) note = "Left out, another game's: " + String.join(", ", other);
        else if (!bad.isEmpty()) note = "Not a game file this app can read (or not on this device's storage): " + String.join(", ", bad);
        else note = null;
        if (base != null) Art.owned(Collections.singletonList(base.tid));
        fill();
        preview();
        if (ready() && installButton != null && !isInTouchMode()) installButton.requestFocus();
    }

    private void install() {
        if (!ready()) { Su.tick(this); if (base == null) choose(); return; }
        String name = nameOf(base);
        BuildRequest r = new BuildRequest(base.tid, name, base.file, update == null ? null : update.file, filesOf(dlcs), Folders.games(a), null);
        Folders.useGames(a, Folders.games(a));
        int id = Library.suInstall(a, r);
        if (id == 0) return;   // the pipeline said why, in its own dialog
        Art.Meta m = Art.meta(a, base.tid, name);
        Notify.show(a, "Installing " + name, "It builds in the background: follow it on Home or in Builds", Art.icon(a, m, false));
        Shell.pop();
    }

    private static List<File> filesOf(List<Pick> l) { List<File> out = new ArrayList<>(); for (Pick p : l) if (!out.contains(p.file)) out.add(p.file); return out; }

    // ---- The right: the game's store page, small ----

    private void preview() {
        if (right == null) return;
        right.removeAllViews();
        Context c = a;
        Glass g = new Glass(c).reading();
        g.radius(32);
        g.setOrientation(LinearLayout.VERTICAL);
        right.addView(g, Su.fl(Su.MATCH, Su.MATCH, Gravity.TOP));
        if (base == null) {
            g.setGravity(Gravity.CENTER);
            g.setPadding(Su.dp(c, 28), Su.dp(c, 28), Su.dp(c, 28), Su.dp(c, 28));
            TextView big = Su.text(c, "+", 54, Su.alpha(Su.Pal.ACC1, 0xCC), Su.TITLE);
            big.setGravity(Gravity.CENTER);
            GradientDrawable ring = Su.round(Su.alpha(Su.Pal.ACC1, 0x14), Su.dp(c, 60), Su.alpha(Su.Pal.ACC1, 0x88), Su.dp(c, 3));
            ring.setStroke(Su.dp(c, 3), Su.alpha(Su.Pal.ACC1, 0x88), Su.dp(c, 10), Su.dp(c, 8));
            big.setBackground(ring);
            g.addView(big, Su.ll(Su.dp(c, 120), Su.dp(c, 120)));
            TextView t = Su.title(c, "Your game shows here", 20);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Su.dp(c, 18), 0, Su.dp(c, 8));
            g.addView(t);
            TextView b = Su.body(c, "Choose the game's file, its update and its DLC: all at once, from anywhere on this device. Each file is read to know what it is.", 13.5f);
            b.setGravity(Gravity.CENTER);
            b.setMaxWidth(Su.dp(c, 360));
            g.addView(b);
            return;
        }
        Art.Meta m = Art.meta(c, base.tid, nameOf(base));
        FrameLayout hero = new FrameLayout(c);
        ImageView hv = new ImageView(c);
        hv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        String hs = Art.hero(c, m);
        if (hs != null) Su.image(hv, hs, 1200); else hv.setImageDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR, Su.Pal.grad()));
        hero.addView(hv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        View shade = new View(c);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0x00000000, 0x00000000, 0xAA000000 }));
        hero.addView(shade, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        String ls = Art.logo(c, m);
        if (ls != null) {
            ImageView lv = new ImageView(c);
            lv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Su.image(lv, ls, 700);
            FrameLayout.LayoutParams lp = Su.fl(Su.MATCH, Su.dp(c, 70), Gravity.CENTER);
            lp.setMargins(Su.dp(c, 60), 0, Su.dp(c, 60), Su.dp(c, 20));
            hero.addView(lv, lp);
        }
        g.addView(hero, Su.ll(Su.MATCH, Su.dp(c, 190)));
        hero.post(() -> Su.clipRound(hero, Su.dp(c, 32)));

        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout body = Su.col(c);
        body.setPadding(Su.dp(c, 20), 0, Su.dp(c, 20), Su.dp(c, 20));
        sv.addView(body);
        g.addView(sv, Su.ll(Su.MATCH, 0, 1));

        LinearLayout who = Su.row(c);
        who.setClipChildren(false);
        FrameLayout ic = new FrameLayout(c);
        int fr = Su.dp(c, 4);
        ic.setPadding(fr, fr, fr, fr);
        ic.setBackground(Su.round(0xFFFFFFFF, Su.dp(c, 40)));
        ic.setElevation(Su.dp(c, 8));
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Su.accent(Su.dp(c, 36)));
        ic.addView(iv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        iv.post(() -> Su.clipCircle(iv));
        String icon = Art.icon(c, m, false);
        if (icon != null) Su.image(iv, icon, 384); else extractIcon(iv);
        LinearLayout.LayoutParams il = Su.ll(Su.dp(c, 80), Su.dp(c, 80));
        il.topMargin = Su.dp(c, 14);
        who.addView(ic, il);
        LinearLayout wt = Su.col(c);
        wt.setPadding(Su.dp(c, 14), Su.dp(c, 8), 0, 0);
        wt.addView(Kit.ellipsize(Su.title(c, nameOf(base), 19), 2));
        String pub = m.publisher != null && !m.publisher.isEmpty() ? m.publisher : base.publisher;
        if (pub != null && !pub.isEmpty()) wt.addView(Su.body(c, pub + (m.release.length() >= 4 ? "  ·  " + m.release.substring(0, 4) : ""), 13));
        who.addView(wt, Su.ll(0, Su.WRAP, 1));
        body.addView(who);

        LinearLayout tags = Su.row(c);
        tags.setPadding(0, Su.dp(c, 12), 0, 0);
        tags.addView(Kit.tag(c, supported() ? "Plays in SwitchUNative" : "Not supported yet", supported() ? Su.Pal.GOOD : Su.Pal.WARN));
        LinearLayout.LayoutParams tl = Su.ll(Su.WRAP, Su.WRAP); tl.leftMargin = Su.dp(c, 8);
        tags.addView(Kit.tag(c, base.size > 0 ? String.format(Locale.ROOT, "%.1f GB", base.size / 1e9) : base.tid, Su.Pal.SUB), tl);
        body.addView(tags);

        if (!m.description.isEmpty()) {
            TextView d = Su.text(c, m.description, 13.5f, Su.Pal.TEXT, Su.BODY);
            d.setLineSpacing(0, 1.3f);
            d.setPadding(0, Su.dp(c, 14), 0, 0);
            d.setMaxLines(7);
            d.setEllipsize(android.text.TextUtils.TruncateAt.END);
            body.addView(d);
        }
        List<String> shots = Art.shots(c, m);
        if (!shots.isEmpty()) {
            HorizontalScrollView hs2 = new HorizontalScrollView(c);
            hs2.setHorizontalScrollBarEnabled(false);
            LinearLayout strip = Su.row(c);
            strip.setPadding(0, Su.dp(c, 14), 0, 0);
            for (int i = 0; i < Math.min(8, shots.size()); i++) {
                ImageView s = new ImageView(c);
                s.setScaleType(ImageView.ScaleType.CENTER_CROP);
                s.setBackground(Su.round(Su.Pal.FIELD, Su.dp(c, 16)));
                Su.image(s, shots.get(i), 640);
                LinearLayout.LayoutParams lp = Su.ll(Su.dp(c, 200), Su.dp(c, 112));
                lp.rightMargin = Su.dp(c, 10);
                strip.addView(s, lp);
                s.post(() -> Su.clipRound(s, Su.dp(c, 16)));
            }
            hs2.addView(strip);
            body.addView(hs2);
        }
        g.setAlpha(0f);
        g.setTranslationX(Su.dp(c, 18));
        g.animate().alpha(1f).translationX(0).setDuration(420).setInterpolator(Su.SPRING).start();
    }

    /** The game's own icon, out of its file (the importer), when no store has one */
    private void extractIcon(ImageView iv) {
        Pick b = base;
        Su.IO.execute(() -> {
            File out = new File(a.getCacheDir(), "switchu-icon-" + b.tid + ".png");
            try { if (!out.isFile()) dev.peanuts.importer.Native.icon(b.file.getPath(), b.tid, out.getPath()); } catch (Throwable ignored) {}
            if (out.isFile()) Su.UI.post(() -> { if (b == base) Su.image(iv, out.getPath(), 384); });
        });
    }

    /** First, once: where the games live */
    static final class WhereGames extends Kit.Page {
        private View firstView;

        WhereGames(Activity a, Runnable then) {
            super(a);
            Context c = a;
            setBackgroundColor(Su.alpha(Su.Pal.BG, 0xC8));
            Glass g = Kit.card(c);
            g.setGravity(Gravity.CENTER_HORIZONTAL);
            g.setPadding(Su.dp(c, 30), Su.dp(c, 26), Su.dp(c, 30), Su.dp(c, 24));
            FrameLayout ic = new FrameLayout(c);
            ic.setBackground(Su.accent(Su.dp(c, 32)));
            ic.addView(Su.icon(c, R.drawable.pi_folder_games, Su.Pal.onAccent(), 30), Su.fl(Su.dp(c, 30), Su.dp(c, 30), Gravity.CENTER));
            g.addView(ic, Su.ll(Su.dp(c, 64), Su.dp(c, 64)));
            TextView t = Su.title(c, "Where should your games live?", 22);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Su.dp(c, 14), 0, Su.dp(c, 8));
            g.addView(t);
            TextView b = Su.body(c, "Each game you add is built into its own folder here, named after the game. The files you pick stay where they are.", 13.5f);
            b.setGravity(Gravity.CENTER);
            b.setMaxWidth(Su.dp(c, 420));
            g.addView(b);
            File def = new File(Folders.root(), "Games");
            View use = Kit.pill(c, "Use " + def.getPath().replace("/storage/emulated/0/", ""), R.drawable.pi_check, true, () -> { Folders.useGames(a, def); Shell.pop(); then.run(); });
            LinearLayout.LayoutParams lp = Su.ll(Su.MATCH, Su.WRAP); lp.topMargin = Su.dp(c, 18);
            g.addView(use, lp);
            View other = Kit.pill(c, "Choose another folder", R.drawable.pi_folder, false, () -> Shell.pickFolder(p -> {
                if (p == null) { Notify.show(a, "Pick a folder on this device's storage", null, R.drawable.pi_warning); return; }
                Folders.useGames(a, new File(p)); Shell.pop(); then.run();
            }));
            LinearLayout.LayoutParams lp2 = Su.ll(Su.MATCH, Su.WRAP); lp2.topMargin = Su.dp(c, 10);
            g.addView(other, lp2);
            firstView = use;
            addView(g, Su.fl(Su.dp(c, 480), Su.WRAP, Gravity.CENTER));
        }

        @Override View first() { return firstView; }
    }

    static Map<String, String> supportedNow() { return Library.suSupported(); }
}
