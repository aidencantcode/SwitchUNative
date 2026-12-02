package dev.switchu;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A game's store facts and art. The text and the official pictures come from Nlib (api.nlib.cc, a mirror of TitleDB, by title ID, no key); the icons,
 * heroes and logos from SteamGridDB (the player's own API key, Studio › Art); the player's own picks and imports override both. Kept in files/switchu:
 * meta/<title ID>.json (what the sources said) and art/<title ID>/ (imported pictures and screenshots). Never game data: only what the stores show.
 */
public final class Art {
    private Art() {}

    static final String NLIB = "https://api.nlib.cc/nx/";
    static final String SGDB = "https://www.steamgriddb.com/api/v2/";
    public static final String[] KINDS = { "icon", "hero", "logo" };

    public static final class Meta {
        public String tid, name, publisher = "", developer = "", release = "", description = "", nlibIcon, nlibBanner, sgdbName;
        public int players, sgdbId;
        public final List<String> categories = new ArrayList<>(), shots = new ArrayList<>();
        public String sgdbHero, sgdbLogo, sgdbGrid;
        public int tgdbId;
        public String tgdbFanart, tgdbLogo, tgdbBanner;
        public final List<String> tgdbShots = new ArrayList<>();
        public long fetched, failedAt, tgdbAt;
        public boolean nlibFound;
    }

    private static final Map<String, Meta> MEM = new HashMap<>();
    private static final Set<String> FETCHING = new HashSet<>();
    private static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    /** The info fetches' own threads (two), so pictures never wait behind them in the image loader's */
    private static final java.util.concurrent.ExecutorService NET = java.util.concurrent.Executors.newFixedThreadPool(2, r -> new Thread(r, "switchu-art"));
    private static final Set<String> OWNED = java.util.Collections.synchronizedSet(new HashSet<>());

    /** The games in the player's library (Home tells): only these are asked of SteamGridDB and TheGamesDB, whose keys allow few requests */
    public static void owned(java.util.Collection<String> ids) { for (String i : ids) OWNED.add(i.toUpperCase(Locale.ROOT)); }

    public static void listen(Runnable r) { if (!LISTENERS.contains(r)) LISTENERS.add(r); }
    public static void unlisten(Runnable r) { LISTENERS.remove(r); }
    static void changed() { Su.UI.post(() -> { for (Runnable r : LISTENERS) r.run(); }); }

    static File metaFile(Context c, String tid) { return new File(Su.data(c, "meta"), tid + ".json"); }
    public static File artDir(Context c, String tid) { File d = new File(Su.data(c, "art"), tid); d.mkdirs(); return d; }

    /** Every game's saved info into memory, on a worker, so the Store never reads a file while it draws; listeners hear when it is in */
    public static void warm(Context c, java.util.Collection<String> tids) {
        Context app = c.getApplicationContext();
        Su.IO.execute(() -> {
            for (String t : tids) {
                String id = t.toUpperCase(Locale.ROOT);
                synchronized (Art.class) { if (MEM.containsKey(id)) continue; }
                Meta m = read(app, id);
                if (m != null) synchronized (Art.class) { if (!MEM.containsKey(id)) MEM.put(id, m); }
            }
            changed();
        });
    }

    public static String key(Context c) { return Su.prefs(c).getString("sgdb_key", "").trim(); }

    /** What is known now (read from disk once); a fetch starts when it is missing or old and the player allows fetching */
    public static synchronized Meta meta(Context c, String tid, String name) {
        tid = tid.toUpperCase(Locale.ROOT);
        Meta m = MEM.get(tid);
        if (m == null) {
            m = read(c, tid);
            if (m == null) { m = new Meta(); m.tid = tid; }
            MEM.put(tid, m);
        }
        if (m.name == null || m.name.isEmpty()) m.name = name;
        long now = System.currentTimeMillis();
        boolean mine = OWNED.contains(tid);
        boolean stale = m.fetched == 0 || now - m.fetched > 14L * 86_400_000L || mine && !key(c).isEmpty() && m.sgdbId == 0 && now - m.failedAt > 3_600_000L
                || mine && !tgdbKey(c).isEmpty() && m.tgdbAt == 0 && (!m.nlibFound || m.description.isEmpty());
        if (stale && now - m.failedAt > 600_000L && Su.prefs(c).getBoolean("art_auto", true)) fetch(c, tid, name, false);
        return m;
    }

    private static Meta read(Context c, String tid) {
        File f = metaFile(c, tid);
        if (!f.isFile()) return null;
        try {
            JSONObject o = new JSONObject(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            Meta m = new Meta();
            m.tid = tid; m.name = o.optString("name"); m.publisher = o.optString("publisher"); m.developer = o.optString("developer"); m.release = o.optString("release");
            m.description = o.optString("description"); m.nlibIcon = o.optString("nlibIcon", null); m.nlibBanner = o.optString("nlibBanner", null);
            m.players = o.optInt("players"); m.sgdbId = o.optInt("sgdbId"); m.sgdbName = o.optString("sgdbName", null);
            m.sgdbHero = o.optString("sgdbHero", null); m.sgdbLogo = o.optString("sgdbLogo", null); m.sgdbGrid = o.optString("sgdbGrid", null);
            m.fetched = o.optLong("fetched"); m.failedAt = o.optLong("failedAt"); m.nlibFound = o.optBoolean("nlibFound");
            JSONArray a = o.optJSONArray("categories"); if (a != null) for (int i = 0; i < a.length(); i++) m.categories.add(a.optString(i));
            a = o.optJSONArray("shots"); if (a != null) for (int i = 0; i < a.length(); i++) m.shots.add(a.optString(i));
            m.tgdbId = o.optInt("tgdbId"); m.tgdbAt = o.optLong("tgdbAt");
            m.tgdbFanart = o.optString("tgdbFanart", null); m.tgdbLogo = o.optString("tgdbLogo", null); m.tgdbBanner = o.optString("tgdbBanner", null);
            a = o.optJSONArray("tgdbShots"); if (a != null) for (int i = 0; i < a.length(); i++) m.tgdbShots.add(a.optString(i));
            return m;
        } catch (Exception e) { return null; }
    }

    private static void write(Context c, Meta m) {
        try {
            JSONObject o = new JSONObject();
            o.put("name", m.name).put("publisher", m.publisher).put("developer", m.developer).put("release", m.release).put("description", m.description)
             .put("nlibIcon", m.nlibIcon).put("nlibBanner", m.nlibBanner).put("players", m.players).put("sgdbId", m.sgdbId).put("sgdbName", m.sgdbName)
             .put("sgdbHero", m.sgdbHero).put("sgdbLogo", m.sgdbLogo).put("sgdbGrid", m.sgdbGrid).put("fetched", m.fetched).put("failedAt", m.failedAt)
             .put("nlibFound", m.nlibFound).put("categories", new JSONArray(m.categories)).put("shots", new JSONArray(m.shots))
             .put("tgdbId", m.tgdbId).put("tgdbAt", m.tgdbAt).put("tgdbFanart", m.tgdbFanart).put("tgdbLogo", m.tgdbLogo).put("tgdbBanner", m.tgdbBanner)
             .put("tgdbShots", new JSONArray(m.tgdbShots));
            try (OutputStream out = new FileOutputStream(metaFile(c, m.tid))) { out.write(o.toString(1).getBytes(StandardCharsets.UTF_8)); }
        } catch (Exception ignored) {}
    }

    /** Ask the sources again (force: even when what is known is fresh); listeners hear when it is done */
    public static void fetch(Context c, String tid, String name, boolean force) {
        Context app = c.getApplicationContext();
        String id = tid.toUpperCase(Locale.ROOT);
        synchronized (FETCHING) { if (!FETCHING.add(id)) return; }
        NET.execute(() -> {
            try {
                Meta m;
                synchronized (Art.class) { m = MEM.get(id); if (m == null) { m = read(app, id); if (m == null) { m = new Meta(); m.tid = id; } MEM.put(id, m); } }
                boolean ok = nlib(m, id);
                boolean mine = OWNED.contains(id);   // the keyed sources only for the player's own games: the Store's others have Nlib's official art
                String k = key(app);
                if (mine && !k.isEmpty() && (force || m.sgdbId == 0 || m.sgdbHero == null)) ok |= sgdb(m, name != null ? name : m.name, k);
                String tk = tgdbKey(app);
                boolean thin = !m.nlibFound || m.description.isEmpty() || m.shots.isEmpty();
                if (mine && !tk.isEmpty() && thin && (force || System.currentTimeMillis() - m.tgdbAt > 30L * 86_400_000L)) ok |= tgdb(m, name != null ? name : m.name, tk);
                if (m.name == null || m.name.isEmpty()) m.name = name;
                if (ok) { m.fetched = System.currentTimeMillis(); m.failedAt = 0; } else m.failedAt = System.currentTimeMillis();
                write(app, m);
            } finally {
                synchronized (FETCHING) { FETCHING.remove(id); }
                changed();
            }
        });
    }

    private static boolean nlib(Meta m, String tid) {
        JSONObject o = Su.json(NLIB + tid + "?lang=en", null);
        if (o == null && Su.lastCode() == 404) { m.nlibFound = false; return true; }   // Nlib answered: it does not know the game
        if (o == null) return false;
        if (!o.has("id")) { m.nlibFound = false; return true; }   // the source answered: it does not know the game
        m.nlibFound = true;
        if (!o.optString("name").isEmpty()) m.name = o.optString("name");
        m.publisher = o.isNull("publisher") ? "" : o.optString("publisher");
        m.developer = o.isNull("developer") ? "" : o.optString("developer");
        m.release = o.isNull("releaseDate") ? "" : o.optString("releaseDate");
        m.description = o.isNull("description") ? "" : o.optString("description").trim();
        m.players = o.optInt("numberOfPlayers");
        m.nlibIcon = https(o.optString("icon", null));
        if (m.nlibIcon != null && m.nlibIcon.endsWith("/icon")) m.nlibIcon += "/512/512";   // Nlib sizes its icons: 512 px, not the 1024 px original (750 KB)
        m.nlibBanner = https(o.optString("banner", null));
        m.categories.clear();
        JSONArray cat = o.optJSONArray("category");
        if (cat != null) for (int i = 0; i < cat.length(); i++) m.categories.add(cat.optString(i));
        m.shots.clear();
        JSONObject sc = o.optJSONObject("screens");
        JSONArray s = sc == null ? null : sc.optJSONArray("screenshots");
        if (s != null) for (int i = 0; i < s.length(); i++) m.shots.add(https(s.optString(i)));
        return true;
    }

    static String https(String u) { return u == null || u.isEmpty() || "null".equals(u) ? null : u.startsWith("http://") ? "https://" + u.substring(7) : u; }

    // ---- SteamGridDB ----

    public static final class Hit { public final int id; public final String name; Hit(int id, String name) { this.id = id; this.name = name; } }
    public static final class Pic { public final String url, thumb; public final int w, h; Pic(String url, String thumb, int w, int h) { this.url = url; this.thumb = thumb; this.w = w; this.h = h; } }

    static String clean(String name) { return name == null ? "" : name.replaceAll("[™®©]", "").replaceAll("\\s+", " ").trim(); }

    /** SteamGridDB's games for a name (blocking: call it off the main thread) */
    public static List<Hit> search(String name, String key) {
        List<Hit> out = new ArrayList<>();
        JSONObject o = Su.json(SGDB + "search/autocomplete/" + enc(clean(name)), key);
        JSONArray a = o == null ? null : o.optJSONArray("data");
        if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject g = a.optJSONObject(i); if (g != null) out.add(new Hit(g.optInt("id"), g.optString("name"))); }
        return out;
    }

    /** SteamGridDB's pictures of one kind for a game: icon (square grids), hero, logo (blocking) */
    public static List<Pic> pictures(String kind, int gameId, String key) {
        String path = "hero".equals(kind) ? "heroes/game/" + gameId + "?types=static"
                : "logo".equals(kind) ? "logos/game/" + gameId + "?types=static"
                : "grids/game/" + gameId + "?dimensions=512x512,1024x1024&types=static";
        List<Pic> out = new ArrayList<>();
        JSONObject o = Su.json(SGDB + path, key);
        JSONArray a = o == null ? null : o.optJSONArray("data");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject p = a.optJSONObject(i);
            if (p != null && !p.optBoolean("nsfw") && !p.optBoolean("humor")) out.add(new Pic(p.optString("url"), p.optString("thumb", p.optString("url")), p.optInt("width"), p.optInt("height")));
        }
        if ("icon".equals(kind) && out.isEmpty()) {   // no square grid: SteamGridDB's own icons
            o = Su.json(SGDB + "icons/game/" + gameId, key);
            a = o == null ? null : o.optJSONArray("data");
            if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if (p != null) out.add(new Pic(p.optString("url"), p.optString("thumb", p.optString("url")), p.optInt("width"), p.optInt("height"))); }
        }
        return out;
    }

    private static boolean sgdb(Meta m, String name, String key) {
        if (m.sgdbId == 0) {
            String n = clean(name), shorter = base(n);
            List<Hit> hits = search(n, key);
            Hit best = exact(hits, n);
            if (best == null && !shorter.equalsIgnoreCase(n)) { List<Hit> h2 = search(shorter, key); best = exact(h2, shorter); if (best == null && hits.isEmpty() && !h2.isEmpty()) best = h2.get(0); }
            if (best == null && !hits.isEmpty()) best = hits.get(0);
            if (best == null) return false;
            m.sgdbId = best.id;
            m.sgdbName = best.name;
        }
        List<Pic> h = pictures("hero", m.sgdbId, key), l = pictures("logo", m.sgdbId, key), g = pictures("icon", m.sgdbId, key);
        if (!h.isEmpty()) m.sgdbHero = h.get(0).url;
        if (!l.isEmpty()) m.sgdbLogo = l.get(0).url;
        if (!g.isEmpty()) m.sgdbGrid = g.get(0).url;
        return true;
    }

    /** A name without its edition words: "The Wolf Among Us Remastered" is "The Wolf Among Us" on most sites */
    static String base(String n) {
        return n.replaceAll("(?i)\\s*[:\\-–]?\\s*\\b(remastered|remaster|deluxe|definitive|complete|edition|hd|for nintendo switch|nintendo switch edition)\\b.*$", "").trim();
    }

    static String norm(String n) { return n == null ? "" : clean(n).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    static Hit exact(List<Hit> hits, String name) { String w = norm(name); for (Hit h : hits) if (norm(h.name).equals(w)) return h; return null; }

    // ---- TheGamesDB (the player's API key): the description, screenshots, fan art, a clear logo, for games Nlib does not know ----

    static final String TGDB = "https://api.thegamesdb.net/";
    static final int TGDB_SWITCH = 4971;

    public static String tgdbKey(Context c) { return Su.prefs(c).getString("tgdb_key", "").trim(); }

    private static boolean tgdb(Meta m, String name, String key) {
        m.tgdbAt = System.currentTimeMillis();
        if (m.tgdbId == 0) {
            String n = clean(name);
            JSONObject o = Su.json(TGDB + "v1.1/Games/ByGameName?apikey=" + key + "&name=" + enc(n) + "&fields=overview,players", null);
            JSONArray g = o == null ? null : o.optJSONObject("data") == null ? null : o.optJSONObject("data").optJSONArray("games");
            if (g == null) return false;
            JSONObject pick = null;
            String want = norm(n);
            for (int pass = 0; pass < 2 && pick == null; pass++)   // the same title on Switch, then the same title anywhere
                for (int i = 0; i < g.length(); i++) {
                    JSONObject x = g.optJSONObject(i);
                    if (x != null && norm(x.optString("game_title")).equals(want) && (pass == 1 || x.optInt("platform") == TGDB_SWITCH)) { pick = x; break; }
                }
            if (pick == null) return true;   // it answered: no such game (a sequel's name is not this game)
            m.tgdbId = pick.optInt("id");
            if (m.description.isEmpty()) m.description = pick.optString("overview", "").trim();
            if (m.release.isEmpty()) m.release = pick.optString("release_date", "");
            if (m.players == 0) m.players = pick.optInt("players");
        }
        JSONObject o = Su.json(TGDB + "v1/Games/Images?apikey=" + key + "&games_id=" + m.tgdbId + "&filter%5Btype%5D=fanart,screenshot,clearlogo,banner", null);
        JSONObject data = o == null ? null : o.optJSONObject("data");
        if (data == null) return false;
        JSONObject baseUrl = data.optJSONObject("base_url");
        String big = baseUrl == null ? "https://cdn.thegamesdb.net/images/original/" : baseUrl.optString("original", "https://cdn.thegamesdb.net/images/original/");
        JSONObject imgs = data.optJSONObject("images");
        JSONArray list = imgs == null ? null : imgs.optJSONArray(String.valueOf(m.tgdbId));
        m.tgdbShots.clear(); m.tgdbFanart = null; m.tgdbLogo = null; m.tgdbBanner = null;
        if (list != null) for (int i = 0; i < list.length(); i++) {
            JSONObject x = list.optJSONObject(i);
            if (x == null) continue;
            String url = big + x.optString("filename"), type = x.optString("type");
            if ("screenshot".equals(type)) m.tgdbShots.add(url);
            else if ("fanart".equals(type) && m.tgdbFanart == null) m.tgdbFanart = url;
            else if ("clearlogo".equals(type) && m.tgdbLogo == null) m.tgdbLogo = url;
            else if ("banner".equals(type) && m.tgdbBanner == null) m.tgdbBanner = url;
        }
        return true;
    }

    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8").replace("+", "%20"); } catch (Exception e) { return s; } }

    // ---- What shows: the player's pick, then the sources ----

    /** The player's own pick for a kind: a URL or a file path, null when none */
    public static String pick(Context c, String tid, String kind) {
        String v = Su.prefs(c).getString("pick_" + kind + "_" + tid.toUpperCase(Locale.ROOT), null);
        if (v != null && !v.startsWith("http") && !new File(v).isFile()) return null;
        return v;
    }

    public static void setPick(Context c, String tid, String kind, String src) {
        String k = "pick_" + kind + "_" + tid.toUpperCase(Locale.ROOT);
        if (src == null) Su.prefs(c).edit().remove(k).apply(); else Su.prefs(c).edit().putString(k, src).apply();
        changed();
    }

    /** The tile's picture when the player picked one or the game has no icon of its own (null: the game's own NACP icon) */
    public static String icon(Context c, Meta m, boolean hasOwn) {
        String p = pick(c, m.tid, "icon");
        if (p != null) return p;
        if (hasOwn) return null;
        return m.sgdbGrid != null ? m.sgdbGrid : m.nlibIcon;
    }

    public static String hero(Context c, Meta m) {
        String p = pick(c, m.tid, "hero");
        if (p != null) return p;
        if (m.sgdbHero != null) return m.sgdbHero;
        if (m.nlibBanner != null) return m.nlibBanner;
        if (m.tgdbFanart != null) return m.tgdbFanart;
        List<String> s = shots(c, m);
        return s.isEmpty() ? null : s.get(0);
    }

    public static String logo(Context c, Meta m) { String p = pick(c, m.tid, "logo"); return p != null ? p : m.sgdbLogo != null ? m.sgdbLogo : m.tgdbLogo; }

    /** The player's imported screenshots first, then the store's */
    public static List<String> shots(Context c, Meta m) {
        List<String> out = new ArrayList<>(ownShots(c, m.tid));
        out.addAll(m.shots);
        for (String t : m.tgdbShots) if (!out.contains(t)) out.add(t);
        return out;
    }

    public static List<String> ownShots(Context c, String tid) {
        File[] f = new File(artDir(c, tid), "shots").listFiles();
        List<String> out = new ArrayList<>();
        if (f == null) return out;
        Arrays.sort(f, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File x : f) if (x.isFile()) out.add(x.getPath());
        return out;
    }

    /** A picture the player chose (a content URI) copied into the game's art folder: kind icon/hero/logo, or "shot" for another screenshot; its path, null on failure */
    public static String importFile(Context c, Uri uri, String tid, String kind) {
        File dir = "shot".equals(kind) ? new File(artDir(c, tid), "shots") : artDir(c, tid);
        dir.mkdirs();
        File out = new File(dir, ("shot".equals(kind) ? "shot-" + System.currentTimeMillis() : kind + "-" + System.currentTimeMillis()));
        try (InputStream in = c.getContentResolver().openInputStream(uri); OutputStream o = new FileOutputStream(out)) {
            if (in == null) return null;
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
        } catch (Exception e) { out.delete(); return null; }
        if (!"shot".equals(kind)) {   // the old imported picture of this kind goes
            File[] old = dir.listFiles((d, n) -> n.startsWith(kind + "-") && !n.equals(out.getName()));
            if (old != null) for (File f : old) f.delete();
            setPick(c, tid, kind, out.getPath());
        } else changed();
        return out.getPath();
    }
}
