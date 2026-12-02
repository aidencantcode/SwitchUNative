package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.nxnative.android.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Change a game's icon, hero or logo: the game's own, the official store picture, SteamGridDB's (search by the game's name or another), or a picture of the
 * player's. The pick shows on Home and the store page at once.
 */
final class ArtPicker extends Kit.Page {
    private final Activity a;
    private final String tid, name;
    private String kind;
    private LinearLayout grid;
    private TextView note;
    private EditText search;
    private View firstView;
    private int gen;
    private final List<String> heroTabs = new ArrayList<>();

    static void open(Activity a, String tid, String name, String kind) { Shell.push(new ArtPicker(a, tid, name, kind)); }

    private ArtPicker(Activity a, String tid, String name, String kind) {
        super(a);
        this.a = a; this.tid = tid; this.name = name; this.kind = kind;
        Context c = a;
        setBackgroundColor(Su.alpha(Su.Pal.BG, 0xF2));
        LinearLayout col = Su.col(c);
        col.setPadding(Su.dp(c, 28), Su.dp(c, 20), Su.dp(c, 28), 0);
        LinearLayout head = Su.row(c);
        LinearLayout tt = Su.col(c);
        tt.addView(Su.title(c, "Art", 26));
        tt.addView(Kit.ellipsize(Su.body(c, name, 13.5f), 1));
        head.addView(tt, Su.ll(0, Su.WRAP, 1));
        LinearLayout tabs = Su.row(c);
        for (String k : Art.KINDS) {
            TextView t = Kit.chip(c, k.substring(0, 1).toUpperCase() + k.substring(1), k.equals(kind), () -> { this.kind = k; Shell.pop(); open(a, tid, name, k); });
            LinearLayout.LayoutParams lp = Su.ll(Su.WRAP, Su.WRAP); lp.leftMargin = Su.dp(c, 8);
            tabs.addView(t, lp);
            heroTabs.add(k);
        }
        head.addView(tabs);
        col.addView(head);

        LinearLayout sr = Su.row(c);
        sr.setPadding(0, Su.dp(c, 14), 0, Su.dp(c, 4));
        search = new EditText(c);
        search.setSingleLine(true);
        search.setHint("Search SteamGridDB by name");
        search.setText(Art.clean(name));
        search.setTextColor(Su.Pal.TEXT);
        search.setHintTextColor(Su.Pal.SUB);
        search.setTextSize(14);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(Su.round(Su.Pal.light ? 0xE6FFFFFF : 0x33FFFFFF, Su.dp(c, 20), Su.Pal.DIV, Su.dp(c, 1)));
        search.setPadding(Su.dp(c, 16), Su.dp(c, 10), Su.dp(c, 16), Su.dp(c, 10));
        search.setOnEditorActionListener((v, id, ev) -> { load(search.getText().toString()); return true; });
        sr.addView(search, Su.ll(0, Su.WRAP, 1));
        sr.addView(Su.space(c, 10, 1));
        sr.addView(Kit.pill(c, "Search", R.drawable.pi_search, false, () -> load(search.getText().toString())));
        sr.addView(Su.space(c, 10, 1));
        sr.addView(Kit.pill(c, "Your own", R.drawable.pi_add, true, this::importOwn));
        col.addView(sr);
        note = Su.body(c, "", 13);
        note.setPadding(Su.dp(c, 4), Su.dp(c, 6), 0, Su.dp(c, 4));
        col.addView(note);

        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        grid = Su.col(c);
        grid.setPadding(0, Su.dp(c, 8), 0, Su.dp(c, 30));
        grid.setClipChildren(false);
        sv.addView(grid);
        col.addView(sv, Su.ll(Su.MATCH, 0, 1));
        addView(col, Su.fl(Su.MATCH, Su.MATCH, Gravity.TOP));
        FrameLayout.LayoutParams hl = Su.fl(Su.WRAP, Su.WRAP, Gravity.BOTTOM | Gravity.END);
        hl.setMargins(0, 0, Su.dp(c, 18), Su.dp(c, 14));
        addView(Kit.hints(c, "B", "Back", (Runnable) Shell::pop), hl);
        load(null);
    }

