# DOOM Eternal (`0100B1A00D8CE000`)

id Software's shooter on id Tech 7 (ported by Panic Button), for the Switch: SDK 12.3.1, NVN, Havok, Wwise. Modules `main` and `sdk`, and one NRO (`nro/Party.nro`).
Update 1.15 (v983040). A profile of SwitchUNative's own: Peanuts Native has none for this title. The Ancient Gods parts are separate titles.

**Status (current): on hold (2026-12-04), at the user's choice.** The campaign and Horde mode run on an AYN Odin 2 with Turnip at a steady 30 fps, the
Switch release's own rate (see Frame rate and Performance). To resume, the open item:

- **Squares of wrong lighting or fog**: 256x256-pixel blocks of the 1280x720 picture, their edges at x 256 and 512 and y 512 (in a Horde cutscene and in
  gameplay by the demon nest). Ruled out on the device: Turnip's binning (`TU_DEBUG=sysmem` keeps them), a race between passes (`TU_DEBUG=flushall,syncdraw`
  keeps them), the in-pass split (`DM_VK_CHUNK_PASS=0`) and the occlusion queries (both ways). Deterministic, so most likely a translated compute pass that
  computes a per-tile result wrong. One-lane subgroups (`DM_VK_ONE_LANE`) were tried, but the switch took only 16 of the 121 compute shaders, so that test is
  incomplete. Next: a render-target dump on Android (none yet: `texdump` is a stub there) to find the first pass that has the blocks, or `DM_VK_ONE_LANE`
  in batches of 16. Banana Native's quad-shuffle fix for pixel shaders on Turnip (`DM_VK_QUAD_SHUFFLE`, not in this tree) is worth a look first.

## Add-ons

On the Switch the campaign itself is an add-on: index 3, "DOOM Eternal Campaign" (`0100B1A00D8CF003`). Indexes 1 and 2 are the pre-order and Deluxe
bonuses, 4 and 5 the two DLC passes. The five add-on NSPs are ownership stubs of about 150 KB each, and the content is in the base RomFS. Without them the
campaign shows a store upsell. Import them with the base and the update into a companion `.nup` (`nximport_cli ... nup`) in the game's folder, and give the pack one
`aoc <index> <companion>.nup:addon/<add-on title ID>/romfs` row each in `pack.tsv`.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v983040 (1.15) | `main` | `3aaa4d3e5a1a0f88aebdb473568ed36d` |
| update v983040 (1.15) | `sdk` | `2217a4a3c1f3c883278de72f8b008224` |

## Files and shaders

- The RomFS is id Tech 7's: 96 `.resources` containers ('IDCL' version 12) and 28 `.streamdb` streams under `base/` (33 GB with the videos and sound banks).
- The shaders are the `renderProgResource` entries of three containers, `base/gameresources.resources` and the update's `gameresources_patch1` and `_patch2`
  (6,008 entries, Oodle Kraken). Each entry, decoded, is the program's parameter table followed by its GLSLC outputs. The split reads them with
  `dm/gfx/tools/idcl.py` (`idcl_jobs` / `idcl_shaders` in `shader_split.py`), decoding with the open-source ooz worker on a PC (`DM_OODLE_OOZ`), and skips the
  other containers and the streams, which hold no shaders. The split takes ooz only with a `shader_map.tsv` in the profile, so the survey's provisional one
  was kept for the first split. 8,409 shaders (3,914 vertex, 3,798 pixel, 495 compute, 202 geometry).

## Frame rate

The Switch's own pacing (`present_interval game`): the game asks for present interval 2, 30 fps. Its logic counts vsyncs. The first profile's display
pacing (a 120 Hz tick, a 60 fps default limit) ran it at 40 to 60 fps and up to twice its speed. With interval 2 on a 60 Hz tick it holds 30 fps, and the
sound's pace line reads the game clock at 0.99 of real time. A frame over 33 ms slows the game down rather than dropping a frame.

## Performance

- **Occlusion queries** (Game options › Count every object as visible, `DM_VK_NO_OCCLUSION`, recommended on Turnip): Horde gameplay counts about 3,000
  samples-passed queries a frame, two in three reading 0. Each query cost the depth prepass time on Turnip, about 6.5 µs a draw over its roughly 2,500 draws.
  With every report written 1, the Horde Progress screen's GPU frame went from 33 to 25 ms (1% low 17 to 30 fps). The replay's recording went from 33 to
  24 ms a frame. Horde gameplay then took 19 ms of GPU a frame at a steady 30 fps. The GPU stays at its highest clock (1.1 GHz) through it (AYN Odin 2, 2026-12-04).
- The depth prepass's split into parts of 150 draws (`DM_VK_CHUNK_PASS`) costs nothing measurable here: 20.3 ms of GPU a frame with and without it.
- The costliest single step left is a full-screen pass (`f7d33c132df2a2f6` / `9ecbaaad2af0977e`, two colour targets and depth), 3.5 to 4 ms at 1280x720.
- Per-draw uniform updates: almost every draw has an inline uniform update, and inside a render pass each one became a copy of the whole 64 KiB buffer
  (about 160 MiB a frame). The shadow copy is now only the bytes the shader reads (`vka_ubuse.h`), and the replay's CPU time fell from about 75 ms to 13 to 23 ms a frame.
