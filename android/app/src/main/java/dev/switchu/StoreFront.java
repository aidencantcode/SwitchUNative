package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.nxnative.android.R;
import dev.peanuts.ui.Library;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The Store: every game this app version supports, with its art and store page, in sections a sidebar picks (Featured, All games, Your library, Search).
 * Nothing is sold or downloaded here: a game plays once the player adds their own copy.
 */
final class StoreFront extends Kit.Page implements Shell.Restylable {
    private final Activity a;
    private String section = "featured", query = "";
    private LinearLayout content, side;
    private View firstView;
    private final Runnable fillLater = this::fill;
    // Info that arrives later (a game's art, fetched on the first visit) changes only the pictures it concerns, where they are: the page is not made
    // again, so the scroll, the selection and the frame rate stay as they are
    private final Runnable changed = () -> { removeCallbacks(this.refreshArt); postDelayed(this.refreshArt, 300); };
    private final List<Object[]> pics = new ArrayList<>();   // { ImageView, Runnable giving its source, max px }
    private final Runnable refreshArt = () -> {
        for (Object[] p : pics) {
            ImageView v = (ImageView) p[0];
            String now = ((java.util.function.Supplier<String>) p[1]).get();
            if (now != null && !now.equals(v.getTag())) Su.image(v, now, (Integer) p[2]);
        }
    };

    private void pic(ImageView v, java.util.function.Supplier<String> src, int maxPx) {
        pics.add(new Object[] { v, src, maxPx });
        String s = src.get();
        if (s != null) Su.image(v, s, maxPx);
    }

    static void open(Activity a) { Shell.push(new StoreFront(a)); }

    private StoreFront(Activity a) { super(a); this.a = a; Art.listen(changed); build(); }

    @Override void closed() { Art.unlisten(changed); }
    @Override public void restyle() { build(); }
    @Override View first() { return firstView; }

    private void build() {
        removeAllViews();
        Context c = a;
        setBackgroundColor(Su.alpha(Su.Pal.BG, 0xB8));
        LinearLayout row = Su.row(c);
        row.setGravity(Gravity.TOP);
        side = Su.col(c);
        Glass sg = new Glass(c).reading();
        sg.radius(30);
        sg.setOrientation(LinearLayout.VERTICAL);
        sg.setPadding(Su.dp(c, 10), Su.dp(c, 18), Su.dp(c, 10), Su.dp(c, 18));
        TextView brand = Su.text(c, "Store", 26, Su.Pal.ACC1, Su.TITLE);
        brand.setPadding(Su.dp(c, 12), 0, 0, Su.dp(c, 14));
        sg.addView(brand);
        sg.addView(side);
        LinearLayout.LayoutParams sl = Su.ll(Su.dp(c, 190), Su.MATCH);
        sl.setMargins(Su.dp(c, 14), Su.dp(c, 14), 0, Su.dp(c, 14));
        row.addView(sg, sl);
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        content = Su.col(c);
        content.setPadding(Su.dp(c, 24), Su.dp(c, 18), Su.dp(c, 24), Su.dp(c, 40));
        content.setClipChildren(false);
        sv.addView(content);
        row.addView(sv, Su.ll(0, Su.MATCH, 1));
        addView(row, Su.fl(Su.MATCH, Su.MATCH, Gravity.TOP));
        FrameLayout.LayoutParams hl = Su.fl(Su.WRAP, Su.WRAP, Gravity.BOTTOM | Gravity.END);
        hl.setMargins(0, 0, Su.dp(c, 18), Su.dp(c, 14));
        addView(Kit.hints(c, "B", "Back", (Runnable) Shell::pop), hl);
        sideItems();
        fill();
    }