    @Override View first() { return firstView; }

    @Override boolean key(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_BUTTON_L1 || k == KeyEvent.KEYCODE_BUTTON_R1) {   // the shoulders change the kind
            if (e.getAction() == KeyEvent.ACTION_UP) {
                int i = heroTabs.indexOf(kind) + (k == KeyEvent.KEYCODE_BUTTON_L1 ? -1 : 1);
                if (i >= 0 && i < heroTabs.size()) { Shell.pop(); open(a, tid, name, heroTabs.get(i)); }
            }
            return true;
        }
        return false;
    }

    private void importOwn() {
        Shell.pick("image/*", false, uris -> Su.IO.execute(() -> {
            String p = Art.importFile(a, uris.get(0), tid, kind);
            Su.UI.post(() -> {
                if (p == null) { Notify.show(a, "That picture could not be read", null, R.drawable.pi_warning); return; }
                Notify.show(a, "Your " + kind + " is set", name, p);
                Shell.pop();
            });
        }));
    }

    /** The options: the game's own and the store's first, then SteamGridDB's for the name (null: the game's SteamGridDB match) */
    private void load(String query) {
        int my = ++gen;
        grid.removeAllViews();
        firstView = null;
        Art.Meta m = Art.meta(a, tid, name);
        List<Opt> opts = new ArrayList<>();
        opts.add(new Opt(null, "Automatic", "icon".equals(kind) ? "The game's own icon" : "The best match"));
        if ("icon".equals(kind) && m.nlibIcon != null) opts.add(new Opt(m.nlibIcon, "Official", "The store's icon"));
        if ("hero".equals(kind) && m.nlibBanner != null) opts.add(new Opt(m.nlibBanner, "Official", "The store's banner"));
        if ("hero".equals(kind) && m.tgdbFanart != null) opts.add(new Opt(m.tgdbFanart, "TheGamesDB", "Fan art"));
        if ("hero".equals(kind) && m.tgdbBanner != null) opts.add(new Opt(m.tgdbBanner, "TheGamesDB", "Banner"));
        if ("logo".equals(kind) && m.tgdbLogo != null) opts.add(new Opt(m.tgdbLogo, "TheGamesDB", "Clear logo"));
        if ("hero".equals(kind)) for (String s : Art.shots(a, m)) { opts.add(new Opt(s, "Screenshot", null)); if (opts.size() > 6) break; }
        show(opts);
        String key = Art.key(a);
        if (key.isEmpty()) {
            note.setText("SteamGridDB's art needs your own free API key: Studio › Art sources.");
            grid.addView(Kit.pill(a, "Add a SteamGridDB key", R.drawable.pi_key, false, () -> { Shell.pop(); Studio.open(a, "art"); }), Su.ll(Su.WRAP, Su.WRAP));
            return;
        }
        note.setText("Searching SteamGridDB…");
        int gameId = query == null ? m.sgdbId : 0;
        Su.IO.execute(() -> {
            int id = gameId;
            String found = null;
            if (id == 0) { List<Art.Hit> hits = Art.search(query != null ? query : name, key); if (!hits.isEmpty()) { id = hits.get(0).id; found = hits.get(0).name; } }
            else found = m.sgdbName;
            List<Art.Pic> pics = id == 0 ? new ArrayList<>() : Art.pictures(kind, id, key);
            String f = found;
            Su.UI.post(() -> {
                if (my != gen) return;
                if (f == null) { note.setText("SteamGridDB has no game by that name. Try a shorter one."); return; }
                note.setText(pics.isEmpty() ? "SteamGridDB has no " + kind + " for " + f + "." : "SteamGridDB: " + pics.size() + " for " + f);
                List<Opt> more = new ArrayList<>();
                for (Art.Pic p : pics) more.add(new Opt(p.url, null, null, p.thumb));
                show(more);
            });
        });
    }

    private static final class Opt {
        final String src, label, sub, thumb;
        Opt(String src, String label, String sub) { this(src, label, sub, src); }
        Opt(String src, String label, String sub, String thumb) { this.src = src; this.label = label; this.sub = sub; this.thumb = thumb; }
    }

    private void show(List<Opt> opts) {
        Context c = a;
        int w = getResources().getDisplayMetrics().widthPixels - Su.dp(c, 56);
        int cw = "hero".equals(kind) ? Su.dp(c, 300) : "logo".equals(kind) ? Su.dp(c, 220) : Su.dp(c, 140);
        int ch = "hero".equals(kind) ? Su.dp(c, 100) : "logo".equals(kind) ? Su.dp(c, 100) : cw;
        int per = Math.max(1, w / (cw + Su.dp(c, 16)));
        String current = Art.pick(a, tid, kind);
        LinearLayout row = null;
        for (Opt o : opts) {
            if (row == null || row.getChildCount() >= per) { row = Su.row(c); row.setClipChildren(false); row.setPadding(0, Su.dp(c, 8), 0, Su.dp(c, 8)); grid.addView(row); }
            FrameLayout cell = new FrameLayout(c);
            boolean on = o.src == null ? current == null : o.src.equals(current);
            cell.setBackground(Su.round("logo".equals(kind) ? (Su.Pal.light ? 0xFF2A2C36 : 0xFF0E0F14) : Su.Pal.FIELD, Su.dp(c, 18), on ? Su.Pal.ACC1 : 0, on ? Su.dp(c, 3) : 0));
            cell.setElevation(Su.dp(c, 3));
            if (o.thumb != null) {
                ImageView iv = new ImageView(c);
                iv.setScaleType("logo".equals(kind) ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                int pad = "logo".equals(kind) ? Su.dp(c, 12) : 0;
                iv.setPadding(pad, pad, pad, pad);
                Su.image(iv, o.thumb, 640);
                cell.addView(iv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
                iv.post(() -> Su.clipRound(iv, Su.dp(c, 18)));
            }
            if (o.label != null) {
                LinearLayout lab = Su.col(c);
                lab.setGravity(Gravity.CENTER);
                lab.setPadding(Su.dp(c, 8), Su.dp(c, 6), Su.dp(c, 8), Su.dp(c, 6));
                if (o.thumb != null) lab.setBackground(Su.round(0xB0000000, Su.dp(c, 12)));
                TextView l = Su.text(c, o.label, 13, o.thumb != null ? 0xFFFFFFFF : Su.Pal.TEXT, Su.BOLD);
                l.setGravity(Gravity.CENTER);
                lab.addView(l);
                if (o.sub != null && o.thumb == null) { TextView s = Su.body(c, o.sub, 11); s.setGravity(Gravity.CENTER); lab.addView(s); }
                cell.addView(lab, Su.fl(Su.WRAP, Su.WRAP, o.thumb != null ? Gravity.BOTTOM | Gravity.START : Gravity.CENTER));
            }
            cell.setOnClickListener(v -> {
                Art.setPick(a, tid, kind, o.src);
                Notify.show(a, o.src == null ? "Automatic " + kind : "New " + kind + " set", name, o.src != null ? o.src : null);
                Shell.pop();
            });
            Su.pressable(cell);
            Kit.focusable(cell);
            if (firstView == null) firstView = cell;
            LinearLayout.LayoutParams lp = Su.ll(cw, ch);
            lp.rightMargin = Su.dp(c, 16);
            row.addView(cell, lp);
            Su.popIn(cell, Math.min(row.getChildCount(), 8) * 30L);
        }
        if (firstView != null && !isInTouchMode() && findFocus() == null) firstView.post(firstView::requestFocus);
    }
}
