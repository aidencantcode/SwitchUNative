package dev.switchu;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Where SwitchUNative keeps games and saves, on shared storage the player can see:
 *
 *   SwitchUNative/Games/<Game Name>/   a game's build (its .nup and pack), named after the game (PeanutsPrefs.buildGameDir's SWITCHU hook)
 *   SwitchUNative/Saves/<Game Name>/   its save (Peanuts' per-game save folder, the launcher's "folder_save_<title ID>", given to the game as DM_SAVE)
 *
 * Both are Peanuts Native's own settings underneath (its game and build folders, its per-game save folder), so the engine reads them as it always did.
 * Every move is written down (history) with where it came from, so a later Peanuts Native that keeps saves elsewhere can be followed the same way.
 */
public final class Folders {
    private Folders() {}

    public static File root() { return new File(Environment.getExternalStorageDirectory(), "SwitchUNative"); }

    public static File games(Context c) { return new File(Su.prefs(c).getString("games_dir", new File(root(), "Games").getPath())); }
    public static File saves(Context c) { return new File(Su.prefs(c).getString("saves_dir", new File(root(), "Saves").getPath())); }
    public static boolean gamesChosen(Context c) { return Su.prefs(c).contains("games_dir"); }

    /** A folder name from a game's name, as Peanuts names an import's folder (BuildRequest.fileName) */
    public static String safeName(String n, String titleId) {
        String s = n == null || n.trim().isEmpty() ? titleId : n.trim();
        s = s.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f]", "").replaceAll("\\s+", " ").trim();
        if (s.isEmpty()) s = titleId;
        return s.length() > 80 ? s.substring(0, 80).trim() : s;
    }

    /** The game's name in this app version's profiles (BuildConfig.NX_PROFILES), null when it has none */
    public static String profileName(String titleId) {
        for (String line : dev.nxnative.android.BuildConfig.NX_PROFILES.split("\n")) {
            String[] c = line.split("\t");
            if (c.length > 1 && c[0].equalsIgnoreCase(titleId) && !c[1].isEmpty()) return c[1];
        }
        return null;
    }

    /** The title ID of the profile for the same game under another title ID (another region's release, by its name), null when there is none */
    public static String sameGameElsewhere(String titleId, String name) {
        String want = plain(name);
        if (want.length() < 4) return null;
        for (String line : dev.nxnative.android.BuildConfig.NX_PROFILES.split("\n")) {
            String[] c = line.split("\t");
            if (c.length > 1 && !c[0].equalsIgnoreCase(titleId) && plain(c[1]).equals(want)) return c[0].toUpperCase(Locale.ROOT);
        }
        return null;
    }

    /** A name for comparing: letters and digits only, lower case ("Metroid Prime 4: Beyond™" and "METROID PRIME 4 BEYOND" are the same) */
    static String plain(String n) { return n == null ? "" : n.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", ""); }

    /**
     * PeanutsPrefs.buildGameDir's hook: a game's build folder under a build root is named after the game; a folder by title ID that a build made before stays
     * in use. null: Peanuts' own (<root>/<title ID>), for a game without a profile name or a variant id
     */
    public static File gameFolder(String root, String titleId) {
        try {
            if (root == null || titleId == null || !titleId.matches("[0-9A-Fa-f]{16}")) return null;
            if (new File(root, titleId.toUpperCase(Locale.ROOT)).isDirectory()) return null;
            String name = profileName(titleId);
            return name == null ? null : new File(root, safeName(name, titleId));
        } catch (Throwable t) { return null; }
    }

    // ---- The games folder ----

    /** The games folder becomes Peanuts' game folder and build folder (one place: what you add is scanned there, and its builds go there) */
    public static void useGames(Context c, File dir) {
        dir.mkdirs();
        Su.prefs(c).edit().putString("games_dir", dir.getPath()).apply();
        List<String> one = new ArrayList<>();
        one.add(dir.getPath());
        dev.peanuts.PeanutsPrefs.gameDirs(c, one);
        dev.peanuts.PeanutsPrefs.buildDirs(c, one);
    }

    /**
     * Each library game whose folder is not in the games folder moves into it (its whole folder: the .nup, the pack, the work folder), and every path the app
     * keeps of it follows. Returns what moved, in words; off the main thread
     */
    public static List<String> gather(Context c, List<dev.peanuts.ui.Library.SuGame> games) throws IOException {
        File to = games(c);
        to.mkdirs();
        List<String> done = new ArrayList<>();
        for (dev.peanuts.ui.Library.SuGame g : games) {
            if (g.gameDir == null) continue;
            File file = new File(g.gameDir);
            File folder = file.getParentFile();
            if (folder == null || !folder.isDirectory() || isIn(folder, to) || folder.equals(root()) || isIn(to, folder)) continue;
            // only a folder that is this game's own: named after it, or holding its <title ID>-work folder (never a shared folder such as Download)
            boolean own = folder.getName().equalsIgnoreCase(safeName(g.name, g.titleId)) || folder.getName().toUpperCase(Locale.ROOT).contains(g.titleId)
                    || new File(folder, g.titleId + "-work").isDirectory();
            if (!own) continue;
            File dest = new File(to, safeName(g.name, g.titleId));
            if (dest.exists()) continue;
            if (!folder.renameTo(dest)) throw new IOException("Could not move " + folder + " to " + dest);
            relocate(c, folder.getPath(), dest.getPath());
            record(c, "game", g.titleId, folder.getPath(), dest.getPath());
            done.add(g.name);
        }
        return done;
    }

    static boolean isIn(File f, File dir) {
        String a = f.getAbsolutePath(), b = dir.getAbsolutePath();
        return a.equals(b) || a.startsWith(b + "/");
    }

    // ---- Saves ----

    private static SharedPreferences launcher(Context c) { return c.getSharedPreferences("launcher", Context.MODE_MULTI_PROCESS); }

    /** A game's save folder now: the one set for it, else Peanuts' default (the app's saves/<title ID>, AppStorage.save) */
    public static File saveOf(Context c, String titleId) {
        String set = launcher(c).getString("folder_save_" + titleId, null);
        if (set != null) return new File(set);
        File ext = c.getExternalFilesDir(null);
        return new File(ext != null ? ext : c.getFilesDir(), "saves/" + titleId);
    }

    /** True while a game's process runs (its save must not move then) */
    public static boolean gameRunning(Context c) {
        ActivityManager am = c.getSystemService(ActivityManager.class);
        List<ActivityManager.RunningAppProcessInfo> l = am == null ? null : am.getRunningAppProcesses();
        if (l != null) for (ActivityManager.RunningAppProcessInfo p : l) if (p.processName != null && p.processName.endsWith(":game")) return true;
        return false;
    }

    /**
     * Each library game's save into <saves>/<Game Name>: copied, checked, then the old one removed, and the game's save folder set to the new place. A game
     * whose save is already there is left. Returns what moved; off the main thread, never while a game runs
     */
    public static List<String> moveSaves(Context c, File savesDir, List<dev.peanuts.ui.Library.SuGame> games) throws IOException {
        if (gameRunning(c)) throw new IOException("A game is running. Close it first, then move the saves.");
        savesDir.mkdirs();
        List<String> done = new ArrayList<>();
        for (dev.peanuts.ui.Library.SuGame g : games) {
            File from = saveOf(c, g.titleId), to = new File(savesDir, safeName(g.name, g.titleId));
            if (from.getAbsoluteFile().equals(to.getAbsoluteFile())) continue;
            if (from.isDirectory()) {
                if (to.exists() && hasFiles(to)) throw new IOException(to + " already holds a save: move it away first.");
                copyTree(from, to);
                if (size(from) != size(to)) throw new IOException("The copy of " + g.name + "'s save does not match: nothing was removed.");
                for (File sib : siblings(from)) {   // the save's lock, its pending set and its device file sit beside it (SaveStore)
                    File t = new File(to.getParentFile(), to.getName() + sib.getName().substring(from.getName().length()));
                    if (sib.isDirectory()) copyTree(sib, t); else copy(sib, t);
                }
                deleteTree(from);
                for (File sib : siblings(from)) deleteTree(sib);
                done.add(g.name);
            } else to.mkdirs();
            launcher(c).edit().putString("folder_save_" + g.titleId, to.getPath()).commit();
            record(c, "save", g.titleId, from.getPath(), to.getPath());
        }
        Su.prefs(c).edit().putString("saves_dir", savesDir.getPath()).apply();
        return done;
    }

    /** A game added to the library with no save folder of its own and no save yet: its save will be made in <saves>/<Game Name> */
    public static void placeNewSaves(Context c, List<dev.peanuts.ui.Library.SuGame> games) {
        if (!Su.prefs(c).getBoolean("saves_named", true)) return;
        for (dev.peanuts.ui.Library.SuGame g : games) {
            if (launcher(c).contains("folder_save_" + g.titleId)) continue;
            if (hasFiles(saveOf(c, g.titleId))) continue;   // a save already made in the old place moves only when the player says (Studio › Library)
            File to = new File(saves(c), safeName(g.name, g.titleId));
            to.mkdirs();
            launcher(c).edit().putString("folder_save_" + g.titleId, to.getPath()).commit();
        }
    }

    private static List<File> siblings(File save) {
        List<File> out = new ArrayList<>();
        File[] f = save.getParentFile() == null ? null : save.getParentFile().listFiles();
        if (f != null) for (File x : f) if (!x.equals(save) && (x.getName().startsWith(save.getName() + ".") || x.getName().startsWith(save.getName() + "-"))) out.add(x);
        return out;
    }

    static boolean hasFiles(File d) { String[] l = d.list(); return l != null && l.length > 0; }

    static long size(File f) { if (f.isFile()) return f.length(); long n = 0; File[] l = f.listFiles(); if (l != null) for (File x : l) n += size(x); return n; }

    static void copyTree(File from, File to) throws IOException {
        if (from.isDirectory()) {
            if (!to.isDirectory() && !to.mkdirs()) throw new IOException("Cannot make " + to);
            File[] l = from.listFiles();
            if (l != null) for (File x : l) copyTree(x, new File(to, x.getName()));
        } else copy(from, to);
    }

    static void copy(File from, File to) throws IOException {
        to.getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        }
        to.setLastModified(from.lastModified());
    }

    static void deleteTree(File f) { File[] l = f.listFiles(); if (l != null) for (File x : l) deleteTree(x); f.delete(); }

    // ---- The paths the app keeps, and the history of moves ----

    /** Every saved path under from (Peanuts' game list, its folders, the launcher's per-game folders) now under to */
    static void relocate(Context c, String from, String to) {
        for (String name : new String[] { "games", "launcher", "peanuts" }) {
            SharedPreferences p = c.getSharedPreferences(name, Context.MODE_MULTI_PROCESS);
            SharedPreferences.Editor e = p.edit();
            boolean any = false;
            for (Map.Entry<String, ?> en : p.getAll().entrySet()) {
                if (!(en.getValue() instanceof String)) continue;
                String v = (String) en.getValue();
                if (!v.contains(from)) continue;
                String n = v.replace(from + "/", to + "/").replace(from + "\"", to + "\"").replace(from + "\\/", to + "\\/");
                if (v.equals(from)) n = to;
                if (!n.equals(v)) { e.putString(en.getKey(), n); any = true; }
            }
            if (any) e.commit();
        }
        // the game list is JSON: its slashes may be escaped
        SharedPreferences g = c.getSharedPreferences("games", Context.MODE_MULTI_PROCESS);
        String list = g.getString("list", null);
        if (list != null) {
            String ef = from.replace("/", "\\/"), et = to.replace("/", "\\/");
            String n = list.replace(ef + "\\/", et + "\\/").replace(ef + "\"", et + "\"");
            if (!n.equals(list)) g.edit().putString("list", n).commit();
        }
    }

    static void record(Context c, String kind, String titleId, String from, String to) {
        try {
            JSONArray a = new JSONArray(Su.prefs(c).getString("moves", "[]"));
            a.put(new JSONObject().put("kind", kind).put("title_id", titleId).put("from", from).put("to", to).put("at", System.currentTimeMillis())
                    .put("app", dev.nxnative.android.BuildConfig.VERSION_NAME));
            Su.prefs(c).edit().putString("moves", a.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** The moves so far, newest first, in words */
    static List<String> history(Context c) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Su.prefs(c).getString("moves", "[]"));
            for (int i = a.length() - 1; i >= 0; i--) {
                JSONObject o = a.getJSONObject(i);
                out.add(("save".equals(o.optString("kind")) ? "Save" : "Game") + " " + o.optString("title_id") + ": " + o.optString("from") + " → " + o.optString("to")
                        + " (" + android.text.format.DateFormat.format("yyyy-MM-dd", o.optLong("at")) + ", app " + o.optString("app") + ")");
            }
        } catch (Exception ignored) {}
        return out;
    }
}