    private void sideItems() {
        side.removeAllViews();
        String[][] items = { { "featured", "Featured" }, { "all", "All games" }, { "library", "Your library" }, { "search", "Search" } };
        int[] icons = { R.drawable.su_store, R.drawable.pi_library, R.drawable.pi_game, R.drawable.pi_search };
        for (int i = 0; i < items.length; i++) {
            String key = items[i][0];
            boolean on = key.equals(section);
            LinearLayout r = Su.row(a);
            r.setPadding(Su.dp(a, 12), Su.dp(a, 12), Su.dp(a, 12), Su.dp(a, 12));
            r.setBackground(on ? Su.tonal(Su.dp(a, 18)) : Su.round(0, Su.dp(a, 18)));
            r.addView(Su.icon(a, icons[i], on ? Su.Pal.accentInk() : Su.Pal.TEXT, 22));
            TextView t = Su.text(a, items[i][1], 15, on ? Su.Pal.accentInk() : Su.Pal.TEXT, Su.BOLD);
            t.setPadding(Su.dp(a, 12), 0, 0, 0);
            r.addView(t);
            r.setOnClickListener(v -> { if (!key.equals(section)) { section = key; Su.tick(v); sideItems(); fill(); } });
            Kit.focusable(r);
            Su.pressable(r);
            LinearLayout.LayoutParams lp = Su.ll(Su.MATCH, Su.WRAP);
            lp.bottomMargin = Su.dp(a, 6);
            side.addView(r, lp);
            if (on) firstView = r;
        }
    }

    private static final class G { String tid, name; Library.SuGame mine; }

