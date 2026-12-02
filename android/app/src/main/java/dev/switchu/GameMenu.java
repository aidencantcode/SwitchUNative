package dev.switchu;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import dev.nxnative.android.R;
import dev.peanuts.ui.Library;

/** Y on a game (or a long press): what can be done with it, in a glass sheet that rises from the bottom */
final class GameMenu extends Kit.Page {
    private View firstRow;

    static void open(Activity a, Library.SuGame g) { Shell.push(new GameMenu(a, g)); }

    private GameMenu(Activity a, Library.SuGame g) {
        super(a);
        Context c = a;
        setBackgroundColor(0x66000000);
        setOnClickListener(v -> Shell.pop());
        Glass sheet = Kit.card(c);
        sheet.setClickable(true);
        sheet.setPadding(Su.dp(c, 16), Su.dp(c, 16), Su.dp(c, 16), Su.dp(c, 12));
        LinearLayout head = Su.row(c);
        ImageView icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setBackground(Su.accent(Su.dp(c, 14)));
        Home h = Shell.home();
        String src = h != null ? h.iconSrc(g) : null;
        if (src != null) Su.image(icon, src, 256);
        head.addView(icon, Su.ll(Su.dp(c, 52), Su.dp(c, 52)));
        icon.post(() -> Su.clipRound(icon, Su.dp(c, 14)));
        LinearLayout t = Su.col(c);
        t.setPadding(Su.dp(c, 14), 0, 0, 0);
        t.addView(Kit.ellipsize(Su.title(c, g.name, 18), 1));
        t.addView(Kit.ellipsize(Su.body(c, g.state, 13), 1));
        head.addView(t, Su.ll(0, Su.WRAP, 1));
        sheet.addView(head);
        sheet.addView(Su.space(c, 1, 10));
        LinearLayout list = Su.col(c);
        if (g.ready) row(list, R.drawable.pi_play, "Play", "Start the game", g.tap);
        else if (g.building) row(list, R.drawable.pi_build, "Build progress", g.state, g.tap);
        else if (g.buildNeeded) row(list, R.drawable.pi_build, "Build", "Make this game's build from your files", g.build);
        row(list, R.drawable.su_store, "Store page", "About the game, screenshots, its art", () -> StorePage.open(a, g.titleId, g.name));
        if (g.listed) row(list, R.drawable.pi_settings, "Game settings", "Frame rate, graphics, controls, mods", g.page);
        row(list, R.drawable.pi_folder_build, "Build and files", "The game's files, updates and DLC, rebuild", g.build);
        row(list, R.drawable.pi_picture, "Change the icon", "SteamGridDB, the official one or your own picture", () -> ArtPicker.open(a, g.titleId, g.name, "icon"));
        row(list, R.drawable.su_palette, "Change the hero and logo", "The art across the top of Home", () -> ArtPicker.open(a, g.titleId, g.name, "hero"));
        row(list, R.drawable.pi_update, "Refresh info and art", "Ask Nlib and SteamGridDB again", () -> { Art.fetch(a, g.titleId, g.name, true); Notify.show(a, "Refreshing " + g.name, "Its store info and art are on their way", R.drawable.pi_update); });
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list);
        sheet.addView(sv, Su.ll(Su.MATCH, Su.WRAP));
        FrameLayout.LayoutParams lp = Su.fl(Su.dp(c, 460), Su.WRAP, Gravity.CENTER);
        lp.topMargin = lp.bottomMargin = Su.dp(c, 24);
        addView(sheet, lp);
        sheet.setTranslationY(Su.dp(c, 60));
        sheet.animate().translationY(0).setDuration(560).setInterpolator(Su.SPRING).start();
    }

    private void row(LinearLayout list, int icon, String title, String sub, Runnable r) {
        View v = Kit.line(getContext(), icon, title, sub, null, () -> { Shell.pop(); if (r != null) Su.UI.postDelayed(r, 120); });
        if (firstRow == null) firstRow = v;
        list.addView(v);
    }

    @Override View first() { return firstRow; }
}
