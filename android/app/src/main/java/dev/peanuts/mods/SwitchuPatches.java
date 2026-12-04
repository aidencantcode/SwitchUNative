package dev.peanuts.mods;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * SWITCHU: SwitchUNative's own patches for a game (Mods &amp; Cheats › Patches): fixes made for SwitchUNative, such as image quality, that come with the app and are
 * found and applied by themselves, as ARMSX2's and ARMSX3's game patches are. No Android classes: CheatLoaderJvmTest runs it.
 * <ul>
 * <li>Where they are: dm/games/&lt;title ID&gt;/patches/&lt;main build, 16 hex digits&gt;.txt in the repository, copied by the build into the APK's assets as
 *     patches/&lt;title ID&gt;/&lt;build&gt;.txt (app/build.gradle, nxPatches). A new APK brings new patches; the game is not prepared again.</li>
 * <li>What they are: an Atmosphère cheat file, each [Name] one patch (a code write is undone when the patch is turned off: the host keeps the original words).
 *     They run through the cheat pipeline as one more source, {@link #ID}, first in the merge (CheatSources.merge), so the host's cheat file holds them.</li>
 * <li>On by default: a patch is turned on the first time it is listed ({@link #defaultsOn}, keys kept in &lt;cheats folder&gt;/{@link #SEEN}); after that the
 *     player's switch is kept as any cheat's. The whole section is on or off in &lt;cheats folder&gt;/sources/{@link #STATE} (on when never said).</li>
 * </ul>
 */
public final class SwitchuPatches {
    private SwitchuPatches() {}

    public static final String ID = ".switchu", STATE = ".switchu.tsv", SEEN = "patches.seen", NAME = "SwitchUNative patches", ASSETS = "patches";

    /** Opens an asset by its path (the app's AssetManager; a test's map), null when there is none */
    public interface Assets { InputStream open(String path) throws IOException; }

    private static volatile Assets assets;

    /** Every process of the app, at its start (NxApp) */
    public static void attach(Assets a) { assets = a; }

    /** The patches of this game's build, as their file has them; null when SwitchUNative has none for it */
    public static String text(String titleId, String build) {
        Assets a = assets;
        if (a == null || titleId == null || build == null || build.length() < 16) return null;
        String path = ASSETS + "/" + titleId.toUpperCase(Locale.ROOT) + "/" + build.substring(0, 16).toUpperCase(Locale.ROOT) + ".txt";
        try (InputStream in = a.open(path)) {
            if (in == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            String t = new String(out.toByteArray(), StandardCharsets.UTF_8);
            return t.trim().isEmpty() ? null : t;
        } catch (IOException e) {
            return null;   // no file for this build: no patches
        }
    }

    /** Whether the section is on: true unless the player turned it off */
    public static boolean enabled(File folder) {
        Map<String, String> s = CheatSources.readState(new File(CheatSources.root(folder), STATE));
        return !"0".equals(s.get("enabled"));
    }

    public static void enabled(File folder, boolean on) throws IOException {
        File f = new File(CheatSources.root(folder), STATE);
        Map<String, String> s = CheatSources.readState(f);
        s.put("enabled", on ? "1" : "0");
        CheatSources.writeState(f, s);
    }

    /** The merge's block of the patches for this build, null when there are none */
    public static CheatSources.Block block(File folder, String titleId, String build, long textEnd) {
        String t = text(titleId, build);
        return t == null ? null : new CheatSources.Block(ID, NAME, enabled(folder), CheatFile.parse(t, textEnd));
    }

    /** Whether the game has patches for any build (the APK's assets): a start then hands the host a cheat file even when no other source is on */
    public static boolean has(String titleId, Set<String> builds) {
        if (builds != null) for (String b : builds) if (text(titleId, b) != null) return true;
        return false;
    }

    /**
     * Each patch of the merge that was never listed before is turned on (added to on) and remembered in folder/SEEN, so a patch the player turns off stays off.
     * true when on grew (the caller keeps it)
     */
    public static boolean defaultsOn(File folder, CheatSources.Merged m, Set<String> on) {
        if (m == null) return false;
        File seenFile = new File(folder, SEEN);
        Set<String> seen = new LinkedHashSet<>();
        try {
            if (seenFile.isFile()) for (String l : new String(Files.readAllBytes(seenFile.toPath()), StandardCharsets.UTF_8).split("\n")) if (!l.isEmpty()) seen.add(l);
        } catch (IOException e) { return false; }   // unread: nothing is turned on, so a patch turned off is not turned on again by mistake
        boolean grew = false, newSeen = false;
        for (CheatSources.Row r : m.rows) {
            if (!r.block.id.equals(ID) || r.cheat.master || !r.cheat.switchable()) continue;
            if (seen.add(r.cheat.key)) { newSeen = true; if (on.add(r.key)) grew = true; }
        }
        if (newSeen) {
            try {
                if (!folder.isDirectory() && !folder.mkdirs()) return grew;
                File tmp = new File(seenFile.getPath() + ".tmp");
                Files.write(tmp.toPath(), (String.join("\n", seen) + "\n").getBytes(StandardCharsets.UTF_8));
                if (!tmp.renameTo(seenFile)) tmp.delete();
            } catch (IOException ignored) { }
        }
        return grew;
    }

    /** Whether a key of the merge is one of the patches' */
    public static boolean isPatch(CheatSources.Merged m, String key) {
        if (m == null || key == null) return false;
        for (CheatSources.Row r : m.rows) if (r.key.equals(key)) return r.block.id.equals(ID);
        return false;
    }
}