    private List<G> games() {
        Map<String, String> sup = Library.suSupported();
        List<Library.SuGame> mine = Library.suGames(a);
        List<G> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Library.SuGame g : mine) { G x = new G(); x.tid = g.titleId; x.name = g.name; x.mine = g; out.add(x); seen.add(g.titleId); }
        for (Map.Entry<String, String> e : sup.entrySet()) {
            String id = e.getKey().toUpperCase(Locale.ROOT);
            if (seen.contains(id)) continue;
            G x = new G(); x.tid = id; x.name = e.getValue(); out.add(x);
        }
        return out;
    }

    private void fill() {
        if (content == null) return;
        content.removeAllViews();
        pics.clear();
        Context c = a;
        List<G> all = games();
        switch (section) {
            case "featured": {
                TextView banner = Su.text(c, "Featured", 22, 0xFFFFFFFF, Su.TITLE);
                banner.setPadding(Su.dp(c, 24), Su.dp(c, 12), Su.dp(c, 24), Su.dp(c, 12));
                banner.setBackground(Su.accent(Su.dp(c, 26)));
                banner.setElevation(Su.dp(c, 6));
                content.addView(banner, Su.ll(Su.WRAP, Su.WRAP));
                List<G> feat = new ArrayList<>();
                for (G g : all) { Art.Meta m = Art.meta(c, g.tid, g.name); if (Art.hero(c, m) != null) feat.add(g); if (feat.size() >= 10) break; }
                if (feat.isEmpty()) feat.addAll(all.subList(0, Math.min(8, all.size())));
                content.addView(Kit.section(c, "Spotlight"));
                HorizontalScrollView hs = new HorizontalScrollView(c);
                hs.setHorizontalScrollBarEnabled(false);
                hs.setClipChildren(false);
                hs.setClipToPadding(false);
                LinearLayout strip = Su.row(c);
                strip.setClipChildren(false);
                strip.setPadding(0, Su.dp(c, 6), 0, Su.dp(c, 10));
                for (G g : feat) strip.addView(bigCard(g));
                hs.addView(strip);
                content.addView(hs);
                List<G> lib = new ArrayList<>();
                for (G g : all) if (g.mine != null) lib.add(g);
                if (!lib.isEmpty()) { content.addView(Kit.section(c, "In your library")); content.addView(grid(lib)); }
                content.addView(Kit.section(c, "Every game SwitchUNative plays"));
                content.addView(grid(all));
                break;
            }
            case "library": {
                List<G> lib = new ArrayList<>();
                for (G g : all) if (g.mine != null) lib.add(g);
                content.addView(Su.title(c, "Your library", 24));
                if (lib.isEmpty()) { TextView t = Su.body(c, "No games yet. Add your game folder in Settings › Library.", 14); t.setPadding(0, Su.dp(c, 12), 0, 0); content.addView(t); }
                else content.addView(grid(lib));
                break;
            }
            case "search": {
                EditText f = new EditText(c);
                f.setSingleLine(true);
                f.setHint("Find a game");
                f.setText(query);
                f.setTextColor(Su.Pal.TEXT);
                f.setHintTextColor(Su.Pal.SUB);
                f.setTextSize(16);
                f.setBackground(Su.round(Su.Pal.light ? 0xE6FFFFFF : 0x33FFFFFF, Su.dp(c, 22), Su.Pal.DIV, Su.dp(c, 1)));
                f.setPadding(Su.dp(c, 18), Su.dp(c, 12), Su.dp(c, 18), Su.dp(c, 12));
                content.addView(f, Su.ll(Su.MATCH, Su.WRAP));
                LinearLayout results = Su.col(c);
                content.addView(results);
                Runnable show = () -> {
                    results.removeAllViews();
                    List<G> hit = new ArrayList<>();
                    String q = query.toLowerCase(Locale.ROOT).trim();
                    for (G g : all) if (q.isEmpty() || g.name.toLowerCase(Locale.ROOT).contains(q) || g.tid.toLowerCase(Locale.ROOT).contains(q)) hit.add(g);
                    results.addView(Kit.section(c, hit.size() + (hit.size() == 1 ? " game" : " games")));
                    results.addView(grid(hit));
                };
                f.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int st, int co, int af) {}
                    @Override public void onTextChanged(CharSequence s, int st, int be, int co) {}
                    @Override public void afterTextChanged(Editable s) { query = s.toString(); show.run(); }
                });
                show.run();
                break;
            }
            default: {
                content.addView(Su.title(c, "All games", 24));
                TextView t = Su.body(c, all.size() + " games play in this version. Each one needs your own copy.", 13.5f);
                t.setPadding(0, Su.dp(c, 6), 0, 0);
                content.addView(t);
                content.addView(grid(all));
            }
        }
    }

    private String iconFor(G g) {
        Art.Meta m = Art.meta(a, g.tid, g.name);
        File own = Library.suIconFile(a, g.tid);
        String s = Art.icon(a, m, own != null);
        return s != null ? s : own != null ? own.getPath() : null;
    }

    /** A wide card: the game's hero or banner, its icon and name over it */
    private View bigCard(G g) {
        Context c = a;
        Art.Meta m = Art.meta(c, g.tid, g.name);
        FrameLayout card = new FrameLayout(c);
        card.setBackground(Su.round(Su.Pal.FIELD, Su.dp(c, 24)));
        card.setElevation(Su.dp(c, 6));
        ImageView bg = new ImageView(c);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setImageDrawable(new GradientDrawable(GradientDrawable.Orientation.TL_BR, Su.Pal.grad()));
        pic(bg, () -> Art.hero(c, Art.meta(c, g.tid, g.name)), 900);
        card.addView(bg, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        View shade = new View(c);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0x00000000, 0x00000000, 0xCC000000 }));
        card.addView(shade, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
        LinearLayout lab = Su.row(c);
        lab.setPadding(Su.dp(c, 14), 0, Su.dp(c, 14), Su.dp(c, 12));
        ImageView ic = new ImageView(c);
        ic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ic.setBackground(Su.round(0xFFFFFFFF, Su.dp(c, 12)));
        pic(ic, () -> iconFor(g), 256);
        lab.addView(ic, Su.ll(Su.dp(c, 44), Su.dp(c, 44)));
        ic.post(() -> Su.clipRound(ic, Su.dp(c, 12)));
        LinearLayout tx = Su.col(c);
        tx.setPadding(Su.dp(c, 10), 0, 0, 0);
        tx.addView(Kit.ellipsize(Su.text(c, g.name, 15, 0xFFFFFFFF, Su.TITLE), 1));
        tx.addView(Kit.ellipsize(Su.text(c, g.mine != null ? g.mine.state : m.publisher.isEmpty() ? "Supported" : m.publisher, 12, 0xCCFFFFFF, Su.BOLD), 1));
        lab.addView(tx, Su.ll(0, Su.WRAP, 1));
        card.addView(lab, Su.fl(Su.MATCH, Su.WRAP, Gravity.BOTTOM));
        card.setOnClickListener(v -> StorePage.open(a, g.tid, g.name));
        Su.pressable(card);
        Kit.focusable(card);
        LinearLayout.LayoutParams lp = Su.ll(Su.dp(c, 340), Su.dp(c, 190));
        lp.rightMargin = Su.dp(c, 16);
        card.setLayoutParams(lp);
        card.post(() -> Su.clipRound(card, Su.dp(c, 24)));
        return card;
    }

    private View grid(List<G> list) {
        Context c = a;
        LinearLayout g = Su.col(c);
        g.setClipChildren(false);
        int cell = Su.dp(c, 118), gap = Su.dp(c, 16);
        int avail = getResources().getDisplayMetrics().widthPixels - Su.dp(c, 190 + 14 + 48 + 20);
        int per = Math.max(2, avail / (cell + gap));
        LinearLayout row = null;
        int n = 0;
        for (G x : list) {
            if (row == null || row.getChildCount() >= per) { row = Su.row(c); row.setGravity(Gravity.TOP); row.setClipChildren(false); row.setPadding(0, Su.dp(c, 8), 0, Su.dp(c, 4)); g.addView(row); }
            LinearLayout one = Su.col(c);
            one.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout t = new FrameLayout(c);
            int fr = Su.dp(c, 4);
            t.setPadding(fr, fr, fr, fr);
            t.setBackground(Su.round(Su.Pal.TILE, Su.dp(c, 22)));
            t.setElevation(Su.dp(c, 4));
            TextView letter = Su.text(c, x.name.substring(0, 1), 30, 0xFFFFFFFF, Su.TITLE);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(Su.accent(Su.dp(c, 18)));
            t.addView(letter, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic(iv, () -> iconFor(x), 384);
            t.addView(iv, Su.fl(Su.MATCH, Su.MATCH, Gravity.CENTER));
            iv.post(() -> Su.clipRound(iv, Su.dp(c, 18)));
            if (x.mine == null) t.setAlpha(0.92f);
            one.addView(t, Su.ll(cell, cell));
            TextView nm = Su.text(c, x.name, 12.5f, Su.Pal.TEXT, Su.BOLD);
            nm.setGravity(Gravity.CENTER);
            nm.setPadding(0, Su.dp(c, 8), 0, 0);
            Kit.ellipsize(nm, 2);
            one.addView(nm, Su.ll(cell, Su.WRAP));
            if (x.mine != null) { TextView s = Su.text(c, x.mine.state, 11, x.mine.ready ? Su.Pal.GOOD : Su.Pal.SUB, Su.BOLD); s.setGravity(Gravity.CENTER); one.addView(s, Su.ll(cell, Su.WRAP)); }
            t.setOnClickListener(v -> StorePage.open(a, x.tid, x.name));
            Su.pressable(t);
            Kit.focusable(t);
            LinearLayout.LayoutParams lp = Su.ll(cell, Su.WRAP);
            lp.rightMargin = gap;
            row.addView(one, lp);
            if (n++ < 16) Su.popIn(one, n * 25L);
        }
        return g;
    }

    @Override boolean key(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_BUTTON_L1 || k == KeyEvent.KEYCODE_BUTTON_R1) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                String[] order = { "featured", "all", "library", "search" };
                int i = java.util.Arrays.asList(order).indexOf(section) + (k == KeyEvent.KEYCODE_BUTTON_L1 ? -1 : 1);
                if (i >= 0 && i < order.length) { section = order[i]; sideItems(); fill(); Su.tick(this); }
            }
            return true;
        }
        return false;
    }
}
